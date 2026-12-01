import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, map, of, startWith } from 'rxjs';
import { categoryName } from '../../configuration/configuration.models';
import { ClubTeams, PublicTeamsApi } from '../teams.api';
import { TeamSummary } from '../teams.models';

type ListState = { status: 'loading' } | { status: 'error' } | { status: 'ready'; club: ClubTeams };

/** Los equipos de una categoría («Cadete»), con su femenino, masculino o mixto. */
interface CategoryGroup {
  name: string;
  teams: TeamSummary[];
}

/**
 * Equipos del club (H04): los de la temporada activa, agrupados por categoría de alevín a sénior
 * (el orden del catálogo). Se pinta en el servidor (SSR); cada equipo lleva a su ficha.
 */
@Component({
  selector: 'cv-public-team-list',
  imports: [RouterLink],
  templateUrl: './team-list.html',
  styleUrl: './team-list.scss',
})
export class PublicTeamList {
  protected readonly state = toSignal(
    inject(PublicTeamsApi)
      .clubTeams()
      .pipe(
        map((club): ListState => ({ status: 'ready', club })),
        catchError(() => of<ListState>({ status: 'error' })),
        startWith<ListState>({ status: 'loading' }),
      ),
    { initialValue: { status: 'loading' } as ListState },
  );

  protected readonly club = computed(() => {
    const state = this.state();
    return state.status === 'ready' ? state.club : null;
  });

  protected readonly groups = computed(() => groupByCategory(this.club()?.teams ?? []));

  protected readonly categoryName = categoryName;
}

/** Agrupa por nombre de categoría en el orden del catálogo (y, dentro, por sexo y nombre). */
export function groupByCategory(teams: TeamSummary[]): CategoryGroup[] {
  const sorted = [...teams].sort(
    (a, b) =>
      a.category.sortOrder - b.category.sortOrder ||
      a.category.gender.localeCompare(b.category.gender) ||
      a.name.localeCompare(b.name, 'es'),
  );
  const groups: CategoryGroup[] = [];
  for (const team of sorted) {
    const last = groups.at(-1);
    if (last?.name === team.category.name) {
      last.teams.push(team);
    } else {
      groups.push({ name: team.category.name, teams: [team] });
    }
  }
  return groups;
}
