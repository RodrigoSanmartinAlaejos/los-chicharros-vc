// Prueba de rendimiento de las lecturas públicas (#125, RNF-01 y RNF-02). Cómo se lanza y las
// reglas, en docs/07-desarrollo/guia-tests.md («Rendimiento»). Solo contra staging o en local,
// nunca contra prod, y solo peticiones GET sin sesión.
import http from 'k6/http';
import { check, fail, sleep } from 'k6';

const BASE_URL = (__ENV.BASE_URL || '').replace(/\/+$/, '');

export const options = {
  stages: [
    // 5 usuarios a la vez: la carga de un club pequeño. Con 20, Render gratuito (0,1 CPU por
    // servicio) se satura y se mide su límite, no una regresión (decidido en el #125)
    { duration: '1m', target: 5 },
    { duration: '3m', target: 5 },
    { duration: '1m', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    'http_req_duration{type:api}': ['p(95)<500'],
    'http_req_duration{type:page}': ['p(95)<1000'],
  },
  summaryTrendStats: ['avg', 'med', 'p(95)', 'max'],
};

/** Comprueba la URL y elige una competición de la temporada activa para su clasificación. */
export function setup() {
  if (!BASE_URL) {
    fail('Falta BASE_URL: la URL de la web (por ejemplo, https://<web-staging>.onrender.com)');
  }
  const res = http.get(`${BASE_URL}/api/v1/competitions`, { tags: { type: 'setup' } });
  if (res.status !== 200) {
    fail(`GET /api/v1/competitions ha dado ${res.status}: ¿están despiertos la web y la API?`);
  }
  const competitions = res.json();
  if (!Array.isArray(competitions) || competitions.length === 0) {
    fail('No hay competiciones en la temporada activa: faltan los datos de ejemplo');
  }
  return { competitionId: competitions[0].id };
}

function page(path, name) {
  const res = http.get(`${BASE_URL}${path}`, { tags: { type: 'page', name } });
  check(res, { [`${name} 200`]: (r) => r.status === 200 });
}

function api(path, name) {
  const res = http.get(`${BASE_URL}${path}`, { tags: { type: 'api', name } });
  check(res, { [`${name} 200`]: (r) => r.status === 200 });
}

/** Un visitante: portada, noticias, equipos y clasificación, con pausas de 1 a 3 segundos. */
export default function (data) {
  page('/', 'portada');
  api('/api/v1/news?page=0', 'API noticias');
  pause();

  page('/noticias', 'noticias');
  pause();

  page('/equipos', 'equipos');
  api('/api/v1/teams?ownClub=true', 'API equipos');
  pause();

  page('/clasificacion', 'clasificación');
  api(`/api/v1/competitions/${data.competitionId}/standings`, 'API clasificación');
  pause();
}

function pause() {
  sleep(1 + Math.random() * 2);
}
