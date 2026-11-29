import { DOCUMENT } from '@angular/common';
import { Injectable, REQUEST, inject } from '@angular/core';
import { Meta } from '@angular/platform-browser';

/** Lo que se ve al compartir una página en una red social. */
export interface OpenGraphData {
  title: string;
  description: string;
  /** Ruta de la página, como `/` o `/noticias/victoria-en-guimar`. */
  path: string;
  /** Ruta o URL de la imagen; sin ella, la imagen general del club. */
  image?: string;
  type?: 'website' | 'article';
}

/** Imagen general para compartir (1200 × 630, PNG: las redes no muestran SVG). */
export const DEFAULT_OG_IMAGE = '/og-image.png';

/**
 * Etiquetas Open Graph (y la tarjeta grande de X) de una página pública (reglas técnicas, regla 3
 * de SSR). Las redes no ejecutan JavaScript: leen lo que pinta el servidor. Las URL tienen que ser
 * absolutas; el origen sale de la petición, que el servidor ya ha comprobado con
 * `NG_ALLOWED_HOSTS`, o en el navegador, de la propia página.
 */
@Injectable({ providedIn: 'root' })
export class OpenGraphService {
  private readonly meta = inject(Meta);
  private readonly request = inject(REQUEST, { optional: true });
  private readonly document = inject(DOCUMENT);

  /**
   * Pone (o cambia) las etiquetas de la página actual.
   *
   * @param data título, descripción, ruta, imagen y tipo de la página
   */
  set(data: OpenGraphData): void {
    const origin = this.request ? new URL(this.request.url).origin : this.document.location.origin;
    const absolute = (path: string) => new URL(path, origin).toString();
    const tags: Record<string, string> = {
      'og:type': data.type ?? 'website',
      'og:site_name': 'Los Chicharros V.C.',
      'og:locale': 'es_ES',
      'og:title': data.title,
      'og:description': data.description,
      'og:url': absolute(data.path),
      'og:image': absolute(data.image ?? DEFAULT_OG_IMAGE),
    };
    for (const [property, content] of Object.entries(tags)) {
      this.meta.updateTag({ property, content });
    }
    this.meta.updateTag({ name: 'twitter:card', content: 'summary_large_image' });
  }
}
