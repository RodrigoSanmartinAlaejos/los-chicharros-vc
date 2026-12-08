import { Component, inject } from '@angular/core';
import { Meta } from '@angular/platform-browser';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

/**
 * «Mi área» (H27): pestañas entre sus secciones. Por ahora «Inicio» y «Perfil» (H29); avisos,
 * partidos y menores llegan con sus historias.
 */
@Component({
  selector: 'cv-member-shell',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './member-shell.html',
  styleUrl: './member-shell.scss',
})
export class MemberShell {
  protected readonly tabs = [
    { path: '/mi-area', label: 'Inicio', exact: true },
    { path: '/mi-area/perfil', label: 'Perfil', exact: false },
  ];

  constructor() {
    // Es privada: nunca debe salir en los buscadores
    inject(Meta).updateTag({ name: 'robots', content: 'noindex, nofollow' });
  }
}
