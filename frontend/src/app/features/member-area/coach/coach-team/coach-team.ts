import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, computed, inject, signal, viewChildren } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import {
  FormControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { ImagePicker, imageUploadError } from '../../../../shared/admin/image-picker/image-picker';
import { applyProblem, errorMessage } from '../../../../shared/admin/problem';
import { RELATIONSHIP_LABELS } from '../../../admin/people/people.models';
import { ageOn } from '../../../admin/users/users.shared';
import { categoryName } from '../../../configuration/configuration.models';
import { MatchItem } from '../../../matches/match-item/match-item';
import { SetResultForm } from '../../../../shared/set-result/set-result-form';
import { CallUpForm } from '../../../../shared/call-up/call-up-form';
import { CallUpResponses } from '../../../../shared/call-up/call-up-responses';
import { TeamAttendance } from '../../../../shared/training/team-attendance/team-attendance';
import { WeeklySchedule } from '../../../../shared/training/training-schedule';
import { CallUpSheet } from '../../../../shared/call-up/call-up.models';
import { PublicMatchesApi } from '../../../matches/matches.api';
import { Match } from '../../../matches/matches.models';
import { POSITIONS, Team } from '../../../teams/teams.models';
import { PublicTeamsApi } from '../../../teams/teams.api';
import {
  AnnouncementForm,
  AnnouncementTarget,
} from '../../../../shared/announcements/announcement-form/announcement-form';
import { AnnouncementList } from '../../../../shared/announcements/announcement-list/announcement-list';
import { Announcement, AnnouncementsApi } from '../../../../shared/announcements/announcements.api';
import { CoachApi, PrivateRosterEntry } from '../coach.api';

type Tab = 'roster' | 'matches' | 'trainings' | 'attendance' | 'announcements';

/** Mis avisos que se piden para quedarse con los de este equipo. */
const MY_ANNOUNCEMENTS = 100;

/** Próximos partidos que enseña la pestaña «Partidos». */
const NEXT_MATCHES = 10;

/** Partidos ya empezados sin resultado que se buscan (H38). */
const PENDING_MATCHES = 10;

/** Últimos resultados que enseña la pestaña «Partidos». */
const LAST_RESULTS = 3;

const TABS: readonly { id: Tab; label: string }[] = [
  { id: 'roster', label: 'Plantilla' },
  { id: 'matches', label: 'Partidos' },
  { id: 'trainings', label: 'Entrenamientos' },
  { id: 'attendance', label: 'Asistencia' },
  { id: 'announcements', label: 'Avisos' },
];

/** Cómo llamar a alguien de la plantilla: su teléfono o los de sus tutores. */
interface Contact {
  label: string;
  phone: string | null;
}

/** Una fila de la plantilla, ya escrita. */
interface Row {
  entry: PrivateRosterEntry;
  name: string;
  /** «16 años · Colocador»: la edad y la posición que haya. */
  details: string;
  contacts: Contact[];
  /** Qué decir si no hay a quién llamar: a un menor le falta el tutor. */
  noContact: string;
  initials: string;
}

interface Page {
  team: Team;
  name: string;
  subtitle: string;
}

/** «Colocador» para «colocador»; sin posición, nada. */
function positionLabel(position: string | null): string {
  return position ? position.charAt(0).toUpperCase() + position.slice(1) : '';
}

/** «tel:+34612345678» para «612 345 678». */
function telLink(phone: string): string {
  const digits = phone.replace(/[^\d+]/g, '');
  return `tel:${digits.startsWith('+') ? digits : `+34${digits}`}`;
}

/**
 * Área de entrenador (H33, wireframe 13): la plantilla de un equipo que entreno con los datos
 * privados (apellidos, edad, teléfono y, de los menores, sus tutores), con el dorsal, la posición y
 * la foto que se cambian en la propia fila; el escudo, en la cabecera. Las altas y bajas son de la
 * coordinación. «Avisos» publica al equipo o a una persona de él (H34, wireframe 14) y «Partidos»
 * enseña los del equipo: los ya empezados sin resultado, con «Introducir resultado» set a set (H38,
 * wireframe 19), los próximos y los últimos resultados.
 */
@Component({
  selector: 'cv-coach-team',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    ImagePicker,
    MatchItem,
    SetResultForm,
    CallUpForm,
    CallUpResponses,
    WeeklySchedule,
    TeamAttendance,
    AnnouncementForm,
    AnnouncementList,
  ],
  templateUrl: './coach-team.html',
  styleUrl: './coach-team.scss',
})
export class CoachTeam {
  private readonly api = inject(CoachApi);
  private readonly teams = inject(PublicTeamsApi);
  private readonly matchesApi = inject(PublicMatchesApi);
  private readonly announcementsApi = inject(AnnouncementsApi);

