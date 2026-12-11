import { Component, inject, signal } from '@angular/core';
import { catchError, of } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { Role } from '../../../core/auth/roles';
import {
  AnnouncementForm,
  AnnouncementTarget,
} from '../../../shared/announcements/announcement-form/announcement-form';
import { AnnouncementList } from '../../../shared/announcements/announcement-list/announcement-list';
import {
  Announcement,
  AnnouncementsApi,
  Audience,
} from '../../../shared/announcements/announcements.api';
import { categoryName } from '../../configuration/configuration.models';
import { PublicTeamsApi } from '../../teams/teams.api';

/** Avisos por página de «Publicados». */
const PAGE_SIZE = 20;

const FILTERS: readonly { value: Audience | ''; label: string }[] = [
  { value: '', label: 'Todos' },
  { value: 'CLUB', label: 'Al club' },
  { value: 'TEAM', label: 'A un equipo' },
  { value: 'PERSON', label: 'A una persona' },
];

const some = (roles: readonly Role[], wanted: readonly Role[]) =>
  wanted.some((role) => roles.includes(role));

/**
 * Avisos del panel (H34, `/gestion/avisos`): el formulario con los destinatarios que permite el
 * rol (club: coordinación, comunicación y administración; equipos: coordinación y administración;
 * una persona: coordinación, tesorería y administración) y «Publicados», con filtro y «Borrar».
 * La coordinación y la administración ven los de todos; el resto, los suyos.
 */
@Component({
  selector: 'cv-admin-announcements',
  imports: [AnnouncementForm, AnnouncementList],
  templateUrl: './announcements.html',
  styleUrl: './announcements.scss',
})
export class Announcements {
  private readonly api = inject(AnnouncementsApi);
  private readonly roles = inject(AuthService).roles();

  protected readonly filters = FILTERS;
  protected readonly canClub = some(this.roles, ['COORDINATOR', 'COMMUNICATIONS', 'ADMIN']);
  protected readonly canTeams = some(this.roles, ['COORDINATOR', 'ADMIN']);
  protected readonly canPeople = some(this.roles, ['COORDINATOR', 'TREASURER', 'ADMIN']);
  protected readonly seesAll = some(this.roles, ['COORDINATOR', 'ADMIN']);
  protected readonly hint = [
    ...(this.canClub ? ['todo el club'] : []),
    ...(this.canTeams ? ['un equipo'] : []),
    ...(this.canPeople ? ['una persona'] : []),
  ];

  protected readonly targets = signal<AnnouncementTarget[]>(
    this.canClub ? [{ key: 'club', label: 'Todo el club', audience: 'CLUB' }] : [],
  );

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly announcements = signal<Announcement[]>([]);
  protected readonly total = signal(0);
  protected readonly filter = signal<Audience | ''>('');
  private page = 0;
  protected readonly notice = signal('');

  constructor() {
    if (this.canTeams) {
      inject(PublicTeamsApi)
        .clubTeams()
        .pipe(catchError(() => of({ season: null, teams: [] })))
        .subscribe(({ teams }) =>
          this.targets.update((targets) => [
            ...targets,
            ...teams.map((team): AnnouncementTarget => ({
              key: `team-${team.id}`,
              label: categoryName(team.category),
              group: 'Equipos',
              audience: 'TEAM',
              teamId: team.id,
            })),
          ]),
        );
    }
    this.load();
  }

  protected hintText(): string {
    const [last, ...rest] = [...this.hint].reverse();
    const options = rest.length ? `${rest.reverse().join(', ')} o ${last}` : last;
    return `Puedes avisar a ${options}.`;
  }

  protected changeFilter(value: string): void {
    this.filter.set(value as Audience | '');
    this.load();
  }

  protected load(): void {
    this.page = 0;
    this.status.set('loading');
    this.fetch(false);
  }

  protected more(): void {
    this.page++;
    this.fetch(true);
  }

  protected onPublished(announcement: Announcement): void {
    this.notice.set(`Aviso «${announcement.title}» publicado.`);
    if (!this.filter() || this.filter() === announcement.audience) {
      this.announcements.update((list) => [announcement, ...list]);
      this.total.update((n) => n + 1);
    }
  }

  protected onRemoved(announcement: Announcement): void {
    this.notice.set(`Aviso «${announcement.title}» borrado.`);
    this.announcements.update((list) => list.filter((a) => a.id !== announcement.id));
    this.total.update((n) => n - 1);
  }

  private fetch(append: boolean): void {
    this.api.list({ audience: this.filter() || null }, this.page, PAGE_SIZE).subscribe({
      next: (page) => {
        this.announcements.update((list) => (append ? [...list, ...page.content] : page.content));
        this.total.set(page.totalElements);
        this.status.set('ready');
      },
      error: () => this.status.set('error'),
    });
  }
}
