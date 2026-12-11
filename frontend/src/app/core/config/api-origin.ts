import { FetchBackend, HttpBackend, HttpEvent, HttpRequest } from '@angular/common/http';
import { Injectable, InjectionToken, REQUEST, inject } from '@angular/core';
import { Observable } from 'rxjs';

/**
 * Origen de la API para las peticiones a `/api`. En el navegador es vacío: se llama a la ruta
 * relativa y el servidor SSR la reenvía (ADR-004). En el servidor es `API_URL`, porque Node no
 * tiene una página desde la que resolver rutas relativas (reglas técnicas, regla 4 de Angular).
 */
export const API_ORIGIN = new InjectionToken<string>('API_ORIGIN', {
  providedIn: 'root',
  factory: () => '',
});

/**
 * En el servidor, manda a `API_URL` las peticiones a `/api/` justo antes de enviarlas. Va en el
 * backend y no en un interceptor porque los interceptores propios se ejecutan antes que la caché
 * de transferencia de Angular: con la URL absoluta, la respuesta se guardaría con una clave que el
 * navegador, que pide la ruta relativa, no encontraría, y repetiría la petición al hidratar (#46).
 *
 * Antes de llegar aquí, Angular ya ha convertido la ruta relativa en absoluta con el host de la
 * página (`relativeUrlsTransformerInterceptorFn` de `@angular/platform-server`): `/api/v1/news`
 * llega como `https://<web>/api/v1/news`. Por eso también se reconocen las URL absolutas del
 * propio host; si no, el SSR se llamaría a sí mismo por internet (encontrado con k6 en el #125).
 */
@Injectable()
export class ApiOriginBackend implements HttpBackend {
  private readonly next = inject(FetchBackend);
  private readonly origin = inject(API_ORIGIN);
  private readonly request = inject(REQUEST, { optional: true });

  handle(req: HttpRequest<unknown>): Observable<HttpEvent<unknown>> {
    const path = this.origin ? this.apiPath(req.url) : null;
    if (path === null) {
      return this.next.handle(req);
    }
    return this.next.handle(req.clone({ url: this.origin + path }));
  }

  /** La ruta `/api/…` (con su consulta) si la petición va a la API de esta web; si no, `null`. */
  private apiPath(url: string): string | null {
    if (url.startsWith('/api/')) {
      return url;
    }
    if (!this.request) {
      return null;
    }
    const page = new URL(this.request.url);
    // Con base, una ruta relativa que no es de la API también se puede leer sin lanzar error
    const target = new URL(url, page);
    if (target.origin !== page.origin || !target.pathname.startsWith('/api/')) {
      return null;
    }
    return target.pathname + target.search;
  }
}
