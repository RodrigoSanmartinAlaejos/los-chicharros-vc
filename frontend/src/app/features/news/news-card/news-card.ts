import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { formatClubDateText } from '../../../shared/club-time';
import { NEWS_TYPE_LABELS, NewsSummary, NewsType } from '../news.models';

/** Ilustración de cada tipo para las noticias sin imagen (docs/assets/imagenes). */
const DEFAULT_IMAGES: Record<NewsType, string> = {
  MATCH_REPORT: '/assets/imagenes/noticia-cronica.svg',
  EVENT: '/assets/imagenes/noticia-evento.svg',
  STATEMENT: '/assets/imagenes/noticia-comunicado.svg',
};

/**
 * Tarjeta de una noticia de la web pública: imagen, tipo, título, fecha y resumen (wireframe 02).
 * Toda la tarjeta lleva al detalle, pero el único enlace es el título, para que los lectores de
 * pantalla no lo lean dos veces. La usan el listado (H02) y la portada (H01).
 */
@Component({
  selector: 'cv-news-card',
  imports: [RouterLink],
  templateUrl: './news-card.html',
  styleUrl: './news-card.scss',
})
export class NewsCard {
  /** La noticia que se enseña. */
  readonly news = input.required<NewsSummary>();
  /** Nivel del título: 2 en el listado (bajo el `h1`), 3 dentro de una sección de la portada. */
  readonly headingLevel = input<2 | 3>(2);
  /** Carga la imagen enseguida: solo para la primera tarjeta, que se ve sin bajar. */
  readonly eager = input(false);

  protected readonly typeLabels = NEWS_TYPE_LABELS;
  protected readonly image = computed(
    () => this.news().imageUrl ?? DEFAULT_IMAGES[this.news().type],
  );
  protected readonly date = computed(() => {
    const publishedAt = this.news().publishedAt;
    return publishedAt === null ? null : formatClubDateText(publishedAt);
  });
}
