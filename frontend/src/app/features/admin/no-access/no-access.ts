import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { adminNavFor } from '../../../core/layout/navigation';

/**
 * Lo que ve una cuenta de gestión al abrir una sección del panel que no es de su rol (H28): un
 * aviso claro y sus propias secciones, sin cambiar la URL que escribió. La API también responde
 * 403: ocultar la página no es la seguridad.
 */
@Component({
  selector: 'cv-no-access',
  imports: [RouterLink],
  templateUrl: './no-access.html',
})
export class NoAccess {
  private readonly auth = inject(AuthService);
  protected readonly sections = computed(() => adminNavFor(this.auth.roles()));
}
