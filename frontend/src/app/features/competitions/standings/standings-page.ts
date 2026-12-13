import { HttpErrorResponse } from '@angular/common/http';
import { Component, RESPONSE_INIT, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Meta, Title } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  catchError,
  combineLatest,
  forkJoin,
  map,
  of,
  startWith,
  switchMap,
  tap,
  throwError,
} from 'rxjs';
import { SITE_NAME } from '../../../core/page-title.strategy';
import { clubDayMonth, formatClubTime } from '../../../shared/club-time';
import { Match, MatchdaySchedule } from '../../matches/matches.models';
import { PublicCompetitionsApi } from '../competitions.api';
import { Competition, Standing } from '../competitions.models';
import { StandingsTable } from './standings-table/standings-table';

/** Lo que enseña la página de una competición. */
interface CompetitionPage {
  competitions: Competition[];
  competition: Competition;
  standings: Standing[];
  matchdays: MatchdaySchedule[];
}

type PageState =
  | { status: 'loading' }
  | { status: 'empty' }
  | { status: 'not-found' }
  | { status: 'error' }
  | { status: 'ready'; page: CompetitionPage };

/**
 * Clasificación pública (H06, wireframe 06): elegir la competición de la temporada activa, su
 * tabla (la fila del club resaltada, calculada por la API desde H39: `cv-standings-table`) y los
 * resultados de cada jornada. Si la competición aún no tiene tabla (sin partidos), salen sus
 * equipos con todo a cero. `/clasificacion` enseña la primera; cada una
 * tiene su dirección (`/clasificacion/{id}`) y la jornada va en la URL (`?jornada=5`).
 */
@Component({
  selector: 'cv-standings-page',
  imports: [RouterLink, StandingsTable],
  templateUrl: './standings-page.html',
  styleUrl: './standings-page.scss',
})
export class StandingsPage {
  private readonly api = inject(PublicCompetitionsApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);
  private readonly response = inject(RESPONSE_INIT, { optional: true });

  private readonly jornada = toSignal(
    this.route.queryParamMap.pipe(map((params) => Number(params.get('jornada')) || null)),
    { requireSync: true },
  );

  protected readonly state = toSignal(
    combineLatest([this.api.list(), this.route.paramMap]).pipe(
      switchMap(([competitions, params]) => {
        const id = params.get('id');
        const competition =
          id === null ? competitions[0] : competitions.find((c) => String(c.id) === id);
        if (competitions.length === 0 && id === null) {
          return of<PageState>({ status: 'empty' });
        }
        if (!competition) {
          return throwError(() => new HttpErrorResponse({ status: 404 }));
        }
        return this.load(competitions, competition).pipe(
          tap((page) => this.setMeta(page.competition)),
          map((page): PageState => ({ status: 'ready', page })),
          startWith<PageState>({ status: 'loading' }),
        );
      }),
      catchError((error: unknown) => of(this.failed(error))),
      startWith<PageState>({ status: 'loading' }),
    ),
    { initialValue: { status: 'loading' } as PageState },
  );

  protected readonly page = computed(() => {
    const state = this.state();
    return state.status === 'ready' ? state.page : null;
  });

  /** La jornada que se enseña: la de la URL o la última con partidos jugados. */
  protected readonly matchday = computed(() => {
    const matchdays = this.page()?.matchdays ?? [];
    if (matchdays.length === 0) {
      return null;
    }
    const asked = matchdays.find((m) => m.number === this.jornada());
    if (asked) {
      return asked;
    }
    const played = matchdays.filter((m) => m.matches.some((match) => match.status === 'FINISHED'));
    return played.at(-1) ?? matchdays[0];
  });

  protected readonly previous = computed(() => this.neighbour(-1));
  protected readonly next = computed(() => this.neighbour(1));

  protected selectCompetition(id: string): void {
    void this.router.navigate(['/clasificacion', id]);
  }

  /** «14 nov». */
  protected day(match: Match): string {
    const { day, month } = clubDayMonth(match.startsAt);
    return `${day} ${month}`;
  }

  protected time(match: Match): string {
    return formatClubTime(match.startsAt);
  }

  private neighbour(step: number): MatchdaySchedule | null {
    const matchdays = this.page()?.matchdays ?? [];
    const current = this.matchday();
    const index = current ? matchdays.indexOf(current) : -1;
    return index === -1 ? null : (matchdays[index + step] ?? null);
  }

  private load(competitions: Competition[], competition: Competition) {
    return forkJoin({
      standings: this.api.standings(competition.id),
      matchdays: this.api.matchdays(competition.id),
    }).pipe(
      switchMap(({ standings, matchdays }) => {
        if (standings.length > 0) {
          return of({ competitions, competition, standings, matchdays });
        }
        // Aún sin tabla: los equipos de la competición, con todo a cero
        return this.api.teams(competition.seasonId, competition.categoryId).pipe(
          map((teams) => ({
            competitions,
            competition,
            matchdays,
            standings: [...teams]
              .sort((a, b) => a.name.localeCompare(b.name, 'es'))
              .map((team, index): Standing => ({
                position: index + 1,
                team,
                points: 0,
                played: 0,
                won: 0,
                lost: 0,
                setsWon: 0,
                setsLost: 0,
                penaltyPoints: 0,
                gamePointsWon: 0,
                gamePointsLost: 0,
                tieUnresolved: false,
                form: [],
              })),
          })),
        );
      }),
    );
  }

  private setMeta(competition: Competition): void {
    this.title.setTitle(`Clasificación de ${competition.name} · ${SITE_NAME}`);
    this.meta.updateTag({
      name: 'description',
      content: `Clasificación y resultados por jornada de ${competition.name}.`,
    });
  }

  private failed(error: unknown): PageState {
    const notFound = error instanceof HttpErrorResponse && error.status === 404;
    if (this.response) {
      this.response.status = notFound ? 404 : 503;
    }
    this.title.setTitle(`Clasificación · ${SITE_NAME}`);
    return { status: notFound ? 'not-found' : 'error' };
  }
}
