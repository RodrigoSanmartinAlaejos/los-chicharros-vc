import {
  AbstractControl,
  NonNullableFormBuilder,
  ValidationErrors,
  Validators,
} from '@angular/forms';

/** Longitud de la contraseña (RNF-39). */
export const PASSWORD_MIN = 12;
export const PASSWORD_MAX = 128;

/** Las dos contraseñas coinciden. */
function samePasswords(group: AbstractControl): ValidationErrors | null {
  const { password, repeat } = group.value as { password: string; repeat: string };
  return repeat && password !== repeat ? { mismatch: true } : null;
}

/**
 * Formulario de contraseña nueva escrita dos veces, común a la invitación (H23) y a la recuperación
 * (H24).
 */
export function newPasswordForm(fb: NonNullableFormBuilder) {
  return fb.group(
    {
      password: [
        '',
        [
          Validators.required,
          Validators.minLength(PASSWORD_MIN),
          Validators.maxLength(PASSWORD_MAX),
        ],
      ],
      repeat: ['', Validators.required],
    },
    { validators: samePasswords },
  );
}

/** El error que se enseña junto a cada campo, o `null`. */
export function newPasswordError(
  form: ReturnType<typeof newPasswordForm>,
  name: 'password' | 'repeat',
): string | null {
  const control = form.controls[name];
  if (!control.touched) {
    return null;
  }
  const errors = control.errors;
  if (errors?.['server']) {
    return errors['server'] as string;
  }
  if (name === 'repeat') {
    if (errors?.['required']) {
      return 'Repite la contraseña';
    }
    return form.errors?.['mismatch'] ? 'Las dos contraseñas no coinciden' : null;
  }
  if (errors?.['required']) {
    return 'Escribe una contraseña';
  }
  if (errors?.['minlength']) {
    return `Tiene que tener ${PASSWORD_MIN} caracteres o más`;
  }
  return errors?.['maxlength'] ? `Como máximo ${PASSWORD_MAX} caracteres` : null;
}

/** Campo del 400 de la API: `token` (el enlace no sirve) o `password`, con su mensaje. */
export function apiViolations(error: unknown): { field: string; message: string }[] {
  const body = (error as { error?: { errors?: { field: string; message: string }[] } }).error;
  return body?.errors ?? [];
}
