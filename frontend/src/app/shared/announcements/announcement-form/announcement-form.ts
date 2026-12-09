import { Component, DestroyRef, computed, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Subject, catchError, debounceTime, distinctUntilChanged, of, switchMap } from 'rxjs';
import { applyProblem, errorMessage } from '../../admin/problem';
import {
  Announcement,
  AnnouncementRecipient,
  AnnouncementsApi,
  Audience,
  BODY_MAX,
  TITLE_MAX,
} from '../announcements.api';

/** Un destinatario del desplegable «Para». */
export interface AnnouncementTarget {
  /** Único en el desplegable. */
  key: string;
  label: string;
  /** Grupo del desplegable («Equipos», «Personas»); sin grupo, arriba del todo. */
  group?: string;
  audience: Audience;
  teamId?: number;
  recipientId?: number;
}

/** Opción especial: buscar a una persona por su nombre. */
const SEARCH = 'buscar-persona';

/** Espera tras teclear antes de buscar. */
const SEARCH_DEBOUNCE_MS = 300;

/**
 * Formulario «Nuevo aviso» (H34, wireframe 14): «Para», título y mensaje en texto plano con el
 * contador. Los destinatarios los da quien lo usa, según lo que su rol puede; con `searchPeople`
 * se puede buscar además a cualquier persona.
 */
@Component({
  selector: 'cv-announcement-form',
  imports: [ReactiveFormsModule],
  templateUrl: './announcement-form.html',
  styleUrl: './announcement-form.scss',
})
export class AnnouncementForm {
  private readonly api = inject(AnnouncementsApi);

  readonly targets = input.required<readonly AnnouncementTarget[]>();
  readonly searchPeople = input(false);
  readonly hint = input('');
  readonly published = output<Announcement>();

  protected readonly searchKey = SEARCH;
  protected readonly titleMax = TITLE_MAX;
  protected readonly bodyMax = BODY_MAX;

  protected readonly form = inject(NonNullableFormBuilder).group({
    target: ['', Validators.required],
    recipientId: [''],
    title: ['', [Validators.required, Validators.maxLength(TITLE_MAX)]],
    body: ['', [Validators.required, Validators.maxLength(BODY_MAX)]],
  });
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly bodyLength = toSignal(this.form.controls.body.valueChanges, {
    initialValue: '',
  });
  private readonly target = toSignal(this.form.controls.target.valueChanges, { initialValue: '' });
  protected readonly searching = computed(() => this.target() === SEARCH);

  /** Grupos del desplegable, en el orden en que llegan. */
  protected readonly groups = computed(() => {
    const groups: { name: string; targets: AnnouncementTarget[] }[] = [];
    for (const target of this.targets()) {
      const name = target.group ?? '';
      let group = groups.find((g) => g.name === name);
      if (!group) {
        group = { name, targets: [] };
        groups.push(group);
      }
      group.targets.push(target);
    }
    return groups;
  });

  // Buscador de personas
  private readonly search$ = new Subject<string>();
  protected readonly query = signal('');
  protected readonly results = signal<AnnouncementRecipient[] | null>(null);

  constructor() {
    this.search$
      .pipe(
        debounceTime(SEARCH_DEBOUNCE_MS),
        distinctUntilChanged(),
        switchMap((search) =>
          search.trim().length < 2
            ? of(null)
            : this.api.recipients(search.trim()).pipe(catchError(() => of([]))),
        ),
        takeUntilDestroyed(inject(DestroyRef)),
      )
      .subscribe((results) => {
        this.results.set(results);
        this.form.controls.recipientId.setValue(results?.length === 1 ? String(results[0].id) : '');
      });
  }

  protected onSearch(value: string): void {
    this.query.set(value);
    this.search$.next(value);
  }

  protected errorOf(name: string): string | null {
    return errorMessage(this.form.get(name));
  }

  protected submit(): void {
    const { target, recipientId, title, body } = this.form.getRawValue();
    const chosen = this.targets().find((t) => t.key === target);
    const searchedId = target === SEARCH ? Number(recipientId) || null : null;
    if (this.form.invalid || (target === SEARCH && searchedId === null)) {
      this.form.markAllAsTouched();
      this.error.set(
        target === SEARCH && searchedId === null ? 'Busca y elige a la persona.' : null,
      );
      return;
    }
    this.saving.set(true);
    this.error.set(null);
    this.api
      .publish({
        audience: searchedId !== null ? 'PERSON' : chosen!.audience,
        teamId: chosen?.teamId ?? null,
        recipientId: searchedId ?? chosen?.recipientId ?? null,
        title: title.trim(),
        body: body.trim(),
      })
      .subscribe({
        next: (announcement) => {
          this.saving.set(false);
          this.form.reset({ target, recipientId: '', title: '', body: '' });
          this.results.set(null);
          this.query.set('');
          this.published.emit(announcement);
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.error.set(applyProblem(this.form, error) ?? 'Revisa los campos marcados.');
        },
      });
  }
}
