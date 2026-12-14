import { Component, computed, inject } from '@angular/core';
import { Meta } from '@angular/platform-browser';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';

/**
 * «Mi área» (H27): pestañas entre sus secciones. «Inicio» (H30), «Avisos» (H35), «Mis menores»
 * solo para quien es tutor (H32), «Mis equipos» solo para quien entrena (H33) y «Perfil» (H29).
 */
@Component({
  selector: 'cv-member-shell',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './member-shell.html',
  styleUrl: './member-shell.scss',
})
export class MemberShell {
  private readonly auth = inject(AuthService);

  protected readonly tabs = computed(() => [
    { path: '/mi-area', label: 'Inicio', exact: true },
    // Convocatorias (H45): las responde el jugador o el tutor de un menor
    ...(this.auth.roles().some((role) => role === 'MEMBER' || role === 'GUARDIAN')
      ? [{ path: '/mi-area/convocatorias', label: 'Convocatorias', exact: false }]
      : []),
    { path: '/mi-area/avisos', label: 'Avisos', exact: false },
    ...(this.auth.roles().includes('GUARDIAN')
      ? [{ path: '/mi-area/menores', label: 'Mis menores', exact: false }]
      : []),
    ...(this.auth.roles().includes('COACH')
      ? [{ path: '/mi-area/equipos', label: 'Mis equipos', exact: false }]
      : []),
    { path: '/mi-area/perfil', label: 'Perfil', exact: false },
  ]);

  constructor() {
    // Es privada: nunca debe salir en los buscadores
    inject(Meta).updateTag({ name: 'robots', content: 'noindex, nofollow' });
  }
}
