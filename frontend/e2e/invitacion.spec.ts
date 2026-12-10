import { expect, lastEmailTo, test } from './fixtures';

interface Person {
  id: number;
}
interface UserPage {
  content: { id: number; email: string }[];
}

/**
 * Invitación de punta a punta (H22, H23): el administrador crea la cuenta de una persona adulta,
 * el email llega a Mailpit y, con su enlace, la persona crea su contraseña y entra en «Mi área».
 */
test('el administrador invita, llega el email y la persona entra con su contraseña', async ({
  admin: page,
  api,
  browser,
  request,
}) => {
  const stamp = Date.now();
  const lastName = `Invitada E2E ${stamp}`;
  const email = `invitada.${stamp}@correo.example`;
  const person = await api.post<Person>('/people', {
    firstName: 'Carla',
    lastName,
    birthDate: '1990-04-12',
    imageConsent: false,
  });
  api.cleanup(`/people/${person.id}`);

  try {
    // 1. El administrador crea la cuenta y envía la invitación
    await page.goto('/gestion/usuarios');
    await page.getByRole('button', { name: '+ Nueva cuenta' }).click();
    await page.getByLabel('Persona', { exact: true }).fill(lastName);
    await page.getByRole('button', { name: new RegExp(lastName) }).click();
    await page.getByLabel('Email', { exact: true }).fill(email);
    await page.getByLabel('Socio', { exact: true }).check();
    await page.getByRole('button', { name: 'Crear e invitar' }).click();
    await expect(page.getByText(`Cuenta creada. Invitación enviada a ${email}.`)).toBeVisible();

    // 2. El email llega a Mailpit con el enlace para crear la contraseña
    const invitation = await lastEmailTo(request, email);
    expect(invitation.text).toContain('Carla');
    const token = /\/invitacion\?token=([\w-]+)/.exec(invitation.text)?.[1];
    expect(token, 'enlace de la invitación en el email').toBeTruthy();

    // 3. La persona, en su propio navegador, crea la contraseña y entra
    const own = await browser.newContext();
    const guest = await own.newPage();
    await guest.goto(`/invitacion?token=${token}`);
    await guest.getByLabel('Contraseña', { exact: true }).fill('una frase larga de prueba');
    await guest.getByLabel('Repite la contraseña').fill('una frase larga de prueba');
    await guest.getByRole('button', { name: 'Guardar y entrar' }).click();
    await expect(guest).toHaveURL('/mi-area');
    await expect(guest.getByRole('heading', { level: 1, name: 'Hola, Carla' })).toBeVisible();

    // El enlace ya no sirve otra vez
    await own.clearCookies();
    await guest.goto(`/invitacion?token=${token}`);
    await guest.getByLabel('Contraseña', { exact: true }).fill('otra frase larga de prueba');
    await guest.getByLabel('Repite la contraseña').fill('otra frase larga de prueba');
    await guest.getByRole('button', { name: 'Guardar y entrar' }).click();
    await expect(guest.getByRole('alert')).not.toBeEmpty();
    await expect(guest).toHaveURL(/\/invitacion/);
    await own.close();
  } finally {
    // Las cuentas no se borran: se desactiva para dejar la base como estaba
    const found = await api.get<UserPage>(`/admin/users?search=${encodeURIComponent(email)}`);
    for (const user of found.content) {
      await api.patch(`/admin/users/${user.id}`, { active: false });
    }
  }
});
