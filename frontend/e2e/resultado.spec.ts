import { expect, loginAs, test } from './fixtures';
import { HOUR, SETS_31, league, match } from './liga';

/**
 * Criterio de salida de la fase 3 (T23): el entrenador pone el resultado set a set de un partido de
 * su equipo en «Mis equipos» y la clasificación pública se calcula sola (H38, H39).
 */
test('el entrenador pone el resultado set a set y la clasificación cambia sola', async ({
  page,
  api,
  request,
}) => {
  // Un partido de su equipo que empezó hace una hora, en una liga nueva
  const liga = await league(api, request);
  await match(api, liga, new Date(Date.now() - HOUR));
  const home = liga.coachTeam.name;
  const away = liga.rival.name;

  await loginAs(page, 'entrenador');
  await page.goto(`/mi-area/equipos/${liga.coachTeam.id}`);
  await page.getByRole('tab', { name: 'Partidos' }).click();
  await page.getByRole('button', { name: `Introducir resultado ${home} - ${away}` }).click();
  for (const [i, [homePoints, awayPoints]] of SETS_31.entries()) {
    await page.getByLabel(`Set ${i + 1}, puntos de ${home}`).fill(String(homePoints));
    await page.getByLabel(`Set ${i + 1}, puntos de ${away}`).fill(String(awayPoints));
  }
  await expect(page.getByText('Resultado: 3-1.')).toBeVisible();
  const saved = page.waitForResponse(
    (response) => response.url().endsWith('/result') && response.request().method() === 'PUT',
  );
  await page.getByRole('button', { name: 'Guardar resultado' }).click();
  expect((await saved).ok(), 'resultado guardado').toBe(true);

  // Sale de «Pendientes de resultado» y pasa a «Últimos resultados»
  await expect(page.getByRole('heading', { level: 2, name: 'Últimos resultados' })).toBeVisible();
  await expect(
    page.getByRole('button', { name: `Introducir resultado ${home} - ${away}` }),
  ).toHaveCount(0);

  // La clasificación pública se ha calculado sola: su equipo, primero con 3 puntos
  await page.goto(`/clasificacion/${liga.competition.id}`);
  await expect(page.getByRole('heading', { level: 2, name: 'Jornada 1' })).toBeVisible();
  const first = page.locator('cv-standings-table tbody tr').first();
  await expect(first.locator('.name')).toHaveText(home);
  await expect(first.locator('.standings__points')).toHaveText('3');
  const second = page.locator('cv-standings-table tbody tr').nth(1);
  await expect(second.locator('.name')).toHaveText(away);
  await expect(second.locator('.standings__points')).toHaveText('0');
});
