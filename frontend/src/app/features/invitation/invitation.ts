import { HttpErrorResponse } from '@angular/common/http';
import { Location } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Meta } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { homeFor } from '../../core/auth/roles';
import {
  PASSWORD_MIN,
  apiViolations,
  newPasswordError,
  newPasswordForm,
} from '../../shared/password/new-password';

/** El mismo mensaje para cualquier enlace que no sirve: la API tampoco dice por qué (RNF-38). */
export const INVALID_LINK = 'Este enlace no sirve: ha caducado o ya se usó.';

/**
 * Crear la contraseña desde el enlace de la invitación (H23). El token se lee del enlace y se quita
 * enseguida de la barra de direcciones, para que no quede en el historial ni salga en el
 * `Referer` (RNF-37). Al aceptar, la sesión queda iniciada y se va al destino de sus roles (H27).
 */
@Component({
  selector: 'cv-invitation',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './invitation.html',
  styleUrls: ['../login/login.scss', './invitation.scss'],
})
export class Invitation {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly token: string | null;

  protected readonly passwordMin = PASSWORD_MIN;
  protected readonly invalidLinkText = INVALID_LINK;
  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);
  /** El enlace no sirve: en lugar del formulario, el aviso para pedir otro. */
  protected readonly invalidLink = signal(false);
  protected readonly form = newPasswordForm(inject(NonNullableFormBuilder));

  constructor() {
    const meta = inject(Meta);
    meta.updateTag({ name: 'robots', content: 'noindex, nofollow' });
    meta.updateTag({ name: 'referrer', content: 'no-referrer' });
    this.token = inject(ActivatedRoute).snapshot.queryParamMap.get('token');
    inject(Location).replaceState('/invitacion');
    if (!this.token) {
      this.invalidLink.set(true);
    }
  }

  protected submit(): void {
    if (this.form.invalid || !this.token) {
      this.form.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    this.auth.acceptInvitation(this.token, this.form.controls.password.value).subscribe({
      next: () => void this.router.navigateByUrl(homeFor(this.auth.roles())),
      error: (error: unknown) => {
        this.submitting.set(false);
        this.handle(error);
      },
    });
  }

  protected fieldError(name: 'password' | 'repeat'): string | null {
    return newPasswordError(this.form, name);
  }

  private handle(error: unknown): void {
    if (!(error instanceof HttpErrorResponse) || error.status === 0) {
      this.error.set('No se ha podido conectar con el servidor. Inténtalo de nuevo.');
      return;
    }
    if (error.status === 429) {
      this.error.set('Demasiados intentos. Espera unos minutos y vuelve a probar.');
      return;
    }
    const violations = apiViolations(error);
    if (violations.some((violation) => violation.field === 'token')) {
      this.invalidLink.set(true);
      return;
    }
    const password = violations.find((violation) => violation.field === 'password');
    if (password) {
      this.form.controls.password.setErrors({ server: password.message });
      this.form.controls.password.markAsTouched();
      return;
    }
    this.error.set(error.error?.detail ?? 'Ha ocurrido un error inesperado.');
  }
}
