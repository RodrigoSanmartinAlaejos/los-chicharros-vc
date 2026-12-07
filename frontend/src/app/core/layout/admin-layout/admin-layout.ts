import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { hasPersonalRole } from '../../auth/roles';
import { adminNavFor } from '../navigation';

/**
 * Estructura del panel de gestión (wireframes 08 y 10): menú lateral fijo en escritorio y barra con
 * menú desplegable en móvil. El menú solo enseña las secciones de los roles de la cuenta y, si
 * también tiene un rol personal, el enlace a «Mi área». Abajo, quién tiene la sesión y el botón
 * para cerrarla.
 */
@Component({
  selector: 'cv-admin-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './admin-layout.html',
  styleUrl: './admin-layout.scss',
  host: { '(document:keydown.escape)': 'closeMenu()' },
})
export class AdminLayout {
  private readonly auth = inject(AuthService);
  protected readonly navItems = computed(() => adminNavFor(this.auth.roles()));
  protected readonly memberArea = computed(() => hasPersonalRole(this.auth.roles()));
  private readonly router = inject(Router);
  protected readonly menuOpen = signal(false);
  protected readonly email = this.auth.email;

  /** Cierra la sesión también en la API y vuelve a la portada (secuencia de sesión, H10). */
  protected logout(): void {
    this.auth.logout().subscribe(() => void this.router.navigateByUrl('/'));
  }

  protected toggleMenu(): void {
    this.menuOpen.update((open) => !open);
  }

  protected closeMenu(): void {
    this.menuOpen.set(false);
  }
}
