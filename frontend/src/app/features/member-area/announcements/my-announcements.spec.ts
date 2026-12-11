import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Announcement } from '../../../shared/announcements/announcements.api';
import { MyAnnouncements } from './my-announcements';

const announcement = (id: number): Announcement => ({
  id,
  audience: 'CLUB',
  team: null,
  recipient: null,
  title: `Aviso ${id}`,
  body: 'Texto',
  author: 'Comunicación',
  publishedAt: '2026-11-28T10:00:00Z',
  forPerson: null,
});

describe('MyAnnouncements', () => {
  it('enseña mis avisos y carga más con «Ver más»', async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(MyAnnouncements);
    http
      .expectOne((r) => r.url === '/api/v1/me/announcements' && r.params.get('page') === '0')
      .flush({ content: [announcement(2)], page: 0, size: 20, totalElements: 2, totalPages: 2 });
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;

    expect(page.querySelectorAll('cv-announcement-card')).toHaveLength(1);
    (page.querySelector('.more') as HTMLButtonElement).click();
    http
      .expectOne((r) => r.url === '/api/v1/me/announcements' && r.params.get('page') === '1')
      .flush({ content: [announcement(1)], page: 1, size: 20, totalElements: 2, totalPages: 2 });
    await fixture.whenStable();

    expect(Array.from(page.querySelectorAll('h3')).map((h) => h.textContent?.trim())).toEqual([
      'Aviso 2',
      'Aviso 1',
    ]);
    expect(page.querySelector('.more')).toBeNull();
    http.verify();
  });

  it('lo explica si aún no hay avisos', async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(MyAnnouncements);
    http
      .expectOne((r) => r.url === '/api/v1/me/announcements')
      .flush({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 });
    await fixture.whenStable();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain(
      'Todavía no tienes avisos',
    );
  });
});
