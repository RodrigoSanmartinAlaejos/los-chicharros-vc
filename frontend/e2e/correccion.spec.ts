import { expect, loginAs, test } from './fixtures';
import { HOUR, SETS_13, SETS_31, league, match } from './liga';

/**
 * Coordinación corrige un resultado, la clasificación cambia y el administrador ve la corrección
 * en el historial con el resultado anterior y quién la hizo (H40, H43; T23).
 */
test('coordinación corrige un resultado y el administrador lo ve en el historial', async ({
  page,
  api,
  request,
}) => {
  // Un partido de hace dos horas con un 3-1 del local, puesto por la API
  const liga = await league(api, request);
  const played = await match(api, liga, new Date(Date.now() - 2 * HOUR));
  await api.put(`/matches/${played.id}/result`, {
    sets: SETS_31.map(([homePoints, awayPoints], i) => ({
      number: i + 1,
      homePoints,
      awayPoints,
    })),
  });
  const home = liga.coachTeam.name;
  const away = liga.rival.name;

  // Coordinación lo corrige en el panel: lo ganó el visitante
  await loginAs(page, 'coordinacion');
  await page.goto('/gestion/partidos');
  await page.getByLabel('Competición').selectOption({ label: liga.competition.name });
  await page.getByRole('button', { name: `Corregir ${home} - ${away}` }).click();
  const form = page.getByRole('group', { name: `Corregir resultado: ${home} - ${away}` });
  await expect(form).toContainText('ahora 3-1');
  for (const [i, [homePoints, awayPoints]] of SETS_13.entries()) {
    await form.getByLabel(`Set ${i + 1}, puntos de ${home}`).fill(String(homePoints));
    await form.getByLabel(`Set ${i + 1}, puntos de ${away}`).fill(String(awayPoints));
  }
  await expect(form.getByText('Resultado: 1-3.')).toBeVisible();
  await form.getByRole('button', { name: 'Guardar corrección' }).click();
  await expect(page.getByText('Finalizado 1-3')).toBeVisible();

  // La clasificación se recalcula: ahora el rival va primero
  await page.goto(`/clasificacion/${liga.competition.id}`);
  const first = page.locator('cv-standings-table tbody tr').first();
  await expect(first.locator('.name')).toHaveText(away);
  await expect(first.locator('.standings__points')).toHaveText('3');

  // El administrador ve en el historial del partido la corrección sobre el resultado anterior
  await loginAs(page, 'admin');
  await page.goto(`/gestion/configuracion/historial?entityId=${played.id}`);
  const rows = page.locator('tbody tr');
  await expect(rows).toHaveCount(2);
  const correction = rows.first();
  await expect(correction.locator('td[data-label="Acción"]')).toHaveText('Corregido');
  await expect(correction.locator('td[data-label="Quién"]')).toHaveText('Zaida D.');
  await expect(correction.locator('td[data-label="Antes"]')).toHaveText(
    '3-1 (25-20, 23-25, 25-18, 25-22)',
  );
  await expect(correction.locator('td[data-label="Después"]')).toHaveText(
    '1-3 (20-25, 25-23, 18-25, 22-25)',
  );
  await expect(rows.nth(1).locator('td[data-label="Acción"]')).toHaveText('Introducido');
});
