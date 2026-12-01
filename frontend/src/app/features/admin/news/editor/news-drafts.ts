import { isPlatformBrowser } from '@angular/common';
import { Injectable, PLATFORM_ID, inject } from '@angular/core';
import { NewsType } from '../../../news/news.models';

/** Copia del formulario del editor guardada en el navegador mientras se escribe (H13). */
export interface NewsDraft {
  title: string;
  summary: string;
  type: NewsType | '';
  featured: boolean;
  content: string;
  /** Cuándo se guardó, en ISO. */
  savedAt: string;
}

const PREFIX = 'cv-news-draft:';

/**
 * Borradores del editor de noticias en `localStorage`, uno por noticia (`nueva` para la que aún no
 * se ha guardado). Solo guarda lo que se escribe, nunca datos de sesión: así se recupera el texto
 * aunque la sesión caduque o se cierre el navegador. Si el almacenamiento no está disponible
 * (servidor, modo privado lleno, permisos), no guarda nada y no falla.
 */
@Injectable({ providedIn: 'root' })
export class NewsDrafts {
  private readonly browser = isPlatformBrowser(inject(PLATFORM_ID));

  load(key: string | number): NewsDraft | null {
    try {
      const raw = this.browser ? localStorage.getItem(PREFIX + key) : null;
      return raw ? (JSON.parse(raw) as NewsDraft) : null;
    } catch {
      return null;
    }
  }

  save(key: string | number, draft: NewsDraft): boolean {
    try {
      if (!this.browser) return false;
      localStorage.setItem(PREFIX + key, JSON.stringify(draft));
      return true;
    } catch {
      return false;
    }
  }

  clear(key: string | number): void {
    try {
      if (this.browser) localStorage.removeItem(PREFIX + key);
    } catch {
      // Sin almacenamiento no hay nada que borrar
    }
  }
}
