import { defineConfig, devices } from '@playwright/test';
import { existsSync } from 'node:fs';

// En local, DEMO_PASSWORD (las cuentas de demo de cada rol) y MAILPIT_URL salen del .env de la
// raíz, el mismo que usa la API. En la CI llegan como variables de entorno del job.
if (existsSync('../.env')) process.loadEnvFile('../.env');

/** E2E contra el SSR compilado y la API con la semilla de dev (guía de tests, «Extremo a extremo»). */
export default defineConfig({
  testDir: './e2e',
  fullyParallel: true,
  forbidOnly: !!process.env['CI'],
  // Un test que solo pasa al reintentar sale como «flaky» en el informe: se abre un issue
  retries: process.env['CI'] ? 1 : 0,
  reporter: process.env['CI'] ? [['github'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: process.env['E2E_BASE_URL'] ?? 'http://localhost:4000',
    locale: 'es-ES',
    timezoneId: 'Atlantic/Canary',
    trace: 'on-first-retry',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
});
