import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AttendanceEntryRequest,
  AttendanceSheet,
  TeamStats,
  TrainingSchedule,
  TrainingScheduleRequest,
  TrainingSession,
  TrainingSessionPatch,
  TrainingSessionRequest,
} from './training.models';

/**
 * Horario semanal, entrenamientos, pase de lista y asistencia de un equipo (H47-H50). Los usan el entrenador en su área y la
 * coordinación y la administración en el panel; la API comprueba quién puede.
 */
@Injectable({ providedIn: 'root' })
export class TrainingApi {
  private readonly http = inject(HttpClient);

  schedule(teamId: number): Observable<TrainingSchedule[]> {
    return this.http.get<TrainingSchedule[]>(`/api/v1/teams/${teamId}/training-schedules`);
  }

  addSlot(teamId: number, request: TrainingScheduleRequest): Observable<TrainingSchedule> {
    return this.http.post<TrainingSchedule>(`/api/v1/teams/${teamId}/training-schedules`, request);
  }

  changeSlot(id: number, request: TrainingScheduleRequest): Observable<TrainingSchedule> {
    return this.http.put<TrainingSchedule>(`/api/v1/training-schedules/${id}`, request);
  }

  removeSlot(id: number): Observable<void> {
    return this.http.delete<void>(`/api/v1/training-schedules/${id}`);
  }

  /** Entrenamientos por fecha, desde `from` (hoy si no llega) hasta `to`, días de Canarias. */
  trainings(teamId: number, from?: string, to?: string): Observable<TrainingSession[]> {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<TrainingSession[]>(`/api/v1/teams/${teamId}/trainings`, { params });
  }

  /** Entrenamiento suelto, fuera del horario (H48). */
  addTraining(teamId: number, request: TrainingSessionRequest): Observable<TrainingSession> {
    return this.http.post<TrainingSession>(`/api/v1/teams/${teamId}/trainings`, request);
  }

  /** Mueve, cancela o reactiva un entrenamiento (H48). */
  changeTraining(id: number, patch: TrainingSessionPatch): Observable<TrainingSession> {
    return this.http.patch<TrainingSession>(`/api/v1/trainings/${id}`, patch);
  }

  /** La lista de un entrenamiento: la plantilla con su asistencia o sin marcar (H49). */
  attendance(sessionId: number): Observable<AttendanceSheet> {
    return this.http.get<AttendanceSheet>(`/api/v1/trainings/${sessionId}/attendance`);
  }

  /** Pasa o corrige la lista entera (H49). */
  takeAttendance(
    sessionId: number,
    entries: AttendanceEntryRequest[],
  ): Observable<AttendanceSheet> {
    return this.http.put<AttendanceSheet>(`/api/v1/trainings/${sessionId}/attendance`, entries);
  }

  /** Asistencia de cada jugador y del equipo, con sus convocatorias aceptadas (H50). */
  stats(teamId: number): Observable<TeamStats> {
    return this.http.get<TeamStats>(`/api/v1/teams/${teamId}/stats`);
  }
}
