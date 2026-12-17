import { Venue } from '../../features/configuration/configuration.models';
import { PublicPerson } from '../../features/teams/teams.models';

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

/** Un jugador de la plantilla en la lista de un entrenamiento (H49). */
export interface AttendanceEntry {
  person: PublicPerson;
  shirtNumber: number | null;
  /** `null` si aún no se ha pasado lista para él. */
  present: boolean | null;
  absenceReason: string | null;
}

/** La lista de un entrenamiento, con la plantilla por dorsal (H49). */
export interface AttendanceSheet {
  session: TrainingSession;
  entries: AttendanceEntry[];
}

/** Un jugador al pasar lista; el motivo, solo si no asistió (H49). */
export interface AttendanceEntryRequest {
  personId: number;
  present: boolean;
  absenceReason: string | null;
}

/** Asistencia a entrenamientos no cancelados con lista pasada (H50, H51). */
export interface AttendanceRate {
  counted: number;
  attended: number;
  /** De 0 a 1; `null` si aún no cuenta ninguno. */
  rate: number | null;
}

/** Asistencia y convocatorias de un jugador de la plantilla (H50). */
export interface PlayerStats {
  person: PublicPerson;
  shirtNumber: number | null;
  attendance: AttendanceRate;
  callUps: number;
  callUpsAccepted: number;
}

/** Estadísticas de asistencia de un equipo (H50). */
export interface TeamStats {
  teamId: number;
  /** Entrenamientos no cancelados con lista pasada. */
  sessions: number;
  attendance: AttendanceRate;
  players: PlayerStats[];
}
