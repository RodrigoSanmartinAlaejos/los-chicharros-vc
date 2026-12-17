import { TestBed } from '@angular/core/testing';
import { FormResult, FormStreak } from './form-streak';

describe('FormStreak', () => {
  function render(form: FormResult[]) {
    TestBed.configureTestingModule({ imports: [FormStreak] });
    const fixture = TestBed.createComponent(FormStreak);
    fixture.componentRef.setInput('form', form);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('pinta un chip por partido, G en verde y P en rojo, el más reciente primero', () => {
    const streak = render(['W', 'W', 'L', 'W', 'L']);

    const chips = Array.from(streak.querySelectorAll('.result'));
    expect(chips.map((chip) => chip.textContent)).toEqual(['G', 'G', 'P', 'G', 'P']);
    expect(chips[0].classList).toContain('result--won');
    expect(chips[2].classList).toContain('result--lost');
    expect(streak.querySelector('[role="img"]')?.getAttribute('aria-label')).toBe(
      'Racha, del más reciente al más antiguo: ganado, ganado, perdido, ganado, perdido',
    );
  });

  it('tiene una versión compacta para las tablas', () => {
    TestBed.configureTestingModule({ imports: [FormStreak] });
    const fixture = TestBed.createComponent(FormStreak);
    fixture.componentRef.setInput('form', ['W']);
    fixture.componentRef.setInput('compact', true);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).querySelector('.streak')?.classList).toContain(
      'streak--compact',
    );
  });

  it('sin partidos no pinta nada', () => {
    expect(render([]).querySelector('.streak')).toBeNull();
  });
});
