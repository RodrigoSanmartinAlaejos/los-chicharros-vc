import { expect, test } from './fixtures';

// Sin JavaScript solo se ve lo que manda el servidor: comprueba que las páginas llegan renderizadas
test.use({ javaScriptEnabled: false });

test('la portada y las noticias llegan renderizados desde el servidor', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('link', { name: 'Noticias' }).first()).toBeVisible();
  await expect(page.locator('main h1, main h2').first()).toBeVisible();

  const response = await page.goto('/noticias');
  expect(response?.status()).toBe(200);
  await expect(page.getByRole('heading', { level: 1, name: 'Noticias' })).toBeVisible();
  await expect(page.locator('article').first()).toBeVisible();
});

test('una página que no existe responde 404 desde el servidor', async ({ page }) => {
  const response = await page.goto('/esta-pagina-no-existe');
  expect(response?.status()).toBe(404);
});
