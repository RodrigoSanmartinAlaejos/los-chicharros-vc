import { DOCUMENT } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, RESPONSE_INIT, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Meta, Title } from '@angular/platform-browser';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, map, of, startWith, switchMap, tap } from 'rxjs';
import { SITE_NAME } from '../../../core/page-title.strategy';
import { OpenGraphService } from '../../../core/seo/open-graph.service';
import { formatClubDateLong } from '../../../shared/club-time';
import { PublicNewsApi } from '../news.api';
import { NEWS_TYPE_LABELS, News } from '../news.models';
import { newsImage } from '../news-card/news-card';

type DetailState =
  | { status: 'loading' }
  | { status: 'not-found' }
  | { status: 'error' }
  | { status: 'ready'; news: News };

/**
 * Detalle público de una noticia (H03, wireframe 03): imagen, tipo, título, fecha y el cuerpo en
 * HTML, ya convertido y saneado por la API. Se pinta en el servidor (SSR) con el título, la
 * descripción y las etiquetas Open Graph de la noticia, para que al compartirla se vea bien. Un
 * slug que no existe, un borrador o una noticia programada responden 404.
 */
@Component({
  selector: 'cv-news-detail',
  imports: [RouterLink],
  templateUrl: './news-detail.html',
  styleUrl: './news-detail.scss',
})
export class NewsDetail {
  private readonly api = inject(PublicNewsApi);
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);
  private readonly openGraph = inject(OpenGraphService);
  private readonly document = inject(DOCUMENT);
  private readonly response = inject(RESPONSE_INIT, { optional: true });

  protected readonly typeLabels = NEWS_TYPE_LABELS;
  /** Aviso tras copiar el enlace (si el navegador no tiene el menú de compartir). */
  protected readonly shareNotice = signal<string | null>(null);

  protected readonly state = toSignal(
    inject(ActivatedRoute).paramMap.pipe(
      map((params) => params.get('slug') ?? ''),
      switchMap((slug) =>
        this.api.bySlug(slug).pipe(
          tap((news) => this.setMeta(news)),
          map((news): DetailState => ({ status: 'ready', news })),
          catchError((error: unknown) => of(this.failed(error))),
          startWith<DetailState>({ status: 'loading' }),
        ),
      ),
    ),
    { initialValue: { status: 'loading' } as DetailState },
  );

  protected readonly news = computed(() => {
    const state = this.state();
    return state.status === 'ready' ? state.news : null;
  });

  protected readonly image = computed(() => {
    const news = this.news();
    return news === null ? null : newsImage(news);
  });

  protected readonly date = computed(() => {
    const publishedAt = this.news()?.publishedAt;
    return publishedAt ? formatClubDateLong(publishedAt) : null;
  });

  /** Menú de compartir del sistema o, si no lo hay, copia el enlace. */
  protected async share(news: News): Promise<void> {
    const url = this.document.location.href;
    const navigator = this.document.defaultView?.navigator;
    if (navigator?.share) {
      try {
        await navigator.share({ title: news.title, text: news.summary, url });
      } catch {
        // Cerrar el menú sin compartir no es un error
      }
      return;
    }
    try {
      await navigator?.clipboard.writeText(url);
      this.shareNotice.set('Enlace copiado. Ya puedes pegarlo donde quieras.');
    } catch {
      this.shareNotice.set(`No se ha podido copiar el enlace: ${url}`);
    }
  }

  private setMeta(news: News): void {
    this.title.setTitle(`${news.title} · ${SITE_NAME}`);
    this.meta.updateTag({ name: 'description', content: news.summary });
    this.openGraph.set({
      title: news.title,
      description: news.summary,
      path: `/noticias/${news.slug}`,
      // Las redes no enseñan SVG: las ilustraciones de cada tipo se cambian por la general
      image: news.imageUrl && !news.imageUrl.endsWith('.svg') ? news.imageUrl : undefined,
      type: 'article',
    });
  }

  private failed(error: unknown): DetailState {
    const notFound = error instanceof HttpErrorResponse && error.status === 404;
    if (this.response) {
      this.response.status = notFound ? 404 : 503;
    }
    this.title.setTitle(`${notFound ? 'Noticia no encontrada' : 'Noticia'} · ${SITE_NAME}`);
    return { status: notFound ? 'not-found' : 'error' };
  }
}
