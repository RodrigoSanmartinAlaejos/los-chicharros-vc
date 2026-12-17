import { TestBed } from '@angular/core/testing';
import { TeamSummary } from '../../teams/teams.models';
import { Match } from '../matches.models';
import { MatchItem } from './match-item';

const OWN: TeamSummary = {
  id: 5,
  name: 'Los Chicharros V.C.',
  ownClub: true,
  crestUrl: null,
  category: { id: 6, name: 'Cadete', gender: 'FEMALE', sortOrder: 6 },
  seasonId: 2,
};
const RIVAL: TeamSummary = { ...OWN, id: 6, name: 'Roque Vóley', ownClub: false };
const FORFEITED: Match = {
  id: 20,
  matchdayId: 10,
  matchdayNumber: 1,
  competitionId: 3,
  homeTeam: OWN,
  awayTeam: RIVAL,
  venue: null,
  startsAt: '2026-10-03T09:30:00Z',
  status: 'FORFEITED',
  homeSets: 3,
  awaySets: 0,
  sets: [1, 2, 3].map((number) => ({ number, homePoints: 25, awayPoints: 0 })),
  forfeitedTeamId: RIVAL.id,
};

describe('MatchItem', () => {
  it('enseña el 3-0 y quién no se presentó en una incomparecencia (H41)', async () => {
    const fixture = TestBed.createComponent(MatchItem);
    fixture.componentRef.setInput('match', FORFEITED);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;

    expect(page.querySelector('.fixture__result')?.textContent).toContain('3-0');
    expect(page.querySelector('.fixture__sets')?.textContent).toContain(
      'Incomparecencia: Roque Vóley no se presentó',
    );
  });
});