  /** El `:id` de la ruta. */
  protected readonly teamId = toSignal(
    inject(ActivatedRoute).paramMap.pipe(map((params) => Number(params.get('id')))),
    { requireSync: true },
  );
  private readonly attempt = signal(0);

  protected readonly tabs = TABS;
  protected readonly positions = POSITIONS;
  protected readonly tab = signal<Tab>('roster');
  private readonly tabButtons = viewChildren<ElementRef<HTMLButtonElement>>('tabButton');

  protected readonly status = signal<'loading' | 'ready' | 'error' | 'forbidden' | 'missing'>(
    'loading',
  );
  protected readonly page = signal<Page | null>(null);
  protected readonly roster = signal<PrivateRosterEntry[]>([]);
  protected readonly players = computed(() =>
    this.roster()
      .filter((entry) => entry.type === 'PLAYER')
      .map((entry) => this.row(entry)),
  );
  protected readonly coaches = computed(() =>
    this.roster()
      .filter((entry) => entry.type === 'COACH')
      .map((entry) => this.row(entry)),
  );
  protected readonly notice = signal('');

  // Dorsal, posición y foto en la propia fila
  protected readonly editingId = signal<number | null>(null);
  protected readonly saving = signal(false);
  protected readonly editError = signal<string | null>(null);
  protected readonly editForm = inject(NonNullableFormBuilder).group({
    shirtNumber: new FormControl<number | null>(null, [Validators.min(0), Validators.max(99)]),
    position: [''],
  });
  /** Las posiciones del select; si la guardada no es de la lista, también. */
  protected readonly editPositions = signal<readonly string[]>(POSITIONS);
  protected readonly uploadingPhoto = signal(false);
  protected readonly photoError = signal<string | null>(null);

  // Escudo
  protected readonly crestOpen = signal(false);
  protected readonly uploadingCrest = signal(false);
  protected readonly crestError = signal<string | null>(null);

  // Avisos (H34): a este equipo o a una persona de él; los publicados se piden al abrir la pestaña
  protected readonly targets = computed((): AnnouncementTarget[] => {
    const page = this.page();
    if (!page) {
      return [];
    }
    return [
      {
        key: 'team',
        label: `${page.name} (jugadores, tutores y entrenadores)`,
        audience: 'TEAM',
        teamId: page.team.id,
      },
      ...this.roster().map((entry): AnnouncementTarget => ({
        key: `person-${entry.person.id}`,
        label: `${entry.person.firstName} ${entry.person.lastName}`,
        group: 'Una persona',
        audience: 'PERSON',
        recipientId: entry.person.id,
      })),
    ];
  });
  protected readonly announcementsStatus = signal<'idle' | 'loading' | 'ready' | 'error'>('idle');
  protected readonly announcements = signal<Announcement[]>([]);

