import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Page } from '../../../shared/page';
import { AuditLogEntry, AuditLogFilters } from './audit-log.models';

/** Historial de cambios (H43): solo el administrador, y solo para leer. */
@Injectable({ providedIn: 'root' })
export class AuditLogApi {
  private readonly http = inject(HttpClient);

  /** Una página, de lo más reciente a lo más antiguo, con los filtros que lleguen. */
  search(filters: AuditLogFilters, page: number, size: number): Observable<Page<AuditLogEntry>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (filters.entityId !== null) {
      params = params.set('entityType', 'MATCH').set('entityId', filters.entityId);
    }
    if (filters.action !== null) {
      params = params.set('action', filters.action);
    }
    return this.http.get<Page<AuditLogEntry>>('/api/v1/admin/audit-log', { params });
  }
}
