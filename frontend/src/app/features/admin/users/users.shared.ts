// Lo que comparten la lista de cuentas (H22), la ficha de una cuenta (H26) y las peticiones de
// borrado (H37).
import { AbstractControl, ValidationErrors } from '@angular/forms';
import { Role } from '../../../core/auth/roles';
import { DeletionRequest } from './users.models';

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

/** Plazo para atender una petición de borrado (RNF-20). */
export const DELETION_DEADLINE_DAYS = 30;

/** A partir de estos días, una petición pendiente se destaca (H37). */
export const DELETION_WARNING_DAYS = 25;

const DAY_MS = 24 * 60 * 60 * 1000;

/** Días enteros que lleva la petición desde que se pidió. */
export function deletionDays(request: DeletionRequest, now = new Date()): number {
  return Math.max(
    0,
    Math.floor((now.getTime() - new Date(request.requestedAt).getTime()) / DAY_MS),
  );
}

/** Si una petición pendiente lleva más de {@link DELETION_WARNING_DAYS} días. */
export function isDeletionLate(request: DeletionRequest, now = new Date()): boolean {
  return request.completedAt === null && deletionDays(request, now) > DELETION_WARNING_DAYS;
}

/** Quién la pidió: su nombre o, si la cuenta no tiene persona, su email. */
export function deletionName(request: DeletionRequest): string {
  return request.user.fullName ?? request.user.email;
}
