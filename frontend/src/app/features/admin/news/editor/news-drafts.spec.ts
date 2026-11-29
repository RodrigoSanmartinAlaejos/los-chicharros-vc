import { PLATFORM_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { NewsDraft, NewsDrafts } from './news-drafts';

const DRAFT: NewsDraft = {
  title: 'Jornada de puertas abiertas',
  summary: 'Ven a probar el voleibol.',
  type: 'EVENT',
  featured: false,
  content: 'El **sábado**.',
  savedAt: '2026-11-29T21:10:00Z',
};

describe('NewsDrafts', () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => localStorage.clear());

  function drafts(platform = 'browser') {
    TestBed.configureTestingModule({ providers: [{ provide: PLATFORM_ID, useValue: platform }] });
    return TestBed.inject(NewsDrafts);
  }

  it('guarda, recupera y borra un borrador por noticia', () => {
    const service = drafts();

    expect(service.save('nueva', DRAFT)).toBe(true);
    expect(service.save(7, { ...DRAFT, title: 'Otra' })).toBe(true);

    expect(service.load('nueva')).toEqual(DRAFT);
    expect(service.load(7)?.title).toBe('Otra');
    service.clear('nueva');
    expect(service.load('nueva')).toBeNull();
    expect(service.load(7)).not.toBeNull();
  });

  it('no falla si lo guardado está roto o el almacenamiento no deja escribir', () => {
    const service = drafts();
    localStorage.setItem('cv-news-draft:7', '{roto');
    expect(service.load(7)).toBeNull();

    const setItem = vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('Lleno', 'QuotaExceededError');
    });
    try {
      expect(service.save(7, DRAFT)).toBe(false);
    } finally {
      setItem.mockRestore();
    }
  });

  it('en el servidor no guarda nada', () => {
    const service = drafts('server');

    expect(service.save(7, DRAFT)).toBe(false);
    expect(localStorage.length).toBe(0);
    expect(service.load(7)).toBeNull();
  });
});
