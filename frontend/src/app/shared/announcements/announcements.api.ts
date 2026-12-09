import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PublicPerson, TeamSummary } from '../../features/teams/teams.models';
import { categoryName } from '../../features/configuration/configuration.models';
import { Page } from '../page';

/** A quién va un aviso (`Audience`). */
export type Audience = 'CLUB' | 'TEAM' | 'PERSON';

/** Un aviso (`AnnouncementResponse`, H34). `author` es la firma: «Marta L.» o «Coordinación». */
export interface Announcement {
  id: number;
  audience: Audience;
  team: TeamSummary | null;
  recipient: PublicPerson | null;
  title: string;
  body: string;
  author: string;
  publishedAt: string;
  /** En «Mis avisos», el menor por el que me llega (H35). */
  forPerson: PublicPerson | null;
}

/** Lo que se publica (`AnnouncementRequest`): `teamId` solo con `TEAM`, `recipientId` con `PERSON`. */
export interface AnnouncementRequest {
  audience: Audience;
  teamId: number | null;
  recipientId: number | null;
  title: string;
  body: string;
}

/** Persona a la que se puede avisar (`AnnouncementRecipient`): sin datos privados. */
export interface AnnouncementRecipient {
  id: number;
  fullName: string;
}

/** Filtros de la lista de avisos que gestiono. */
export interface AnnouncementFilter {
  audience?: Audience | null;
  teamId?: number | null;
}

/** Límites del contrato. */
export const TITLE_MAX = 150;
export const BODY_MAX = 5000;

/** «Todo el club», «Cadete femenina» o «Lucía M.»: a quién va un aviso. */
export function audienceLabel(announcement: Announcement): string {
  if (announcement.team) {
    return announcement.team.ownClub
      ? categoryName(announcement.team.category)
      : announcement.team.name;
  }
  return announcement.recipient?.displayName ?? 'Todo el club';
}

const BASE = '/api/v1/announcements';

/** Publicar, listar y borrar avisos (H34). */
@Injectable({ providedIn: 'root' })
export class AnnouncementsApi {
  private readonly http = inject(HttpClient);

  /** Los que gestiono, del más reciente al más antiguo. */
  list(filter: AnnouncementFilter, page: number, size: number): Observable<Page<Announcement>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (filter.audience) {
      params = params.set('audience', filter.audience);
    }
    if (filter.teamId != null) {
      params = params.set('teamId', filter.teamId);
    }
    return this.http.get<Page<Announcement>>(BASE, { params });
  }

  publish(request: AnnouncementRequest): Observable<Announcement> {
    return this.http.post<Announcement>(BASE, request);
  }

  remove(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/${id}`);
  }

  /** Personas a las que puedo avisar, por nombre (como mucho 20). */
  recipients(search: string): Observable<AnnouncementRecipient[]> {
    const params = new HttpParams().set('search', search);
    return this.http.get<AnnouncementRecipient[]>(`${BASE}/recipients`, { params });
  }
}