  // Partidos: se piden al abrir la pestaña
  protected readonly matchesStatus = signal<'idle' | 'loading' | 'ready' | 'error'>('idle');
  protected readonly matches = signal<Match[]>([]);
  /** Ya empezados y sin resultado: el entrenador introduce el suyo (H38). */
  protected readonly pending = signal<Match[]>([]);
  protected readonly results = signal<Match[]>([]);
  /** Partido con el formulario de sets abierto. */
  protected readonly scoringId = signal<number | null>(null);
  /** Próximo partido con la convocatoria abierta (H44). */
  protected readonly callingUpId = signal<number | null>(null);
  /** Partido cuyas respuestas de convocatoria están abiertas (H46). */
  protected readonly respondingId = signal<number | null>(null);

  constructor() {
    // ?pestana=entrenamientos: al volver del pase de lista (H49)
    if (inject(ActivatedRoute).snapshot.queryParamMap.get('pestana') === 'entrenamientos') {
      this.tab.set('trainings');
    }
    toObservable(computed(() => ({ id: this.teamId(), attempt: this.attempt() })))
      .pipe(
        switchMap(({ id }) => {
          this.status.set('loading');
          this.editingId.set(null);
          this.crestOpen.set(false);
          this.matchesStatus.set('idle');
          this.announcementsStatus.set('idle');
          return forkJoin({ page: this.header(id), roster: this.api.roster(id) }).pipe(
            catchError((error: unknown) => of({ error })),
          );
        }),
        takeUntilDestroyed(),
      )
      .subscribe((result) => {
        if ('error' in result) {
          this.status.set(this.failure(result.error));
          return;
        }
        this.page.set(result.page);
        this.roster.set(result.roster);
        this.status.set('ready');
      });
  }

  /** «Reintentar» tras un error: vuelve a pedir la cabecera y la plantilla. */
  protected reload(): void {
    this.attempt.update((n) => n + 1);
  }

  protected select(tab: Tab): void {
    this.tab.set(tab);
    if (tab === 'matches' && this.matchesStatus() === 'idle') {
      this.loadMatches();
    }
    if (tab === 'announcements' && this.announcementsStatus() === 'idle') {
      this.loadAnnouncements();
    }
  }

  /** Flechas, Inicio y Fin entre las pestañas (patrón de pestañas de ARIA). */
  protected onTabKey(event: KeyboardEvent, index: number): void {
    const last = TABS.length - 1;
    const next =
      event.key === 'ArrowRight'
        ? index === last
          ? 0
          : index + 1
        : event.key === 'ArrowLeft'
          ? index === 0
            ? last
            : index - 1
          : event.key === 'Home'
            ? 0
            : event.key === 'End'
              ? last
              : null;
    if (next === null) {
      return;
    }
    event.preventDefault();
    this.select(TABS[next].id);
    this.tabButtons()[next]?.nativeElement.focus();
  }

  protected loadMatches(): void {
    this.matchesStatus.set('loading');
    this.scoringId.set(null);
    this.callingUpId.set(null);
    const teamId = this.teamId();
    forkJoin({
      upcoming: this.matchesApi.calendar({ teamId, venueId: null }, 0, NEXT_MATCHES),
      pending: this.matchesApi.pastOfTeam(teamId, 'SCHEDULED', PENDING_MATCHES),
      results: this.matchesApi.pastOfTeam(teamId, 'FINISHED', LAST_RESULTS),
    }).subscribe({
      next: ({ upcoming, pending, results }) => {
        const now = Date.now();
        const started = (match: Match) => Date.parse(match.startsAt) <= now;
        this.pending.set(pending.filter(started));
        this.matches.set(
          upcoming.content.filter((match) => match.status !== 'FINISHED' && !started(match)),
        );
        this.results.set(results);
        this.matchesStatus.set('ready');
      },
      error: () => this.matchesStatus.set('error'),
    });
  }

