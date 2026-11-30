import { expect, test } from './fixtures';

interface News {
  id: number;
  slug: string;
}

test('una noticia publicada en el panel sale en el listado y en su página', async ({
  admin: page,
  api,
}) => {
  const title = `Victoria en casa ${Date.now()}`;

  await page.goto('/gestion/noticias/nueva');
  await page.getByLabel('Título').fill(title);
  await page.getByLabel('Resumen').fill('El sénior femenino gana 3-1 en el Pabellón del Puerto.');
  await page.getByLabel('Tipo').selectOption({ label: 'Crónica' });
  await page.getByLabel('Cuerpo (Markdown)').fill('Partidazo. **Ganamos 3-1** ante nuestra gente.');
  await page.getByRole('button', { name: 'Publicar' }).click();

  await expect(page.getByText('Publicada', { exact: true })).toBeVisible();
  const id = page.url().split('/').pop();
  expect(id).toMatch(/^\d+$/);
  api.cleanup(`/news/${id}`);

  await page.goto('/noticias');
  await page.getByRole('link', { name: title }).click();

  await expect(page.getByRole('heading', { level: 1, name: title })).toBeVisible();
  await expect(page.locator('strong', { hasText: 'Ganamos 3-1' })).toBeVisible();
  const news = await api.get<News>(`/news/${id}`);
  await expect(page).toHaveURL(`/noticias/${news.slug}`);
});
