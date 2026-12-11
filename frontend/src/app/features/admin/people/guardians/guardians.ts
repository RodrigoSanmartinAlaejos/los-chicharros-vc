import { Component, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import {
  FormControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import {
  Subject,
  catchError,
  debounceTime,
  distinctUntilChanged,
  map,
  merge,
  of,
  switchMap,
} from 'rxjs';
import { applyProblem, errorMessage } from '../../../../shared/admin/problem';
import { ageOn } from '../../users/users.shared';
import { PeopleApi } from '../people.api';
import { Guardianship, Person, RELATIONSHIP_LABELS, Relationship } from '../people.models';

/** Personas que salen como mucho al buscar un tutor. */
const MAX_CANDIDATES = 5;

/** Texto mínimo para buscar un tutor. */
const MIN_SEARCH = 2;

/**
 * Tarjeta «Tutores» de un menor en el panel de Personas (H31): lista sus tutores (madre, padre o
 * tutor legal, y si tienen cuenta), permite quitarlos y añadir uno buscando entre los adultos. Cada
 * cambio se guarda en el momento, aparte del formulario de la persona. El rol de tutor de la cuenta
 * lo pone y lo quita la API.
 */
@Component({
  selector: 'cv-guardians',
  imports: [ReactiveFormsModule],
  templateUrl: './guardians.html',
  styleUrl: './guardians.scss',
})
export class Guardians {
  private readonly api = inject(PeopleApi);
  private readonly reloads = new Subject<void>();

  /** El menor que se está editando. */
  readonly minor = input.required<Person>();

  protected readonly relationshipLabels = RELATIONSHIP_LABELS;
  protected readonly relationships = Object.keys(RELATIONSHIP_LABELS) as Relationship[];

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly guardians = signal<Guardianship[]>([]);
  protected readonly confirmingId = signal<number | null>(null);
  protected readonly listError = signal<string | null>(null);
  protected readonly notice = signal('');

  protected readonly searchControl = new FormControl('', { nonNullable: true });
  /** Resultado de la última búsqueda: `null` si aún no se ha buscado nada. */
  protected readonly candidates = signal<Person[] | null>(null);
  protected readonly searched = signal('');
  protected readonly chosen = signal<Person | null>(null);
  protected readonly form = inject(NonNullableFormBuilder).group({
    guardianId: [0, Validators.min(1)],
    relationship: ['' as Relationship | '', Validators.required],
  });
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);

  protected readonly minorName = computed(() => this.fullName(this.minor()));

  constructor() {
    // Al cambiar de menor o tras guardar, vuelve a pedir sus tutores
    const minorId = toObservable(computed(() => this.minor().id));
    merge(
      minorId.pipe(
        distinctUntilChanged(),
        map((id) => {
          this.resetForm();
          this.status.set('loading');
          return id;
        }),
      ),
      this.reloads.pipe(map(() => this.minor().id)),
    )
      .pipe(
        switchMap((id) => this.api.guardians(id).pipe(catchError(() => of(null)))),
        takeUntilDestroyed(),
      )
      .subscribe((guardians) => {
        if (guardians === null) {
          this.status.set('error');
          return;
        }
        this.guardians.set(guardians);
        this.status.set('ready');
      });

    this.searchControl.valueChanges
      .pipe(
        debounceTime(300),
        map((text) => text.trim()),
        switchMap((text) =>
          text.length < MIN_SEARCH
            ? of({ text, people: null })
            : this.api.search(text, 0).pipe(
                map((page) => ({ text, people: page.content })),
                catchError(() => of({ text, people: [] as Person[] })),
              ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe(({ text, people }) => {
        this.searched.set(text);
        this.candidates.set(people === null ? null : this.adultsOnly(people));
      });
  }

  protected reload(): void {
    this.status.set('loading');
    this.reloads.next();
  }

  protected choose(person: Person): void {
    this.chosen.set(person);
    this.form.controls.guardianId.setValue(person.id);
    this.formError.set(null);
  }

  protected changeChoice(): void {
    this.chosen.set(null);
    this.form.controls.guardianId.reset(0);
  }

  protected add(): void {
    const guardian = this.chosen();
    const { relationship } = this.form.getRawValue();
    if (guardian === null || relationship === '') {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.formError.set(null);
    this.api.addGuardian(this.minor().id, { guardianId: guardian.id, relationship }).subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.resetForm();
        this.notice.set(
          `Se ha añadido a ${this.fullName(saved.guardian)} entre los tutores de ${this.minorName()}.`,
        );
        this.reload();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.formError.set(applyProblem(this.form, error));
      },
    });
  }

  protected askRemove(guardianship: Guardianship): void {
    this.listError.set(null);
    this.confirmingId.set(guardianship.id);
  }

  protected confirmRemove(guardianship: Guardianship): void {
    this.api.removeGuardian(this.minor().id, guardianship.id).subscribe({
      next: () => {
        this.confirmingId.set(null);
        this.notice.set(
          `Se ha quitado a ${this.fullName(guardianship.guardian)} de los tutores de ${this.minorName()}.`,
        );
        this.reload();
      },
      error: () => {
        this.confirmingId.set(null);
        this.listError.set(`No se ha podido quitar a ${this.fullName(guardianship.guardian)}.`);
      },
    });
  }

  protected relationshipError(): string | null {
    return errorMessage(this.form.controls.relationship);
  }

  /** El error de la API sobre el tutor elegido (menor, sin fecha, ya es tutor…). */
  protected guardianError(): string | null {
    const control = this.form.controls.guardianId;
    return control.touched && control.errors?.['server'] ? control.errors['server'] : null;
  }

  protected fullName(person: Person): string {
    return `${person.firstName} ${person.lastName}`;
  }

  protected ageOf(person: Person): number | null {
    return person.birthDate ? ageOn(person.birthDate) : null;
  }

  /** Solo adultos con fecha de nacimiento, que no sean ya tutores ni el propio menor. */
  private adultsOnly(people: Person[]): Person[] {
    const taken = new Set(this.guardians().map((g) => g.guardian.id));
    return people
      .filter((p) => p.id !== this.minor().id && !taken.has(p.id))
      .filter((p) => p.birthDate !== null && ageOn(p.birthDate) >= 18)
      .slice(0, MAX_CANDIDATES);
  }

  private resetForm(): void {
    this.searchControl.setValue('', { emitEvent: false });
    this.candidates.set(null);
    this.searched.set('');
    this.chosen.set(null);
    this.form.reset({ guardianId: 0, relationship: '' });
    this.formError.set(null);
    this.listError.set(null);
    this.confirmingId.set(null);
  }
}
