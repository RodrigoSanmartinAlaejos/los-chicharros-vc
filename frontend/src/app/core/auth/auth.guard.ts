import { inject } from '@angular/core';
import { CanActivateFn, GuardResult, Router } from '@angular/router';
import { Observable, map } from 'rxjs';
import { AuthService } from './auth.service';
import { hasManagementRole } from './roles';

/**
 * Deja entrar solo con sesión. Sin access token (por ejemplo, tras recargar la página), lo pide
 * con la cookie de refresco; si no hay sesión, lleva al login recordando a dónde iba. Ocultar una
 * página no es la seguridad: la API comprueba cada petición (reglas técnicas, regla 6 de Angular).
 */
export const authGuard: CanActivateFn = (_route, state) => withSession(state.url, () => true);

/**
 * El panel de gestión: con sesión y un rol de gestión. El resto de cuentas va a «Mi área» (H27,
 * flujo «Acceso por rol»).
 */
export const managementGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return withSession(
    state.url,
    () => hasManagementRole(auth.roles()) || router.createUrlTree(['/mi-area']),
  );
};

/** Comprueba la sesión (renovándola si hace falta) y después decide con `then`. */
function withSession(url: string, then: () => GuardResult): GuardResult | Observable<GuardResult> {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.isAuthenticated()) {
    return then();
  }
  return auth
    .refresh()
    .pipe(
      map((ok) =>
        ok ? then() : router.createUrlTree(['/login'], { queryParams: { redirect: url } }),
      ),
    );
}
