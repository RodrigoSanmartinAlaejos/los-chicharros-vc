import { DOCUMENT } from '@angular/common';
import { REQUEST } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Meta } from '@angular/platform-browser';
import { OpenGraphService } from './open-graph.service';

describe('OpenGraphService', () => {
  function content(property: string): string | undefined {
    return TestBed.inject(Meta).getTag(`property="${property}"`)?.content;
  }

  afterEach(() => {
    for (const tag of Array.from(TestBed.inject(DOCUMENT).head.querySelectorAll('meta'))) {
      tag.remove();
    }
  });

  it('en el servidor usa el origen de la petición para las URL', () => {
    TestBed.configureTestingModule({
      providers: [
        { provide: REQUEST, useValue: new Request('https://loschicharros.example/?utm=x') },
      ],
    });

    TestBed.inject(OpenGraphService).set({
      title: 'Los Chicharros V.C.',
      description: 'Club de voleibol.',
      path: '/',
    });

    expect(content('og:title')).toBe('Los Chicharros V.C.');
    expect(content('og:description')).toBe('Club de voleibol.');
    expect(content('og:type')).toBe('website');
    expect(content('og:url')).toBe('https://loschicharros.example/');
    expect(content('og:image')).toBe('https://loschicharros.example/og-image.png');
    expect(content('og:locale')).toBe('es_ES');
    expect(TestBed.inject(Meta).getTag('name="twitter:card"')?.content).toBe('summary_large_image');
  });

  it('en el navegador usa el origen de la página y respeta una imagen absoluta', () => {
    const service = TestBed.inject(OpenGraphService);
    const origin = TestBed.inject(DOCUMENT).location.origin;

    service.set({
      title: 'Victoria',
      description: 'Crónica.',
      path: '/noticias/victoria',
      image: 'https://res.cloudinary.com/demo/image/upload/x.jpg',
      type: 'article',
    });

    expect(content('og:url')).toBe(`${origin}/noticias/victoria`);
    expect(content('og:image')).toBe('https://res.cloudinary.com/demo/image/upload/x.jpg');
    expect(content('og:type')).toBe('article');
  });
});
