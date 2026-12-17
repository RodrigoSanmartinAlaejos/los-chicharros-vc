import { NgTemplateOutlet } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, RESPONSE_INIT, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Meta, Title } from '@angular/platform-browser';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of, startWith, switchMap, tap, throwError } from 'rxjs';
import { SITE_NAME } from '../../../core/page-title.strategy';
import { FormStreak } from '../../../shared/form-streak/form-streak';
import { categoryName } from '../../configuration/configuration.models';
import { PublicTeamsApi } from '../teams.api';
import { Membership, Team } from '../teams.models';

/** Equipo con lo que se escribe bajo su nombre: «Temporada 2026-27 · Liga Insular Cadete». */
interface TeamPage {
  team: Team;
  subtitle: string;
  /** Su competición, para el enlace a la clasificación. */
  competitionId: number | null;
}

type DetailState =
  | { status: 'loading' }
  | { status: 'not-found' }
  | { status: 'error' }
  | { status: 'ready'; page: TeamPage };

/**
 * Ficha pública de un equipo del club (H04, wireframe 04): nombre, temporada y competición,
 * entrenadores aparte y jugadores por dorsal. Las personas salen con nombre e inicial del apellido,
 * y con foto solo si dieron su consentimiento (la API ya la quita si no); si no, un avatar
 * genérico. Un equipo que no existe o que es un rival responde 404.
 */
@Component({
  selector: 'cv-team-detail',
  imports: [NgTemplateOutlet, RouterLink, FormStreak],
  templateUrl: './team-detail.html',
  styleUrl: './team-detail.scss',
})
export class TeamDetail {
  private readonly api = inject(PublicTeamsApi);
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);
  private readonly response = inject(RESPONSE_INIT, { optional: true });

  protected readonly state = toSignal(
    inject(ActivatedRoute).paramMap.pipe(
      map((params) => Number(params.get('id'))),
      switchMap((id) =>
        this.load(id).pipe(
          tap((page) => this.setMeta(page.team)),
          map((page): DetailState => ({ status: 'ready', page })),
          catchError((error: unknown) => of(this.failed(error))),
          startWith<DetailState>({ status: 'loading' }),
        ),
      ),
    ),
    { initialValue: { status: 'loading' } as DetailState },
  );

  protected readonly page = computed(() => {
    const state = this.state();
    return state.status === 'ready' ? state.page : null;
  });

  protected readonly name = computed(() => {
    const team = this.page()?.team;
    return team ? categoryName(team.category) : '';
  });

  /** Jugadores por dorsal; los que aún no tienen, al final. */
  protected readonly players = computed(() =>
    [...(this.page()?.team.players ?? [])].sort(
      (a, b) => (a.shirtNumber ?? 100) - (b.shirtNumber ?? 100),
    ),
  );

  /** «colocador» → «Colocador». */
  protected position(member: Membership): string | null {
    const position = member.position;
    return position ? position.charAt(0).toUpperCase() + position.slice(1) : null;
  }

  private load(id: number) {
    if (!Number.isInteger(id) || id < 1) {
      return throwError(() => new HttpErrorResponse({ status: 404 }));
    }
    return this.api.team(id).pipe(
      switchMap((team) => {
        if (!team.ownClub) {
          // Los rivales no tienen ficha en la web del club
          return throwError(() => new HttpErrorResponse({ status: 404 }));
        }
        // La temporada y la competición solo completan la cabecera: si fallan, sin ellas
        return forkJoin({
          seasons: this.api.seasons().pipe(catchError(() => of([]))),
          competitions: this.api
            .competitions(team.seasonId, team.category.id)
            .pipe(catchError(() => of([]))),
        }).pipe(
          map(({ seasons, competitions }) => {
            const season = seasons.find((s) => s.id === team.seasonId);
            const parts = [
              ...(season ? [`Temporada ${season.name}`] : []),
              ...competitions.map((c) => c.name),
            ];
            return {
              team,
              subtitle: parts.join(' · '),
              competitionId: competitions[0]?.id ?? null,
            };
          }),
        );
      }),
    );
  }

  private setMeta(team: Team): void {
    const name = categoryName(team.category);
    this.title.setTitle(`${name} · ${SITE_NAME}`);
    this.meta.updateTag({
      name: 'description',
      content: `Plantilla y entrenadores del equipo ${name.toLowerCase()} de ${SITE_NAME}.`,
    });
  }

  private failed(error: unknown): DetailState {
    const notFound = error instanceof HttpErrorResponse && error.status === 404;
    if (this.response) {
      this.response.status = notFound ? 404 : 503;
    }
    this.title.setTitle(`${notFound ? 'Equipo no encontrado' : 'Equipos'} · ${SITE_NAME}`);
    return { status: notFound ? 'not-found' : 'error' };
  }
}
