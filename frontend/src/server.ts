import './server/load-env';
import {
  AngularNodeAppEngine,
  createNodeRequestHandler,
  isMainModule,
  writeResponseToNodeResponse,
} from '@angular/ssr/node';
import express from 'express';
import { join } from 'node:path';
import { createApiProxy } from './server/api-proxy';
import { ServerConfig, parseTrustProxy, readServerConfig } from './server/server-config';
import { wakeApi } from './server/wake-api';

const browserDistFolder = join(import.meta.dirname, '../browser');

const app = express();
// Render pone delante un proxy con HTTPS y manda X-Forwarded-Proto y X-Forwarded-For: sin confiar
// en ellas, Angular construiría las URL de la petición con http (Open Graph, enlaces absolutos) y
// avisaría en cada visita. El host lo sigue validando NG_ALLOWED_HOSTS, y la IP del cliente la
// calcula Express con TRUST_PROXY
const angularApp = new AngularNodeAppEngine({
  trustProxyHeaders: ['x-forwarded-proto', 'x-forwarded-for'],
});

// La configuración se lee al usarla: si falta API_URL, el resto de la web sigue funcionando y el
// error sale en el log y en las peticiones a la API.
let config: ServerConfig | undefined;
function serverConfig(): ServerConfig {
  config ??= readServerConfig(process.env);
  return config;
}

// IP real del cliente detrás del proxy de Render (TRUST_PROXY); en local, la de la conexión
app.set('trust proxy', parseTrustProxy(process.env['TRUST_PROXY']));

/** Proxy de la API (ADR-004). En `pnpm start` lo hace antes proxy.conf.json. */
app.use(
  '/api',
  createApiProxy(() => serverConfig()),
);

/**
 * Serve static files from /browser
 */
app.use(
  express.static(browserDistFolder, {
    maxAge: '1y',
    index: false,
    redirect: false,
  }),
);

/**
 * Handle all other requests by rendering the Angular application.
 */
app.use((req, res, next) => {
  angularApp
    .handle(req)
    .then((response) => (response ? writeResponseToNodeResponse(response, res) : next()))
    .catch(next);
});

/**
 * Start the server if this module is the main entry point, or it is ran via PM2.
 * The server listens on the port defined by the `PORT` environment variable, or defaults to 4000.
 */
if (isMainModule(import.meta.url) || process.env['pm_id']) {
  const { apiUrl, appEnv } = serverConfig();
  const port = process.env['PORT'] || 4000;
  app.listen(port, (error) => {
    if (error) {
      throw error;
    }

    console.log(`Node Express server listening on http://localhost:${port} (${appEnv})`);
    // Sin await: el servidor ya atiende mientras la API despierta
    void wakeApi(apiUrl);
  });
}

/**
 * Request handler used by the Angular CLI (for dev-server and during build) or Firebase Cloud Functions.
 */
export const reqHandler = createNodeRequestHandler(app);
