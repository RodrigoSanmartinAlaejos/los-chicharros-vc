import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { Page } from '../../../shared/page';
import {
  News,
  NewsPatch,
  NewsRequest,
  NewsStatusFilter,
  NewsSummary,
} from '../../news/news.models';

const URL = '/api/v1/news';

/** Noticias por página en el panel. */
export const NEWS_PAGE_SIZE = 20;

/** Noticias (H12). El panel ve también los borradores; escribir es solo del administrador. */
@Injectable({ providedIn: 'root' })
export class NewsApi {
  private readonly http = inject(HttpClient);

  /** Página de noticias con ese estado: todas por fecha de alta, publicadas por fecha. */
  list(status: NewsStatusFilter, page: number): Observable<Page<NewsSummary>> {
    const params = new HttpParams()
      .set('status', status)
      .set('page', page)
      .set('size', NEWS_PAGE_SIZE);
    return this.http.get<Page<NewsSummary>>(URL, { params });
  }

  get(id: number): Observable<News> {
    return this.http.get<News>(`${URL}/${id}`);
  }

  create(request: NewsRequest): Observable<News> {
    return this.http.post<News>(URL, request);
  }

  update(id: number, request: NewsRequest): Observable<News> {
    return this.http.put<News>(`${URL}/${id}`, request);
  }

  /** Publica, retira o destaca: solo cambia lo que se envía. */
  change(id: number, patch: NewsPatch): Observable<News> {
    return this.http.patch<News>(`${URL}/${id}`, patch);
  }

  /** El cuerpo en HTML saneado por la API, igual que al publicar, sin guardar nada (H13). */
  preview(content: string): Observable<string> {
    return this.http
      .post<{ html: string }>(`${URL}/preview`, { content })
      .pipe(map((response) => response.html));
  }

  /** Sube la imagen principal (multipart, campo `file`); la anterior la borra la API (H14). */
  uploadImage(id: number, file: File): Observable<News> {
    const body = new FormData();
    body.append('file', file);
    return this.http.put<News>(`${URL}/${id}/image`, body);
  }

  /** Quita la imagen principal; la API borra también el fichero. */
  removeImage(id: number): Observable<void> {
    return this.http.delete<void>(`${URL}/${id}/image`);
  }

  remove(id: number): Observable<void> {
    return this.http.delete<void>(`${URL}/${id}`);
  }
}
