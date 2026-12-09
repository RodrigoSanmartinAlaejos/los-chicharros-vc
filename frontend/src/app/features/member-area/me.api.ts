import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Role } from '../../core/auth/roles';
import { Person } from '../admin/people/people.models';
import { Match } from '../matches/matches.models';
import { MembershipType, PublicPerson, TeamSummary } from '../teams/teams.models';

/** Mi cuenta (contrato OpenAPI, `MeResponse`). */
export interface Me {
  id: number;
  email: string;
  roles: Role[];
  /** `null` solo en el administrador inicial, que no tiene persona. */
  person: Person | null;
}

/** Lo que cada uno cambia de su persona (`MeUpdateRequest`). */
export interface MeUpdate {
  phone: string | null;
  imageConsent: boolean;
}

/** Un equipo mío o de un menor a mi cargo, en la temporada activa (`MyTeam`, H30). */
export interface MyTeam {
  team: TeamSummary;
  person: PublicPerson;
  type: MembershipType;
  /** `true` si la pertenencia es mía; `false` si es de un menor a mi cargo. */
  mine: boolean;
  shirtNumber: number | null;
}

/** Un próximo partido, con quién juega o entrena en él: yo o mis menores (`MyMatch`, H30). */
export interface MyMatch {
  match: Match;
  people: PublicPerson[];
}

const URL = '/api/v1/me';

/** Mi cuenta: mis datos y mi contraseña (H29), mis equipos y mis próximos partidos (H30). */
@Injectable({ providedIn: 'root' })
export class MeApi {
  private readonly http = inject(HttpClient);

  get(): Observable<Me> {
    return this.http.get<Me>(URL);
  }

  update(request: MeUpdate): Observable<Me> {
    return this.http.put<Me>(URL, request);
  }

  /**
   * Cambia la contraseña. La respuesta trae la cookie de una sesión nueva para este navegador: las
   * demás, también la de antes en este, se cierran.
   */
  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.put<void>(`${URL}/password`, { currentPassword, newPassword });
  }

  /** Mis equipos y los de mis menores en la temporada activa. */
  teams(): Observable<MyTeam[]> {
    return this.http.get<MyTeam[]>(`${URL}/teams`);
  }

  /** Los próximos partidos de esos equipos, por fecha; como mucho `limit` (de 1 a 50). */
  matches(limit: number): Observable<MyMatch[]> {
    return this.http.get<MyMatch[]>(`${URL}/matches`, { params: { limit } });
  }
}
