import { DOCUMENT } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { applyProblem, errorMessage } from '../../../shared/admin/problem';
import { PHONE_ERROR, phoneOrNull, phoneValidator } from '../../../shared/phone';
import { saveFile } from '../../../shared/download';
import { EXPORT_FILE, Me, MeApi } from '../me.api';

/** Longitudes de la contraseña (RNF-39), como en la invitación y la recuperación. */
const PASSWORD_MIN = 12;
const PASSWORD_MAX = 128;

/**
 * «Mi perfil» (H29, wireframe 15): nombre y email solo para leer, teléfono y consentimiento de
 * imagen, cambiar la contraseña (cierra las sesiones de los demás dispositivos) y, en «Mis datos
 * personales», descargar todo lo que el club guarda de mí y de mis menores (H36).
 */
@Component({
  selector: 'cv-profile',
  imports: [ReactiveFormsModule],
  templateUrl: './profile.html',
  styleUrl: './profile.scss',
})
export class Profile implements OnInit {
  private readonly api = inject(MeApi);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly document = inject(DOCUMENT);

  protected readonly passwordMin = PASSWORD_MIN;
  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly me = signal<Me | null>(null);

  protected readonly dataForm = this.fb.group({
    phone: ['', [phoneValidator, Validators.maxLength(20)]],
    imageConsent: [false],
  });
  protected readonly savingData = signal(false);
  protected readonly dataError = signal<string | null>(null);
  protected readonly dataSaved = signal(false);

  protected readonly passwordForm = this.fb.group({
    currentPassword: ['', [Validators.required, Validators.maxLength(PASSWORD_MAX)]],
    newPassword: [
      '',
      [Validators.required, Validators.minLength(PASSWORD_MIN), Validators.maxLength(PASSWORD_MAX)],
    ],
  });
  protected readonly savingPassword = signal(false);
  protected readonly passwordError = signal<string | null>(null);
  protected readonly passwordChanged = signal(false);

  protected readonly exporting = signal(false);
  protected readonly exportError = signal(false);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.status.set('loading');
    this.api.get().subscribe({
      next: (me) => {
        this.show(me);
        this.status.set('ready');
      },
      error: () => this.status.set('error'),
    });
  }

  protected saveData(): void {
    if (this.dataForm.invalid) {
      this.dataForm.markAllAsTouched();
      return;
    }
    const { phone, imageConsent } = this.dataForm.getRawValue();
    this.savingData.set(true);
    this.dataError.set(null);
    this.dataSaved.set(false);
    this.api.update({ phone: phoneOrNull(phone), imageConsent }).subscribe({
      next: (me) => {
        this.savingData.set(false);
        this.show(me);
        this.dataSaved.set(true);
      },
      error: (error: unknown) => {
        this.savingData.set(false);
        this.dataError.set(applyProblem(this.dataForm, error));
      },
    });
  }

  protected changePassword(): void {
    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      return;
    }
    const { currentPassword, newPassword } = this.passwordForm.getRawValue();
    this.savingPassword.set(true);
    this.passwordError.set(null);
    this.passwordChanged.set(false);
    this.api.changePassword(currentPassword, newPassword).subscribe({
      next: () => {
        this.savingPassword.set(false);
        this.passwordForm.reset();
        this.passwordChanged.set(true);
      },
      error: (error: unknown) => {
        this.savingPassword.set(false);
        this.passwordError.set(
          error instanceof HttpErrorResponse && error.status === 401
            ? 'Tu sesión ha caducado. Vuelve a entrar para cambiar la contraseña.'
            : applyProblem(this.passwordForm, error),
        );
      },
    });
  }

  protected downloadData(): void {
    this.exporting.set(true);
    this.exportError.set(false);
    this.api.exportData().subscribe({
      next: (blob) => {
        this.exporting.set(false);
        saveFile(this.document, blob, EXPORT_FILE);
      },
      error: () => {
        this.exporting.set(false);
        this.exportError.set(true);
      },
    });
  }

  protected dataErrorOf(name: string): string | null {
    const control = this.dataForm.get(name);
    if (control?.touched && control.errors?.['phone']) {
      return PHONE_ERROR;
    }
    return errorMessage(control);
  }

  protected passwordErrorOf(name: string): string | null {
    const control = this.passwordForm.get(name);
    if (control?.touched && control.errors?.['minlength']) {
      return `Tiene que tener ${PASSWORD_MIN} caracteres o más`;
    }
    return errorMessage(control);
  }

  protected fullName(me: Me): string {
    return me.person ? `${me.person.firstName} ${me.person.lastName}` : '—';
  }

  private show(me: Me): void {
    this.me.set(me);
    this.dataForm.reset({
      phone: me.person?.phone ?? '',
      imageConsent: me.person?.imageConsent ?? false,
    });
  }
}
