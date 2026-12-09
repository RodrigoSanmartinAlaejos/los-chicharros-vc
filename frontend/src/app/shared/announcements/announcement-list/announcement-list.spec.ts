import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Announcement } from '../announcements.api';
import { AnnouncementList } from './announcement-list';

const ANNOUNCEMENTS: Announcement[] = [
  {
    id: 7,
    audience: 'TEAM',
    team: {
      id: 41,
      name: 'Los Chicharros V.C.',
      ownClub: true,
      crestUrl: null,
      category: { id: 5, name: 'Cadete', gender: 'FEMALE', sortOrder: 5 },
      seasonId: 1,
    },
    recipient: null,
    title: 'Convocatoria del sábado',
    body: 'A las 9:30 en el pabellón.',
    author: 'Marta L.',
    publishedAt: '2026-12-02T10:00:00Z',
    forPerson: null,
  },
  {
    id: 8,
    audience: 'PERSON',
    team: null,
    recipient: { id: 11, displayName: 'Lucía M.', photoUrl: null },
    title: 'Hay que traer la equipación azul',
    body: 'Para el sábado.',
    author: 'Marta L.',
    publishedAt: '2026-11-28T10:00:00Z',
    forPerson: null,
  },
];

describe('AnnouncementList', () => {
  it('enseña a quién va y cuándo, y borra tras confirmar', async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(AnnouncementList);
    fixture.componentRef.setInput('announcements', ANNOUNCEMENTS);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    const removed: number[] = [];
    fixture.componentInstance.removed.subscribe((a) => removed.push(a.id));

    const metas = Array.from(page.querySelectorAll('.item__meta')).map((m) =>
      m.textContent?.replace(/\s+/g, ' ').trim(),
    );
    expect(metas).toEqual(['Cadete femenina · 2 dic', 'Lucía M. · 28 nov']);

    (page.querySelector('.link-button--danger') as HTMLButtonElement).click();
    await fixture.whenStable();
    (page.querySelector('.button--danger') as HTMLButtonElement).click();
    http.expectOne({ method: 'DELETE', url: '/api/v1/announcements/7' }).flush(null);
    await fixture.whenStable();

    expect(removed).toEqual([7]);
    http.verify();
  });
});
