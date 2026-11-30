import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { RESPONSE_INIT } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Meta, Title } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { News } from '../news.models';
import { NewsDetail } from './news-detail';

const NEWS: News = {
  id: 3,
  title: 'Las cadetes remontan ante el CV Alisios',
  slug: 'las-cadetes-remontan',
  summary: 'Victoria 3-2 tras ir dos sets abajo.',
  imageUrl: '/api/images/news/cadetes.jpg',
  type: 'MATCH_REPORT',
  featured: false,
  publishedAt: '2026-11-14T10:00:00Z',
  contentHtml: '<h2>Parciales</h2>\n<ul><li>21-25 · 23-25 · 25-19</li></ul>\n',
};

describe('NewsDetail', () => {
  let http: HttpTestingController;
  let response: { status?: number };

  async function open(slug: string) {
    response = {};
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([{ path: 'noticias/:slug', component: NewsDetail }]),
        { provide: RESPONSE_INIT, useValue: response },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(`/noticias/${slug}`);
    return { harness, page: harness.routeNativeElement as HTMLElement };
  }

  afterEach(() => {
    http.verify();
    for (const tag of Array.from(document.head.querySelectorAll('meta'))) {
      tag.remove();
    }
  });

  it('enseña la noticia con su cuerpo y pone título, descripción y Open Graph', async () => {
    const { harness, page } = await open('las-cadetes-remontan');
    expect(page.querySelector('[role=status]')?.textContent).toContain('Cargando la noticia');

    http.expectOne('/api/v1/news/by-slug/las-cadetes-remontan').flush(NEWS);
    harness.detectChanges();

    expect(page.querySelector('h1')?.textContent).toBe(NEWS.title);
    expect(page.querySelector('.article__type')?.textContent).toBe('Crónica');
    expect(page.querySelector('time')?.textContent).toBe('14 de noviembre de 2026');
    expect(page.querySelector('img')?.getAttribute('src')).toBe(NEWS.imageUrl);
    expect(page.querySelector('.prose h2')?.textContent).toBe('Parciales');
    expect(page.querySelector('a[href="/noticias"]')?.textContent).toContain('Volver a noticias');

    const meta = TestBed.inject(Meta);
    expect(TestBed.inject(Title).getTitle()).toBe(`${NEWS.title} · Los Chicharros V.C.`);
    expect(meta.getTag('name="description"')?.content).toBe(NEWS.summary);
    expect(meta.getTag('property="og:type"')?.content).toBe('article');
    expect(meta.getTag('property="og:title"')?.content).toBe(NEWS.title);
    expect(meta.getTag('property="og:url"')?.content).toBe(
      `${location.origin}/noticias/las-cadetes-remontan`,
    );
    expect(meta.getTag('property="og:image"')?.content).toBe(
      `${location.origin}/api/images/news/cadetes.jpg`,
    );
    expect(response.status).toBeUndefined();
  });

  it('sin imagen usa la ilustración en la página y la imagen general al compartir', async () => {
    const { harness, page } = await open('x');
    http.expectOne('/api/v1/news/by-slug/x').flush({ ...NEWS, imageUrl: null, type: 'EVENT' });
    harness.detectChanges();

    expect(page.querySelector('img')?.getAttribute('src')).toBe(
      '/assets/imagenes/noticia-evento.svg',
    );
    expect(TestBed.inject(Meta).getTag('property="og:image"')?.content).toBe(
      `${location.origin}/og-image.png`,
    );
  });

  it('responde 404 si la noticia no existe o no está publicada', async () => {
    const { harness, page } = await open('borrador');
    http
      .expectOne('/api/v1/news/by-slug/borrador')
      .flush({ status: 404 }, { status: 404, statusText: 'Not Found' });
    harness.detectChanges();

    expect(page.querySelector('h1')?.textContent).toBe('Esta noticia no existe');
    expect(page.querySelector('a[href="/noticias"]')).not.toBeNull();
    expect(response.status).toBe(404);
    expect(TestBed.inject(Title).getTitle()).toBe('Noticia no encontrada · Los Chicharros V.C.');
  });

  it('avisa si la API falla', async () => {
    const { harness, page } = await open('x');
    http
      .expectOne('/api/v1/news/by-slug/x')
      .flush({ status: 500 }, { status: 500, statusText: 'Server Error' });
    harness.detectChanges();

    expect(page.querySelector('[role=alert] h1')?.textContent).toBe(
      'No se ha podido cargar la noticia',
    );
    expect(response.status).toBe(503);
  });

  it('comparte con el menú del sistema o, si no lo hay, copia el enlace', async () => {
    const { harness, page } = await open('las-cadetes-remontan');
    http.expectOne('/api/v1/news/by-slug/las-cadetes-remontan').flush(NEWS);
    harness.detectChanges();
    const button = page.querySelector('.article__actions button') as HTMLButtonElement;

    const share = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'share', { value: share, configurable: true });
    button.click();
    await harness.fixture.whenStable();
    expect(share).toHaveBeenCalledWith({
      title: NEWS.title,
      text: NEWS.summary,
      url: location.href,
    });
    expect(page.querySelector('.article__notice')).toBeNull();

    Object.defineProperty(navigator, 'share', { value: undefined, configurable: true });
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true });
    button.click();
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(writeText).toHaveBeenCalledWith(location.href);
    expect(page.querySelector('.article__notice')?.textContent).toContain('Enlace copiado');
  });
});
