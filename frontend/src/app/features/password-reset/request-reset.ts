import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Meta } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';

/** El mismo mensaje exista o no la cuenta: la página tampoco lo dice (RNF-38). */
export const SENT =
  'Si el email tiene cuenta, te hemos enviado un enlace para poner una contraseña nueva. Caduca en una hora.';

/** Pedir un enlace para recuperar la contraseña (H24). */
@Component({
  selector: 'cv-request-reset',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './request-reset.html',
  styleUrls: ['../login/login.scss', './request-reset.scss'],
})
export class RequestReset {
  private readonly auth = inject(AuthService);

  protected readonly sentText = SENT;
  protected readonly submitting = signal(false);
  protected readonly sent = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly form = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
  });

  constructor() {
    inject(Meta).updateTag({ name: 'robots', content: 'noindex, nofollow' });
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    this.auth.requestPasswordReset(this.form.controls.email.value.trim()).subscribe({
      next: () => {
        this.submitting.set(false);
        this.sent.set(true);
      },
      error: (error: unknown) => {
        this.submitting.set(false);
        this.error.set(
          error instanceof HttpErrorResponse && error.status === 429
            ? 'Demasiados intentos. Espera unos minutos y vuelve a probar.'
            : 'No se ha podido enviar. Inténtalo de nuevo.',
        );
      },
    });
  }

  protected emailError(): string | null {
    const control = this.form.controls.email;
    if (!control.touched || !control.errors) {
      return null;
    }
    return control.errors['required'] ? 'Escribe tu email' : 'Escribe un email válido';
  }
}
