import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { authGuard, managementGuard, sectionGuard } from './core/auth/auth.guard';
import { AuthService } from './core/auth/auth.service';
import { adminNavFor } from './core/layout/navigation';

/**
 * Rutas de la web, todas con carga diferida (reglas técnicas, regla 7 de Angular). Hay dos zonas,
 * cada una con su layout: el panel de gestión (`/gestion`, con su `/login`) y la web pública, que
 * también enmarca «Mi área» (`/mi-area`).
 */
export const routes: Routes = [
  {
    path: 'login',
    title: 'Iniciar sesión',
    loadComponent: () => import('./features/login/login').then((m) => m.Login),
  },
  {
    path: 'recuperar-contrasena',
    title: 'Recuperar la contraseña',
    loadComponent: () =>
      import('./features/password-reset/request-reset').then((m) => m.RequestReset),
  },
  {
    path: 'nueva-contrasena',
    title: 'Contraseña nueva',
    loadComponent: () =>
      import('./features/password-reset/new-password').then((m) => m.NewPassword),
  },
  {
    path: 'invitacion',
    title: 'Crear tu contraseña',
    loadComponent: () => import('./features/invitation/invitation').then((m) => m.Invitation),
  },
  {
    // Panel de gestión: con sesión y un rol de gestión (H09, H27). La API vuelve a comprobar cada
    // petición
    path: 'gestion',
    canActivate: [managementGuard],
    // Cada sección, solo para sus roles (H28)
    canActivateChild: [sectionGuard],
    loadComponent: () =>
      import('./core/layout/admin-layout/admin-layout').then((m) => m.AdminLayout),
    children: [
      {
        // La primera sección que permiten sus roles; si aún no tiene ninguna, el inicio del panel
        path: '',
        pathMatch: 'full',
        redirectTo: () => adminNavFor(inject(AuthService).roles())[0]?.path ?? '/gestion/inicio',
      },
      {
        path: 'sin-acceso',
        title: 'Sin acceso',
        loadComponent: () => import('./features/admin/no-access/no-access').then((m) => m.NoAccess),
      },
      {
        path: 'inicio',
        title: 'Panel de gestión',
        loadComponent: () => import('./features/admin/home/admin-home').then((m) => m.AdminHome),
      },
      {
        path: 'noticias',
        title: 'Noticias',
        loadComponent: () => import('./features/admin/news/news').then((m) => m.NewsList),
      },
      {
        // «nueva» o el id de la noticia
        path: 'noticias/:id',
        title: 'Editor de noticia',
        loadComponent: () =>
          import('./features/admin/news/editor/news-editor').then((m) => m.NewsEditor),
      },
      {
        path: 'avisos',
        title: 'Avisos',
        loadComponent: () =>
          import('./features/admin/announcements/announcements').then((m) => m.Announcements),
      },
      {
        path: 'equipos',
        title: 'Equipos',
        loadComponent: () => import('./features/admin/teams/teams').then((m) => m.Teams),
      },
      {
        // Pasar lista (H49): la coordinación y la administración, desde el horario de un equipo
        path: 'equipos/entrenamientos/:sessionId',
        title: 'Pasar lista',
        data: { area: 'admin' },
        loadComponent: () =>
          import('./shared/training/attendance-sheet/attendance-sheet').then(
            (m) => m.AttendanceSheet,
          ),
      },
      {
        path: 'personas',
        title: 'Personas',
        loadComponent: () => import('./features/admin/people/people').then((m) => m.People),
      },
      {
        path: 'competiciones',
        title: 'Competiciones',
        loadComponent: () =>
          import('./features/admin/competitions/competitions').then((m) => m.Competitions),
      },
      {
        path: 'competiciones/:id/clasificacion',
        title: 'Clasificación',
        loadComponent: () =>
          import('./features/admin/competitions/standings/standings').then((m) => m.Standings),
      },
      {
        path: 'partidos',
        title: 'Partidos',
        loadComponent: () => import('./features/admin/matches/matches').then((m) => m.Matches),
      },
      {
        path: 'usuarios',
        title: 'Usuarios',
        loadComponent: () => import('./features/admin/users/users').then((m) => m.Users),
      },
      {
        path: 'usuarios/peticiones',
        title: 'Peticiones de borrado',
        loadComponent: () =>
          import('./features/admin/users/deletion-requests/deletion-requests').then(
            (m) => m.DeletionRequests,
          ),
      },
      {
        path: 'usuarios/:id',
        title: 'Cuenta',
        loadComponent: () =>
          import('./features/admin/users/user-detail/user-detail').then((m) => m.UserDetail),
      },
      {
        path: 'configuracion',
        title: 'Configuración',
        loadComponent: () =>
          import('./features/admin/configuration/configuration').then((m) => m.Configuration),
      },
      {
        // Historial de cambios (H43): solo el administrador, como toda la configuración
        path: 'configuracion/historial',
        title: 'Historial de cambios',
        loadComponent: () => import('./features/admin/audit-log/audit-log').then((m) => m.AuditLog),
      },
    ],
  },
  {
    path: '',
    loadComponent: () =>
      import('./core/layout/public-layout/public-layout').then((m) => m.PublicLayout),
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () => import('./features/home/home').then((m) => m.Home),
      },
      {
        path: 'noticias',
        title: 'Noticias',
        data: {
          description: 'Crónicas de los partidos, eventos y comunicados de Los Chicharros V.C.',
        },
        loadComponent: () =>
          import('./features/news/news-list/news-list').then((m) => m.PublicNewsList),
      },
      {
        path: 'noticias/:slug',
        title: 'Noticia',
        // Título, descripción y Open Graph los pone la página cuando tiene la noticia
        data: { ownMeta: true },
        loadComponent: () =>
          import('./features/news/news-detail/news-detail').then((m) => m.NewsDetail),
      },
      {
        path: 'equipos',
        title: 'Equipos',
        data: {
          description:
            'Los equipos de Los Chicharros V.C., de alevín a sénior, con sus plantillas.',
        },
        loadComponent: () =>
          import('./features/teams/team-list/team-list').then((m) => m.PublicTeamList),
      },
      {
        path: 'equipos/:id',
        title: 'Equipo',
        data: { ownMeta: true },
        loadComponent: () =>
          import('./features/teams/team-detail/team-detail').then((m) => m.TeamDetail),
      },
      {
        path: 'calendario',
        title: 'Calendario',
        data: {
          description: 'Próximos partidos de Los Chicharros V.C., con fecha, hora y pabellón.',
        },
        loadComponent: () => import('./features/matches/calendar/calendar').then((m) => m.Calendar),
      },
      {
        path: 'clasificacion',
        title: 'Clasificación',
        data: { ownMeta: true },
        loadComponent: () =>
          import('./features/competitions/standings/standings-page').then((m) => m.StandingsPage),
      },
      {
        path: 'clasificacion/:id',
        title: 'Clasificación',
        data: { ownMeta: true },
        loadComponent: () =>
          import('./features/competitions/standings/standings-page').then((m) => m.StandingsPage),
      },
      {
        path: 'club',
        loadComponent: () =>
          import('./features/club/club-shell/club-shell').then((m) => m.ClubShell),
        children: [
          {
            path: '',
            title: 'El club',
            data: {
              description:
                'Historia, escudo y colores de Los Chicharros V.C., club de voleibol de Santa Cruz de Tenerife desde 1998.',
            },
            loadComponent: () =>
              import('./features/club/club-history/club-history').then((m) => m.ClubHistory),
          },
          {
            path: 'instalaciones',
            title: 'Instalaciones',
            data: {
              description:
                'Los pabellones donde entrenan y juegan los equipos de Los Chicharros V.C.',
            },
            loadComponent: () =>
              import('./features/club/club-venues/club-venues').then((m) => m.ClubVenues),
          },
          {
            path: 'apuntate',
            title: 'Apúntate',
            data: {
              description:
                'Categorías de la temporada 2026-27 por año de nacimiento y cómo apuntarse a Los Chicharros V.C.',
            },
            loadComponent: () =>
              import('./features/club/club-join/club-join').then((m) => m.ClubJoin),
          },
        ],
      },
      {
        // Área personal: solo con sesión (H27). Inicio (H30), convocatorias (H45), avisos (H35), mis menores (H32), mis equipos (H33) y su pase de lista (H49), perfil (H29)
        path: 'mi-area',
        canActivate: [authGuard],
        loadComponent: () =>
          import('./features/member-area/member-shell/member-shell').then((m) => m.MemberShell),
        children: [
          {
            path: '',
            title: 'Mi área',
            loadComponent: () =>
              import('./features/member-area/member-area').then((m) => m.MemberArea),
          },
          {
            path: 'menores',
            title: 'Mis menores',
            loadComponent: () =>
              import('./features/member-area/dependants/dependants').then((m) => m.Dependants),
          },
          {
            path: 'menores/:id',
            title: 'Mi menor',
            loadComponent: () =>
              import('./features/member-area/dependants/dependant-detail/dependant-detail').then(
                (m) => m.DependantDetail,
              ),
          },
          {
            path: 'convocatorias',
            title: 'Mis convocatorias',
            loadComponent: () =>
              import('./features/member-area/call-ups/my-call-ups').then((m) => m.MyCallUps),
          },
          {
            path: 'avisos',
            title: 'Mis avisos',
            loadComponent: () =>
              import('./features/member-area/announcements/my-announcements').then(
                (m) => m.MyAnnouncements,
              ),
          },
          {
            path: 'equipos',
            title: 'Mis equipos',
            loadComponent: () =>
              import('./features/member-area/coach/coach-teams').then((m) => m.CoachTeams),
          },
          {
            path: 'equipos/:id',
            title: 'Plantilla de mi equipo',
            loadComponent: () =>
              import('./features/member-area/coach/coach-team/coach-team').then((m) => m.CoachTeam),
          },
          {
            // Pasar lista (H49) en un entrenamiento de un equipo que entreno
            path: 'equipos/:id/entrenamientos/:sessionId',
            title: 'Pasar lista',
            data: { area: 'coach' },
            loadComponent: () =>
              import('./shared/training/attendance-sheet/attendance-sheet').then(
                (m) => m.AttendanceSheet,
              ),
          },
          {
            path: 'perfil',
            title: 'Mi perfil',
            loadComponent: () =>
              import('./features/member-area/profile/profile').then((m) => m.Profile),
          },
        ],
      },
      {
        path: 'privacidad',
        title: 'Política de privacidad',
        data: {
          description:
            'Qué datos guarda Los Chicharros V.C., también de los menores, quién da el consentimiento de imagen y cómo ejercer tus derechos.',
        },
        loadComponent: () => import('./features/legal/privacy/privacy').then((m) => m.Privacy),
      },
      {
        path: 'aviso-legal',
        title: 'Aviso legal',
        data: {
          description: 'Titular y objeto de la web de Los Chicharros V.C., un club ficticio.',
        },
        loadComponent: () =>
          import('./features/legal/legal-notice/legal-notice').then((m) => m.LegalNotice),
      },
      {
        path: 'cookies',
        title: 'Política de cookies',
        data: {
          description:
            'La web pública de Los Chicharros V.C. no usa cookies; el panel de gestión, solo una técnica.',
        },
        loadComponent: () => import('./features/legal/cookies/cookies').then((m) => m.Cookies),
      },
      {
        path: '**',
        title: 'Página no encontrada',
        loadComponent: () => import('./features/not-found/not-found').then((m) => m.NotFound),
      },
    ],
  },
];
