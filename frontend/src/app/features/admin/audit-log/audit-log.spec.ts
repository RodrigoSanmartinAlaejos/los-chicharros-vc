import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { Page } from '../../../shared/page';
import { AuditLog } from './audit-log';
import { formatSnapshot } from './audit-log.format';
import { AuditLogEntry } from './audit-log.models';

const URL = '/api/v1/admin/audit-log';
const SUMMARY = 'Cadete F. · Los Chicharros V.C. - Roque Vóley · jornada 1';
const ENTRIES: AuditLogEntry[] = [
  {
    id: 3,
    entityType: 'MATCH',
    entityId: 20,
    summary: SUMMARY,
    action: 'RESULT_CORRECTED',
    oldValue: {
      status: 'FINISHED',
      homeSets: 3,
      awaySets: 1,
      sets: [
        { number: 1, homePoints: 25, awayPoints: 20 },
        { number: 2, homePoints: 23, awayPoints: 25 },
        { number: 3, homePoints: 25, awayPoints: 18 },
        { number: 4, homePoints: 25, awayPoints: 22 },
      ],
      forfeitedTeamId: null,
    },
    newValue: {
      status: 'POSTPONED',
      homeSets: null,
      awaySets: null,
      sets: [],
      forfeitedTeamId: null,
    },
    changedBy: 'admin@loschicharros.test',
    changedAt: '2026-12-13T18:05:00Z',
  },
  {
    id: 1,
    entityType: 'MATCH',
    entityId: 20,
    summary: SUMMARY,
    action: 'RESULT_ENTERED',
    oldValue: null,
    newValue: { status: 'FINISHED', homeSets: 3, awaySets: 1, sets: [], forfeitedTeamId: null },
    changedBy: 'Marta L.',
    changedAt: '2026-12-13T17:00:00Z',
  },
];

function page(content: AuditLogEntry[], totalPages = 1): Page<AuditLogEntry> {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages };
}

describe('AuditLog', () => {
  let http: HttpTestingController;

  async function render(entityId: string | null = null) {
    TestBed.configureTestingModule({
      imports: [AuditLog],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { queryParamMap: convertToParamMap(entityId ? { entityId } : {}) },
          },
        },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(AuditLog);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  afterEach(() => http.verify());

  it('enseña cada cambio con quién, la acción y los valores legibles (H43)', async () => {
    const { fixture, page: root } = await render();
    const request = http.expectOne((r) => r.url === URL);
    expect(request.request.params.get('entityId')).toBeNull();
    expect(request.request.params.get('action')).toBeNull();
    request.flush(page(ENTRIES));
    await fixture.whenStable();

    const rows = root.querySelectorAll('tbody tr');
    expect(rows).toHaveLength(2);
    expect(rows[0].textContent).toContain('admin@loschicharros.test');
    expect(rows[0].querySelector('.badge')?.textContent).toContain('Corregido');
    expect(rows[0].textContent).toContain('3-1 (25-20, 23-25, 25-18, 25-22)');
    expect(rows[0].textContent).toContain('Aplazado');
    expect(rows[1].textContent).toContain('Marta L.');
    expect(rows[1].querySelector('.badge')?.textContent).toContain('Introducido');
    expect(rows[1].textContent).toContain('—');
    expect(rows[1].textContent).toContain('3-1 (sin puntos por set)');
    expect(root.textContent).toContain('nadie puede editarlo ni borrarlo');
  });

  it('filtra por acción', async () => {
    const { fixture, page: root } = await render();
    http.expectOne((r) => r.url === URL).flush(page(ENTRIES));
    await fixture.whenStable();

    const select = root.querySelector('#audit-action') as HTMLSelectElement;
    select.value = select.options[3].value;
    select.dispatchEvent(new Event('change'));

    const filtered = http.expectOne((r) => r.url === URL);
    expect(filtered.request.params.get('action')).toBe('FORFEIT_RECORDED');
    filtered.flush(page([]));
    await fixture.whenStable();
    expect(root.textContent).toContain('Todavía no hay cambios que coincidan.');
  });

  it('llega desde un partido con su chip, y el chip quita el filtro', async () => {
    const { fixture, page: root } = await render('20');
    const request = http.expectOne((r) => r.url === URL);
    expect(request.request.params.get('entityType')).toBe('MATCH');
    expect(request.request.params.get('entityId')).toBe('20');
    request.flush(page(ENTRIES));
    await fixture.whenStable();

    expect(root.querySelector('.chip')?.textContent).toContain(`Partido: ${SUMMARY}`);
    (root.querySelector('.chip__remove') as HTMLButtonElement).click();
    const all = http.expectOne((r) => r.url === URL);
    expect(all.request.params.get('entityId')).toBeNull();
    all.flush(page(ENTRIES));
    await fixture.whenStable();
    expect(root.querySelector('.chip')).toBeNull();
  });

  it('pagina', async () => {
    const { fixture, page: root } = await render();
    http.expectOne((r) => r.url === URL).flush(page(ENTRIES, 2));
    await fixture.whenStable();

    const next = Array.from(root.querySelectorAll<HTMLButtonElement>('.pager button')).find(
      (button) => button.textContent?.includes('Siguiente'),
    ) as HTMLButtonElement;
    next.click();
    expect(http.expectOne((r) => r.url === URL).request.params.get('page')).toBe('1');
  });
});

describe('formatSnapshot', () => {
  it('describe una incomparecencia y los estados sin resultado', () => {
    expect(
      formatSnapshot({
        status: 'FORFEITED',
        homeSets: 0,
        awaySets: 3,
        sets: [],
        forfeitedTeamId: 6,
      }),
    ).toBe('0-3 · no se presentó el local');
    expect(
      formatSnapshot({
        status: 'CANCELLED',
        homeSets: null,
        awaySets: null,
        forfeitedTeamId: null,
      }),
    ).toBe('Cancelado');
    expect(formatSnapshot(null)).toBe('—');
  });
});
