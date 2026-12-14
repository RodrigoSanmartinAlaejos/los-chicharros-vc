import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormArray, FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { Match, MatchResultRequest, SetScore } from '../../features/matches/matches.models';
import { SETS_TO_WIN, setError } from './set-rules';
import { SetResultApi } from './set-result.api';

type SetRow = FormGroup<{
  home: FormControl<number | null>;
  away: FormControl<number | null>;
}>;

/** Nombre corto de un equipo para las columnas: «Chicharros» para «Los Chicharros V.C.». */
export function shortTeamName(name: string): string {
  const words = name
    .replace(/\b(V\.?C\.?|C\.?V\.?|Club|Voleibol|Vóley|Volley|Cadete|Infantil|Juvenil)\b/gi, ' ')
    .split(/\s+/)
    .filter((word) => word.length > 2 && !['los', 'las', 'del', 'de'].includes(word.toLowerCase()));
  return words[0] ?? name;
}

/**
 * Resultado set a set (H38, wireframe 19): cinco filas con los puntos de cada equipo, el marcador
 * que se va calculando y el error junto al set que falla. Comprueba las reglas antes de enviar,
 * pero la que decide es la API (`PUT /matches/{id}/result`), cuyos errores en `sets[n]` también se
 * ponen junto a ese set. Pensado para el móvil en el pabellón: campos numéricos de 44 px (RNF-51).
 *
 * En un partido entre dos rivales (H42) basta el marcador: dos desplegables de 0 a 3, y los puntos
 * de cada set solo si se quieren añadir.
 *
 * Para corregir un resultado finalizado (H40, wireframe 21), el formulario empieza con los sets o el
 * marcador que tiene el partido; una incomparecencia empieza vacía, porque sus 25-0 no se jugaron.
 */
@Component({
  selector: 'cv-set-result-form',
  imports: [ReactiveFormsModule],
  templateUrl: './set-result-form.html',
  styleUrl: './set-result-form.scss',
})
export class SetResultForm implements OnInit {
  private readonly api = inject(SetResultApi);

  /** El partido al que se le pone el resultado. */
  readonly match = input.required<Match>();
  /** Corrección de un resultado ya puesto (H40): cambia el texto del botón. */
  readonly correction = input(false);
  /** El resultado ya guardado: el partido como lo devuelve la API. */
  readonly saved = output<Match>();
  readonly cancelled = output<void>();

  protected readonly numbers = [1, 2, 3, 4, 5];
  protected readonly rows = new FormArray<SetRow>(
    this.numbers.map(
      () =>
        new FormGroup({
          home: new FormControl<number | null>(null),
          away: new FormControl<number | null>(null),
        }),
    ),
  );
  /** Marcador sin sets, para los partidos entre rivales (H42). */
  protected readonly homeSets = new FormControl<number | null>(null);
  protected readonly awaySets = new FormControl<number | null>(null);
  protected readonly form = new FormGroup({
    sets: this.rows,
    homeSets: this.homeSets,
    awaySets: this.awaySets,
  });
  protected readonly setOptions = [0, 1, 2, 3];
  private readonly values = toSignal(this.rows.valueChanges, { initialValue: this.rows.value });

  protected readonly homeName = computed(() => shortTeamName(this.match().homeTeam.name));
  protected readonly awayName = computed(() => shortTeamName(this.match().awayTeam.name));

  /** Ninguno de los dos equipos es del club: basta el marcador (H42). */
  protected readonly rivals = computed(
    () => !this.match().homeTeam.ownClub && !this.match().awayTeam.ownClub,
  );
  /** Entre rivales, los sets están ocultos hasta que se piden. */
  private readonly setsRequested = signal(false);
  protected readonly showSets = computed(() => !this.rivals() || this.setsRequested());
  protected readonly scoreError = signal<string | null>(null);

  /** Error de cada fila (índice 0 a 4), de la comprobación local o de la API. */
  protected readonly rowErrors = signal<(string | null)[]>([null, null, null, null, null]);
  protected readonly generalError = signal<string | null>(null);
  protected readonly saving = signal(false);
  /** Tras el primer intento de guardar, los errores se recalculan al escribir. */
  private readonly tried = signal(false);

  /** Marcador de los sets completos y válidos, en orden, hasta el primero que falla o falta. */
  protected readonly score = computed(() => {
    let home = 0;
    let away = 0;
    for (const [index, row] of this.values().entries()) {
      const h = row.home;
      const a = row.away;
      if (h === null || h === undefined || a === null || a === undefined) {
        break;
      }
      if (setError(index + 1, h, a) !== null) {
        break;
      }
      if (h > a) {
        home++;
      } else {
        away++;
      }
    }
    return { home, away };
  });

  protected readonly decided = computed(
    () => this.score().home === SETS_TO_WIN || this.score().away === SETS_TO_WIN,
  );

