import { Component, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';
import { formatClubTime, formatClubWeekdayShort } from '../../../shared/club-time';
import { percent } from '../../../shared/training/team-attendance/team-attendance';
import { categoryName } from '../../configuration/configuration.models';
import { MeApi, MyAttendance, MyTraining } from '../me.api';

/** «Lun 12 ene · 18:00–19:30». */
export function trainingWhen(training: MyTraining): string {
  const { session } = training;
  const day = formatClubWeekdayShort(session.startsAt);
  const end = new Date(Date.parse(session.startsAt) + session.durationMinutes * 60_000);
  const hours = `${formatClubTime(session.startsAt)}–${formatClubTime(end.toISOString())}`;
  return `${day.charAt(0).toUpperCase()}${day.slice(1)} · ${hours}`;
}

/** «Cadete femenina (Lucía)», «Sénior femenina (tú)» o «… (tú y Lucía)». */
export function trainingWho(training: MyTraining, myPersonId: number | null): string {
  const names = training.people.map((person) =>
    person.id === myPersonId ? 'tú' : person.displayName.split(' ')[0],
  );
  const who =
    names.length > 1 ? `${names.slice(0, -1).join(', ')} y ${names[names.length - 1]}` : names[0];
  return `${categoryName(training.team.category)} (${who})`;
}

/** «Tú · Sénior femenina» o «Lucía · Cadete femenina». */
export function attendanceWho(row: MyAttendance): string {
  const who = row.mine ? 'Tú' : row.person.displayName.split(' ')[0];
  return `${who} · ${categoryName(row.team.category)}`;
}

/**
 * Mis próximos entrenamientos y mi asistencia, y los de mis menores (H51, wireframe 25), debajo de
 * las convocatorias en la pestaña «Convocatorias». La asistencia solo la ve la persona o su tutor
 * (RNF-49).
 */
@Component({
  selector: 'cv-my-trainings',
  templateUrl: './my-trainings.html',
  styleUrl: './my-trainings.scss',
})
export class MyTrainings {
  private readonly api = inject(MeApi);

  protected readonly when = trainingWhen;
  protected readonly attendanceWho = attendanceWho;
  protected readonly percent = percent;

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly trainings = signal<MyTraining[]>([]);
  protected readonly attendance = signal<MyAttendance[]>([]);
  private readonly myPersonId = signal<number | null>(null);

  constructor() {
    this.load();
  }

  protected load(): void {
    this.status.set('loading');
    forkJoin({ trainings: this.api.trainings(), attendance: this.api.attendance() }).subscribe({
      next: ({ trainings, attendance }) => {
        this.trainings.set(trainings);
        this.attendance.set(attendance);
        this.myPersonId.set(attendance.find((row) => row.mine)?.person.id ?? null);
        this.status.set('ready');
      },
      error: () => this.status.set('error'),
    });
  }

  /** «Cadete femenina (Lucía) · Pabellón del Puerto»; sin instalación si está cancelado. */
  protected where(training: MyTraining): string {
    const who = trainingWho(training, this.myPersonId());
    return training.session.cancelled ? who : `${who} · ${training.session.venue.name}`;
  }

  protected width(row: MyAttendance): number {
    return Math.round((row.attendance.rate ?? 0) * 100);
  }
}
