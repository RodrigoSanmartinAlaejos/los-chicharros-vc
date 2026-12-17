import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { categoryName } from '../../../features/configuration/configuration.models';
import { PublicTeamsApi } from '../../../features/teams/teams.api';
import { clubDay, clubToday, formatClubTime, formatClubWeekdayShort } from '../../club-time';
import { TrainingApi } from '../training.api';
import { AttendanceSheet as Sheet, TrainingSession } from '../training.models';

/** Máximo del motivo de ausencia (contrato, `AttendanceEntryRequest.absenceReason`). */
export const REASON_MAX = 100;

/** Una fila de la lista mientras se marca. */
interface Row {
  personId: number;
  name: string;
  shirtNumber: number | null;
  present: boolean | null;
  reason: string;
}

type Status = 'loading' | 'ready' | 'error' | 'forbidden' | 'missing';

/** «Lun 12 ene · 18:00–19:30 · Pabellón del Puerto». */
export function sessionLine(session: TrainingSession): string {
  const day = formatClubWeekdayShort(session.startsAt);
  const start = formatClubTime(session.startsAt);
  const end = formatClubTime(
    new Date(Date.parse(session.startsAt) + session.durationMinutes * 60_000).toISOString(),
  );
  return `${day.charAt(0).toUpperCase()}${day.slice(1)} · ${start}–${end} · ${session.venue.name}`;
}

/**
 * Pasar lista en un entrenamiento (H49, wireframe 27): «Asistió» o «Ausente» por jugador de la
 * plantilla, con «Todos asistieron» para empezar y un motivo opcional sin datos médicos (RNF-49).
 * Se pasa desde el día del entrenamiento y se corrige después; uno cancelado no tiene lista. La
 * usan el entrenador desde su área y la coordinación y la administración desde el panel (`data.area`
 * de la ruta decide a dónde vuelve).
 */
@Component({
  selector: 'cv-attendance-sheet',
  imports: [RouterLink],
  templateUrl: './attendance-sheet.html',
  styleUrl: './attendance-sheet.scss',
})
export class AttendanceSheet {
  private readonly api = inject(TrainingApi);
  private readonly teams = inject(PublicTeamsApi);
  private readonly route = inject(ActivatedRoute);

  protected readonly reasonMax = REASON_MAX;
  protected readonly admin = this.route.snapshot.data['area'] === 'admin';
  private readonly sessionId = toSignal(
    this.route.paramMap.pipe(map((params) => Number(params.get('sessionId')))),
    { requireSync: true },
  );
  private readonly attempt = signal(0);

  protected readonly status = signal<Status>('loading');
  protected readonly session = signal<TrainingSession | null>(null);
  protected readonly teamName = signal('');
  protected readonly rows = signal<Row[]>([]);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly notice = signal('');

  protected readonly attended = computed(() => this.rows().filter((r) => r.present).length);
  protected readonly unmarked = computed(
    () => this.rows().filter((r) => r.present === null).length,
  );
  /** Por qué no se puede pasar lista, o `null` si se puede. */
  protected readonly blocked = computed(() => {
    const session = this.session();
    if (!session) return null;
    if (session.cancelled) return 'Este entrenamiento está cancelado: no se pasa lista.';
    if (clubDay(session.startsAt) > clubToday()) {
      return 'Aún no es el día de este entrenamiento: la lista se pasa desde ese día.';
    }
    return null;
  });
  protected readonly line = computed(() => {
    const session = this.session();
    return session ? sessionLine(session) : '';
  });
  /** A dónde vuelve: la pestaña de entrenamientos del equipo o el panel de equipos. */
  protected readonly back = computed(() =>
    this.admin
      ? { link: ['/gestion/equipos'], query: {}, label: 'Equipos' }
      : {
          link: ['/mi-area/equipos', this.session()?.teamId],
          query: { pestana: 'entrenamientos' },
          label: 'Entrenamientos',
        },
  );

  constructor() {
    toObservable(computed(() => ({ id: this.sessionId(), attempt: this.attempt() })))
      .pipe(
        switchMap(({ id }) => {
          this.status.set('loading');
          return this.api.attendance(id).pipe(
            switchMap((sheet) =>
              forkJoin({
                sheet: of(sheet),
                team: this.teams.team(sheet.session.teamId).pipe(catchError(() => of(null))),
              }),
            ),
            catchError((error: unknown) => of({ error })),
          );
        }),
        takeUntilDestroyed(),
      )
      .subscribe((result) => {
        if ('error' in result) {
          this.status.set(this.failure(result.error));
          return;
        }
        this.teamName.set(result.team ? categoryName(result.team.category) : '');
        this.show(result.sheet);
        this.status.set('ready');
      });
  }

  protected reload(): void {
    this.attempt.update((n) => n + 1);
  }

  /** Marca a todos como presentes: lo normal, y luego se cambia a quien faltó. */
  protected allAttended(): void {
    this.error.set(null);
    this.rows.update((rows) => rows.map((row) => ({ ...row, present: true, reason: '' })));
  }

  protected mark(personId: number, present: boolean): void {
    this.error.set(null);
    this.rows.update((rows) =>
      rows.map((row) =>
        row.personId === personId ? { ...row, present, reason: present ? '' : row.reason } : row,
      ),
    );
  }

  protected setReason(personId: number, reason: string): void {
    this.rows.update((rows) =>
      rows.map((row) => (row.personId === personId ? { ...row, reason } : row)),
    );
  }

  protected save(): void {
    const session = this.session();
    if (!session) return;
    if (this.unmarked() > 0) {
      this.error.set(
        this.unmarked() === 1
          ? 'Falta marcar a 1 jugador.'
          : `Faltan por marcar ${this.unmarked()} jugadores.`,
      );
      return;
    }
    this.error.set(null);
    this.saving.set(true);
    const entries = this.rows().map((row) => ({
      personId: row.personId,
      present: row.present === true,
      absenceReason: row.present || !row.reason.trim() ? null : row.reason.trim(),
    }));
    this.api.takeAttendance(session.id, entries).subscribe({
      next: (sheet) => {
        this.saving.set(false);
        this.show(sheet);
        this.notice.set(`Lista guardada: ${this.attended()} de ${this.rows().length} asistieron.`);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.error.set(this.saveProblem(error));
      },
    });
  }

  private show(sheet: Sheet): void {
    this.session.set(sheet.session);
    this.rows.set(
      sheet.entries.map((entry) => ({
        personId: entry.person.id,
        name: entry.person.displayName,
        shirtNumber: entry.shirtNumber,
        present: entry.present,
        reason: entry.absenceReason ?? '',
      })),
    );
  }

  private failure(error: unknown): Status {
    if (error instanceof HttpErrorResponse && error.status === 403) return 'forbidden';
    if (error instanceof HttpErrorResponse && error.status === 404) return 'missing';
    return 'error';
  }

  private saveProblem(error: unknown): string {
    if (!(error instanceof HttpErrorResponse) || error.status === 0) {
      return 'No se ha podido conectar con el servidor. Inténtalo de nuevo.';
    }
    if (error.status === 403) return 'No puedes pasar lista en los entrenamientos de este equipo.';
    const problem = error.error as { detail?: string; errors?: { message: string }[] } | null;
    if (error.status === 400 && problem?.errors?.length) {
      return `No se ha guardado: ${problem.errors[0].message}. Recarga la lista y vuelve a probar.`;
    }
    return problem?.detail ?? 'No se ha podido guardar la lista. Inténtalo de nuevo.';
  }
}
