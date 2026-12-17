import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Match, MatchResultRequest } from '../../features/matches/matches.models';

/**
 * Resultado de un partido (H38): `PUT /matches/{id}/result`. Lo usan el entrenador en su área y
 * la coordinación en el panel; la API comprueba quién puede.
 */
@Injectable({ providedIn: 'root' })
export class SetResultApi {
  private readonly http = inject(HttpClient);

  enter(matchId: number, request: MatchResultRequest): Observable<Match> {
    return this.http.put<Match>(`/api/v1/matches/${matchId}/result`, request);
  }
}
