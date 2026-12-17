import { expect, loginAs, test } from './fixtures';
import { MINUTE, Named, coachTeam } from './liga';

/**
 * El entrenador pasa lista en un entrenamiento de su equipo, con una ausencia y su motivo, y la
 * lista queda guardada (H49, H50; T23). El entrenamiento es uno suelto que crea la API; la API no
 * borra entrenamientos, así que al acabar se cancela (en la CI la base se tira).
 */
test('el entrenador pasa lista en un entrenamiento con una ausencia', async ({
  page,
  api,
  request,
}) => {
  const team = await coachTeam(request);
  const venue = (await api.get<Named[]>('/venues'))[0];
  // Hoy dentro de un minuto: la lista se pasa desde el día del entrenamiento
  const session = await api.post<Named>(`/teams/${team.id}/trainings`, {
    startsAt: new Date(Date.now() + MINUTE).toISOString(),
    durationMinutes: 90,
    venueId: venue.id,
  });
  try {
    await loginAs(page, 'entrenador');
    await page.goto(`/mi-area/equipos/${team.id}/entrenamientos/${session.id}`);
    await expect(page.getByRole('heading', { level: 1, name: 'Pasar lista' })).toBeVisible();

    // Todos asistieron menos el primero de la lista, que falta con su motivo
    await page.getByRole('button', { name: 'Todos asistieron' }).click();
    const players = page.locator('.attendance__row');
    const total = await players.count();
    expect(total, 'jugadores en la plantilla').toBeGreaterThan(1);
    await players.first().getByRole('button', { name: 'Ausente' }).click();
    await players.first().getByLabel('Motivo (opcional)').fill('Examen');
    await expect(page.getByText(`${total - 1} de ${total} asistieron`)).toBeVisible();
    await page.getByRole('button', { name: 'Guardar lista' }).click();

    // Al volver a abrirla, la lista está pasada con la ausencia y su motivo
    await page.reload();
    await expect(page.getByRole('heading', { level: 1, name: 'Corregir lista' })).toBeVisible();
    await expect(page.getByText(`${total - 1} de ${total} asistieron`)).toBeVisible();
    await expect(players.first().getByLabel('Motivo (opcional)')).toHaveValue('Examen');

    // y cuenta en la asistencia del equipo
    await page.goto(`/mi-area/equipos/${team.id}`);
    await page.getByRole('tab', { name: 'Asistencia' }).click();
    await expect(page.getByLabel(/^Asistencia del equipo: \d+ %/)).toBeVisible();
  } finally {
    await api.patch(`/trainings/${session.id}`, { cancelled: true });
  }
});
