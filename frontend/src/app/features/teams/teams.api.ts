import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, of, switchMap } from 'rxjs';
import { Competition } from '../competitions/competitions.models';
import { Season } from '../configuration/configuration.models';
import { Team, TeamSummary } from './teams.models';

/** Equipos del club de la temporada activa; sin temporada activa, `season` es `null`. */
export interface ClubTeams {
  season: Season | null;
  teams: TeamSummary[];
}

/**
 * Equipos de la web pública: solo lectura y sin sesión, así que también se piden en el servidor
 * (SSR). Los usan la página de equipos (H04) y el filtro del calendario (H05).
 */
@Injectable({ providedIn: 'root' })
export class PublicTeamsApi {
  private readonly http = inject(HttpClient);

  /** Las temporadas, para saber la activa y el nombre de cada una. */
  seasons(): Observable<Season[]> {
    return this.http.get<Season[]>('/api/v1/seasons');
  }

  /** Los equipos del club de la temporada activa, en el orden de las categorías. */
  clubTeams(): Observable<ClubTeams> {
    return this.seasons().pipe(
      map((seasons) => seasons.find((season) => season.active) ?? null),
      switchMap((season) => {
        if (season === null) {
          return of({ season, teams: [] });
        }
        const params = new HttpParams().set('seasonId', season.id).set('ownClub', true);
        return this.http
          .get<TeamSummary[]>('/api/v1/teams', { params })
          .pipe(map((teams) => ({ season, teams })));
      }),
    );
  }

  /** Un equipo con su plantilla. */
  team(id: number): Observable<Team> {
    return this.http.get<Team>(`/api/v1/teams/${id}`);
  }

  /** Las competiciones de una categoría en una temporada (la del equipo). */
  competitions(seasonId: number, categoryId: number): Observable<Competition[]> {
    const params = new HttpParams().set('seasonId', seasonId).set('categoryId', categoryId);
    return this.http.get<Competition[]>('/api/v1/competitions', { params });
  }
}
