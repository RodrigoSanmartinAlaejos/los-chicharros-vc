import { TestBed } from '@angular/core/testing';
import { Meta } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { APP_ENV, type AppEnv } from './core/config/app-env';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([])],
    }).compileComponents();
  });

  it('ofrece un enlace para saltar al contenido', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const skip = (fixture.nativeElement as HTMLElement).querySelector('a.skip-link');

    expect(skip?.getAttribute('href')).toBe('#contenido');
  });

  it('pide a los buscadores que no indexen la web fuera de producción', () => {
    TestBed.createComponent(App);

    expect(TestBed.inject(Meta).getTag('name="robots"')?.content).toBe('noindex, nofollow');
  });

  function banner(appEnv: AppEnv): HTMLElement | null {
    TestBed.overrideProvider(APP_ENV, { useValue: appEnv });
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    return (fixture.nativeElement as HTMLElement).querySelector('.env-banner');
  }

  it('enseña la franja «Entorno de pruebas» en staging', () => {
    expect(banner('staging')?.textContent).toContain('Entorno de pruebas');
  });

  it('no enseña la franja en producción', () => {
    expect(banner('prod')).toBeNull();
  });

  it('no enseña la franja en local', () => {
    expect(banner('dev')).toBeNull();
  });
});
