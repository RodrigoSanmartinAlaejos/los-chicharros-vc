import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormGroup,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Observable, of, switchMap } from 'rxjs';
import { ROLE_LABELS, Role } from '../../../../core/auth/roles';
import { applyProblem, errorMessage } from '../../../../shared/admin/problem';
import { formatClubDateText } from '../../../../shared/club-time';
import { UsersApi } from '../users.api';
import { User } from '../users.models';
import { ASSIGNABLE_ROLES, ageOn } from '../users.shared';

/**
 * Ficha de una cuenta (H26, wireframe 17): persona (solo lectura), email y roles con «Guardar»,
 * reenviar la invitación si está pendiente, y desactivar o volver a activar la cuenta. El rol de
 * tutor no se toca: lo dan las tutelas.
 */
@Component({
  selector: 'cv-user-detail',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './user-detail.html',
  styleUrls: ['../../../../shared/admin/crud-panel.scss', './user-detail.scss'],
})
export class UserDetail implements OnInit {
  private readonly api = inject(UsersApi);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(NonNullableFormBuilder);
  private id = 0;

  protected readonly roleLabels = ROLE_LABELS;
  protected readonly assignableRoles = ASSIGNABLE_ROLES;

  protected readonly status = signal<'loading' | 'ready' | 'error' | 'not-found'>('loading');
  protected readonly user = signal<User | null>(null);

  protected readonly form = this.fb.group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    roles: new FormGroup(
      Object.fromEntries(ASSIGNABLE_ROLES.map((role) => [role, this.fb.control(false)])),
      // Sin ningún rol marcado solo vale si ya es tutor
      { validators: (group) => this.someRoleUnlessGuardian(group) },
    ),
  });
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly saved = signal<string | null>(null);

  protected readonly resending = signal(false);
  protected readonly invitationNotice = signal<{ ok: boolean; text: string } | null>(null);

  protected readonly confirming = signal(false);
  protected readonly toggling = signal(false);
  protected readonly accountError = signal<string | null>(null);
  protected readonly accountNotice = signal<string | null>(null);

  ngOnInit(): void {
    this.id = Number(this.route.snapshot.paramMap.get('id'));
    this.api.get(this.id).subscribe({
      next: (user) => {
        this.show(user);
        this.status.set('ready');
      },
      error: (error: unknown) =>
        this.status.set(
          error instanceof HttpErrorResponse && error.status === 404 ? 'not-found' : 'error',
        ),
    });
  }

  protected save(): void {
    const user = this.user();
    if (!user) return;
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { email, roles } = this.form.getRawValue();
    const newEmail = email.trim().toLowerCase();
    const newRoles = ASSIGNABLE_ROLES.filter((role) => roles[role]);
    const emailChanged = newEmail !== user.email;
    const rolesChanged = !sameRoles(
      newRoles,
      user.roles.filter((role) => role !== 'GUARDIAN'),
    );
    if (!emailChanged && !rolesChanged) {
      this.saved.set('No hay cambios que guardar.');
      return;
    }
    this.saving.set(true);
    this.formError.set(null);
    this.saved.set(null);
    // Primero el email y luego los roles: si el email está repetido, no se cambia nada
    const emailStep: Observable<User> = emailChanged
      ? this.api.update(user.id, { email: newEmail })
      : of(user);
    emailStep
      .pipe(
        switchMap((updated) => {
          this.user.set(updated);
          return rolesChanged ? this.api.replaceRoles(user.id, newRoles) : of(updated);
        }),
      )
      .subscribe({
        next: (updated) => {
          this.saving.set(false);
          this.show(updated);
          this.saved.set('Cambios guardados. Los roles valen desde su próxima entrada.');
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.formError.set(applyProblem(this.form, error));
        },
      });
  }

  /** Vuelve a lo guardado. */
  protected cancel(): void {
    const user = this.user();
    if (user) this.show(user);
  }

  protected resend(): void {
    const user = this.user();
    if (!user) return;
    this.resending.set(true);
    this.invitationNotice.set(null);
    this.api.resendInvitation(user.id).subscribe({
      next: () => {
        this.resending.set(false);
        this.invitationNotice.set({ ok: true, text: `Invitación reenviada a ${user.email}.` });
        this.api.get(user.id).subscribe((fresh) => this.user.set(fresh));
      },
      error: (error: unknown) => {
        this.resending.set(false);
        this.invitationNotice.set({
          ok: false,
          text: detailOf(error, 'No se ha podido reenviar la invitación.'),
        });
      },
    });
  }

  /** Desactivar pide confirmación; activar, no. */
  protected toggleActive(): void {
    const user = this.user();
    if (!user) return;
    if (user.active && !this.confirming()) {
      this.confirming.set(true);
      return;
    }
    this.confirming.set(false);
    this.toggling.set(true);
    this.accountError.set(null);
    this.accountNotice.set(null);
    this.api.update(user.id, { active: !user.active }).subscribe({
      next: (updated) => {
        this.toggling.set(false);
        this.user.set(updated);
        this.accountNotice.set(
          updated.active ? 'Cuenta activada.' : 'Cuenta desactivada. Sus sesiones se han cerrado.',
        );
      },
      error: (error: unknown) => {
        this.toggling.set(false);
        this.accountError.set(detailOf(error, 'No se ha podido cambiar la cuenta.'));
      },
    });
  }

  protected cancelConfirm(): void {
    this.confirming.set(false);
  }

  protected errorOf(name: string): string | null {
    const control = this.form.get(name);
    if (name === 'email' && control?.touched && control.errors?.['email']) {
      return 'Escribe un email válido';
    }
    if (name === 'roles' && control?.touched && control.errors?.['required']) {
      return 'Marca al menos un rol';
    }
    return errorMessage(control);
  }

  protected nameOf(user: User): string {
    return user.person ? `${user.person.firstName} ${user.person.lastName}` : user.email;
  }

  /** «Javier Hernández Luis · 34 años». */
  protected personText(user: User): string {
    const person = user.person;
    if (!person) return 'Sin persona (administrador inicial)';
    const name = `${person.firstName} ${person.lastName}`;
    return person.birthDate ? `${name} · ${ageOn(person.birthDate)} años` : name;
  }

  protected isGuardian(): boolean {
    return this.user()?.roles.includes('GUARDIAN') ?? false;
  }

  protected formatDate(iso: string): string {
    return formatClubDateText(iso);
  }

  private show(user: User): void {
    this.user.set(user);
    this.form.reset({
      email: user.email,
      roles: Object.fromEntries(ASSIGNABLE_ROLES.map((role) => [role, user.roles.includes(role)])),
    });
  }

  private someRoleUnlessGuardian(group: AbstractControl): ValidationErrors | null {
    if (this.user()?.roles.includes('GUARDIAN')) return null;
    return Object.values(group.value as Record<string, boolean>).some(Boolean)
      ? null
      : { required: true };
  }
}

function sameRoles(a: readonly Role[], b: readonly Role[]): boolean {
  return a.length === b.length && a.every((role) => b.includes(role));
}

/** El mensaje del campo o el `detail` de un error de la API. */
function detailOf(error: unknown, fallback: string): string {
  if (error instanceof HttpErrorResponse && error.status !== 0) {
    const problem = error.error as { detail?: string; errors?: { message: string }[] } | null;
    return problem?.errors?.[0]?.message ?? problem?.detail ?? fallback;
  }
  return fallback;
}
