import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { clubToday } from '../../shared/club-time';
import { Page } from '../../shared/page';
import { Venue } from '../configuration/configuration.models';
import { Match } from './matches.models';

/**
 * Partidos de la web pública: solo lectura y sin sesión, así que también se piden en el servidor
 * (SSR). Los usan la portada (H01) y el calendario (H05).
 */
@Injectable({ providedIn: 'root' })
export class PublicMatchesApi {
  private readonly http = inject(HttpClient);

  /** Próximos partidos del club, desde hoy (día del club) y por fecha. */
  upcoming(size: number): Observable<Match[]> {
    return this.list(
      new HttpParams()
        .set('status', 'SCHEDULED')
        .set('from', clubToday())
        .set('sort', 'startsAt,asc')
        .set('size', size),
    );
  }

  /**
   * Últimos resultados del club, hasta hoy y del más reciente al más antiguo; también las
   * incomparecencias (H41).
   */
  results(size: number): Observable<Match[]> {
    return this.list(
      new HttpParams()
        .set('status', 'FINISHED')
        .append('status', 'FORFEITED')
        .set('to', clubToday())
        .set('sort', 'startsAt,desc')
        .set('size', size),
    );
  }

  /**
   * Calendario (H05): partidos del club desde hoy (día del club), por fecha, de `size` en `size`
   * (`page` empieza en 0), con los filtros de equipo y pabellón si llegan.
   */
  calendar(
    filters: { teamId: number | null; venueId: number | null },
    page: number,
    size: number,
  ): Observable<Page<Match>> {
    let params = new HttpParams()
      .set('ownClub', true)
      .set('from', clubToday())
      .set('sort', 'startsAt,asc')
      .set('page', page)
      .set('size', size);
    if (filters.teamId !== null) {
      params = params.set('teamId', filters.teamId);
    }
    if (filters.venueId !== null) {
      params = params.set('venueId', filters.venueId);
    }
    return this.http.get<Page<Match>>('/api/v1/matches', { params });
  }

  /**
   * Partidos de un equipo con un estado, hasta hoy (día del club) y del más reciente al más
   * antiguo: los últimos resultados (con las incomparecencias, H41) o los que esperan el suyo
   * (H38).
   */
  pastOfTeam(teamId: number, status: 'SCHEDULED' | 'FINISHED', size: number): Observable<Match[]> {
    let params = new HttpParams().set('teamId', teamId).set('status', status);
    if (status === 'FINISHED') {
      params = params.append('status', 'FORFEITED');
    }
    return this.http
      .get<Page<Match>>('/api/v1/matches', {
        params: params.set('to', clubToday()).set('sort', 'startsAt,desc').set('size', size),
      })
      .pipe(map((page) => page.content));
  }

  /** Los pabellones, para el filtro del calendario. */
  venues(): Observable<Venue[]> {
    return this.http.get<Venue[]>('/api/v1/venues');
  }

  private list(params: HttpParams): Observable<Match[]> {
    return this.http
      .get<Page<Match>>('/api/v1/matches', { params: params.set('ownClub', true) })
      .pipe(map((page) => page.content));
  }
}
