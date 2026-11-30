import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { MatchdaySchedule } from '../matches/matches.models';
import { TeamSummary } from '../teams/teams.models';
import { Competition, Standing } from './competitions.models';

/**
 * Competiciones de la web pública (H06): solo lectura y sin sesión, así que también se piden en el
 * servidor (SSR).
 */
@Injectable({ providedIn: 'root' })
export class PublicCompetitionsApi {
  private readonly http = inject(HttpClient);

  /** Las competiciones de la temporada activa, en el orden de las categorías. */
  list(): Observable<Competition[]> {
    return this.http.get<Competition[]>('/api/v1/competitions');
  }

  /** La clasificación, ya ordenada por la API (puntos, ganados y cociente de sets). */
  standings(id: number): Observable<Standing[]> {
    return this.http.get<Standing[]>(`/api/v1/competitions/${id}/standings`);
  }

  /** Las jornadas con sus partidos. */
  matchdays(id: number): Observable<MatchdaySchedule[]> {
    return this.http.get<MatchdaySchedule[]>(`/api/v1/competitions/${id}/matchdays`);
  }

  /** Los equipos de una categoría en una temporada: la tabla a cero si aún no hay clasificación. */
  teams(seasonId: number, categoryId: number): Observable<TeamSummary[]> {
    const params = new HttpParams().set('seasonId', seasonId).set('categoryId', categoryId);
    return this.http.get<TeamSummary[]>('/api/v1/teams', { params });
  }
}
