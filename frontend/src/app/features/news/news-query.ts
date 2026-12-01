import { ParamMap } from '@angular/router';
import { NewsType } from './news.models';

/** Cómo se escribe cada tipo en la URL del listado: `/noticias?tipo=cronicas`. */
export const NEWS_TYPE_SLUGS: Record<NewsType, string> = {
  MATCH_REPORT: 'cronicas',
  EVENT: 'eventos',
  STATEMENT: 'comunicados',
};

/** Lo que pide la URL del listado público: tipo (o todos) y página, empezando por 1. */
export interface NewsQuery {
  type: NewsType | null;
  page: number;
}

/**
 * Lee `?tipo=` y `?pagina=` del listado. Un tipo desconocido se toma como «todas» y una página que
 * no es un número entero positivo, como la primera: así un enlace mal copiado sigue enseñando algo.
 */
export function parseNewsQuery(params: ParamMap): NewsQuery {
  const slug = params.get('tipo');
  const type =
    (Object.keys(NEWS_TYPE_SLUGS) as NewsType[]).find((key) => NEWS_TYPE_SLUGS[key] === slug) ??
    null;
  const raw = params.get('pagina') ?? '';
  const page = /^\d{1,6}$/.test(raw) ? Math.max(1, Number(raw)) : 1;
  return { type, page };
}

/**
 * Números de página que enseña la paginación: todas si son pocas; si no, la primera, la última y
 * las de alrededor de la actual, con `null` donde se saltan páginas (1 … 4 5 6 … 12).
 */
export function pageNumbers(current: number, total: number): (number | null)[] {
  if (total <= 7) {
    return Array.from({ length: total }, (_, i) => i + 1);
  }
  const shown = [...new Set([1, current - 1, current, current + 1, total])]
    .filter((page) => page >= 1 && page <= total)
    .sort((a, b) => a - b);
  const result: (number | null)[] = [];
  for (const page of shown) {
    const previous = result.at(-1);
    if (typeof previous === 'number' && page - previous === 2) {
      // Saltar una sola página no ahorra sitio: se enseña
      result.push(previous + 1);
    } else if (typeof previous === 'number' && page - previous > 2) {
      result.push(null);
    }
    result.push(page);
  }
  return result;
}
