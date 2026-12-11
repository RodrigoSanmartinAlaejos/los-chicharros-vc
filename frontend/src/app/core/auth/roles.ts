/** Roles de una cuenta, como llegan en la claim `roles` del access token (contrato, `Role`). */
export type Role =
  'ADMIN' | 'COORDINATOR' | 'COMMUNICATIONS' | 'TREASURER' | 'COACH' | 'GUARDIAN' | 'MEMBER';

/** Nombre de cada rol en el panel, en el orden del contrato. */
export const ROLE_LABELS: Readonly<Record<Role, string>> = {
  MEMBER: 'Socio',
  GUARDIAN: 'Tutor',
  COACH: 'Entrenador',
  COORDINATOR: 'Coordinador',
  COMMUNICATIONS: 'Comunicación',
  TREASURER: 'Tesorero',
  ADMIN: 'Administrador',
};

/** Roles que entran al panel de gestión (flujo «Acceso por rol»). */
export const MANAGEMENT_ROLES: readonly Role[] = [
  'ADMIN',
  'COORDINATOR',
  'COMMUNICATIONS',
  'TREASURER',
];

/** Roles con área personal en `/mi-area`. */
export const PERSONAL_ROLES: readonly Role[] = ['COACH', 'GUARDIAN', 'MEMBER'];

export function hasManagementRole(roles: readonly Role[]): boolean {
  return roles.some((role) => MANAGEMENT_ROLES.includes(role));
}

export function hasPersonalRole(roles: readonly Role[]): boolean {
  return roles.some((role) => PERSONAL_ROLES.includes(role));
}

/** A dónde se llega al entrar sin una página pedida: el panel o «Mi área» (H27). */
export function homeFor(roles: readonly Role[]): string {
  return hasManagementRole(roles) ? '/gestion' : '/mi-area';
}

/**
 * Si una ruta interna sirve para volver tras entrar. Solo las del panel y de «Mi área»: un enlace
 * de login no puede mandar a otra web.
 */
export function isReturnUrl(url: string | null): url is string {
  return url !== null && /^\/(gestion|mi-area)(\/|\?|#|$)/.test(url);
}
