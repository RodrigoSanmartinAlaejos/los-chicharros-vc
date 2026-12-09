import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import { applyProblem, errorMessage } from '../../../../shared/admin/problem';
import { PHONE_ERROR, phoneOrNull, phoneValidator } from '../../../../shared/phone';
import { ageOn } from '../../../admin/users/users.shared';
import { Dependant, MeApi } from '../../me.api';
import { YOU_ARE, teamDetails, teamName } from '../dependants.shared';

/**
 * Ficha de un menor a mi cargo (H32, wireframe 12): su edad y qué soy de él, sus equipos con el
 * dorsal, la posición y quién lo entrena, y el teléfono de contacto y el consentimiento de imagen,
 * que se guardan juntos. El nombre, la fecha de nacimiento y los equipos los cambia la coordinación.
 * Un menor que no es mío no existe para la API (404) ni aquí.
 */
@Component({
  selector: 'cv-dependant-detail',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './dependant-detail.html',
  styleUrl: './dependant-detail.scss',
})
export class DependantDetail {
  private readonly api = inject(MeApi);
  private id = 0;

  protected readonly status = signal<'loading' | 'ready' | 'error' | 'missing'>('loading');
  protected readonly minor = signal<Dependant | null>(null);
  protected readonly form = inject(NonNullableFormBuilder).group({
    phone: ['', [phoneValidator, Validators.maxLength(20)]],
    imageConsent: [false],
  });
  protected readonly saving = signal(false);
  protected readonly saved = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly youAre = YOU_ARE;
  protected readonly teamName = teamName;
  protected readonly teamDetails = teamDetails;

  constructor() {
    inject(ActivatedRoute)
      .paramMap.pipe(
        map((params) => Number(params.get('id'))),
        takeUntilDestroyed(),
      )
      .subscribe((id) => {
        this.id = id;
        this.load();
      });
  }

  protected load(): void {
    this.status.set('loading');
    this.saved.set(false);
    // No hay ruta de un solo menor: se busca entre los míos, así que uno ajeno no sale
    this.api.dependants().subscribe({
      next: (dependants) => {
        const minor = dependants.find((d) => d.id === this.id) ?? null;
        if (minor === null) {
          this.status.set('missing');
          return;
        }
        this.show(minor);
        this.status.set('ready');
      },
      error: (error: unknown) =>
        this.status.set(
          error instanceof HttpErrorResponse && error.status === 403 ? 'missing' : 'error',
        ),
    });
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { phone, imageConsent } = this.form.getRawValue();
    this.saving.set(true);
    this.saved.set(false);
    this.formError.set(null);
    this.api.updateDependant(this.id, { phone: phoneOrNull(phone), imageConsent }).subscribe({
      next: (minor) => {
        this.saving.set(false);
        this.show(minor);
        this.saved.set(true);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        if (error instanceof HttpErrorResponse && error.status === 404) {
          this.status.set('missing');
          return;
        }
        this.formError.set(applyProblem(this.form, error));
      },
    });
  }

  protected errorOf(name: string): string | null {
    const control = this.form.get(name);
    if (control?.touched && control.errors?.['phone']) {
      return PHONE_ERROR;
    }
    return errorMessage(control);
  }

  /** «12 años · Eres su padre». */
  protected subtitle(minor: Dependant): string {
    const you = YOU_ARE[minor.relationship];
    return minor.birthDate ? `${ageOn(minor.birthDate)} años · ${you}` : you;
  }

  private show(minor: Dependant): void {
    this.minor.set(minor);
    this.form.reset({ phone: minor.phone ?? '', imageConsent: minor.imageConsent });
  }
}
