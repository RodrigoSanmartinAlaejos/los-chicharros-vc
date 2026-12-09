import { TeamSummary } from '../../teams/teams.models';
import { Dependant } from '../me.api';

const INFANTIL: TeamSummary = {
  id: 19,
  name: 'Los Chicharros V.C.',
  ownClub: true,
  crestUrl: null,
  category: { id: 4, name: 'Infantil', gender: 'FEMALE', sortOrder: 4 },
  seasonId: 1,
};

/** Nerea, hija del tutor de demo, en el infantil con el dorsal 1. */
export const NEREA: Dependant = {
  id: 36,
  firstName: 'Nerea',
  lastName: 'García Delgado',
  birthDate: '2014-11-09',
  phone: '612 345 678',
  photoUrl: null,
  imageConsent: true,
  relationship: 'FATHER',
  teams: [
    {
      team: INFANTIL,
      type: 'PLAYER',
      shirtNumber: 1,
      position: 'colocador',
      coaches: [{ id: 5, displayName: 'Marta L.', photoUrl: null }],
    },
  ],
};
