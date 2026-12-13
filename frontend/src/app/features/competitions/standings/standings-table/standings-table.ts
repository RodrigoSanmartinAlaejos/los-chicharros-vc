import { Component, computed, input, signal } from '@angular/core';
import { FormStreak } from '../../../../shared/form-streak/form-streak';
import { Standing } from '../../competitions.models';

/**
 * Tabla de clasificación (H39, wireframe 20), la misma en la web y en el panel. En escritorio
 * enseña todas las columnas; en el móvil, puesto, equipo, puntos, jugados y ganados, y al tocar un
 * equipo se despliegan sus sets y sus puntos a favor y en contra. La racha (H52) sale en los dos. Los empatados en todo llevan la
 * insignia «Empate» y un aviso debajo; la sanción por incomparecencia sale junto al nombre.
 */
@Component({
  selector: 'cv-standings-table',
  imports: [FormStreak],
  templateUrl: './standings-table.html',
  styleUrl: './standings-table.scss',
})
export class StandingsTable {
  readonly standings = input.required<Standing[]>();
  /** Nombre de la competición, para el título accesible de la tabla. */
  readonly competition = input.required<string>();

  /** Equipo desplegado en el móvil. */
  protected readonly expanded = signal<number | null>(null);

  /** Hay puntos de juego en algún equipo (desde H38): solo entonces se enseñan. */
  protected readonly withGamePoints = computed(() =>
    this.standings().some((row) => row.gamePointsWon + row.gamePointsLost > 0),
  );

  /** Grupos de equipos empatados en todo, para el aviso: «A y B», «A, B y C». */
  protected readonly ties = computed(() => {
    const groups = new Map<number, string[]>();
    for (const row of this.standings()) {
      if (row.tieUnresolved) {
        groups.set(row.position, [...(groups.get(row.position) ?? []), row.team.name]);
      }
    }
    return [...groups.values()].map(joinNames);
  });

  protected toggle(teamId: number): void {
    this.expanded.update((current) => (current === teamId ? null : teamId));
  }

  protected penalty(row: Standing): string {
    return `−${row.penaltyPoints}`;
  }
}

function joinNames(names: string[]): string {
  return names.length === 1
    ? names[0]
    : `${names.slice(0, -1).join(', ')} y ${names[names.length - 1]}`;
}
