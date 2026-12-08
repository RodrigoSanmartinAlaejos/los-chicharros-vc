import { AbstractControl, ValidationErrors } from '@angular/forms';

/** Formato del teléfono del contrato (`Phone`): prefijo `+` si se quiere y 9 a 19 cifras o espacios. */
const PHONE = /^\+?[0-9 ]{9,19}$/;

/** Mensaje de un teléfono mal escrito, el mismo que da la API. */
export const PHONE_ERROR = 'Escribe el teléfono con sus cifras, por ejemplo 612 345 678';

/** Teléfono opcional: vacío vale; si no, el formato del contrato (error `phone`). */
export function phoneValidator(control: AbstractControl<string>): ValidationErrors | null {
  const value = (control.value ?? '').trim();
  return value === '' || PHONE.test(value) ? null : { phone: true };
}

/** Lo que se manda a la API: sin espacios alrededor y `null` si está vacío. */
export function phoneOrNull(value: string): string | null {
  return value.trim() || null;
}
