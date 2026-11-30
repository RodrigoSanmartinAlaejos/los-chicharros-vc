import { Component, RESPONSE_INIT, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, ParamMap, Router, RouterLink } from '@angular/router';
import { catchError, map, of, startWith, switchMap, tap } from 'rxjs';
import { clubDay, formatClubWeekday } from '../../../shared/club-time';
import { Page } from '../../../shared/page';
import { categoryName } from '../../configuration/configuration.models';
import { PublicTeamsApi } from '../../teams/teams.api';
import { MatchItem } from '../match-item/match-item';
import { PublicMatchesApi } from '../matches.api';
import { Match } from '../matches.models';

/** Partidos por página del calendario; «Ver más partidos» trae los siguientes. */
export const CALENDAR_PAGE_SIZE = 20;

/** Filtros de la URL: `/calendario?equipo=33&pabellon=1`. */
export interface CalendarFilters {
  teamId: number | null;
  venueId: number | null;
}

type ListState =
  { status: 'loading' } | { status: 'error' } | { status: 'ready'; page: Page<Match> };

/** Partidos del mismo día del club, con su cabecera («Sábado 21 de noviembre»). */
interface MatchDay {
  key: string;
  label: string;
  matches: Match[];
}

/**
 * Calendario público (H05, wireframe 05): los partidos del club desde hoy, agrupados por día y con
 * la hora de Canarias, filtrables por equipo y por pabellón. Los filtros van en la URL para poder
 * enlazarlos (la ficha de equipo enlaza `/calendario?equipo={id}`) y el servidor (SSR) pinta la
 * primera página; «Ver más partidos» añade las siguientes en el navegador.
 */
@Component({
  selector: 'cv-calendar',
  imports: [RouterLink, MatchItem],
  templateUrl: './calendar.html',
  styleUrl: './calendar.scss',
})
export class Calendar {
  private readonly api = inject(PublicMatchesApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly response = inject(RESPONSE_INIT, { optional: true });

  /** Páginas traídas con «Ver más partidos», después de la primera. */
  private readonly more = signal<Page<Match>[]>([]);
  protected readonly loadingMore = signal(false);
  protected readonly moreFailed = signal(false);

  protected readonly filters = toSignal(this.route.queryParamMap.pipe(map(parseFilters)), {
    requireSync: true,
  });

  /** Equipos del club para el filtro; si fallan, el filtro se queda solo con «Todos». */
  protected readonly teams = toSignal(
    inject(PublicTeamsApi)
      .clubTeams()
      .pipe(
        map(({ teams }) =>
          [...teams]
            .sort((a, b) => a.category.sortOrder - b.category.sortOrder)
            .map((team) => ({ id: team.id, label: categoryName(team.category) })),
        ),
        catchError(() => of([])),
      ),
    { initialValue: [] },
  );

  protected readonly venues = toSignal(this.api.venues().pipe(catchError(() => of([]))), {
    initialValue: [],
  });

  protected readonly state = toSignal(
    this.route.queryParamMap.pipe(
      map(parseFilters),
      tap(() => this.more.set([])),
      switchMap((filters) =>
        this.api.calendar(filters, 0, CALENDAR_PAGE_SIZE).pipe(
          map((page): ListState => ({ status: 'ready', page })),
          catchError(() => {
            if (this.response) {
              this.response.status = 503;
            }
            return of<ListState>({ status: 'error' });
          }),
          startWith<ListState>({ status: 'loading' }),
        ),
      ),
    ),
    { initialValue: { status: 'loading' } as ListState },
  );

  private readonly firstPage = computed(() => {
    const state = this.state();
    return state.status === 'ready' ? state.page : null;
  });

  protected readonly matches = computed(() => [
    ...(this.firstPage()?.content ?? []),
    ...this.more().flatMap((page) => page.content),
  ]);

  protected readonly days = computed(() => groupByDay(this.matches()));

  protected readonly hasMore = computed(() => {
    const first = this.firstPage();
    if (first === null) {
      return false;
    }
    const loaded = 1 + this.more().length;
    return loaded < first.totalPages;
  });

  protected readonly filtered = computed(
    () => this.filters().teamId !== null || this.filters().venueId !== null,
  );

  /** Cambia un filtro en la URL; el calendario se vuelve a pedir desde la primera página. */
  protected filter(name: 'equipo' | 'pabellon', value: string): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { [name]: value === '' ? null : value },
      queryParamsHandling: 'merge',
    });
  }

  protected loadMore(): void {
    const next = 1 + this.more().length;
    this.loadingMore.set(true);
    this.moreFailed.set(false);
    this.api.calendar(this.filters(), next, CALENDAR_PAGE_SIZE).subscribe({
      next: (page) => {
        this.more.update((pages) => [...pages, page]);
        this.loadingMore.set(false);
      },
      error: () => {
        this.moreFailed.set(true);
        this.loadingMore.set(false);
      },
    });
  }
}

/** Lee `?equipo=` y `?pabellon=`; lo que no sea un id válido se ignora. */
export function parseFilters(params: ParamMap): CalendarFilters {
  const id = (name: string) => {
    const raw = params.get(name) ?? '';
    return /^[1-9]\d{0,9}$/.test(raw) ? Number(raw) : null;
  };
  return { teamId: id('equipo'), venueId: id('pabellon') };
}

/** Agrupa partidos ya ordenados por fecha en días del club. */
export function groupByDay(matches: Match[]): MatchDay[] {
  const days: MatchDay[] = [];
  for (const match of matches) {
    const key = clubDay(match.startsAt);
    const last = days.at(-1);
    if (last?.key === key) {
      last.matches.push(match);
    } else {
      days.push({ key, label: formatClubWeekday(match.startsAt), matches: [match] });
    }
  }
  return days;
}
