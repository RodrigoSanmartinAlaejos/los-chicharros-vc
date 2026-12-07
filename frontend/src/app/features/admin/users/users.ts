import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { catchError, debounceTime, distinctUntilChanged, map, of, switchMap } from 'rxjs';
import { ROLE_LABELS, Role } from '../../../core/auth/roles';
import { applyProblem, errorMessage } from '../../../shared/admin/problem';
import { formatClubDateText } from '../../../shared/club-time';
import { Page } from '../../../shared/page';
import { PeopleApi } from '../people/people.api';
import { Person } from '../people/people.models';
import { UsersApi } from './users.api';
import { User } from './users.models';

/** Edad desde la que una persona puede tener cuenta (RNF-19). */
const ADULT_AGE = 18;

/** Roles que se ponen a mano, en el orden del wireframe. `GUARDIAN` lo dan las tutelas. */
const ASSIGNABLE_ROLES: readonly Role[] = [
  'MEMBER',
  'COACH',
  'COORDINATOR',
  'COMMUNICATIONS',
  'TREASURER',
  'ADMIN',
];

/** Al menos un rol marcado. */
function someRole(group: AbstractControl): ValidationErrors | null {
  return Object.values(group.value as Record<string, boolean>).some(Boolean)
    ? null
    : { required: true };
}

/** Años cumplidos hoy por alguien nacido ese día (AAAA-MM-DD). */
export function ageOn(iso: string, today = new Date()): number {
  const [year, month, day] = iso.split('-').map(Number);
  const birthdayPassed =
    today.getMonth() + 1 > month || (today.getMonth() + 1 === month && today.getDate() >= day);
  return today.getFullYear() - year - (birthdayPassed ? 0 : 1);
}

/**
 * Cuentas del club (H22, wireframe 16): lista con roles y estado, alta de una cuenta para una
 * persona adulta con invitación por email, y «Reenviar invitación» en las pendientes. H26 añadirá la
 * búsqueda, los filtros y la ficha de cada cuenta.
 */
@Component({
  selector: 'cv-users',
  imports: [ReactiveFormsModule],
  templateUrl: './users.html',
  styleUrls: ['../../../shared/admin/crud-panel.scss', './users.scss'],
})
export class Users implements OnInit {
  private readonly api = inject(UsersApi);
  private readonly people = inject(PeopleApi);
  private readonly fb = inject(NonNullableFormBuilder);
  private page = 0;

  protected readonly roleLabels = ROLE_LABELS;
  protected readonly assignableRoles = ASSIGNABLE_ROLES;

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly result = signal<Page<User> | null>(null);
  protected readonly listError = signal<string | null>(null);
  /** Aviso visible tras crear una cuenta o reenviar una invitación. */
  protected readonly success = signal<string | null>(null);
  protected readonly resendingId = signal<number | null>(null);

  // Alta: buscar a la persona, escribir el email y marcar los roles
  protected readonly formOpen = signal(false);
  protected readonly searchControl = new FormControl('', { nonNullable: true });
  protected readonly candidates = signal<Person[]>([]);
  protected readonly chosen = signal<Person | null>(null);
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly form = this.fb.group({
    personId: new FormControl<number | null>(null, Validators.required),
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    roles: new FormGroup(
      Object.fromEntries(ASSIGNABLE_ROLES.map((role) => [role, this.fb.control(false)])),
      { validators: someRole },
    ),
  });

  constructor() {
    this.searchControl.valueChanges
      .pipe(
        debounceTime(300),
        map((text) => text.trim()),
        distinctUntilChanged(),
        switchMap((text) =>
          text.length < 2
            ? of([])
            : this.people.search(text, 0).pipe(
                map((page) => page.content),
                catchError(() => of([])),
              ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((people) => this.candidates.set(people));
  }

  ngOnInit(): void {
    this.load();
  }

  protected load(page = this.page): void {
    this.page = page;
    this.listError.set(null);
    if (this.result() === null) {
      this.status.set('loading');
    }
    this.api.list(page).subscribe({
      next: (result) => {
        this.result.set(result);
        this.status.set('ready');
      },
      error: () => this.status.set('error'),
    });
  }

  protected startCreate(): void {
    this.form.reset();
    this.searchControl.setValue('');
    this.candidates.set([]);
    this.chosen.set(null);
    this.formError.set(null);
    this.success.set(null);
    this.formOpen.set(true);
  }

  protected cancel(): void {
    this.formOpen.set(false);
    this.chosen.set(null);
  }

  protected choose(person: Person): void {
    this.chosen.set(person);
    this.candidates.set([]);
    this.form.controls.personId.setValue(person.id);
  }

  protected changePerson(): void {
    this.chosen.set(null);
    this.form.controls.personId.setValue(null);
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      if (this.chosen() === null) {
        this.formError.set('Elige primero a la persona de la cuenta.');
      }
      return;
    }
    const { personId, email, roles } = this.form.getRawValue();
    const request = {
      personId: personId as number,
      email: email.trim(),
      roles: ASSIGNABLE_ROLES.filter((role) => roles[role]),
    };
    this.saving.set(true);
    this.formError.set(null);
    this.api.create(request).subscribe({
      next: (user) => {
        this.saving.set(false);
        this.cancel();
        this.success.set(`Cuenta creada. Invitación enviada a ${user.email}.`);
        this.load(0);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.formError.set(applyProblem(this.form, error));
      },
    });
  }

  protected resend(user: User): void {
    this.resendingId.set(user.id);
    this.success.set(null);
    this.listError.set(null);
    this.api.resendInvitation(user.id).subscribe({
      next: () => {
        this.resendingId.set(null);
        this.success.set(`Invitación reenviada a ${user.email}.`);
        this.load();
      },
      error: (error: unknown) => {
        this.resendingId.set(null);
        this.listError.set(
          error instanceof HttpErrorResponse && error.error?.detail
            ? error.error.detail
            : `No se ha podido reenviar la invitación a ${user.email}.`,
        );
      },
    });
  }

  protected errorOf(name: string): string | null {
    const control = this.form.get(name);
    if (name === 'email' && control?.touched && control.errors?.['email']) {
      return 'Escribe un email válido';
    }
    if (name === 'roles' && control?.touched && control.errors?.['required']) {
      return 'Marca al menos un rol';
    }
    return errorMessage(control);
  }

  /** «Lucía Marrero Cabrera · 35 años»; los menores no pueden tener cuenta. */
  protected describe(person: Person): string {
    const name = `${person.firstName} ${person.lastName}`;
    return person.birthDate ? `${name} · ${ageOn(person.birthDate)} años` : name;
  }

  /** Si se le puede crear la cuenta: adulta, y con fecha de nacimiento para comprobarlo. */
  protected isAdult(person: Person): boolean {
    return person.birthDate !== null && ageOn(person.birthDate) >= ADULT_AGE;
  }

  protected whyNot(person: Person): string {
    return person.birthDate === null ? 'sin fecha de nacimiento' : 'menor: sin cuenta';
  }

  protected nameOf(user: User): string {
    return user.person ? `${user.person.firstName} ${user.person.lastName}` : '—';
  }

  protected formatDate(iso: string): string {
    return formatClubDateText(iso);
  }
}
