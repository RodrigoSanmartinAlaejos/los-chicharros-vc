import { Component, computed, input } from '@angular/core';
import { clubDayMonth, formatClubTime } from '../../../shared/club-time';
import { categoryName } from '../../configuration/configuration.models';
import { Match } from '../matches.models';

/**
 * Un partido en las listas de la web pública (wireframes 01 y 05): día, mes y hora del club, la
 * categoría y la jornada, los dos equipos (el del club en negrita) y el pabellón o «Fuera de casa».
 * Si está aplazado o cancelado lo dice, y si ya se jugó, enseña el resultado y, si los tiene, los
 * puntos de cada set (H38).
 */
@Component({
  selector: 'cv-match-item',
  templateUrl: './match-item.html',
  styleUrl: './match-item.scss',
})
export class MatchItem {
  /** El partido que se enseña. */
  readonly match = input.required<Match>();

  protected readonly when = computed(() => ({
    ...clubDayMonth(this.match().startsAt),
    time: formatClubTime(this.match().startsAt),
  }));

  /** «Cadete femenina · J5». */
  protected readonly competition = computed(
    () => `${categoryName(this.match().homeTeam.category)} · J${this.match().matchdayNumber}`,
  );

  /** Cada set como «25-20»; vacía si el partido no tiene puntos por set. */
  protected readonly sets = computed(() =>
    (this.match().sets ?? []).map((set) => `${set.homePoints}-${set.awayPoints}`),
  );

  protected readonly finished = computed(
    () => this.match().status === 'FINISHED' && this.match().homeSets !== null,
  );

  /** El equipo que no se presentó, si el partido acabó por incomparecencia (H41). */
  protected readonly forfeited = computed(() => {
    const match = this.match();
    if (match.status !== 'FORFEITED') {
      return null;
    }
    return match.forfeitedTeamId === match.homeTeam.id ? match.homeTeam : match.awayTeam;
  });
}
