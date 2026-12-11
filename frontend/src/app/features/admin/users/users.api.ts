import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Role } from '../../../core/auth/roles';
import { Page } from '../../../shared/page';
import { DeletionRequest, User, UserCreateRequest, UserPatchRequest } from './users.models';

const URL = '/api/v1/admin/users';
const DELETION_URL = '/api/v1/admin/deletion-requests';

/** Cuentas por página en el panel. */
export const USERS_PAGE_SIZE = 20;

/**
 * Cuentas del club (H22, H26) y peticiones de borrado de datos (H37). Todas las operaciones son
 * solo del administrador.
 */
@Injectable({ providedIn: 'root' })
export class UsersApi {
  private readonly http = inject(HttpClient);

  /** Página de cuentas, por email, con el texto en el nombre o el email y con ese rol. */
  list(page: number, search = '', role: Role | null = null): Observable<Page<User>> {
    let params = new HttpParams().set('page', page).set('size', USERS_PAGE_SIZE);
    if (search) {
      params = params.set('search', search);
    }
    if (role) {
      params = params.set('role', role);
    }
    return this.http.get<Page<User>>(URL, { params });
  }

  /** Una cuenta, para su ficha. */
  get(id: number): Observable<User> {
    return this.http.get<User>(`${URL}/${id}`);
  }

  /** Crea la cuenta sin contraseña y envía la invitación. */
  create(request: UserCreateRequest): Observable<User> {
    return this.http.post<User>(URL, request);
  }

  /** Cambia el email o la activa y desactiva (desactivar cierra sus sesiones). */
  update(id: number, request: UserPatchRequest): Observable<User> {
    return this.http.patch<User>(`${URL}/${id}`, request);
  }

  /** Sustituye los roles; el de tutor lo conserva la API si ya lo tenía. */
  replaceRoles(id: number, roles: Role[]): Observable<User> {
    return this.http.put<User>(`${URL}/${id}/roles`, { roles });
  }

  /** Envía una invitación nueva; la anterior deja de servir. */
  resendInvitation(id: number): Observable<void> {
    return this.http.post<void>(`${URL}/${id}/invitation`, null);
  }

  /** Peticiones de borrado: las pendientes, de la que vence antes; con `all`, también las atendidas. */
  deletionRequests(all = false): Observable<DeletionRequest[]> {
    const params = new HttpParams().set('status', all ? 'all' : 'pending');
    return this.http.get<DeletionRequest[]>(DELETION_URL, { params });
  }

  /** Atiende una petición: anonimiza a la persona y desactiva la cuenta. */
  completeDeletion(id: number): Observable<DeletionRequest> {
    return this.http.post<DeletionRequest>(`${DELETION_URL}/${id}/complete`, null);
  }
}
