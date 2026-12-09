import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { hasPersonalRole } from '../../../core/auth/roles';
import { adminNavFor } from '../../../core/layout/navigation';

/**
 * Inicio del panel para una cuenta de gestión sin secciones. Desde H34 todos los roles de gestión
 * tienen alguna (tesorería, «Avisos»), así que `/gestion` los lleva a la primera de su menú y aquí
 * solo se llega escribiendo la dirección.
 */
@Component({
  selector: 'cv-admin-home',
  imports: [RouterLink],
  templateUrl: './admin-home.html',
})
export class AdminHome {
  private readonly roles = inject(AuthService).roles();
  protected readonly memberArea = hasPersonalRole(this.roles);
  protected readonly sections = adminNavFor(this.roles);
}
