import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { Meta } from '@angular/platform-browser';
import { toSignal } from '@angular/core/rxjs-interop';
import { formatClubTime, formatClubWeekdayShort } from '../../../shared/club-time';
import { categoryName } from '../../configuration/configuration.models';
import { MeApi, MyCallUp } from '../me.api';
import { MyTrainings } from './my-trainings';

type Answer = 'ATTENDING' | 'NOT_ATTENDING';

/** Máximo del comentario, como en la API. */
export const COMMENT_MAX = 200;

/** «Cadete femenina vs CV Alisios»: mi equipo por su categoría (los del club se llaman igual). */
export function callUpTitle(callUp: MyCallUp): string {
  const rival =
    callUp.match.homeTeam.id === callUp.team.id ? callUp.match.awayTeam : callUp.match.homeTeam;
  return `${categoryName(callUp.team.category)} vs ${rival.name}`;
}

/** «sáb 17 ene, 11:00 · Polideportivo La Marina». */
export function callUpWhen(callUp: MyCallUp): string {
  const { match } = callUp;
  const when = `${formatClubWeekdayShort(match.startsAt)}, ${formatClubTime(match.startsAt)}`;
  return `${when} · ${match.venue?.name ?? 'Fuera de casa'}`;
}

/** «jue 15 ene, 20:00». */
export function callUpDeadline(callUp: MyCallUp): string {
  return `${formatClubWeekdayShort(callUp.respondBy)}, ${formatClubTime(callUp.respondBy)}`;
}

/** «Tú» o «Lucía, tu menor». */
export function callUpWho(callUp: MyCallUp): string {
  return callUp.mine ? 'Tú' : `${callUp.person.displayName.split(' ')[0]}, tu menor`;
}

/**
 * Mis convocatorias (H45, wireframe 25): las mías y las de mis menores, de la más próxima a la más
 * lejana. Se responde «asisto» o «no asisto» con un comentario opcional, y se cambia hasta la fecha
 * límite; después la tarjeta queda cerrada. Por defecto, las de partidos sin jugar; «Ver las
 * pasadas» trae también las demás (H51). Debajo, mis próximos entrenamientos y mi asistencia (H51).
 */
@Component({
  selector: 'cv-my-call-ups',
  imports: [ReactiveFormsModule, MyTrainings],
  templateUrl: './my-call-ups.html',
  styleUrl: './my-call-ups.scss',
})
export class MyCallUps {
  private readonly api = inject(MeApi);

  protected readonly title = callUpTitle;
  protected readonly when = callUpWhen;
  protected readonly deadline = callUpDeadline;
  protected readonly who = callUpWho;
  protected readonly commentMax = COMMENT_MAX;

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  /** Si se ven también las convocatorias de partidos ya jugados (H51). */
  protected readonly showPast = signal(false);
  protected readonly callUps = signal<MyCallUp[]>([]);
  /** Convocatoria que se está respondiendo (o cambiando), con lo elegido. */
  protected readonly editingId = signal<number | null>(null);
  protected readonly choice = signal<Answer | null>(null);
  protected readonly comment = new FormControl('', {
    nonNullable: true,
    validators: [Validators.maxLength(COMMENT_MAX)],
  });
  protected readonly commentLength = toSignal(this.comment.valueChanges, { initialValue: '' });
  protected readonly saving = signal(false);
  protected readonly error = signal<{ id: number; message: string } | null>(null);
  protected readonly notice = signal('');

  constructor() {
    inject(Meta).updateTag({ name: 'robots', content: 'noindex, nofollow' });
    this.load();
  }

  protected load(): void {
    this.status.set('loading');
    this.api.callUps(this.showPast() ? 'all' : 'upcoming').subscribe({
      next: (callUps) => {
        this.callUps.set(callUps);
        this.status.set('ready');
        // La primera pendiente con plazo ya está lista para responder
        const first = callUps.find((one) => one.open && one.response === 'PENDING');
        if (first && this.editingId() === null) {
          this.start(first);
        }
      },
      error: () => this.status.set('error'),
    });
  }

  /** Alterna entre solo las próximas y todas, también las pasadas (H51). */
  protected togglePast(): void {
    this.showPast.update((show) => !show);
    this.load();
  }

  /** Abre los botones: en una pendiente, sin elegir; al cambiar, con lo que había. */
  protected start(callUp: MyCallUp): void {
    this.editingId.set(callUp.id);
    this.choice.set(callUp.response === 'PENDING' ? null : callUp.response);
    this.comment.reset(callUp.comment ?? '');
    this.error.set(null);
  }

  protected isEditing(callUp: MyCallUp): boolean {
    return callUp.open && (this.editingId() === callUp.id || callUp.response === 'PENDING');
  }

  protected pick(callUp: MyCallUp, answer: Answer): void {
    if (this.editingId() !== callUp.id) {
      this.start(callUp);
    }
    this.choice.set(answer);
  }

  protected chosen(callUp: MyCallUp, answer: Answer): boolean {
    return this.editingId() === callUp.id && this.choice() === answer;
  }

  /** «Asisto» o «Asiste» (si es de un menor). */
  protected label(callUp: MyCallUp, answer: Answer): string {
    const attend = callUp.mine ? 'Asisto' : 'Asiste';
    return answer === 'ATTENDING' ? attend : `No ${attend.toLowerCase()}`;
  }

  protected badge(callUp: MyCallUp): string {
    if (callUp.response === 'PENDING') {
      return callUp.open ? 'Pendiente' : 'Plazo cerrado · Sin responder';
    }
    const answer = this.label(callUp, callUp.response);
    return callUp.open ? answer : `Plazo cerrado · ${answer}`;
  }

  protected send(callUp: MyCallUp): void {
    const answer = this.choice();
    if (answer === null || this.editingId() !== callUp.id || this.comment.invalid) {
      return;
    }
    const comment = this.comment.value.trim();
    this.saving.set(true);
    this.error.set(null);
    this.api.answerCallUp(callUp.id, answer, comment === '' ? null : comment).subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.replace(saved);
        this.editingId.set(null);
        this.notice.set(
          `Respuesta guardada: ${this.label(saved, answer).toLowerCase()} a ${this.title(saved)}.`,
        );
      },
      error: (error: unknown) => {
        this.saving.set(false);
        if (error instanceof HttpErrorResponse && error.status === 409) {
          // El plazo cerró mientras tanto: la tarjeta se cierra con el mensaje de la API
          this.replace({ ...callUp, open: false });
          this.editingId.set(null);
        }
        this.error.set({ id: callUp.id, message: this.message(error) });
      },
    });
  }

  protected cancel(): void {
    this.editingId.set(null);
    this.error.set(null);
  }

  private replace(callUp: MyCallUp): void {
    this.callUps.update((list) => list.map((one) => (one.id === callUp.id ? callUp : one)));
  }

  private message(error: unknown): string {
    if (!(error instanceof HttpErrorResponse) || error.status === 0) {
      return 'No se ha podido conectar con el servidor. Inténtalo de nuevo.';
    }
    const problem = error.error as {
      detail?: string;
      errors?: { message: string }[];
    } | null;
    return (
      problem?.errors?.[0]?.message ?? problem?.detail ?? 'No se ha podido guardar la respuesta.'
    );
  }
}
