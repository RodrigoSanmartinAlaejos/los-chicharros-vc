import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Role } from '../../core/auth/roles';
import { Announcement } from '../../shared/announcements/announcements.api';
import { CallUpResponseValue } from '../../shared/call-up/call-up.models';
import { Page } from '../../shared/page';
import { Person, Relationship } from '../admin/people/people.models';
import { DeletionRequest } from '../admin/users/users.models';
import { Match } from '../matches/matches.models';
import { AttendanceRate, TrainingSession } from '../../shared/training/training.models';
import { MembershipType, PublicPerson, TeamSummary } from '../teams/teams.models';

/** Mi cuenta (contrato OpenAPI, `MeResponse`). */
export interface Me {
  id: number;
  email: string;
  roles: Role[];
  /** `null` solo en el administrador inicial, que no tiene persona. */
  person: Person | null;
  /** Cuándo pedí el borrado de mis datos, si la petición sigue pendiente (H37). */
  deletionRequestedAt: string | null;
}

/** Un próximo entrenamiento mío o de mis menores (`MyTraining`, H51). */
export interface MyTraining {
  session: TrainingSession;
  team: TeamSummary;
  /** Quién entrena en esa sesión: yo o mis menores. */
  people: PublicPerson[];
}

/** Mi asistencia o la de un menor en un equipo (`MyAttendance`, H51). */
export interface MyAttendance {
  person: PublicPerson;
  mine: boolean;
  team: TeamSummary;
  attendance: AttendanceRate;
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

/** Un equipo de un menor a mi cargo, con su dorsal, su posición y quién lo entrena (H32). */
export interface DependantTeam {
  team: TeamSummary;
  type: MembershipType;
  shirtNumber: number | null;
  position: string | null;
  coaches: PublicPerson[];
}

/** Un menor a mi cargo: sus datos, qué soy de él y sus equipos (`Dependant`, H32). */
export interface Dependant extends Person {
  relationship: Relationship;
  teams: DependantTeam[];
}

/** Una convocatoria mía o de un menor a mi cargo (`MyCallUp`, H45). */
export interface MyCallUp {
  id: number;
  match: Match;
  team: TeamSummary;
  person: PublicPerson;
  /** `true` si me convocan a mí; `false` si es a un menor a mi cargo. */
  mine: boolean;
  response: CallUpResponseValue;
  comment: string | null;
  respondBy: string;
  respondedAt: string | null;
  /** `true` mientras no ha pasado la fecha límite. */
  open: boolean;
}

/** `pending`: sin responder y con plazo; `upcoming`: de partidos sin jugar; `all`: todas. */
export type MyCallUpStatus = 'pending' | 'upcoming' | 'all';

/** Lo que el tutor cambia de un menor (`DependantUpdateRequest`). */
export type DependantUpdate = MeUpdate;

const URL = '/api/v1/me';

/** Nombre del fichero de «Descargar mis datos», el mismo que da la API. */
export const EXPORT_FILE = 'mis-datos.json';

/**
 * Mi cuenta: mis datos y mi contraseña (H29), mis equipos y mis próximos partidos (H30), mis
 * menores (H32), la descarga de mis datos (H36) y la petición de borrarlos (H37).
 */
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

  /** Mis avisos, del más reciente al más antiguo (H35). */
  announcements(page: number, size: number): Observable<Page<Announcement>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<Announcement>>('/api/v1/me/announcements', { params });
  }

  /** Mis equipos y los de mis menores en la temporada activa. */
  teams(): Observable<MyTeam[]> {
    return this.http.get<MyTeam[]>(`${URL}/teams`);
  }

  /** Los próximos partidos de esos equipos, por fecha; como mucho `limit` (de 1 a 50). */
  matches(limit: number): Observable<MyMatch[]> {
    return this.http.get<MyMatch[]>(`${URL}/matches`, { params: { limit } });
  }

  /** Mis convocatorias y las de mis menores, de la más próxima a la más lejana (H45). */
  callUps(status: MyCallUpStatus = 'upcoming'): Observable<MyCallUp[]> {
    return this.http.get<MyCallUp[]>(`${URL}/call-ups`, { params: { status } });
  }

  /** Mis próximos entrenamientos y los de mis menores, desde hoy (H51). */
  trainings(limit = 10): Observable<MyTraining[]> {
    return this.http.get<MyTraining[]>(`${URL}/trainings`, { params: { limit } });
  }

  /** Mi asistencia y la de mis menores en cada equipo; nunca la de otros (H51). */
  attendance(): Observable<MyAttendance[]> {
    return this.http.get<MyAttendance[]>(`${URL}/attendance`);
  }

  /** Responde a una convocatoria o cambia la respuesta, hasta la fecha límite (H45). */
  answerCallUp(
    id: number,
    response: Exclude<CallUpResponseValue, 'PENDING'>,
    comment: string | null,
  ): Observable<MyCallUp> {
    return this.http.put<MyCallUp>(`/api/v1/call-ups/${id}`, { response, comment });
  }

  /** Los menores de los que soy tutor (solo con el rol de tutor). */
  dependants(): Observable<Dependant[]> {
    return this.http.get<Dependant[]>(`${URL}/dependants`);
  }

  /** Cambia el teléfono y el consentimiento de un menor; si no es mío, la API da 404. */
  updateDependant(id: number, request: DependantUpdate): Observable<Dependant> {
    return this.http.put<Dependant>(`${URL}/dependants/${id}`, request);
  }

  /** Todo lo que el club guarda de mí y de mis menores, como fichero JSON (H36, RNF-20). */
  exportData(): Observable<Blob> {
    return this.http.get(`${URL}/export`, { responseType: 'blob' });
  }

  /** Pide que el club borre mis datos (30 días de plazo); si ya hay una pendiente, la API da 409. */
  requestDeletion(): Observable<DeletionRequest> {
    return this.http.post<DeletionRequest>(`${URL}/deletion-request`, null);
  }
}
