import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { formatClubDateText } from '../../../../shared/club-time';
import { UsersApi } from '../users.api';
import { DeletionRequest } from '../users.models';
import {
  DELETION_DEADLINE_DAYS,
  deletionDays,
  deletionName,
  isDeletionLate,
} from '../users.shared';

/**
 * Peticiones de borrado de datos (H37, RNF-20), solo del administrador: las pendientes, de la que
 * vence antes a la que vence después, con los días que llevan (destacadas desde 25), y «Atender»
 * con confirmación. Con «Todas», también las atendidas.
 */
@Component({
  selector: 'cv-deletion-requests',
  imports: [RouterLink],
  templateUrl: './deletion-requests.html',
  styleUrls: ['../../../../shared/admin/crud-panel.scss', './deletion-requests.scss'],
})
export class DeletionRequests implements OnInit {
  private readonly api = inject(UsersApi);

  protected readonly deadlineDays = DELETION_DEADLINE_DAYS;
  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly requests = signal<DeletionRequest[]>([]);
  protected readonly showAll = signal(false);
  protected readonly confirmingId = signal<number | null>(null);
  protected readonly completingId = signal<number | null>(null);
  protected readonly success = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.status.set('loading');
    this.api.deletionRequests(this.showAll()).subscribe({
      next: (requests) => {
        this.requests.set(requests);
        this.status.set('ready');
      },
      error: () => this.status.set('error'),
    });
  }

  protected show(all: boolean): void {
    if (this.showAll() === all) {
      return;
    }
    this.showAll.set(all);
    this.confirmingId.set(null);
    this.load();
  }

  protected complete(request: DeletionRequest): void {
    const name = deletionName(request);
    this.completingId.set(request.id);
    this.success.set(null);
    this.error.set(null);
    this.api.completeDeletion(request.id).subscribe({
      next: () => {
        this.completingId.set(null);
        this.confirmingId.set(null);
        this.success.set(`Petición de ${name} atendida: sus datos ya no aparecen en la web.`);
        this.load();
      },
      error: (error: unknown) => {
        this.completingId.set(null);
        this.confirmingId.set(null);
        this.error.set(
          error instanceof HttpErrorResponse && error.error?.detail
            ? error.error.detail
            : `No se ha podido atender la petición de ${name}.`,
        );
      },
    });
  }

  protected nameOf(request: DeletionRequest): string {
    return deletionName(request);
  }

  protected daysOf(request: DeletionRequest): number {
    return deletionDays(request);
  }

  protected isLate(request: DeletionRequest): boolean {
    return isDeletionLate(request);
  }

  protected formatDate(iso: string): string {
    return formatClubDateText(iso);
  }
}
