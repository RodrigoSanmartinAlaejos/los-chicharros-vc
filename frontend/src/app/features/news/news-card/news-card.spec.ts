import { ComponentRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { NewsSummary } from '../news.models';
import { NewsCard } from './news-card';

const NEWS: NewsSummary = {
  id: 3,
  title: 'Las cadetes remontan ante el CV Alisios',
  slug: 'las-cadetes-remontan-ante-el-cv-alisios',
  summary: 'Victoria 3-2 tras ir dos sets abajo.',
  imageUrl: null,
  type: 'MATCH_REPORT',
  featured: false,
  publishedAt: '2026-11-14T10:00:00Z',
};

describe('NewsCard', () => {
  function render(news: NewsSummary) {
    TestBed.configureTestingModule({ imports: [NewsCard], providers: [provideRouter([])] });
    const fixture = TestBed.createComponent(NewsCard);
    const ref: ComponentRef<NewsCard> = fixture.componentRef;
    ref.setInput('news', news);
    fixture.detectChanges();
    return { fixture, ref, card: fixture.nativeElement as HTMLElement };
  }

  it('enseña tipo, título con enlace al detalle, fecha del club y resumen', () => {
    const { card } = render(NEWS);

    expect(card.querySelector('.news-card__type')?.textContent).toBe('Crónica');
    const link = card.querySelector('h2 a') as HTMLAnchorElement;
    expect(link.textContent).toBe(NEWS.title);
    expect(link.getAttribute('href')).toBe('/noticias/las-cadetes-remontan-ante-el-cv-alisios');
    const time = card.querySelector('time') as HTMLTimeElement;
    expect(time.textContent).toBe('14 nov 2026');
    expect(time.getAttribute('datetime')).toBe(NEWS.publishedAt);
    expect(card.querySelector('p')?.textContent).toBe(NEWS.summary);
    expect(card.querySelectorAll('a')).toHaveLength(1);
  });

  it('usa la ilustración del tipo si la noticia no tiene imagen', () => {
    const { card, ref, fixture } = render({ ...NEWS, type: 'EVENT' });
    const image = card.querySelector('img') as HTMLImageElement;
    expect(image.getAttribute('src')).toBe('/assets/imagenes/noticia-evento.svg');
    expect(image.getAttribute('alt')).toBe('');
    expect(image.getAttribute('loading')).toBe('lazy');

    ref.setInput('news', { ...NEWS, imageUrl: '/api/images/news/x.png' });
    ref.setInput('eager', true);
    fixture.detectChanges();
    expect(image.getAttribute('src')).toBe('/api/images/news/x.png');
    expect(image.getAttribute('loading')).toBeNull();
  });

  it('en la versión compacta no lleva resumen', () => {
    const { card, ref, fixture } = render(NEWS);
    ref.setInput('variant', 'compact');
    fixture.detectChanges();

    expect(fixture.nativeElement.classList).toContain('compact');
    expect(card.querySelector('.news-card__summary')).toBeNull();
    expect(card.querySelector('time')?.textContent).toBe('14 nov 2026');
  });

  it('pone el título como h3 dentro de una sección', () => {
    const { card, ref, fixture } = render(NEWS);
    ref.setInput('headingLevel', 3);
    fixture.detectChanges();

    expect(card.querySelector('h2')).toBeNull();
    expect(card.querySelector('h3 a')?.textContent).toBe(NEWS.title);
  });
});
