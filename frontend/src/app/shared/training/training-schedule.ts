import { NgTemplateOutlet } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Venue } from '../../features/configuration/configuration.models';
import { PublicMatchesApi } from '../../features/matches/matches.api';
import { applyProblem, errorMessage } from '../admin/problem';
import {
  clubDay,
  clubToday,
  formatClubTime,
  formatClubWeekdayShort,
  fromClubInput,
  toClubInput,
} from '../club-time';
import { TrainingApi } from './training.api';
import {
  DAY_NAMES,
  DayOfWeek,
  TrainingSchedule as Slot,
  TrainingScheduleRequest,
  TrainingSession,
  TrainingSessionPatch,
} from './training.models';

/** Próximos entrenamientos que se enseñan debajo del horario. */
const NEXT_TRAININGS = 8;

/** Días hacia atrás de «Últimos entrenamientos», para pasar o corregir la lista (H49). */
export const RECENT_DAYS = 14;

/** El día `days` antes de `day` («2026-12-14» → «2026-11-30» con 14). */
function daysBefore(day: string, days: number): string {
  const date = new Date(`${day}T12:00:00Z`);
  date.setUTCDate(date.getUTCDate() - days);
  return date.toISOString().slice(0, 10);
}

/** Duraciones que ofrece el formulario, en minutos (la API admite de 15 a 300). */
const DURATIONS = [45, 60, 75, 90, 105, 120, 150, 180] as const;

/** «18:00» más unos minutos: «19:30». */
function endTime(start: string, minutes: number): string {
  const [hours, mins] = start.split(':').map(Number);
  const total = (hours * 60 + mins + minutes) % (24 * 60);
  return `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`;
}

/**
 * Horario semanal de un equipo (H47, wireframe 26): sus franjas, el formulario para añadir o cambiar
 * una y los próximos entrenamientos que generan. Cada franja crea los entrenamientos de ese día
 * hasta el final de la temporada; cambiarla o quitarla solo toca los que aún no han empezado y no
 * tienen la lista pasada. Cada entrenamiento se puede mover, cancelar o reactivar, y se añaden
 * entrenamientos sueltos fuera del horario (H48). Desde el día de cada entrenamiento se pasa o se
 * corrige su lista, también en los de las dos últimas semanas (H49). Lo usan el entrenador en su
 * área y la coordinación y la administración en el panel.
 */
@Component({
  selector: 'cv-weekly-schedule',
  imports: [ReactiveFormsModule, NgTemplateOutlet, RouterLink],
  templateUrl: './training-schedule.html',
  styleUrl: './training-schedule.scss',
})
export class WeeklySchedule implements OnInit {
  private readonly api = inject(TrainingApi);
  private readonly matches = inject(PublicMatchesApi);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly teamId = input.required<number>();
  /** Ruta del pase de lista sin el id del entrenamiento; sin ella no se ofrece (H49). */
  readonly attendanceBase = input<string | null>(null);

  protected readonly days = (Object.keys(DAY_NAMES) as unknown as string[]).map(
    (key) => Number(key) as DayOfWeek,
  );
  protected readonly durations = DURATIONS;

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly slots = signal<Slot[]>([]);
  protected readonly venues = signal<Venue[]>([]);
  protected readonly upcoming = signal<TrainingSession[]>([]);
  /** Entrenamientos de los últimos días, del más reciente al más antiguo (H49). */
  protected readonly recent = signal<TrainingSession[]>([]);
  /** Franja que se está cambiando; `null` si el formulario añade una nueva. */
  protected readonly editing = signal<Slot | null>(null);
  /** Franja que pide confirmar antes de quitarse. */
  protected readonly removing = signal<Slot | null>(null);
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly notice = signal('');

  protected readonly form = this.fb.group({
    dayOfWeek: this.fb.control<DayOfWeek>(1, Validators.required),
    startTime: this.fb.control('18:00', [
      Validators.required,
      Validators.pattern(/^([01]\d|2[0-3]):[0-5]\d$/),
    ]),
    durationMinutes: this.fb.control(90, Validators.required),
    venueId: this.fb.control<number | null>(null, Validators.required),
  });

