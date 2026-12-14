import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import {
  Subject,
  catchError,
  debounceTime,
  distinctUntilChanged,
  forkJoin,
  of,
  switchMap,
} from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Match } from '../../features/matches/matches.models';
import { categoryName } from '../../features/configuration/configuration.models';
import { fromClubInput, toClubInput } from '../club-time';
import { CallUpApi } from './call-up.api';
import { CallUpCandidate, CallUpSheet } from './call-up.models';

/** Letras que hay que escribir para buscar en otros equipos. */
const MIN_SEARCH = 2;

/** Un jugador de la lista: de la plantilla o de otro equipo del club. */
interface Row {
  id: number;
  name: string;
  shirtNumber: number | null;
  /** Su equipo, si viene de otro: «Infantil femenina» (los del club se llaman todos igual). */
  teamName: string | null;
}

/**
 * Convocar a un partido (H44, wireframe 23): la fecha límite, la plantilla con casillas y un
 * buscador para añadir jugadores de otros equipos del club, que quedan marcados con su equipo. Si
 * el partido ya tiene convocatoria, empieza con ella; si no, con toda la plantilla marcada. Lo usan
 * el entrenador en su área y la coordinación en el panel. Móvil primero: zonas de 44 px (RNF-51).
 */
@Component({
  selector: 'cv-call-up-form',
  imports: [ReactiveFormsModule],
  templateUrl: './call-up-form.html',
  styleUrl: './call-up-form.scss',
})
export class CallUpForm implements OnInit {
  private readonly api = inject(CallUpApi);

  readonly match = input.required<Match>();
  /** Equipo del club con el que se convoca. */
  readonly teamId = input.required<number>();
  /** La convocatoria ya guardada, como la devuelve la API. */
  readonly saved = output<CallUpSheet>();
  readonly cancelled = output<void>();

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly roster = signal<Row[]>([]);
  /** Los de otros equipos que se han añadido, en el orden en que se añadieron. */
  protected readonly others = signal<Row[]>([]);
  protected readonly selected = signal<ReadonlySet<number>>(new Set());
  protected readonly existing = signal(false);

  protected readonly respondBy = new FormControl('', { nonNullable: true });
  protected readonly search = new FormControl('', { nonNullable: true });
  protected readonly form = new FormGroup({ respondBy: this.respondBy, search: this.search });
  private readonly searches = new Subject<string>();
  protected readonly results = signal<Row[] | null>(null);
  protected readonly searching = signal(false);

  protected readonly respondByError = signal<string | null>(null);
  protected readonly generalError = signal<string | null>(null);
  protected readonly saving = signal(false);

  protected readonly rosterCount = computed(
    () => this.roster().filter((row) => this.selected().has(row.id)).length,
  );
  protected readonly total = computed(
    () => this.rosterCount() + this.others().filter((row) => this.selected().has(row.id)).length,
  );
  /** «jugadoras» si el equipo es femenino. */
  protected readonly players = computed(() => {
    const team = [this.match().homeTeam, this.match().awayTeam].find(
      (one) => one.id === this.teamId(),
    );
    return team?.category.gender === 'FEMALE' ? 'jugadoras' : 'jugadores';
  });

