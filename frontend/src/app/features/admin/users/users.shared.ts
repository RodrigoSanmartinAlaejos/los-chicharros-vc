// Lo que comparten la lista de cuentas (H22) y la ficha de una cuenta (H26).
import { AbstractControl, ValidationErrors } from '@angular/forms';
import { Role } from '../../../core/auth/roles';

/** Roles que se ponen a mano, en el orden del wireframe. `GUARDIAN` lo dan las tutelas. */
export const ASSIGNABLE_ROLES: readonly Role[] = [
  'MEMBER',
  'COACH',
  'COORDINATOR',
  'COMMUNICATIONS',
  'TREASURER',
  'ADMIN',
];

/** Al menos un rol marcado. */
export function someRole(group: AbstractControl): ValidationErrors | null {
  return Object.values(group.value as Record<string, boolean>).some(Boolean)
    ? null
    : { required: true };
}

/** Años cumplidos hoy por alguien nacido ese día (AAAA-MM-DD). */
export function ageOn(iso: string, today = new Date()): number {
  const [year, month, day] = iso.split('-').map(Number);
  const birthdayPassed =
    today.getMonth() + 1 > month || (today.getMonth() + 1 === month && today.getDate() >= day);
  return today.getFullYear() - year - (birthdayPassed ? 0 : 1);
}