  /** Entrenamiento que se está moviendo, o `'new'` si se añade uno suelto (H48). */
  protected readonly sessionEditing = signal<number | 'new' | null>(null);
  protected readonly sessionError = signal<string | null>(null);

  protected readonly sessionForm = this.fb.group({
    startsAt: this.fb.control('', Validators.required),
    durationMinutes: this.fb.control(90, Validators.required),
    venueId: this.fb.control<number | null>(null, Validators.required),
  });

  protected readonly hasSlots = computed(() => this.slots().length > 0);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.status.set('loading');
    forkJoin({
      slots: this.api.schedule(this.teamId()),
      venues: this.matches.venues(),
      trainings: this.api.trainings(this.teamId(), daysBefore(clubToday(), RECENT_DAYS)),
    }).subscribe({
      next: ({ slots, venues, trainings }) => {
        this.slots.set(slots);
        this.venues.set(venues);
        const today = clubToday();
        this.upcoming.set(
          trainings.filter((one) => clubDay(one.startsAt) >= today).slice(0, NEXT_TRAININGS),
        );
        this.recent.set(trainings.filter((one) => clubDay(one.startsAt) < today).reverse());
        if (this.form.controls.venueId.value === null && venues.length > 0) {
          this.form.controls.venueId.setValue(venues[0].id);
        }
        this.status.set('ready');
      },
      error: () => this.status.set('error'),
    });
  }

  protected dayName(day: DayOfWeek): string {
    return DAY_NAMES[day];
  }

  protected slotHours(slot: Slot): string {
    return `${slot.startTime}–${endTime(slot.startTime, slot.durationMinutes)}`;
  }

  protected sessionDay(session: TrainingSession): string {
    const day = formatClubWeekdayShort(session.startsAt);
    return day.charAt(0).toUpperCase() + day.slice(1);
  }

  protected sessionHours(session: TrainingSession): string {
    const start = formatClubTime(session.startsAt);
    return `${start}–${endTime(start, session.durationMinutes)}`;
  }

  /** Si se puede pasar lista: no está cancelado y ya ha llegado su día (H49). */
  protected canTakeAttendance(session: TrainingSession): boolean {
    return (
      this.attendanceBase() !== null &&
      !session.cancelled &&
      clubDay(session.startsAt) <= clubToday()
    );
  }

  protected attendanceLink(session: TrainingSession): string {
    return `${this.attendanceBase()}/${session.id}`;
  }

  protected error(name: 'startTime' | 'venueId'): string | null {
    return errorMessage(this.form.controls[name]);
  }

  protected startEdit(slot: Slot): void {
    this.removing.set(null);
    this.formError.set(null);
    this.editing.set(slot);
    this.form.setValue({
      dayOfWeek: slot.dayOfWeek,
      startTime: slot.startTime,
      durationMinutes: slot.durationMinutes,
      venueId: slot.venue.id,
    });
  }

  protected cancelEdit(): void {
    this.editing.set(null);
    this.formError.set(null);
    this.form.reset({ venueId: this.venues()[0]?.id ?? null });
  }

  protected save(): void {
    this.formError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    const request: TrainingScheduleRequest = {
      dayOfWeek: Number(value.dayOfWeek) as DayOfWeek,
      startTime: value.startTime,
      durationMinutes: Number(value.durationMinutes),
      venueId: Number(value.venueId),
    };
    const editing = this.editing();
    const call = editing
      ? this.api.changeSlot(editing.id, request)
      : this.api.addSlot(this.teamId(), request);
    this.saving.set(true);
    call.subscribe({
      next: (slot) => {
        this.saving.set(false);
        this.notice.set(
          `${editing ? 'Horario cambiado' : 'Día añadido'}: ${this.dayName(slot.dayOfWeek)}, ${this.slotHours(slot)}.`,
        );
        this.cancelEdit();
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.formError.set(this.problem(error));
      },
    });
  }

  protected askRemove(slot: Slot): void {
    this.cancelEdit();
    this.removing.set(slot);
  }

  protected remove(slot: Slot): void {
    this.saving.set(true);
    this.api.removeSlot(slot.id).subscribe({
      next: () => {
        this.saving.set(false);
        this.removing.set(null);
        this.notice.set(`Quitado del horario: ${this.dayName(slot.dayOfWeek)}.`);
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.removing.set(null);
        this.formError.set(this.problem(error));
      },
    });
  }

  protected sessionFieldError(name: 'startsAt' | 'venueId'): string | null {
    return errorMessage(this.sessionForm.controls[name]);
  }

  /** Abre el formulario para mover un entrenamiento, con sus datos de ahora. */
  protected startMove(session: TrainingSession): void {
    this.sessionError.set(null);
    this.sessionEditing.set(session.id);
    this.sessionForm.reset({
      startsAt: toClubInput(session.startsAt),
      durationMinutes: session.durationMinutes,
      venueId: session.venue.id,
    });
  }

  /** Abre el formulario para añadir un entrenamiento suelto. */
  protected startLoose(): void {
    this.sessionError.set(null);
    this.sessionEditing.set('new');
    this.sessionForm.reset({
      startsAt: '',
      durationMinutes: 90,
      venueId: this.venues()[0]?.id ?? null,
    });
  }

  protected cancelSessionEdit(): void {
    this.sessionEditing.set(null);
    this.sessionError.set(null);
  }

  /** Guarda el entrenamiento movido o el suelto. */
  protected saveSession(): void {
    this.sessionError.set(null);
    if (this.sessionForm.invalid) {
      this.sessionForm.markAllAsTouched();
      return;
    }
    const value = this.sessionForm.getRawValue();
    const request = {
      startsAt: fromClubInput(value.startsAt),
      durationMinutes: Number(value.durationMinutes),
      venueId: Number(value.venueId),
    };
    const editing = this.sessionEditing();
    const call =
      editing === 'new'
        ? this.api.addTraining(this.teamId(), request)
        : this.api.changeTraining(editing!, request);
    this.saving.set(true);
    call.subscribe({
      next: (session) => {
        this.saving.set(false);
        this.sessionEditing.set(null);
        this.notice.set(
          `${editing === 'new' ? 'Entrenamiento añadido' : 'Entrenamiento movido'}: ${this.sessionDay(session)}, ${this.sessionHours(session)}.`,
        );
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.sessionError.set(this.sessionProblem(error));
      },
    });
  }

  /** Cancela un entrenamiento (un festivo) o lo vuelve a activar. */
  protected setCancelled(session: TrainingSession, cancelled: boolean): void {
    const patch: TrainingSessionPatch = { cancelled };
    this.saving.set(true);
    this.api.changeTraining(session.id, patch).subscribe({
      next: (changed) => {
        this.saving.set(false);
        const replace = (list: TrainingSession[]) =>
          list.map((one) => (one.id === changed.id ? changed : one));
        this.upcoming.update(replace);
        this.recent.update(replace);
        this.notice.set(
          `${cancelled ? 'Entrenamiento cancelado' : 'Entrenamiento reactivado'}: ${this.sessionDay(changed)}.`,
        );
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.sessionError.set(this.sessionProblem(error));
      },
    });
  }

  private sessionProblem(error: unknown): string | null {
    if (error instanceof HttpErrorResponse && error.status === 403) {
      return 'No puedes cambiar los entrenamientos de este equipo.';
    }
    if (error instanceof HttpErrorResponse && error.status === 409) {
      return 'Ese entrenamiento ya tiene la lista pasada: no se puede mover, solo cancelar.';
    }
    return applyProblem(this.sessionForm, error);
  }

  private problem(error: unknown): string | null {
    if (error instanceof HttpErrorResponse && error.status === 403) {
      return 'No puedes cambiar el horario de este equipo.';
    }
    return applyProblem(this.form, error);
  }
}
