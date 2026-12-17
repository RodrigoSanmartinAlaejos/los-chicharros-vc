import { APIRequestContext, Page, test as base, expect } from '@playwright/test';

/**
 * Fixtures comunes de los E2E.
 *
 * `admin`: la página con la sesión del administrador de demo ya abierta. No se reutiliza un
 * `storageState` guardado: el refresh token rota en cada renovación y, si dos tests usaran la
 * misma cookie, el segundo la presentaría ya usada y la API cerraría todas las sesiones
 * (detección de reutilización, H10). Cada test hace su propio login por la API, que es una
 * sola petición.
 *
 * `api`: llamadas a la API como administrador, para preparar y limpiar los datos de cada test.
 * Lo que se registra con `cleanup` se borra al acabar, aunque el test falle.
 */
export interface Api {
  get<T>(path: string): Promise<T>;
  post<T>(path: string, data: unknown): Promise<T>;
  put<T>(path: string, data: unknown): Promise<T>;
  patch<T>(path: string, data: unknown): Promise<T>;
  delete(path: string): Promise<void>;
  /** Borra `path` al acabar el test; se borran en orden inverso al registrado. */
  cleanup(path: string): void;
}

/**
 * Credenciales del administrador de los E2E: la cuenta de demo `admin@demo.loschicharros.test`.
 * No se usa la de `ADMIN_EMAIL`: en una base nueva con el perfil `dev`, la semilla de demo crea
 * antes un administrador y `AdminBootstrap` ya no crea el de `ADMIN_EMAIL` (T21).
 */
export function adminCredentials(): { email: string; password: string } {
  return demoCredentials('admin');
}

/** Cuentas de demo de cada rol (T18): `<cuenta>@demo.loschicharros.test`, solo en dev y staging. */
export type DemoAccount =
  'socio' | 'tutor' | 'entrenador' | 'coordinacion' | 'comunicacion' | 'tesoreria' | 'admin';

/** Email y contraseña de una cuenta de demo; la contraseña es la de `DEMO_PASSWORD`. */
export function demoCredentials(account: DemoAccount): { email: string; password: string } {
  const password = process.env['DEMO_PASSWORD'];
  if (!password) {
    throw new Error('Falta DEMO_PASSWORD (en el .env de la raíz o en el entorno)');
  }
  return { email: `${account}@demo.loschicharros.test`, password };
}

/** Un email recibido en Mailpit, con su texto plano. */
export interface Email {
  subject: string;
  text: string;
}

/**
 * El último email que ha llegado a Mailpit para esa dirección (API de Mailpit, `MAILPIT_URL`, por
 * defecto `http://localhost:8025`). Lo espera hasta 15 segundos, porque el envío es asíncrono.
 */
export async function lastEmailTo(request: APIRequestContext, to: string): Promise<Email> {
  const mailpit = process.env['MAILPIT_URL'] ?? 'http://localhost:8025';
  let id: string | undefined;
  await expect
    .poll(
      async () => {
        const response = await request.get(`${mailpit}/api/v1/search`, {
          params: { query: `to:"${to}"`, limit: 1 },
        });
        expect(response.ok(), 'Mailpit responde').toBe(true);
        const found = (await response.json()) as { messages: { ID: string }[] };
        id = found.messages[0]?.ID;
        return id;
      },
      { message: `email para ${to} en Mailpit`, timeout: 15_000 },
    )
    .toBeTruthy();
  const message = await request.get(`${mailpit}/api/v1/message/${id}`);
  const body = (await message.json()) as { Subject: string; Text: string };
  return { subject: body.Subject, text: body.Text };
}

async function login(request: APIRequestContext, account: DemoAccount = 'admin'): Promise<string> {
  const response = await request.post('/api/v1/auth/login', { data: demoCredentials(account) });
  expect(response.status(), `login de ${account}`).toBe(200);
  return ((await response.json()) as { accessToken: string }).accessToken;
}

/**
 * Abre la sesión de una cuenta de demo en la página (T23): con `page.request` la cookie queda en el
 * contexto de la página. Si la página ya tenía otra sesión, la sustituye.
 */
export async function loginAs(page: Page, account: DemoAccount): Promise<void> {
  await page.context().clearCookies();
  await login(page.request, account);
}

export const test = base.extend<{ api: Api; admin: Page }, { adminToken: string }>({
  // Un login por worker para la API (el access token dura 15 minutos): así se gastan pocas de las
  // 20 peticiones por minuto que admite `/auth/**` por IP
  adminToken: [
    async ({ playwright }, use, workerInfo) => {
      const request = await playwright.request.newContext({
        baseURL: workerInfo.project.use.baseURL,
      });
      await use(await login(request));
      await request.dispose();
    },
    { scope: 'worker' },
  ],

  api: async ({ playwright, baseURL, adminToken }, use) => {
    const request = await playwright.request.newContext({
      baseURL,
      extraHTTPHeaders: { Authorization: `Bearer ${adminToken}` },
    });

    async function send<T>(method: string, path: string, data?: unknown): Promise<T> {
      const response = await request.fetch(`/api/v1${path}`, { method, data });
      expect(response.ok(), `${method} ${path}: ${await response.text()}`).toBe(true);
      return (response.status() === 204 ? undefined : await response.json()) as T;
    }
    const toDelete: string[] = [];

    await use({
      get: (path) => send('GET', path),
      post: (path, data) => send('POST', path, data),
      put: (path, data) => send('PUT', path, data),
      patch: (path, data) => send('PATCH', path, data),
      delete: (path) => send('DELETE', path),
      cleanup: (path) => void toDelete.push(path),
    });

    for (const path of toDelete.reverse()) {
      const response = await request.delete(`/api/v1${path}`);
      if (!response.ok() && response.status() !== 404) {
        console.warn(`No se ha podido borrar ${path}: ${response.status()}`);
      }
    }
    await request.dispose();
  },

  admin: async ({ page }, use) => {
    // Con `page.request` la cookie de la sesión queda en el contexto de la página
    await loginAs(page, 'admin');
    await use(page);
  },
});

export { expect };
