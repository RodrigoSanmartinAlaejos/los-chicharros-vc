import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';
import { Competition, Standing } from '../../../competitions/competitions.models';
import { StandingsTable } from '../../../competitions/standings/standings-table/standings-table';
import { CompetitionsApi } from '../competitions.api';

/**
 * Clasificación de una competición en el panel, solo de lectura (H39): la API la calcula con los
 * resultados de los partidos, así que aquí no se edita. Es la misma tabla que la web.
 */
@Component({
  selector: 'cv-standings',
  imports: [RouterLink, StandingsTable],
  templateUrl: './standings.html',
  styleUrls: ['../../../../shared/admin/crud-panel.scss', './standings.scss'],
})
export class Standings implements OnInit {
  private readonly api = inject(CompetitionsApi);
  private readonly route = inject(ActivatedRoute);

  protected readonly status = signal<'loading' | 'ready' | 'error' | 'not-found'>('loading');
  protected readonly competition = signal<Competition | null>(null);
  protected readonly standings = signal<Standing[]>([]);

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.api
      .get(id)
      .pipe(
        switchMap((competition) => {
          this.competition.set(competition);
          return this.api.standings(id);
        }),
      )
      .subscribe({
        next: (standings) => {
          this.standings.set(standings);
          this.status.set('ready');
        },
        error: (error: unknown) =>
          this.status.set(
            error instanceof HttpErrorResponse && error.status === 404 ? 'not-found' : 'error',
          ),
      });
  }
}
