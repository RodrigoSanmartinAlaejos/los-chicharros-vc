import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import {
  FormControl,
  FormGroup,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { Subject, catchError, debounceTime, distinctUntilChanged, map, of, switchMap } from 'rxjs';
import { ROLE_LABELS, Role } from '../../../core/auth/roles';
import { applyProblem, errorMessage } from '../../../shared/admin/problem';
import { formatClubDateText } from '../../../shared/club-time';
import { Page } from '../../../shared/page';
import { PeopleApi } from '../people/people.api';
import { Person } from '../people/people.models';
import { UsersApi } from './users.api';
import { DeletionRequest, User } from './users.models';
import {
  ASSIGNABLE_ROLES,
  DELETION_DEADLINE_DAYS,
  ageOn,
  deletionDays,
  deletionName,
  isDeletionLate,
  someRole,
} from './users.shared';

/** Edad desde la que una persona puede tener cuenta (RNF-19). */
const ADULT_AGE = 18;

export { ageOn } from './users.shared';

/** Lo que pide el listado: texto buscado, rol y página. */
interface Query {
  search: string;
  role: Role | null;
  page: number;
}

/**
 * Cuentas del club (H22, wireframe 16): lista con roles y estado, alta de una cuenta para una
 * persona adulta con invitación por email, y «Reenviar invitación» en las pendientes. Desde H26, con
 * búsqueda por nombre o email, filtro por rol y enlace a la ficha de cada cuenta. Desde H37, arriba,
 * el aviso de las peticiones de borrado pendientes, destacado si una pasa de 25 días.
 */
@Component({
  selector: 'cv-users',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './users.html',
  styleUrls: ['../../../shared/admin/crud-panel.scss', './users.scss'],
})
export class Users implements OnInit {
  private readonly api = inject(UsersApi);
  private readonly people = inject(PeopleApi);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly queries = new Subject<Query>();
  private query: Query = { search: '', role: null, page: 0 };

  protected readonly roleLabels = ROLE_LABELS;
  protected readonly assignableRoles = ASSIGNABLE_ROLES;

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly result = signal<Page<User> | null>(null);
  protected readonly listError = signal<string | null>(null);
  /** Aviso visible tras crear una cuenta o reenviar una invitación. */
  protected readonly success = signal<string | null>(null);
  protected readonly resendingId = signal<number | null>(null);
  /** Búsqueda y filtro de la lista. */
  protected readonly filterControl = new FormControl('', { nonNullable: true });
  protected readonly roleControl = new FormControl<Role | null>(null);
  protected readonly allRoles = Object.keys(ROLE_LABELS) as Role[];
  /** Si la lista mostrada es de una búsqueda o un filtro (para el mensaje de «ninguna»). */
  protected readonly filtered = signal(false);

  /** Peticiones de borrado pendientes, de la que vence antes a la que vence después (H37). */
  protected readonly deletions = signal<DeletionRequest[]>([]);
  protected readonly deadlineDays = DELETION_DEADLINE_DAYS;
  /** La que lleva más tiempo, para el aviso: la primera, porque vence antes. */
  protected readonly oldestDeletion = computed(() => {
    const oldest = this.deletions()[0];
    return oldest
      ? { name: deletionName(oldest), days: deletionDays(oldest), late: isDeletionLate(oldest) }
      : null;
  });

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
    // switchMap descarta la respuesta de una búsqueda anterior que llegue tarde
    this.queries
      .pipe(
        switchMap((query) =>
          this.api.list(query.page, query.search, query.role).pipe(
            map((page) => ({ query, page })),
            catchError(() => of({ query, page: null })),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe(({ query, page }) => {
        if (page === null) {
          this.status.set('error');
          return;
        }
        this.result.set(page);
        this.filtered.set(query.search !== '' || query.role !== null);
        this.status.set('ready');
      });
    this.filterControl.valueChanges
      .pipe(
        debounceTime(300),
        map((text) => text.trim()),
        distinctUntilChanged(),
        takeUntilDestroyed(),
      )
      .subscribe((search) => this.go({ ...this.query, search, page: 0 }));
    this.roleControl.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe((role) => this.go({ ...this.query, role: role || null, page: 0 }));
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
    // Si falla, la lista sigue sirviendo: el aviso solo se queda sin mostrar
    this.api.deletionRequests().subscribe({
      next: (requests) => this.deletions.set(requests),
      error: () => this.deletions.set([]),
    });
  }

  protected load(page = this.query.page): void {
    this.go({ ...this.query, page });
  }

  private go(query: Query): void {
    this.query = query;
    this.listError.set(null);
    if (this.status() === 'error' || this.result() === null) {
      this.status.set('loading');
    }
    this.queries.next(query);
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
