import { adminCredentials, expect, test } from './fixtures';

test('el administrador entra en el panel, lo ve y sale', async ({ page }) => {
  const { email, password } = adminCredentials();

  // Una página del panel sin sesión lleva al login y, al entrar, vuelve a ella
  await page.goto('/gestion/noticias');
  await expect(page).toHaveURL(/\/login\?redirect=/);

  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Contraseña').fill(password);
  await page.getByRole('button', { name: 'Entrar' }).click();

  await expect(page).toHaveURL('/gestion/noticias');
  await expect(page.getByRole('heading', { level: 1, name: 'Noticias' })).toBeVisible();
  await expect(page.getByText(email)).toBeVisible();

  await page.getByRole('button', { name: 'Cerrar sesión' }).click();
  await expect(page).toHaveURL('/');

  // Sin sesión, el panel vuelve a pedir el login
  await page.goto('/gestion/noticias');
  await expect(page).toHaveURL(/\/login\?redirect=/);
  await expect(page.getByRole('heading', { level: 1, name: 'Entrar' })).toBeVisible();
});

test('con una contraseña mala no entra y lo dice', async ({ page }) => {
  await page.goto('/login');
  await page.getByLabel('Email').fill(adminCredentials().email);
  await page.getByLabel('Contraseña').fill('no-es-la-contrasena');
  await page.getByRole('button', { name: 'Entrar' }).click();

  await expect(page.getByRole('alert').filter({ hasText: 'incorrectos' })).toBeVisible();
  await expect(page).toHaveURL('/login');
});