  constructor() {
    this.searches
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        switchMap((text) => {
          if (text.length < MIN_SEARCH) {
            return of(null);
          }
          this.searching.set(true);
          return this.api
            .candidates(this.match().id, this.teamId(), text)
            .pipe(catchError(() => of([] as CallUpCandidate[])));
        }),
        takeUntilDestroyed(),
      )
      .subscribe((found) => {
        this.searching.set(false);
        this.results.set(found === null ? null : found.map(candidateRow));
      });
    this.search.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe((text) => this.searches.next(text.trim()));
  }

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.status.set('loading');
    const matchId = this.match().id;
    forkJoin({
      sheet: this.api.sheet(matchId),
      roster: this.api.candidates(matchId, this.teamId()),
    }).subscribe({
      next: ({ sheet, roster }) => {
        this.roster.set(roster.map(candidateRow));
        const sameTeam = sheet.team?.id === this.teamId() && sheet.entries.length > 0;
        this.existing.set(sameTeam);
        if (sameTeam) {
          this.selected.set(new Set(sheet.entries.map((entry) => entry.person.id)));
          this.others.set(
            sheet.entries
              .filter((entry) => entry.fromOtherTeam)
              .map((entry) => ({
                id: entry.person.id,
                name: `${entry.person.firstName} ${entry.person.lastName}`,
                shirtNumber: entry.shirtNumber,
                teamName: entry.originTeam ? categoryName(entry.originTeam.category) : null,
              })),
          );
          this.respondBy.setValue(sheet.respondBy ? toClubInput(sheet.respondBy) : '');
        } else {
          this.selected.set(new Set(roster.map((candidate) => candidate.person.id)));
          this.respondBy.setValue(defaultRespondBy(this.match().startsAt));
        }
        this.status.set('ready');
      },
      error: () => this.status.set('error'),
    });
  }

  protected isSelected(id: number): boolean {
    return this.selected().has(id);
  }

  protected toggle(id: number): void {
    const next = new Set(this.selected());
    if (next.has(id)) {
      next.delete(id);
    } else {
      next.add(id);
    }
    this.selected.set(next);
  }

  /** Añade (o quita) a alguien de otro equipo desde el buscador. */
  protected toggleOther(row: Row): void {
    if (this.isSelected(row.id)) {
      this.toggle(row.id);
      return;
    }
    if (!this.others().some((one) => one.id === row.id)) {
      this.others.set([...this.others(), row]);
    }
    this.toggle(row.id);
  }

  protected save(): void {
    this.respondByError.set(null);
    this.generalError.set(null);
    const local = this.respondBy.value;
    if (!local) {
      this.respondByError.set('Pon la fecha y la hora límite para responder.');
      return;
    }
    const respondBy = fromClubInput(local);
    const now = Date.now();
    if (Date.parse(respondBy) <= now) {
      this.respondByError.set('La fecha límite ya ha pasado.');
      return;
    }
    if (Date.parse(respondBy) >= Date.parse(this.match().startsAt)) {
      this.respondByError.set('La fecha límite tiene que ser anterior al partido.');
      return;
    }
    const personIds = [...this.roster(), ...this.others()]
      .map((row) => row.id)
      .filter((id) => this.selected().has(id));
    if (personIds.length === 0) {
      this.generalError.set('Elige al menos a una persona.');
      return;
    }
    this.saving.set(true);
    this.api.set(this.match().id, { teamId: this.teamId(), respondBy, personIds }).subscribe({
      next: (sheet) => {
        this.saving.set(false);
        this.existing.set(true);
        this.saved.emit(sheet);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.applyProblem(error, personIds);
      },
    });
  }

  private applyProblem(error: unknown, personIds: number[]): void {
    if (!(error instanceof HttpErrorResponse) || error.status === 0) {
      this.generalError.set('No se ha podido conectar con el servidor. Inténtalo de nuevo.');
      return;
    }
    if (error.status === 403) {
      this.generalError.set('No puedes convocar a este partido: no es de tu equipo.');
      return;
    }
    const problem = error.error as {
      detail?: string;
      errors?: { field: string; message: string }[];
    } | null;
    const general: string[] = [];
    const rows = [...this.roster(), ...this.others()];
    for (const violation of problem?.errors ?? []) {
      const index = /^personIds\[(\d+)\]/.exec(violation.field);
      if (violation.field === 'respondBy') {
        this.respondByError.set(violation.message);
      } else if (index) {
        const name = rows.find((row) => row.id === personIds[Number(index[1])])?.name;
        general.push(name ? `${name}: ${violation.message}` : violation.message);
      } else {
        general.push(violation.message);
      }
    }
    this.generalError.set(
      general.length > 0
        ? general.join(' ')
        : problem?.errors?.length
          ? null
          : (problem?.detail ?? 'No se ha podido guardar la convocatoria.'),
    );
  }
}

function candidateRow(candidate: CallUpCandidate): Row {
  return {
    id: candidate.person.id,
    name: candidate.person.displayName,
    shirtNumber: candidate.shirtNumber,
    teamName: candidate.inRoster ? null : categoryName(candidate.team.category),
  };
}

/** Dos días antes del partido a las 20:00 de Canarias, si aún no ha pasado; si no, vacía. */
function defaultRespondBy(startsAt: string): string {
  const day = toClubInput(new Date(Date.parse(startsAt) - 2 * 24 * 3600 * 1000).toISOString());
  const local = `${day.slice(0, 10)}T20:00`;
  return Date.parse(fromClubInput(local)) > Date.now() ? local : '';
}
