import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { categoryName } from '../../configuration/configuration.models';
import { MeApi } from '../me.api';

/** Un equipo que entreno, ya escrito. */
interface CoachedTeam {
  id: number;
  name: string;
  crestUrl: string;
}

/**
 * «Mis equipos» del entrenador (H33): los equipos que entrena en la temporada activa, cada uno con
 * un enlace a su plantilla.
 */
@Component({
  selector: 'cv-coach-teams',
  imports: [RouterLink],
  templateUrl: './coach-teams.html',
  styleUrl: './coach-teams.scss',
})
export class CoachTeams {
  private readonly api = inject(MeApi);

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly teams = signal<CoachedTeam[]>([]);

  constructor() {
    this.load();
  }

  protected load(): void {
    this.status.set('loading');
    this.api.teams().subscribe({
      next: (teams) => {
        this.teams.set(
          teams
            .filter((t) => t.mine && t.type === 'COACH')
            .map(({ team }) => ({
              id: team.id,
              name: team.ownClub ? categoryName(team.category) : team.name,
              crestUrl: team.crestUrl ?? '/escudo.svg',
            })),
        );
        this.status.set('ready');
      },
      error: () => this.status.set('error'),
    });
  }
}
