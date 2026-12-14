// Tipos del contrato OpenAPI (etiqueta «Convocatorias»; H44).
import { Person } from '../../features/admin/people/people.models';
import { GuardianContact } from '../../features/member-area/coach/coach.api';
import { PublicPerson, TeamSummary } from '../../features/teams/teams.models';

export type CallUpResponseValue = 'PENDING' | 'ATTENDING' | 'NOT_ATTENDING';

/** Jugador que se puede convocar: de la plantilla o de otro equipo del club. */
export interface CallUpCandidate {
  person: PublicPerson;
  team: TeamSummary;
  shirtNumber: number | null;
  inRoster: boolean;
}

/** Fila de la convocatoria para el entrenador. */
export interface CallUpEntry {
  id: number;
  person: Person;
  fromOtherTeam: boolean;
  originTeam: TeamSummary | null;
  shirtNumber: number | null;
  response: CallUpResponseValue;
  comment: string | null;
  respondedAt: string | null;
  guardians: GuardianContact[];
}

/** Convocatoria de un partido; sin convocatoria, `team` y `respondBy` son `null`. */
export interface CallUpSheet {
  matchId: number;
  team: TeamSummary | null;
  respondBy: string | null;
  attending: number;
  notAttending: number;
  pending: number;
  entries: CallUpEntry[];
}

export interface CallUpSetRequest {
  teamId: number;
  respondBy: string;
  personIds: number[];
}
