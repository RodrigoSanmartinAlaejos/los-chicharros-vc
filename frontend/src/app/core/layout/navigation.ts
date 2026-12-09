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
 * Menú lateral del panel de gestión, con los roles de cada sección (matriz de permisos, H28): los
 * mismos que pide la API (`x-roles` del contrato). Orden de los wireframes: noticias, equipos,
 * personas, competiciones, partidos, usuarios y configuración. El tesorero aún no tiene ninguna.
 */
export const ADMIN_NAV: readonly AdminNavItem[] = [
  { path: '/gestion/noticias', label: 'Noticias', roles: ['COMMUNICATIONS', 'ADMIN'] },
  {
    path: '/gestion/avisos',
    label: 'Avisos',
    roles: ['COORDINATOR', 'COMMUNICATIONS', 'TREASURER', 'ADMIN'],
  },
  { path: '/gestion/equipos', label: 'Equipos', roles: ['COORDINATOR', 'ADMIN'] },
  { path: '/gestion/personas', label: 'Personas', roles: ['COORDINATOR', 'ADMIN'] },
  { path: '/gestion/competiciones', label: 'Competiciones', roles: ['COORDINATOR', 'ADMIN'] },
  { path: '/gestion/partidos', label: 'Partidos', roles: ['COORDINATOR', 'ADMIN'] },
  { path: '/gestion/usuarios', label: 'Usuarios', roles: ['ADMIN'] },
  { path: '/gestion/configuracion', label: 'Configuración', roles: ['ADMIN'] },
];

/**
 * Pantallas del panel que piden menos roles que su sección: la clasificación a mano está dentro de
 * «Competiciones», pero solo la edita el administrador (`PUT /competitions/{id}/standings`).
 */
const ADMIN_ONLY_PAGES: readonly RegExp[] = [/^\/gestion\/competiciones\/[^/]+\/clasificacion/];

/** Secciones del panel que permiten esos roles, en el orden del menú. */
export function adminNavFor(roles: readonly Role[]): AdminNavItem[] {
  return ADMIN_NAV.filter((item) => item.roles.some((role) => roles.includes(role)));
}

/**
 * Roles que pide una URL del panel, o `null` si vale cualquier rol de gestión (el inicio y la
 * página de «sin acceso»). Una sección cubre también sus subrutas: `/gestion/usuarios/7` pide lo
 * mismo que `/gestion/usuarios`.
 */
export function rolesForAdminUrl(url: string): readonly Role[] | null {
  const path = url.split(/[?#]/)[0];
  if (ADMIN_ONLY_PAGES.some((page) => page.test(path))) {
    return ['ADMIN'];
  }
  const section = ADMIN_NAV.find((item) => path === item.path || path.startsWith(item.path + '/'));
  return section?.roles ?? null;
}
