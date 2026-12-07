import { Component, computed, inject } from '@angular/core';
import { Meta } from '@angular/platform-browser';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { hasManagementRole } from '../../core/auth/roles';

/**
 * Inicio de «Mi área» (H27, wireframe 11), con la cabecera y el pie de la web pública. Sus
 * secciones (avisos, partidos, menores, equipos y perfil) llegan con H29 a H35. Desde aquí, quien
 * también tiene un rol de gestión pasa al panel.
 */
@Component({
  selector: 'cv-member-area',
  imports: [RouterLink],
  templateUrl: './member-area.html',
  styleUrl: './member-area.scss',
})
export class MemberArea {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly email = this.auth.email;
  protected readonly management = computed(() => hasManagementRole(this.auth.roles()));

  constructor() {
    // Es privada: nunca debe salir en los buscadores
    inject(Meta).updateTag({ name: 'robots', content: 'noindex, nofollow' });
  }

  /** Cierra la sesión también en la API y vuelve a la portada (secuencia de sesión, H10). */
  protected logout(): void {
    this.auth.logout().subscribe(() => void this.router.navigateByUrl('/'));
  }
}
