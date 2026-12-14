import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CallUpCandidate, CallUpSetRequest, CallUpSheet } from './call-up.models';

const MATCHES = '/api/v1/matches';

/**
 * Convocatorias (H44): la del partido, los jugadores que se pueden convocar y convocar. Las usan el
 * entrenador en su área y la coordinación en el panel; la API comprueba quién puede.
 */
@Injectable({ providedIn: 'root' })
export class CallUpApi {
  private readonly http = inject(HttpClient);

  sheet(matchId: number): Observable<CallUpSheet> {
    return this.http.get<CallUpSheet>(`${MATCHES}/${matchId}/call-ups`);
  }

  /** Sin `search`, la plantilla del equipo; con `search`, jugadores de otros equipos del club. */
  candidates(matchId: number, teamId: number, search?: string): Observable<CallUpCandidate[]> {
    let params = new HttpParams().set('teamId', teamId);
    if (search) {
      params = params.set('search', search);
    }
    return this.http.get<CallUpCandidate[]>(`${MATCHES}/${matchId}/call-ups/candidates`, {
      params,
    });
  }

  set(matchId: number, request: CallUpSetRequest): Observable<CallUpSheet> {
    return this.http.put<CallUpSheet>(`${MATCHES}/${matchId}/call-ups`, request);
  }
}
