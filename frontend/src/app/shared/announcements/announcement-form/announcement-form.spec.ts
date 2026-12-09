import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Announcement } from '../announcements.api';
import { AnnouncementForm, AnnouncementTarget } from './announcement-form';

const TARGETS: AnnouncementTarget[] = [
  { key: 'club', label: 'Todo el club', audience: 'CLUB' },
  { key: 'team-41', label: 'Cadete femenina', group: 'Equipos', audience: 'TEAM', teamId: 41 },
];

describe('AnnouncementForm', () => {
  let http: HttpTestingController;
  let fixture: ComponentFixture<AnnouncementForm>;
  let page: HTMLElement;

  async function render(searchPeople = false) {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(AnnouncementForm);
    fixture.componentRef.setInput('targets', TARGETS);
    fixture.componentRef.setInput('searchPeople', searchPeople);
    fixture.componentRef.setInput('hint', 'Puedes avisar a todo el club o un equipo.');
    await fixture.whenStable();
    page = fixture.nativeElement as HTMLElement;
  }

  function fill(selector: string, value: string) {
    const element = page.querySelector(selector) as HTMLInputElement | HTMLSelectElement;
    element.value = value;
    element.dispatchEvent(new Event(element instanceof HTMLSelectElement ? 'change' : 'input'));
  }

  const submit = () =>
    (page.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));

  afterEach(() => http.verify());

  it('publica a un equipo, cuenta los caracteres y avisa al acabar', async () => {
    await render();
    const published: Announcement[] = [];
    fixture.componentInstance.published.subscribe((a) => published.push(a));

    expect(Array.from(page.querySelectorAll('optgroup')).map((g) => g.label)).toEqual(['Equipos']);
    fill('#announcement-target', 'team-41');
    fill('#announcement-title', 'Entreno el sábado');
    fill('#announcement-body', 'A las 10:00.');
    await fixture.whenStable();
    expect(page.querySelector('.composer__count')?.textContent?.trim()).toBe('12 / 5000');
    submit();

    const request = http.expectOne({ method: 'POST', url: '/api/v1/announcements' });
    expect(request.request.body).toEqual({
      audience: 'TEAM',
      teamId: 41,
      recipientId: null,
      title: 'Entreno el sábado',
      body: 'A las 10:00.',
    });
    request.flush({ id: 5, title: 'Entreno el sábado' });
    await fixture.whenStable();

    expect(published.map((a) => a.id)).toEqual([5]);
    expect((page.querySelector('#announcement-title') as HTMLInputElement).value).toBe('');
  });

  it('no publica sin título ni mensaje', async () => {
    await render();
    fill('#announcement-target', 'club');
    submit();
    await fixture.whenStable();

    expect(page.querySelector('#announcement-title')?.getAttribute('aria-invalid')).toBe('true');
    expect(page.querySelector('#announcement-body')?.getAttribute('aria-invalid')).toBe('true');
  });

  it('busca a una persona por su nombre y le publica', async () => {
    await render(true);
    fill('#announcement-target', 'buscar-persona');
    await fixture.whenStable();
    fill('#announcement-search', 'garcia');
    await new Promise((resolve) => setTimeout(resolve, 350));
    http
      .expectOne(
        (r) => r.url === '/api/v1/announcements/recipients' && r.params.get('search') === 'garcia',
      )
      .flush([{ id: 36, fullName: 'Nerea García Delgado' }]);
    await fixture.whenStable();

    expect((page.querySelector('#announcement-recipient') as HTMLSelectElement).value).toBe('36');
    fill('#announcement-title', 'Cuota');
    fill('#announcement-body', 'Queda pendiente.');
    submit();
    expect(http.expectOne('/api/v1/announcements').request.body).toMatchObject({
      audience: 'PERSON',
      teamId: null,
      recipientId: 36,
    });
  });
});
