import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

/** Pestañas de `/gestion/configuracion`: la estructura del club y el historial de cambios (H43). */
@Component({
  selector: 'cv-configuration-tabs',
  imports: [RouterLink, RouterLinkActive],
  template: `
    <nav class="tabs" aria-label="Secciones de la configuración">
      <a
        class="tabs__tab"
        routerLink="/gestion/configuracion"
        routerLinkActive="tabs__tab--active"
        ariaCurrentWhenActive="page"
        [routerLinkActiveOptions]="{ exact: true }"
        >Temporadas e instalaciones</a
      >
      <a
        class="tabs__tab"
        routerLink="/gestion/configuracion/historial"
        routerLinkActive="tabs__tab--active"
        ariaCurrentWhenActive="page"
        >Historial</a
      >
    </nav>
  `,
  styles: `
    .tabs {
      display: flex;
      gap: var(--space-1);
      margin-bottom: var(--space-5);
      border-bottom: 1px solid var(--color-border);
      overflow-x: auto;
    }

    .tabs__tab {
      display: inline-flex;
      align-items: center;
      min-height: 44px;
      padding: 0 var(--space-3);
      border-bottom: 3px solid transparent;
      color: var(--color-text-secondary);
      font-weight: 600;
      text-decoration: none;
      white-space: nowrap;
    }

    .tabs__tab:hover {
      color: var(--color-text);
    }

    .tabs__tab--active {
      border-bottom-color: var(--color-primary);
      color: var(--color-text);
    }
  `,
})
export class ConfigurationTabs {}
