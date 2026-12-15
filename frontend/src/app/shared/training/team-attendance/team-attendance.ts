import { Component, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { catchError, map, of, switchMap } from 'rxjs';
import { TrainingApi } from '../training.api';
import { AttendanceRate, TeamStats } from '../training.models';

/** Por debajo de este porcentaje, «Baja asistencia» en ámbar (H50, wireframe 28). */
export const LOW_ATTENDANCE = 0.7;

/** «87 %», o «Sin datos» si aún no cuenta ningún entrenamiento. */
export function percent(rate: AttendanceRate): string {
  return rate.rate === null ? 'Sin datos' : `${Math.round(rate.rate * 100)} %`;
}

export function isLow(rate: AttendanceRate): boolean {
  return rate.rate !== null && rate.rate < LOW_ATTENDANCE;
}

type Status = 'loading' | 'ready' | 'error';

/**
 * Asistencia del equipo y de cada jugador de la plantilla, por dorsal (H50, wireframe 28), con sus
 * convocatorias aceptadas. Por debajo del 70 % sale en ámbar y con la etiqueta «Baja asistencia»
 * (texto además del color). Son datos privados (RNF-49): la usan el entrenador en su área y la
 * coordinación y la administración en el panel.
 */
@Component({
  selector: 'cv-team-attendance',
  templateUrl: './team-attendance.html',
  styleUrl: './team-attendance.scss',
})
export class TeamAttendance {
  private readonly api = inject(TrainingApi);

  readonly teamId = input.required<number>();

  private readonly attempt = signal(0);
  protected readonly status = signal<Status>('loading');
  protected readonly stats = signal<TeamStats | null>(null);
  protected readonly percent = percent;
  protected readonly isLow = isLow;
  protected readonly sessionsText = computed(() => {
    const sessions = this.stats()?.sessions ?? 0;
    return sessions === 1
      ? '1 entrenamiento con lista pasada; los cancelados no cuentan.'
      : `${sessions} entrenamientos con lista pasada; los cancelados no cuentan.`;
  });

  constructor() {
    toObservable(computed(() => ({ id: this.teamId(), attempt: this.attempt() })))
      .pipe(
        switchMap(({ id }) => {
          this.status.set('loading');
          return this.api.stats(id).pipe(
            map((stats) => ({ stats })),
            catchError(() => of({ stats: null })),
          );
        }),
        takeUntilDestroyed(),
      )
      .subscribe(({ stats }) => {
        this.stats.set(stats);
        this.status.set(stats ? 'ready' : 'error');
      });
  }

  protected reload(): void {
    this.attempt.update((n) => n + 1);
  }

  /** Ancho de la barra, de 0 a 100. */
  protected width(rate: AttendanceRate): number {
    return Math.round((rate.rate ?? 0) * 100);
  }
}
