import { Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { RELATIONSHIP_LABELS } from '../../features/admin/people/people.models';
import { categoryName } from '../../features/configuration/configuration.models';
import { Match } from '../../features/matches/matches.models';
import { formatClubDateTime } from '../club-time';
import { CallUpApi } from './call-up.api';
import { CallUpEntry, CallUpResponseValue, CallUpSheet } from './call-up.models';

const RESPONSE_LABELS: Readonly<Record<CallUpResponseValue, string>> = {
  ATTENDING: 'Asiste',
  NOT_ATTENDING: 'No asiste',
  PENDING: 'Pendiente',
};

/** Primero la plantilla por dorsal; después los de otros equipos del club. */
function byRosterThenNumber(a: CallUpEntry, b: CallUpEntry): number {
  return (
    Number(a.fromOtherTeam) - Number(b.fromOtherTeam) ||
    (a.shirtNumber ?? Number.MAX_SAFE_INTEGER) - (b.shirtNumber ?? Number.MAX_SAFE_INTEGER)
  );
}

/**
 * Las respuestas de una convocatoria (H46, wireframe 24): recuento, plazo y una fila por convocado
 * con su respuesta y su comentario. A quien falta por responder se le enseña el teléfono de su
 * tutor (si es menor) o el suyo, para avisarle. La API ya quita los teléfonos de los convocados de
 * otros equipos cuando empieza el partido (RNF-50); aquí solo se muestran si llegan.
 */
@Component({
  selector: 'cv-call-up-responses',
  templateUrl: './call-up-responses.html',
  styleUrl: './call-up-responses.scss',
})
export class CallUpResponses implements OnInit {
  private readonly api = inject(CallUpApi);

  readonly match = input.required<Match>();
  /** Equipo del club cuya convocatoria se mira. */
  readonly teamId = input.required<number>();
  /** Pide abrir el formulario de convocatoria (para convocar o cambiarla). */
  readonly changeRequested = output<void>();

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly sheet = signal<CallUpSheet | null>(null);

  /** La convocatoria es de este equipo y tiene convocados. */
  protected readonly convened = computed(() => {
    const sheet = this.sheet();
    return sheet !== null && sheet.team?.id === this.teamId() && sheet.entries.length > 0;
  });
  protected readonly rows = computed(() =>
    this.convened() ? [...this.sheet()!.entries].sort(byRosterThenNumber) : [],
  );

  /** Hay convocados de otros equipos: solo entonces se avisa de que su teléfono caduca (RNF-50). */
  protected readonly hasOtherTeams = computed(() => this.rows().some((row) => row.fromOtherTeam));

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.status.set('loading');
    this.api.sheet(this.match().id).subscribe({
      next: (sheet) => {
        this.sheet.set(sheet);
        this.status.set('ready');
      },
      error: () => this.status.set('error'),
    });
  }

  protected responseLabel(value: CallUpResponseValue): string {
    return RESPONSE_LABELS[value];
  }

  protected deadline(): string | null {
    const respondBy = this.sheet()?.respondBy;
    return respondBy ? formatClubDateTime(respondBy) : null;
  }

  protected teamLabel(entry: CallUpEntry): string | null {
    return entry.originTeam ? categoryName(entry.originTeam.category) : null;
  }

  protected relationship(value: keyof typeof RELATIONSHIP_LABELS): string {
    return RELATIONSHIP_LABELS[value];
  }

  /** Teléfonos para avisar a quien no ha respondido: de sus tutores si es menor, o el suyo. */
  protected contacts(entry: CallUpEntry): { label: string; phone: string }[] {
    if (entry.response !== 'PENDING') {
      return [];
    }
    if (entry.guardians.length > 0) {
      return entry.guardians
        .filter((guardian) => guardian.phone)
        .map((guardian) => ({
          label: `Tutor: ${guardian.fullName}`,
          phone: guardian.phone!,
        }));
    }
    return entry.person.phone ? [{ label: 'Teléfono', phone: entry.person.phone }] : [];
  }
}
