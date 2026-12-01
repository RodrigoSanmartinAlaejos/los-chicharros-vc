import { Injectable, inject } from '@angular/core';
import { Meta, Title } from '@angular/platform-browser';
import { ActivatedRouteSnapshot, RouterStateSnapshot, TitleStrategy } from '@angular/router';

export const SITE_NAME = 'Los Chicharros V.C.';

/** Descripción de las páginas que no ponen la suya (la misma que `index.html`). */
export const DEFAULT_DESCRIPTION =
  'Club de voleibol de Santa Cruz de Tenerife: noticias, equipos, calendario y clasificaciones.';

/**
 * Título y descripción de cada página (reglas técnicas, regla 3 de SSR). El título es
 * «Noticias · Los Chicharros V.C.» (la portada solo lleva el nombre) y la descripción, la de
 * `data.description` de la ruta más concreta que la tenga, o la del club. Una ruta con
 * `data.ownMeta` los deja a su página, que los conoce cuando llegan sus datos.
 */
@Injectable({ providedIn: 'root' })
export class PageTitleStrategy extends TitleStrategy {
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);

  override updateTitle(snapshot: RouterStateSnapshot): void {
    if (ownMeta(snapshot.root)) {
      // La página los pone cuando tiene sus datos (detalle de noticia): no se pisan
      return;
    }
    const pageTitle = this.buildTitle(snapshot);
    this.title.setTitle(pageTitle ? `${pageTitle} · ${SITE_NAME}` : SITE_NAME);
    this.meta.updateTag({ name: 'description', content: description(snapshot.root) });
  }
}

/** La ruta lleva `data.ownMeta`: su página pone título y descripción con sus datos. */
function ownMeta(route: ActivatedRouteSnapshot): boolean {
  for (let current: ActivatedRouteSnapshot | null = route; current; current = current.firstChild) {
    if (current.data['ownMeta'] === true) {
      return true;
    }
  }
  return false;
}

function description(route: ActivatedRouteSnapshot): string {
  let found = DEFAULT_DESCRIPTION;
  for (let current: ActivatedRouteSnapshot | null = route; current; current = current.firstChild) {
    const value: unknown = current.data['description'];
    if (typeof value === 'string') {
      found = value;
    }
  }
  return found;
}
