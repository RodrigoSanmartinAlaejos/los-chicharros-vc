import { adminNavFor, rolesForAdminUrl } from './navigation';

describe('navigation', () => {
  it('da a cada rol de gestión sus secciones (matriz de permisos)', () => {
    expect(adminNavFor(['COMMUNICATIONS']).map((item) => item.label)).toEqual([
      'Noticias',
      'Avisos',
    ]);
    expect(adminNavFor(['COORDINATOR']).map((item) => item.label)).toEqual([
      'Avisos',
      'Equipos',
      'Personas',
      'Competiciones',
      'Partidos',
    ]);
    expect(adminNavFor(['TREASURER']).map((item) => item.label)).toEqual(['Avisos']);
    expect(adminNavFor(['COORDINATOR', 'COMMUNICATIONS'])).toHaveLength(6);
  });

  it('dice qué roles pide cada URL del panel', () => {
    expect(rolesForAdminUrl('/gestion/usuarios/7?x=1')).toEqual(['ADMIN']);
    expect(rolesForAdminUrl('/gestion/competiciones')).toEqual(['COORDINATOR', 'ADMIN']);
    // Desde H39 la clasificación solo se lee: la ve quien ve Competiciones
    expect(rolesForAdminUrl('/gestion/competiciones/3/clasificacion')).toEqual([
      'COORDINATOR',
      'ADMIN',
    ]);
    expect(rolesForAdminUrl('/gestion/noticias/nueva')).toEqual(['COMMUNICATIONS', 'ADMIN']);
    expect(rolesForAdminUrl('/gestion/avisos')).toEqual([
      'COORDINATOR',
      'COMMUNICATIONS',
      'TREASURER',
      'ADMIN',
    ]);
    expect(rolesForAdminUrl('/gestion/inicio')).toBeNull();
    expect(rolesForAdminUrl('/gestion/sin-acceso')).toBeNull();
    // Un prefijo que no es la sección entera no cuenta
    expect(rolesForAdminUrl('/gestion/equiposx')).toBeNull();
  });
});