  protected onResultSaved(match: Match): void {
    this.scoringId.set(null);
    this.pending.update((list) => list.filter((one) => one.id !== match.id));
    this.results.update((list) => [match, ...list].slice(0, LAST_RESULTS));
    this.notice.set(
      `Resultado guardado: ${match.homeTeam.name} ${match.homeSets}-${match.awaySets}` +
        ` ${match.awayTeam.name}.`,
    );
  }

  protected onCalledUp(match: Match, sheet: CallUpSheet): void {
    this.callingUpId.set(null);
    this.notice.set(
      `Convocatoria guardada: ${match.homeTeam.name} - ${match.awayTeam.name},` +
        ` ${sheet.entries.length} convocados.`,
    );
  }

  /** Mis avisos a este equipo o a alguien de su plantilla, del más reciente al más antiguo. */
  protected loadAnnouncements(): void {
    this.announcementsStatus.set('loading');
    this.announcementsApi.list({}, 0, MY_ANNOUNCEMENTS).subscribe({
      next: (page) => {
        const teamId = this.teamId();
        const people = new Set(this.roster().map((entry) => entry.person.id));
        this.announcements.set(
          page.content.filter(
            (a) => a.team?.id === teamId || (a.recipient !== null && people.has(a.recipient.id)),
          ),
        );
        this.announcementsStatus.set('ready');
      },
      error: () => this.announcementsStatus.set('error'),
    });
  }

  protected onPublished(announcement: Announcement): void {
    this.announcements.update((list) => [announcement, ...list]);
    this.notice.set(`Aviso «${announcement.title}» publicado.`);
  }

  protected onRemoved(announcement: Announcement): void {
    this.announcements.update((list) => list.filter((a) => a.id !== announcement.id));
    this.notice.set(`Aviso «${announcement.title}» borrado.`);
  }

  protected startEdit(entry: PrivateRosterEntry): void {
    this.editError.set(null);
    this.photoError.set(null);
    this.editForm.reset({ shirtNumber: entry.shirtNumber, position: entry.position ?? '' });
    this.editPositions.set(
      entry.position && !POSITIONS.includes(entry.position)
        ? [...POSITIONS, entry.position]
        : POSITIONS,
    );
    this.editingId.set(entry.membershipId);
  }

  protected cancelEdit(): void {
    this.editingId.set(null);
  }

  protected save(entry: PrivateRosterEntry): void {
    if (this.editForm.invalid) {
      this.editForm.markAllAsTouched();
      return;
    }
    const { shirtNumber, position } = this.editForm.getRawValue();
    this.saving.set(true);
    this.editError.set(null);
    this.api
      .changeMember(this.teamId(), entry.membershipId, {
        shirtNumber,
        position: position || null,
      })
      .subscribe({
        next: (saved) => {
          this.saving.set(false);
          this.editingId.set(null);
          this.replace(entry.membershipId, {
            shirtNumber: saved.shirtNumber,
            position: saved.position,
          });
          this.notice.set(`Se ha guardado a ${entry.person.firstName}.`);
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.editError.set(applyProblem(this.editForm, error));
        },
      });
  }

  protected uploadPhoto(entry: PrivateRosterEntry, file: File): void {
    this.uploadingPhoto.set(true);
    this.photoError.set(null);
    this.api.uploadPhoto(entry.person.id, file).subscribe({
      next: (person) => {
        this.uploadingPhoto.set(false);
        this.replace(entry.membershipId, { person });
        this.notice.set(`Se ha cambiado la foto de ${person.firstName}.`);
      },
      error: (error: unknown) => {
        this.uploadingPhoto.set(false);
        this.photoError.set(imageUploadError(error));
      },
    });
  }

  protected removePhoto(entry: PrivateRosterEntry): void {
    this.uploadingPhoto.set(true);
    this.photoError.set(null);
    this.api.removePhoto(entry.person.id).subscribe({
      next: () => {
        this.uploadingPhoto.set(false);
        this.replace(entry.membershipId, { person: { ...entry.person, photoUrl: null } });
        this.notice.set(`Se ha quitado la foto de ${entry.person.firstName}.`);
      },
      error: (error: unknown) => {
        this.uploadingPhoto.set(false);
        this.photoError.set(imageUploadError(error));
      },
    });
  }

