import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { formatClubDateTime } from '../../../shared/club-time';
import { Page } from '../../../shared/page';
import { ConfigurationTabs } from '../configuration/configuration-tabs';
import { AuditLogApi } from './audit-log.api';
import { formatSnapshot } from './audit-log.format';
import { ACTION_LABELS, AuditAction, AuditLogEntry, MatchResultSnapshot } from './audit-log.models';

const PAGE_SIZE = 20;

/**
 * Historial de cambios (H43, boceto 22): pestaña de `/gestion/configuracion`, solo del
 * administrador. Del más reciente al más antiguo, con el filtro de acción y, si se llega desde un
 * partido («Ver historial»), un chip con ese partido que quita el filtro.
 */
@Component({
  selector: 'cv-audit-log',
  imports: [ReactiveFormsModule, ConfigurationTabs],
  templateUrl: './audit-log.html',
  styleUrls: ['../../../shared/admin/crud-panel.scss', './audit-log.scss'],
})
export class AuditLog implements OnInit {
  private readonly api = inject(AuditLogApi);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  protected readonly actionLabels = ACTION_LABELS;
  protected readonly actions = Object.keys(ACTION_LABELS) as AuditAction[];
  protected readonly actionFilter = new FormControl<AuditAction | null>(null);
  /** Partido del filtro, si se llegó con `?entityId=`. */
  protected readonly entityId = signal<number | null>(null);
  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly result = signal<Page<AuditLogEntry> | null>(null);
  /** Nombre del partido del chip: el de su primera entrada. */
  protected readonly matchName = computed(() => this.result()?.content[0]?.summary ?? null);

  ngOnInit(): void {
    const entityId = Number(this.route.snapshot.queryParamMap.get('entityId'));
    this.entityId.set(Number.isInteger(entityId) && entityId > 0 ? entityId : null);
    this.actionFilter.valueChanges.subscribe(() => this.load(0));
    this.load(0);
  }

  protected load(page: number): void {
    this.status.set('loading');
    this.api
      .search({ entityId: this.entityId(), action: this.actionFilter.value }, page, PAGE_SIZE)
      .subscribe({
        next: (result) => {
          this.result.set(result);
          this.status.set('ready');
        },
        error: () => this.status.set('error'),
      });
  }

  /** Quita el filtro del partido (y su `?entityId=` de la URL). */
  protected clearMatch(): void {
    this.entityId.set(null);
    void this.router.navigate([], { relativeTo: this.route, queryParams: {} });
    this.load(0);
  }

  protected when(iso: string): string {
    return formatClubDateTime(iso);
  }

  protected value(snapshot: MatchResultSnapshot | null): string {
    return formatSnapshot(snapshot);
  }
}
