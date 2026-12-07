import { hasManagementRole, hasPersonalRole, homeFor, isReturnUrl } from './roles';

describe('roles', () => {
  it('manda al panel a los roles de gestión y al resto a «Mi área»', () => {
    expect(homeFor(['ADMIN'])).toBe('/gestion');
    expect(homeFor(['COACH', 'COORDINATOR'])).toBe('/gestion');
    expect(homeFor(['MEMBER'])).toBe('/mi-area');
    expect(homeFor(['GUARDIAN', 'COACH'])).toBe('/mi-area');
    expect(homeFor([])).toBe('/mi-area');
  });

  it('distingue los roles de gestión de los personales', () => {
    expect(hasManagementRole(['TREASURER'])).toBe(true);
    expect(hasManagementRole(['MEMBER'])).toBe(false);
    expect(hasPersonalRole(['ADMIN'])).toBe(false);
    expect(hasPersonalRole(['ADMIN', 'COACH'])).toBe(true);
  });

  it('solo acepta volver al panel o a «Mi área»', () => {
    expect(isReturnUrl('/gestion/equipos')).toBe(true);
    expect(isReturnUrl('/mi-area')).toBe(true);
    expect(isReturnUrl('/mi-area?pestana=avisos')).toBe(true);
    expect(isReturnUrl('/gestionar')).toBe(false);
    expect(isReturnUrl('//otra-web.example/gestion')).toBe(false);
    expect(isReturnUrl('https://otra-web.example')).toBe(false);
    expect(isReturnUrl(null)).toBe(false);
  });
});
