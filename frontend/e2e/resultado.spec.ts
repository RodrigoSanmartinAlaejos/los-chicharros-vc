import { expect, test } from './fixtures';

interface Named {
  id: number;
  name: string;
}
interface Season extends Named {
  active: boolean;
}
interface Team extends Named {
  category: Named;
}

/** Hoy en Canarias, `AAAA-MM-DD` (las jornadas van por días del club). */
function clubToday(): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Atlantic/Canary' }).format(new Date());
}

test('el resultado set a set puesto en el panel sale en su jornada y en la clasificación', async ({
  admin: page,
  api,
}) => {
  // Una competición nueva de la temporada activa, con una jornada y un partido de hace una hora,
  // entre dos equipos de la semilla de la misma categoría
  const season = (await api.get<Season[]>('/seasons')).find((s) => s.active);
  expect(season, 'temporada activa en la semilla').toBeDefined();
  const teams = await api.get<Team[]>(`/teams?seasonId=${season!.id}`);
  const home = teams[0];
  const away = teams.find((t) => t.category.id === home.category.id && t.id !== home.id);
  expect(away, 'dos equipos de la misma categoría').toBeDefined();

  const name = `Liga E2E ${Date.now()}`;
  const competition = await api.post<Named>('/competitions', {
    seasonId: season!.id,
    categoryId: home.category.id,
    name,
  });
  api.cleanup(`/competitions/${competition.id}`);
  const matchday = await api.post<Named>('/matchdays', {
    competitionId: competition.id,
    number: 1,
    scheduledDate: clubToday(),
  });
  const match = await api.post<Named>('/matches', {
    matchdayId: matchday.id,
    homeTeamId: home.id,
    awayTeamId: away!.id,
    startsAt: new Date(Date.now() - 60 * 60 * 1000).toISOString(),
  });
  api.cleanup(`/matches/${match.id}`);

  await page.goto('/gestion/partidos');
  await page.getByLabel('Competición').selectOption({ label: name });
  await page.getByRole('button', { name: /^Resultado/ }).click();
  // Set a set (H38): 25-20, 23-25, 25-18 y 25-22
  const sets = [
    [25, 20],
    [23, 25],
    [25, 18],
    [25, 22],
  ];
  for (const [i, [homePoints, awayPoints]] of sets.entries()) {
    await page.getByLabel(`Set ${i + 1}, puntos de ${home.name}`).fill(String(homePoints));
    await page.getByLabel(`Set ${i + 1}, puntos de ${away!.name}`).fill(String(awayPoints));
  }
  await expect(page.getByText('Resultado: 3-1.')).toBeVisible();
  await page.getByRole('button', { name: 'Guardar resultado' }).click();
  await expect(page.getByText('Finalizado 3-1')).toBeVisible();
  await expect(page.getByText('25-20, 23-25, 25-18, 25-22')).toBeVisible();

  await page.goto(`/clasificacion/${competition.id}`);
  await expect(page.getByRole('heading', { level: 2, name: 'Jornada 1' })).toBeVisible();
  const result = page.getByRole('listitem').filter({ hasText: home.name });
  await expect(result).toContainText(away!.name);
  await expect(result).toContainText('Resultado: 3 1');

  // La tabla se ha calculado sola con el resultado (H39): el local, primero con 3 puntos
  const first = page.locator('cv-standings-table tbody tr').first();
  await expect(first.locator('.name')).toHaveText(home.name);
  await expect(first.locator('.standings__points')).toHaveText('3');
});