  ngOnInit(): void {
    const match = this.match();
    if (match.status !== 'FINISHED') {
      return;
    }
    if (match.sets.length > 0) {
      this.setsRequested.set(true);
      for (const set of match.sets) {
        this.rows.at(set.number - 1)?.setValue({ home: set.homePoints, away: set.awayPoints });
      }
    } else {
      this.homeSets.setValue(match.homeSets);
      this.awaySets.setValue(match.awaySets);
    }
  }

  constructor() {
    this.rows.valueChanges.subscribe(() => {
      if (this.tried()) {
        this.rowErrors.set(this.check().errors);
      }
    });
  }

  protected label(number: number): string {
    return number === 5 ? 'Set 5' : `Set ${number}`;
  }

  protected toggleSets(): void {
    const show = !this.setsRequested();
    this.setsRequested.set(show);
    this.generalError.set(null);
    this.scoreError.set(null);
    this.rowErrors.set([null, null, null, null, null]);
    this.tried.set(false);
    if (!show) {
      this.rows.reset();
    }
  }

  protected save(): void {
    this.generalError.set(null);
    this.scoreError.set(null);
    if (!this.showSets()) {
      this.saveScore();
      return;
    }
    this.tried.set(true);
    const { errors, sets, general } = this.check();
    this.rowErrors.set(errors);
    if (general || errors.some((error) => error !== null)) {
      this.generalError.set(general);
      return;
    }
    this.send({ sets });
  }

  /** Entre rivales sin sets: uno llega a 3 y el otro se queda por debajo, como en la API. */
  private saveScore(): void {
    const home = this.homeSets.value;
    const away = this.awaySets.value;
    if (home === null || away === null) {
      this.scoreError.set('Elige los sets que ha ganado cada equipo.');
      return;
    }
    if (!((home === SETS_TO_WIN) !== (away === SETS_TO_WIN))) {
      this.scoreError.set('Uno de los dos tiene que llegar a 3 sets y el otro quedarse en menos.');
      return;
    }
    this.send({ homeSets: home, awaySets: away });
  }

  private send(request: MatchResultRequest): void {
    this.saving.set(true);
    this.api.enter(this.match().id, request).subscribe({
      next: (match) => {
        this.saving.set(false);
        this.saved.emit(match);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.applyProblem(error);
      },
    });
  }

  /** Comprueba los sets como la API: seguidos, válidos, hasta que uno llega a 3 y sin más. */
  private check(): { errors: (string | null)[]; sets: SetScore[]; general: string | null } {
    const errors: (string | null)[] = [null, null, null, null, null];
    const sets: SetScore[] = [];
    let home = 0;
    let away = 0;
    let gap = false;
    for (const [index, row] of this.rows.getRawValue().entries()) {
      const h = row.home;
      const a = row.away;
      const empty = h === null && a === null;
      if (empty) {
        gap = true;
        continue;
      }
      if (home === SETS_TO_WIN || away === SETS_TO_WIN) {
        errors[index] = 'El partido ya estaba decidido: sobra este set.';
        continue;
      }
      if (gap) {
        errors[index] = 'Rellena antes los sets anteriores.';
        continue;
      }
      if (h === null || a === null) {
        errors[index] = 'Faltan los puntos de uno de los dos equipos.';
        continue;
      }
      const error = setError(index + 1, h, a);
      if (error) {
        errors[index] = error;
        continue;
      }
      sets.push({ number: index + 1, homePoints: h, awayPoints: a });
      if (h > a) {
        home++;
      } else {
        away++;
      }
    }
    const general =
      errors.every((error) => error === null) && home < SETS_TO_WIN && away < SETS_TO_WIN
        ? sets.length === 0
          ? 'Escribe los puntos de cada set.'
          : `Faltan sets: gana quien llega a 3 (va ${home}-${away}).`
        : null;
    return { errors, sets, general };
  }

  private applyProblem(error: unknown): void {
    if (!(error instanceof HttpErrorResponse) || error.status === 0) {
      this.generalError.set('No se ha podido conectar con el servidor. Inténtalo de nuevo.');
      return;
    }
    if (error.status === 403) {
      this.generalError.set(
        'No puedes guardar este resultado: solo la coordinación puede corregir un resultado ya' +
          ' introducido.',
      );
      return;
    }
    const problem = error.error as {
      detail?: string;
      errors?: { field: string; message: string }[];
    } | null;
    const errors = [...this.rowErrors()];
    const general: string[] = [];
    for (const violation of problem?.errors ?? []) {
      const match = /^sets\[(\d)\]/.exec(violation.field);
      if (match) {
        errors[Number(match[1])] = violation.message;
      } else if (!this.showSets() && /^(homeSets|awaySets)$/.test(violation.field)) {
        this.scoreError.set(violation.message);
      } else {
        general.push(violation.message);
      }
    }
    this.rowErrors.set(errors);
    this.generalError.set(
      general.length > 0
        ? general.join(' ')
        : problem?.errors?.length
          ? null
          : (problem?.detail ?? 'No se ha podido guardar el resultado.'),
    );
  }
}
