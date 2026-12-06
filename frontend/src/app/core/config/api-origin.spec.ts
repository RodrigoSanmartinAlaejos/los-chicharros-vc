import { FetchBackend, HttpRequest, HttpResponse } from '@angular/common/http';
import { REQUEST } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { API_ORIGIN, ApiOriginBackend } from './api-origin';

describe('ApiOriginBackend', () => {
  function send(url: string, origin?: string, page?: string): string {
    const sent: string[] = [];
    TestBed.configureTestingModule({
      providers: [
        ApiOriginBackend,
        {
          provide: FetchBackend,
          useValue: {
            handle: (req: HttpRequest<unknown>) => {
              sent.push(req.url);
              return of(new HttpResponse({ status: 200 }));
            },
          },
        },
        ...(origin === undefined ? [] : [{ provide: API_ORIGIN, useValue: origin }]),
        ...(page === undefined ? [] : [{ provide: REQUEST, useValue: new Request(page) }]),
      ],
    });
    TestBed.inject(ApiOriginBackend).handle(new HttpRequest('GET', url)).subscribe();
    return sent[0];
  }

  it('sin origen deja la ruta relativa', () => {
    expect(send('/api/v1/news')).toBe('/api/v1/news');
  });

  it('en el servidor llama a la URL de la API', () => {
    expect(send('/api/v1/news', 'https://api.example.com')).toBe(
      'https://api.example.com/api/v1/news',
    );
  });

  it('no toca las peticiones que no son de la API', () => {
    expect(send('/escudo.svg', 'https://api.example.com')).toBe('/escudo.svg');
  });

  it('manda a la API la URL absoluta que Angular arma con el host de la página', () => {
    expect(
      send(
        'https://web.example.com/api/v1/news?page=0&size=6',
        'https://api.example.com',
        'https://web.example.com/noticias',
      ),
    ).toBe('https://api.example.com/api/v1/news?page=0&size=6');
  });

  it('no toca las URL absolutas de otros hosts', () => {
    expect(
      send(
        'https://otro.example.com/api/v1/news',
        'https://api.example.com',
        'https://web.example.com/',
      ),
    ).toBe('https://otro.example.com/api/v1/news');
  });

  it('no toca las URL absolutas del propio host que no son de la API', () => {
    expect(
      send(
        'https://web.example.com/escudo.svg',
        'https://api.example.com',
        'https://web.example.com/',
      ),
    ).toBe('https://web.example.com/escudo.svg');
  });
});
