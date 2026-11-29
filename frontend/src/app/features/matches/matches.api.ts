import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { clubToday } from '../../shared/club-time';
import { Page } from '../../shared/page';
import type { Match } from '../admin/matches/matches.models';

/**
 * Partidos de la web pública: solo lectura y sin sesión, así que también se piden en el servidor
 * (SSR). Los modelos son los del panel hasta que el calendario público (H05, #49) los mueva aquí.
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

  /** Últimos resultados del club, hasta hoy y del más reciente al más antiguo. */
  results(size: number): Observable<Match[]> {
    return this.list(
      new HttpParams()
        .set('status', 'FINISHED')
        .set('to', clubToday())
        .set('sort', 'startsAt,desc')
        .set('size', size),
    );
  }

  private list(params: HttpParams): Observable<Match[]> {
    return this.http
      .get<Page<Match>>('/api/v1/matches', { params: params.set('ownClub', true) })
      .pipe(map((page) => page.content));
  }
}
