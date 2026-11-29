import { Component, RESPONSE_INIT, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  BehaviorSubject,
  catchError,
  combineLatest,
  map,
  of,
  startWith,
  switchMap,
  tap,
} from 'rxjs';
import { Page } from '../../../shared/page';
import { PublicNewsApi } from '../news.api';
import { NewsCard } from '../news-card/news-card';
import { NEWS_TYPE_SLUGS, pageNumbers, parseNewsQuery } from '../news-query';
import { NewsSummary, NewsType } from '../news.models';

type ListState =
  { status: 'loading' } | { status: 'error' } | { status: 'ready'; page: Page<NewsSummary> };

/**
 * Listado público de noticias (H02, wireframe 02): las publicadas, de 10 en 10 y filtradas por
 * tipo. El filtro y la página van en la URL (`/noticias?tipo=cronicas&pagina=2`), así se pueden
 * enlazar y el servidor (SSR) las pinta enteras. Una página que no existe responde 404.
 */
@Component({
  selector: 'cv-public-news-list',
  imports: [RouterLink, NewsCard],
  templateUrl: './news-list.html',
  styleUrl: './news-list.scss',
})
export class PublicNewsList {
  private readonly api = inject(PublicNewsApi);
  private readonly response = inject(RESPONSE_INIT, { optional: true });
  private readonly reloads = new BehaviorSubject<void>(undefined);
  private readonly query$ = inject(ActivatedRoute).queryParamMap.pipe(map(parseNewsQuery));

  protected readonly query = toSignal(this.query$, { requireSync: true });

  protected readonly state = toSignal(
    combineLatest([this.query$, this.reloads]).pipe(
      switchMap(([query]) =>
        this.api.list(query.type, query.page - 1).pipe(
          tap((page) => {
            if (query.page > Math.max(page.totalPages, 1)) {
              this.setStatus(404);
            }
          }),
          map((page): ListState => ({ status: 'ready', page })),
          catchError(() => {
            // Que ningún buscador ni caché guarde la página de error como si fuera el listado
            this.setStatus(503);
            return of<ListState>({ status: 'error' });
          }),
          startWith<ListState>({ status: 'loading' }),
        ),
      ),
    ),
    { initialValue: { status: 'loading' } as ListState },
  );

  /** La página recibida, si ya ha llegado. */
  protected readonly page = computed(() => {
    const state = this.state();
    return state.status === 'ready' ? state.page : null;
  });

  /** Se pidió una página más allá de la última (enlace viejo o escrito a mano). */
  protected readonly outOfRange = computed(() => {
    const page = this.page();
    return page !== null && this.query().page > Math.max(page.totalPages, 1);
  });

  protected readonly pages = computed(() => {
    const page = this.page();
    return page === null ? [] : pageNumbers(this.query().page, page.totalPages);
  });

  protected reload(): void {
    this.reloads.next();
  }

  /** Parámetros de la URL de un filtro: cambiar de tipo vuelve a la primera página. */
  protected filterParams(type: NewsType | null): Record<string, string | null> {
    return { tipo: type === null ? null : NEWS_TYPE_SLUGS[type], pagina: null };
  }

  /** Parámetros de la URL de una página: la primera no lleva número. */
  protected pageParams(page: number): Record<string, number | null> {
    return { pagina: page === 1 ? null : page };
  }

  private setStatus(status: number): void {
    if (this.response) {
      this.response.status = status;
    }
  }
}
