import { FetchBackend, HttpBackend, HttpEvent, HttpRequest } from '@angular/common/http';
import { Injectable, InjectionToken, inject } from '@angular/core';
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
 * En el servidor, añade el origen de la API a las peticiones relativas a `/api/` justo antes de
 * enviarlas. Va en el backend y no en un interceptor porque los interceptores propios se ejecutan
 * antes que la caché de transferencia de Angular: con la URL absoluta, la respuesta se guardaría
 * con una clave que el navegador, que pide la ruta relativa, no encontraría, y repetiría la
 * petición al hidratar (#46).
 */
@Injectable()
export class ApiOriginBackend implements HttpBackend {
  private readonly next = inject(FetchBackend);
  private readonly origin = inject(API_ORIGIN);

  handle(req: HttpRequest<unknown>): Observable<HttpEvent<unknown>> {
    if (!this.origin || !req.url.startsWith('/api/')) {
      return this.next.handle(req);
    }
    return this.next.handle(req.clone({ url: this.origin + req.url }));
  }
}
