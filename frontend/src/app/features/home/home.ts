import { Component, Signal, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { Observable, catchError, map, of, startWith } from 'rxjs';
import { DEFAULT_DESCRIPTION, SITE_NAME } from '../../core/page-title.strategy';
import { OpenGraphService } from '../../core/seo/open-graph.service';
import { clubDayMonth } from '../../shared/club-time';
import { categoryName } from '../configuration/configuration.models';
import { Match } from '../matches/matches.models';
import { PublicMatchesApi } from '../matches/matches.api';
import { PublicNewsApi } from '../news/news.api';
import { MatchItem } from '../matches/match-item/match-item';
import { NewsCard } from '../news/news-card/news-card';

/** Una sección de la portada: cada una carga por su cuenta y, si falla, las demás siguen. */
type Section<T> = { status: 'loading' } | { status: 'error' } | { status: 'ready'; items: T[] };

/** Cuántas cosas enseña cada sección (H01). */
const NEWS = 3;
const MATCHES = 5;

/**
 * Portada (H01, wireframe 01): la noticia principal y dos más (las destacadas primero), los 5
 * próximos partidos del club y sus 5 últimos resultados. Se pinta en el servidor (SSR) con sus
 * etiquetas Open Graph, para que al compartir el enlace se vea el nombre y la descripción del club.
 */
@Component({
  selector: 'cv-home',
  imports: [RouterLink, MatchItem, NewsCard],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home {
  private readonly matchesApi = inject(PublicMatchesApi);

  protected readonly news = section(inject(PublicNewsApi).latest(NEWS));
  protected readonly upcoming = section(this.matchesApi.upcoming(MATCHES));
  protected readonly results = section(this.matchesApi.results(MATCHES));

  protected readonly mainNews = computed(() => items(this.news())[0] ?? null);
  protected readonly moreNews = computed(() => items(this.news()).slice(1));

  /** Todo ha cargado y no hay nada que enseñar: la web acaba de empezar. */
  protected readonly empty = computed(() =>
    [this.news(), this.upcoming(), this.results()].every(
      (state) => state.status === 'ready' && state.items.length === 0,
    ),
  );

  constructor() {
    inject(OpenGraphService).set({ title: SITE_NAME, description: DEFAULT_DESCRIPTION, path: '/' });
  }

  protected items<T>(state: Section<T>): T[] {
    return items(state);
  }

  /** «Cadete femenina · J5». */
  protected competitionLine(match: Match): string {
    return `${categoryName(match.homeTeam.category)} · J${match.matchdayNumber}`;
  }

  protected day(match: Match): { day: string; month: string } {
    return clubDayMonth(match.startsAt);
  }

  /** `home`, `away` o `null` si aún no hay marcador. */
  /** El equipo que no se presentó a un partido con incomparecencia (H41). */
  protected forfeitedName(match: Match): string {
    return match.forfeitedTeamId === match.homeTeam.id ? match.homeTeam.name : match.awayTeam.name;
  }

  protected winner(match: Match): 'home' | 'away' | null {
    if (match.homeSets === null || match.awaySets === null) {
      return null;
    }
    return match.homeSets > match.awaySets ? 'home' : 'away';
  }
}

function section<T>(source: Observable<T[]>): Signal<Section<T>> {
  return toSignal(
    source.pipe(
      map((items): Section<T> => ({ status: 'ready', items })),
      catchError(() => of<Section<T>>({ status: 'error' })),
      startWith<Section<T>>({ status: 'loading' }),
    ),
    { initialValue: { status: 'loading' } },
  );
}

function items<T>(state: Section<T>): T[] {
  return state.status === 'ready' ? state.items : [];
}
