import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { Page } from '../../shared/page';
import { News, NewsSummary, NewsType } from './news.models';

/** Noticias por página en la web pública (H02). */
export const PUBLIC_NEWS_PAGE_SIZE = 10;

/**
 * Noticias de la web pública: solo las publicadas, de la más reciente a la más antigua. Son
 * peticiones sin sesión, así que también se hacen en el servidor (SSR).
 */
@Injectable({ providedIn: 'root' })
export class PublicNewsApi {
  private readonly http = inject(HttpClient);

  /** Página de noticias publicadas (`page` empieza en 0); sin `type`, de todos los tipos. */
  list(
    type: NewsType | null,
    page: number,
    size = PUBLIC_NEWS_PAGE_SIZE,
  ): Observable<Page<NewsSummary>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (type !== null) {
      params = params.set('type', type);
    }
    return this.http.get<Page<NewsSummary>>('/api/v1/news', { params });
  }

  /** Una noticia publicada por su slug; un borrador, una programada o un slug que no existe dan 404. */
  bySlug(slug: string): Observable<News> {
    return this.http.get<News>(`/api/v1/news/by-slug/${encodeURIComponent(slug)}`);
  }

  /** Las últimas noticias publicadas para la portada (H01), con las destacadas primero. */
  latest(size: number): Observable<NewsSummary[]> {
    const params = new HttpParams()
      .set('size', size)
      .append('sort', 'featured,desc')
      .append('sort', 'publishedAt,desc');
    return this.http
      .get<Page<NewsSummary>>('/api/v1/news', { params })
      .pipe(map((page) => page.content));
  }
}
