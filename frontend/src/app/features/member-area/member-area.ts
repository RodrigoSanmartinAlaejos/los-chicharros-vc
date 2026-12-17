import { Component, computed, inject, signal } from '@angular/core';
import { Meta } from '@angular/platform-browser';
import { Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { PERSONAL_ROLES, ROLE_LABELS, hasManagementRole } from '../../core/auth/roles';
import { formatClubTime, formatClubWeekdayShort } from '../../shared/club-time';
import { categoryName } from '../configuration/configuration.models';
import { TeamSummary } from '../teams/teams.models';
import { AnnouncementCard } from '../../shared/announcements/announcement-card/announcement-card';
import { Announcement } from '../../shared/announcements/announcements.api';
import { callUpDeadline, callUpTitle, callUpWho } from './call-ups/my-call-ups';
import { MeApi, MyCallUp, MyMatch, MyTeam } from './me.api';

/** Próximos partidos que enseña el inicio. */
const NEXT_MATCHES = 5;

/** Avisos que enseña el inicio (wireframe 11). */
const LAST_ANNOUNCEMENTS = 3;

/** Un próximo partido, ya escrito como se enseña. */
interface MatchRow {
  id: number;
  startsAt: string;
  day: string;
  time: string;
  home: string;
  homeOwn: boolean;
  away: string;
  awayOwn: boolean;
  /** «Pab. La Marina · juega Nerea». */
  details: string;
  postponed: boolean;
}

/** Un equipo mío o de un menor, ya escrito. */
interface TeamRow {
  key: string;
  name: string;
  /** «Juegas · dorsal 7», «Nerea G. · dorsal 4» o «Entrenas». */
  details: string;
  /** Si lo entreno, el enlace a su plantilla (H33). */
  link: string | null;
}

interface Home {
  firstName: string | null;
  matches: MatchRow[];
  teams: TeamRow[];
}

/** El equipo del club se nombra por su categoría («Cadete femenina»); los rivales, por su nombre. */
function teamName(team: TeamSummary): string {
  return team.ownClub ? categoryName(team.category) : team.name;
}

/** «Nerea G.» → «Nerea». */
function firstName(displayName: string): string {
  return displayName.replace(/\s+\S\.$/, '');
}

/**
 * Inicio de «Mi área» (H27, H30, wireframe 11), con la cabecera y el pie de la web pública: el
 * saludo con los roles, los próximos partidos de mis equipos y los de mis menores (con quién juega)
 * y mis equipos de la temporada, con la categoría y el dorsal. Los avisos llegan con H35. Desde aquí,
 * quien también tiene un rol de gestión pasa al panel.
 */
@Component({
  selector: 'cv-member-area',
  imports: [RouterLink, AnnouncementCard],
  templateUrl: './member-area.html',
  styleUrl: './member-area.scss',
})
export class MemberArea {
  private readonly auth = inject(AuthService);
  private readonly api = inject(MeApi);
  private readonly router = inject(Router);

  protected readonly management = computed(() => hasManagementRole(this.auth.roles()));
  /** «Socio y tutor»: los roles personales de la cuenta, encima del saludo. */
  protected readonly roleLine = computed(() => {
    const labels = PERSONAL_ROLES.filter((role) => this.auth.roles().includes(role))
      .sort((a, b) => Object.keys(ROLE_LABELS).indexOf(a) - Object.keys(ROLE_LABELS).indexOf(b))
      .map((role, i) => (i === 0 ? ROLE_LABELS[role] : ROLE_LABELS[role].toLowerCase()));
    return labels.length <= 1
      ? (labels[0] ?? '')
      : `${labels.slice(0, -1).join(', ')} y ${labels[labels.length - 1]}`;
  });
  /** Sin equipos en la temporada activa: lo explica, también para un tutor. */
  protected readonly emptyMessage = computed(() =>
    this.auth.roles().includes('GUARDIAN')
      ? 'Esta temporada aún no estás en ningún equipo, ni tampoco tus menores. Cuando la' +
        ' coordinación os ponga en una plantilla, aquí verás los equipos y los próximos partidos.'
      : 'Esta temporada aún no estás en ningún equipo. Cuando la coordinación te ponga en una' +
        ' plantilla, aquí verás tu equipo y tus próximos partidos.',
  );

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly announcementsStatus = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly announcements = signal<Announcement[]>([]);
  protected readonly home = signal<Home | null>(null);
  /** Convocatorias sin responder y con plazo (H45): la tarjeta solo sale si hay alguna. */
  protected readonly pendingCallUps = signal<MyCallUp[]>([]);
  protected readonly callUpTitle = callUpTitle;
  protected readonly callUpWho = callUpWho;
  protected readonly callUpDeadline = callUpDeadline;

  constructor() {
    // Es privada: nunca debe salir en los buscadores
    inject(Meta).updateTag({ name: 'robots', content: 'noindex, nofollow' });
    this.load();
    this.loadAnnouncements();
    this.loadCallUps();
  }

  /** Aparte, como los avisos: si fallan, la tarjeta no sale y el resto del inicio se ve igual. */
  private loadCallUps(): void {
    this.api.callUps('pending').subscribe({
      next: (callUps) => this.pendingCallUps.set(callUps),
      error: () => this.pendingCallUps.set([]),
    });
  }

  /** Los últimos avisos van aparte: si fallan, el resto del inicio se ve igual. */
  protected loadAnnouncements(): void {
    this.announcementsStatus.set('loading');
    this.api.announcements(0, LAST_ANNOUNCEMENTS).subscribe({
      next: (page) => {
        this.announcements.set(page.content);
        this.announcementsStatus.set('ready');
      },
      error: () => this.announcementsStatus.set('error'),
    });
  }

  protected load(): void {
    this.status.set('loading');
    forkJoin({
      me: this.api.get(),
      teams: this.api.teams(),
      matches: this.api.matches(NEXT_MATCHES),
    }).subscribe({
      next: ({ me, teams, matches }) => {
        const myPersonId = me.person?.id ?? null;
        this.home.set({
          firstName: me.person?.firstName ?? null,
          matches: matches.map((m) => this.matchRow(m, teams, myPersonId)),
          teams: teams.map((t) => this.teamRow(t)),
        });
        this.status.set('ready');
      },
      error: () => this.status.set('error'),
    });
  }

  /** Cierra la sesión también en la API y vuelve a la portada (secuencia de sesión, H10). */
  protected logout(): void {
    this.auth.logout().subscribe(() => void this.router.navigateByUrl('/'));
  }

  private matchRow(item: MyMatch, teams: MyTeam[], myPersonId: number | null): MatchRow {
    const { match } = item;
    const place = match.venue?.name ?? 'Fuera de casa';
    const who = this.who(item, teams, myPersonId);
    return {
      id: match.id,
      startsAt: match.startsAt,
      day: formatClubWeekdayShort(match.startsAt),
      time: formatClubTime(match.startsAt),
      home: teamName(match.homeTeam),
      homeOwn: match.homeTeam.ownClub,
      away: teamName(match.awayTeam),
      awayOwn: match.awayTeam.ownClub,
      details: who ? `${place} · ${who}` : place,
      postponed: match.status === 'POSTPONED',
    };
  }

  /** «juega Nerea», «juegan Nerea y Atteneri» o «entrena Raúl»; nada si solo estoy yo. */
  private who(item: MyMatch, teams: MyTeam[], myPersonId: number | null): string | null {
    const others = item.people.filter((p) => p.id !== myPersonId);
    if (others.length === 0) {
      return null;
    }
    const names = others.map((p) => firstName(p.displayName));
    const matchTeams = [item.match.homeTeam.id, item.match.awayTeam.id];
    const coaches = others.every((p) =>
      teams.some(
        (t) => t.person.id === p.id && t.type === 'COACH' && matchTeams.includes(t.team.id),
      ),
    );
    const list =
      names.length === 1 ? names[0] : `${names.slice(0, -1).join(', ')} y ${names.at(-1)}`;
    const verb = coaches ? 'entrena' : 'juega';
    return `${names.length === 1 ? verb : `${verb}n`} ${list}`;
  }

  private teamRow(item: MyTeam): TeamRow {
    const who = item.mine
      ? item.type === 'COACH'
        ? 'Entrenas'
        : 'Juegas'
      : item.person.displayName;
    const role = !item.mine && item.type === 'COACH' ? ' · entrena' : '';
    const shirt = item.shirtNumber === null ? '' : ` · dorsal ${item.shirtNumber}`;
    return {
      key: `${item.team.id}-${item.person.id}`,
      name: teamName(item.team),
      details: `${who}${role}${shirt}`,
      link: item.mine && item.type === 'COACH' ? `/mi-area/equipos/${item.team.id}` : null,
    };
  }
}
