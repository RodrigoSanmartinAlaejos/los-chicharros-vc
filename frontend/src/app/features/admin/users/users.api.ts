import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Page } from '../../../shared/page';
import { User, UserCreateRequest } from './users.models';

const URL = '/api/v1/admin/users';

/** Cuentas por página en el panel. */
export const USERS_PAGE_SIZE = 20;

/** Cuentas del club (H22). Todas las operaciones son solo del administrador. */
@Injectable({ providedIn: 'root' })
export class UsersApi {
  private readonly http = inject(HttpClient);

  /** Página de cuentas, por email. */
  list(page: number): Observable<Page<User>> {
    const params = new HttpParams().set('page', page).set('size', USERS_PAGE_SIZE);
    return this.http.get<Page<User>>(URL, { params });
  }

  /** Crea la cuenta sin contraseña y envía la invitación. */
  create(request: UserCreateRequest): Observable<User> {
    return this.http.post<User>(URL, request);
  }

  /** Envía una invitación nueva; la anterior deja de servir. */
  resendInvitation(id: number): Observable<void> {
    return this.http.post<void>(`${URL}/${id}/invitation`, null);
  }
}
