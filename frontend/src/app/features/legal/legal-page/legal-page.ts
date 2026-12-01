import { Component, computed, input } from '@angular/core';
import { formatClubDateLong } from '../../../shared/club-time';

/**
 * Plantilla común de las páginas legales (H08): título, fecha de última actualización y el texto
 * que cada página pone dentro, con los estilos de `.prose`.
 */
@Component({
  selector: 'cv-legal-page',
  templateUrl: './legal-page.html',
  styleUrl: './legal-page.scss',
})
export class LegalPage {
  readonly heading = input.required<string>();
  /** Día de la última actualización, `AAAA-MM-DD`. */
  readonly updated = input.required<string>();

  protected readonly updatedText = computed(() =>
    formatClubDateLong(`${this.updated()}T12:00:00Z`),
  );
}
