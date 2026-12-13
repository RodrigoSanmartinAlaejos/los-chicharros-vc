import { Component, computed, input } from '@angular/core';

/** Resultado de un partido en la racha (contrato, `FormResult`): `W` ganado, `L` perdido. */
export type FormResult = 'W' | 'L';

/**
 * Racha de un equipo (H52, wireframe 20): hasta 5 chips, «G» en verde si ganó y «P» en rojo si
 * perdió, el primero el más reciente. La letra va además del color y el conjunto tiene una
 * etiqueta para los lectores de pantalla. Sin partidos no pinta nada.
 */
@Component({
  selector: 'cv-form-streak',
  templateUrl: './form-streak.html',
  styleUrl: './form-streak.scss',
})
export class FormStreak {
  readonly form = input.required<readonly FormResult[]>();
  /** Chips más pequeños, para que la racha quepa en una columna de tabla en el móvil. */
  readonly compact = input(false);

  protected readonly label = computed(
    () =>
      'Racha, del más reciente al más antiguo: ' +
      this.form()
        .map((result) => (result === 'W' ? 'ganado' : 'perdido'))
        .join(', '),
  );
}
