import { adminNavFor, rolesForAdminUrl } from './navigation';

describe('navigation', () => {
  it('da a cada rol de gestión sus secciones (matriz de permisos)', () => {
    expect(adminNavFor(['COMMUNICATIONS']).map((item) => item.label)).toEqual(['Noticias']);
    expect(adminNavFor(['COORDINATOR']).map((item) => item.label)).toEqual([
      'Equipos',
      'Personas',
      'Competiciones',
      'Partidos',
    ]);
    expect(adminNavFor(['TREASURER'])).toEqual([]);
    expect(adminNavFor(['COORDINATOR', 'COMMUNICATIONS'])).toHaveLength(5);
  });

  it('dice qué roles pide cada URL del panel', () => {
    expect(rolesForAdminUrl('/gestion/usuarios/7?x=1')).toEqual(['ADMIN']);
    expect(rolesForAdminUrl('/gestion/competiciones')).toEqual(['COORDINATOR', 'ADMIN']);
    expect(rolesForAdminUrl('/gestion/competiciones/3/clasificacion')).toEqual(['ADMIN']);
    expect(rolesForAdminUrl('/gestion/noticias/nueva')).toEqual(['COMMUNICATIONS', 'ADMIN']);
    expect(rolesForAdminUrl('/gestion/inicio')).toBeNull();
    expect(rolesForAdminUrl('/gestion/sin-acceso')).toBeNull();
    // Un prefijo que no es la sección entera no cuenta
    expect(rolesForAdminUrl('/gestion/equiposx')).toBeNull();
  });
});
