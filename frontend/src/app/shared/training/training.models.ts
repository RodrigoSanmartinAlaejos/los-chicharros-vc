import { Venue } from '../../features/configuration/configuration.models';

/** Día de la semana ISO 8601: 1 lunes … 7 domingo. */
export type DayOfWeek = 1 | 2 | 3 | 4 | 5 | 6 | 7;

export const DAY_NAMES: Readonly<Record<DayOfWeek, string>> = {
  1: 'Lunes',
  2: 'Martes',
  3: 'Miércoles',
  4: 'Jueves',
  5: 'Viernes',
  6: 'Sábado',
  7: 'Domingo',
};

/** Una franja del horario semanal (H47); la hora es la del reloj de Canarias. */
export interface TrainingSchedule {
  id: number;
  teamId: number;
  dayOfWeek: DayOfWeek;
  /** «18:00». */
  startTime: string;
  durationMinutes: number;
  venue: Venue;
}

export interface TrainingScheduleRequest {
  dayOfWeek: DayOfWeek;
  startTime: string;
  durationMinutes: number;
  venueId: number;
}

/** Un entrenamiento concreto (H47); `scheduleId` es `null` si es suelto (H48). */
export interface TrainingSession {
  id: number;
  teamId: number;
  scheduleId: number | null;
  startsAt: string;
  durationMinutes: number;
  venue: Venue;
  cancelled: boolean;
  fromSchedule: boolean;
  attendanceTaken: boolean;
}

/** Añadir un entrenamiento suelto (H48). */
export interface TrainingSessionRequest {
  startsAt: string;
  durationMinutes: number;
  venueId: number;
}

/** Mover, cancelar o reactivar un entrenamiento (H48); lo que no llega no cambia. */
export interface TrainingSessionPatch {
  startsAt?: string;
  durationMinutes?: number;
  venueId?: number;
  cancelled?: boolean;
}