  protected uploadCrest(file: File): void {
    this.uploadingCrest.set(true);
    this.crestError.set(null);
    this.api.uploadCrest(this.teamId(), file).subscribe({
      next: (team) => {
        this.uploadingCrest.set(false);
        this.setCrest(team.crestUrl);
        this.notice.set('Se ha cambiado el escudo.');
      },
      error: (error: unknown) => {
        this.uploadingCrest.set(false);
        this.crestError.set(imageUploadError(error));
      },
    });
  }

  protected removeCrest(): void {
    this.uploadingCrest.set(true);
    this.crestError.set(null);
    this.api.removeCrest(this.teamId()).subscribe({
      next: () => {
        this.uploadingCrest.set(false);
        this.setCrest(null);
        this.notice.set('Se ha quitado el escudo.');
      },
      error: (error: unknown) => {
        this.uploadingCrest.set(false);
        this.crestError.set(imageUploadError(error));
      },
    });
  }

  protected errorOf(name: string): string | null {
    return errorMessage(this.editForm.get(name));
  }

  protected positionLabel(position: string): string {
    return positionLabel(position);
  }

  protected telLink(phone: string): string {
    return telLink(phone);
  }

  /** La cabecera: nombre del equipo, temporada y competiciones (como la ficha pública). */
  private header(id: number) {
    return this.teams.team(id).pipe(
      switchMap((team) =>
        forkJoin({
          seasons: this.teams.seasons().pipe(catchError(() => of([]))),
          competitions: this.teams
            .competitions(team.seasonId, team.category.id)
            .pipe(catchError(() => of([]))),
        }).pipe(
          map(({ seasons, competitions }): Page => {
            const season = seasons.find((s) => s.id === team.seasonId);
            return {
              team,
              name: team.ownClub ? categoryName(team.category) : team.name,
              subtitle: [
                ...(season ? [`Temporada ${season.name}`] : []),
                ...competitions.map((c) => c.name),
              ].join(' · '),
            };
          }),
        ),
      ),
    );
  }

  private failure(error: unknown): 'error' | 'forbidden' | 'missing' {
    if (error instanceof HttpErrorResponse) {
      if (error.status === 403) return 'forbidden';
      if (error.status === 404) return 'missing';
    }
    return 'error';
  }

  private replace(membershipId: number, changes: Partial<PrivateRosterEntry>): void {
    this.roster.update((entries) =>
      entries.map((e) => (e.membershipId === membershipId ? { ...e, ...changes } : e)),
    );
  }

  private setCrest(crestUrl: string | null): void {
    this.page.update((page) => (page ? { ...page, team: { ...page.team, crestUrl } } : page));
  }

  private row(entry: PrivateRosterEntry): Row {
    const { person } = entry;
    const contacts: Contact[] =
      entry.guardians.length > 0
        ? entry.guardians.map((g) => ({
            label: `${RELATIONSHIP_LABELS[g.relationship]}: ${g.fullName}`,
            phone: g.phone,
          }))
        : person.phone
          ? [{ label: 'Teléfono', phone: person.phone }]
          : [];
    const minor = person.birthDate !== null && ageOn(person.birthDate) < 18;
    return {
      entry,
      name: `${person.firstName} ${person.lastName}`,
      details: [
        ...(person.birthDate ? [`${ageOn(person.birthDate)} años`] : []),
        ...(entry.position ? [positionLabel(entry.position)] : []),
      ].join(' · '),
      contacts,
      noContact:
        minor && entry.guardians.length === 0 ? 'Sin tutor registrado' : 'Sin teléfono de contacto',
      initials: `${person.firstName.charAt(0)}${person.lastName.charAt(0)}`.toUpperCase(),
    };
  }
}
