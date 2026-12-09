import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Person, Relationship } from '../../admin/people/people.models';
import { Membership, MembershipPatchRequest, MembershipType, Team } from '../../teams/teams.models';

/** Un tutor de un menor de la plantilla, para poder llamarle (`GuardianContact`, H33). */
export interface GuardianContact {
  fullName: string;
  relationship: Relationship;
  phone: string | null;
}

/**
 * Una fila de la plantilla con los datos privados (`PrivateRosterEntry`, H33): primero los
 * jugadores por dorsal y después los entrenadores; a los menores les acompañan sus tutores.
 */
export interface PrivateRosterEntry {
  membershipId: number;
  person: Person;
  type: MembershipType;
  shirtNumber: number | null;
  position: string | null;
  guardians: GuardianContact[];
}

const TEAMS = '/api/v1/teams';

/**
 * Lo que hace el entrenador con sus equipos (H33): la plantilla privada, el dorsal y la posición,
 * la foto de cada persona y el escudo. Con un equipo que no entrena, la API da 403.
 */
@Injectable({ providedIn: 'root' })
export class CoachApi {
  private readonly http = inject(HttpClient);

  roster(teamId: number): Observable<PrivateRosterEntry[]> {
    return this.http.get<PrivateRosterEntry[]>(`${TEAMS}/${teamId}/roster`);
  }

  /** Cambia el dorsal y la posición; si el dorsal ya lo lleva otro, 409 en `shirtNumber`. */
  changeMember(
    teamId: number,
    membershipId: number,
    request: MembershipPatchRequest,
  ): Observable<Membership> {
    return this.http.patch<Membership>(`${TEAMS}/${teamId}/roster/${membershipId}`, request);
  }

  uploadPhoto(personId: number, file: File): Observable<Person> {
    return this.http.put<Person>(`/api/v1/people/${personId}/photo`, form(file));
  }

  removePhoto(personId: number): Observable<void> {
    return this.http.delete<void>(`/api/v1/people/${personId}/photo`);
  }

  uploadCrest(teamId: number, file: File): Observable<Team> {
    return this.http.put<Team>(`${TEAMS}/${teamId}/crest`, form(file));
  }

  removeCrest(teamId: number): Observable<void> {
    return this.http.delete<void>(`${TEAMS}/${teamId}/crest`);
  }
}

/** La imagen como `multipart/form-data`, en el campo `file` (H14). */
function form(file: File): FormData {
  const body = new FormData();
  body.append('file', file);
  return body;
}
