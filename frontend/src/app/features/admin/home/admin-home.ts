import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { hasPersonalRole } from '../../../core/auth/roles';

/**
 * Inicio del panel para las cuentas de gestión que aún no tienen secciones propias (coordinación,
 * comunicación y tesorería, hasta H28). El administrador no llega aquí: `/gestion` lo lleva a la
 * primera sección de su menú.
 */
@Component({
  selector: 'cv-admin-home',
  imports: [RouterLink],
  templateUrl: './admin-home.html',
})
export class AdminHome {
  protected readonly memberArea = hasPersonalRole(inject(AuthService).roles());
}
