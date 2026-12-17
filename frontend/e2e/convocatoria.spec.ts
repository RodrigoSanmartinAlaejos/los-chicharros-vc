import { expect, loginAs, test } from './fixtures';
import { DAY, league, match } from './liga';

/**
 * El entrenador convoca a su plantilla y a una jugadora de otro equipo del club y su tutor responde por ella; el
 * entrenador ve la respuesta (H44, H45, H46; T23). Atteneri, la hija juvenil del tutor de demo,
 * juega en otro equipo: desde la fase 3 se puede convocar a jugadores de otros equipos del club.
 */
test('el entrenador convoca, el tutor responde por su menor y el entrenador lo ve', async ({
  page,
  api,
  request,
}) => {
  // Un partido de su equipo dentro de una semana, en una liga nueva
  const liga = await league(api, request);
  await match(api, liga, new Date(Date.now() + 7 * DAY));
  const title = `${liga.coachTeam.name} - ${liga.rival.name}`;
  const teamPage = `/mi-area/equipos/${liga.coachTeam.id}`;

  // El entrenador convoca a Atteneri, buscándola en los otros equipos del club
  await loginAs(page, 'entrenador');
  await page.goto(teamPage);
  await page.getByRole('tab', { name: 'Partidos' }).click();
  await page.getByRole('button', { name: `Convocatoria ${title}` }).click();
  await page.getByLabel('Buscar en otros equipos del club').fill('Atteneri');
  await page.getByRole('button', { name: 'Añadir Atteneri G.' }).click();
  // La plantilla viene marcada: se convoca a toda y a Atteneri
  await page.getByRole('button', { name: /^Convocar a \d+ / }).click();
  await expect(page.getByRole('button', { name: `Respuestas ${title}` })).toBeVisible();

  // El tutor la ve en «Convocatorias» y responde por ella con un comentario
  await loginAs(page, 'tutor');
  await page.goto('/mi-area/convocatorias');
  const card = page.getByRole('group', { name: new RegExp(liga.rival.name) });
  await card.getByRole('button', { name: 'Asiste', exact: true }).click();
  await page.getByLabel('Comentario (opcional)').fill('Llega con el tiempo justo');
  await page.getByRole('button', { name: 'Enviar respuesta' }).click();
  await expect(page.getByRole('status')).toContainText('Respuesta guardada: asiste');

  // El entrenador ve la respuesta y el comentario
  await loginAs(page, 'entrenador');
  await page.goto(teamPage);
  await page.getByRole('tab', { name: 'Partidos' }).click();
  await page.getByRole('button', { name: `Respuestas ${title}` }).click();
  const counts = page.getByRole('list', { name: 'Recuento de respuestas' });
  await expect(counts).toContainText('Asisten 1');
  const atteneri = page.locator('.responses__row').filter({ hasText: 'Atteneri García Díaz' });
  await expect(atteneri).toContainText('De Juvenil femenina');
  await expect(atteneri).toContainText('Llega con el tiempo justo');
  await expect(atteneri).toContainText('Asiste');
});
