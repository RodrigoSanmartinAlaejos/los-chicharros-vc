import { DemoAccount, demoCredentials, expect, test } from './fixtures';

/**
 * Cada rol entra con su cuenta de demo y llega a su área, ve solo sus secciones y, si escribe la
 * ruta de otra, ve que no tiene acceso (T21, criterio de salida de la fase 2).
 */
interface RoleCase {
  account: DemoAccount;
  /** Adónde llega al entrar. */
  home: string;
  /** Menú del panel o pestañas de «Mi área» que ve, en orden. */
  sections: string[];
  /** Lo que no ve en ese menú. */
  hidden: string[];
  /** Ruta de otro rol y lo que se ve al abrirla. */
  foreign: { path: string; text: string | RegExp };
}

const PANEL = 'Menú de gestión';
const MY_AREA = 'Secciones de Mi área';
const NO_ACCESS = 'No tienes acceso a esta sección';

const CASES: RoleCase[] = [
  {
    account: 'socio',
    home: '/mi-area',
    sections: ['Inicio', 'Avisos', 'Perfil'],
    hidden: ['Mis menores', 'Mis equipos'],
    foreign: { path: '/mi-area/menores', text: 'Esta sección es para madres, padres y tutores' },
  },
  {
    account: 'tutor',
    home: '/mi-area',
    sections: ['Inicio', 'Avisos', 'Mis menores', 'Perfil'],
    hidden: ['Mis equipos'],
    foreign: { path: '/mi-area/equipos', text: 'Esta temporada no entrenas ningún equipo' },
  },
  {
    account: 'entrenador',
    home: '/mi-area',
    sections: ['Inicio', 'Avisos', 'Mis equipos', 'Perfil'],
    hidden: ['Mis menores'],
    foreign: { path: '/mi-area/menores', text: 'Esta sección es para madres, padres y tutores' },
  },
  {
    account: 'coordinacion',
    home: '/gestion/avisos',
    sections: ['Avisos', 'Equipos', 'Personas', 'Competiciones', 'Partidos'],
    hidden: ['Noticias', 'Usuarios', 'Configuración'],
    foreign: { path: '/gestion/usuarios', text: NO_ACCESS },
  },
  {
    account: 'comunicacion',
    home: '/gestion/noticias',
    sections: ['Noticias', 'Avisos'],
    hidden: ['Equipos', 'Personas', 'Usuarios'],
    foreign: { path: '/gestion/equipos', text: NO_ACCESS },
  },
  {
    account: 'admin',
    home: '/gestion/noticias',
    sections: [
      'Noticias',
      'Avisos',
      'Equipos',
      'Personas',
      'Competiciones',
      'Partidos',
      'Usuarios',
      'Configuración',
    ],
    hidden: [],
    // El administrador lo ve todo en el panel: su ruta ajena es la de los tutores
    foreign: { path: '/mi-area/menores', text: 'Esta sección es para madres, padres y tutores' },
  },
];

for (const role of CASES) {
  test(`${role.account}: entra, llega a su área y solo ve lo suyo`, async ({ page }) => {
    const { email, password } = demoCredentials(role.account);

    await page.goto('/login');
    await page.getByLabel('Email').fill(email);
    await page.getByLabel('Contraseña').fill(password);
    await page.getByRole('button', { name: 'Entrar' }).click();
    await expect(page).toHaveURL(role.home);

    const menu = page.getByRole('navigation', {
      name: role.home.startsWith('/gestion') ? PANEL : MY_AREA,
    });
    for (const section of role.sections) {
      await expect(menu.getByRole('link', { name: section, exact: true })).toBeVisible();
    }
    for (const section of role.hidden) {
      await expect(menu.getByRole('link', { name: section, exact: true })).toHaveCount(0);
    }

    await page.goto(role.foreign.path);
    await expect(page.getByText(role.foreign.text)).toBeVisible();
  });
}

test('las cuentas sin rol de gestión vuelven a «Mi área» si abren el panel', async ({ page }) => {
  const { email, password } = demoCredentials('socio');
  await page.goto('/login');
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Contraseña').fill(password);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).toHaveURL('/mi-area');

  await page.goto('/gestion/noticias');
  await expect(page).toHaveURL('/mi-area');
  await expect(page.getByRole('heading', { level: 1, name: 'Hola, Lucas' })).toBeVisible();
});
