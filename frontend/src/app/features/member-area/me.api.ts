import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Role } from '../../core/auth/roles';
import { Person } from '../admin/people/people.models';

/** Mi cuenta (contrato OpenAPI, `MeResponse`). */
export interface Me {
  id: number;
  email: string;
  roles: Role[];
  /** `null` solo en el administrador inicial, que no tiene persona. */
  person: Person | null;
}

/** Lo que cada uno cambia de su persona (`MeUpdateRequest`). */
export interface MeUpdate {
  phone: string | null;
  imageConsent: boolean;
}

const URL = '/api/v1/me';

/** Mi cuenta (H29): mis datos y mi contraseña. */
@Injectable({ providedIn: 'root' })
export class MeApi {
  private readonly http = inject(HttpClient);

  get(): Observable<Me> {
    return this.http.get<Me>(URL);
  }

  update(request: MeUpdate): Observable<Me> {
    return this.http.put<Me>(URL, request);
  }

  /**
   * Cambia la contraseña. La respuesta trae la cookie de una sesión nueva para este navegador: las
   * demás, también la de antes en este, se cierran.
   */
  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.put<void>(`${URL}/password`, { currentPassword, newPassword });
  }
}
