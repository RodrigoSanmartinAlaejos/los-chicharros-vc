import { APIRequestContext, test as base, expect } from '@playwright/test';

/**
 * Fixtures comunes de los E2E.
 *
 * `admin`: la página con la sesión del administrador ya abierta. No se reutiliza un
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
  patch<T>(path: string, data: unknown): Promise<T>;
  delete(path: string): Promise<void>;
  /** Borra `path` al acabar el test; se borran en orden inverso al registrado. */
  cleanup(path: string): void;
}

export function adminCredentials(): { email: string; password: string } {
  const email = process.env['ADMIN_EMAIL'];
  const password = process.env['ADMIN_PASSWORD'];
  if (!email || !password) {
    throw new Error('Faltan ADMIN_EMAIL y ADMIN_PASSWORD (en el .env de la raíz o en el entorno)');
  }
  return { email, password };
}

async function login(request: APIRequestContext): Promise<string> {
  const response = await request.post('/api/v1/auth/login', { data: adminCredentials() });
  expect(response.status(), 'login del administrador').toBe(200);
  return ((await response.json()) as { accessToken: string }).accessToken;
}

export const test = base.extend<
  { api: Api; admin: import('@playwright/test').Page },
  { adminToken: string }
>({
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
    await login(page.request);
    await use(page);
  },
});

export { expect };
