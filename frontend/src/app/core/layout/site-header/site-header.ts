import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { homeFor } from '../../auth/roles';
import { MAIN_NAV } from '../navigation';

/**
 * Cabecera de la web pública: escudo, nombre y menú. En móvil el menú se abre con un botón; en
 * escritorio se muestra en línea. Al final, «Entrar» sin sesión y «Mi área» con ella, que lleva al
 * destino de sus roles (H27). En el servidor nunca hay sesión: sale «Entrar».
 */
@Component({
  selector: 'cv-site-header',
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './site-header.html',
  styleUrl: './site-header.scss',
})
export class SiteHeader {
  private readonly auth = inject(AuthService);
  protected readonly navItems = MAIN_NAV;
  protected readonly session = this.auth.signedIn;
  protected readonly home = computed(() => homeFor(this.auth.roles()));
  protected readonly menuOpen = signal(false);

  protected toggleMenu(): void {
    this.menuOpen.update((open) => !open);
  }

  protected closeMenu(): void {
    this.menuOpen.set(false);
  }
}
