import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

/** Páginas del club (H07): pestañas entre historia, instalaciones y «Apúntate». */
@Component({
  selector: 'cv-club-shell',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './club-shell.html',
  styleUrl: './club-shell.scss',
})
export class ClubShell {
  protected readonly tabs = [
    { path: '/club', label: 'El club', exact: true },
    { path: '/club/instalaciones', label: 'Instalaciones', exact: false },
    { path: '/club/apuntate', label: 'Apúntate', exact: false },
  ];
}
