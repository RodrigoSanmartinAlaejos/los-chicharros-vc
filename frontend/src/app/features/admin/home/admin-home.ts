import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { hasPersonalRole } from '../../../core/auth/roles';
import { adminNavFor } from '../../../core/layout/navigation';

/**
 * Inicio del panel para las cuentas de gestión que aún no tienen secciones: desde H28, solo
 * tesorería, cuyas cuotas y pagos llegan en la fase 4. Los demás no llegan aquí: `/gestion` los lleva
 * a la primera sección de su menú.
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
  protected readonly treasurer = this.roles.includes('TREASURER');
}
