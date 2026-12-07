import { Role } from '../auth/roles';

/** Un enlace del menú principal de la web pública. */
export interface NavItem {
  readonly path: string;
  readonly label: string;
}

/** Menú principal, en el orden de los wireframes (docs/02-requisitos/wireframes.md). */
export const MAIN_NAV: readonly NavItem[] = [
  { path: '/noticias', label: 'Noticias' },
  { path: '/equipos', label: 'Equipos' },
  { path: '/calendario', label: 'Calendario' },
  { path: '/clasificacion', label: 'Clasificación' },
  { path: '/club', label: 'Club' },
];

/** Enlaces legales del pie (H08). */
export const LEGAL_NAV: readonly NavItem[] = [
  { path: '/privacidad', label: 'Privacidad' },
  { path: '/aviso-legal', label: 'Aviso legal' },
  { path: '/cookies', label: 'Cookies' },
];

/** Una sección del panel de gestión y los roles que la ven en el menú. */
export interface AdminNavItem extends NavItem {
  readonly roles: readonly Role[];
}

/**
 * Menú lateral del panel de gestión. Cada historia añade su sección al crear su pantalla (orden de
 * los wireframes: noticias, equipos, personas, competiciones, partidos, clasificaciones, usuarios,
 * configuración). Hasta H28 todas son solo del administrador, como en la API; «Usuarios» lo será
 * siempre (H22).
 */
export const ADMIN_NAV: readonly AdminNavItem[] = [
  { path: '/gestion/noticias', label: 'Noticias', roles: ['ADMIN'] },
  { path: '/gestion/equipos', label: 'Equipos', roles: ['ADMIN'] },
  { path: '/gestion/personas', label: 'Personas', roles: ['ADMIN'] },
  { path: '/gestion/competiciones', label: 'Competiciones', roles: ['ADMIN'] },
  { path: '/gestion/partidos', label: 'Partidos', roles: ['ADMIN'] },
  { path: '/gestion/usuarios', label: 'Usuarios', roles: ['ADMIN'] },
  { path: '/gestion/configuracion', label: 'Configuración', roles: ['ADMIN'] },
];

/** Secciones del panel que permiten esos roles, en el orden del menú. */
export function adminNavFor(roles: readonly Role[]): AdminNavItem[] {
  return ADMIN_NAV.filter((item) => item.roles.some((role) => roles.includes(role)));
}
