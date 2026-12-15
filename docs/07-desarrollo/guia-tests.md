# Guía de tests

Última revisión: 2026-12-13.

Esta guía explica cómo se escribe, dónde vive y cómo se ejecuta cada tipo de test del proyecto. Las [pautas](../00-plan/pautas-proyecto.md) dicen qué tests exige la Definition of Done, y las [reglas técnicas](reglas-tecnicas.md) fijan los nombres y los entornos. La [matriz de permisos](../02-requisitos/matriz-permisos.md) es la fuente de los tests de seguridad.

## Resumen

| Tipo | Dónde vive | Herramienta | Comando | Cuándo se ejecuta | Qué bloquea si falla |
| --- | --- | --- | --- | --- | --- |
| Unitario (backend) | `backend/src/test/java`, `<Clase>Test` | JUnit 5, Mockito, AssertJ | `./mvnw test` | Cada push y PR (`backend-test`) | El PR |
| Integración (backend) | `backend/src/test/java`, `<Clase>IT` | Spring Boot Test, MockMvc, Testcontainers (MySQL 8.4) | `./mvnw verify` | Cada push y PR (`backend-test`) | El PR |
| Seguridad (backend) | `ContractRolesIT` (generado del contrato) | Igual que integración | `./mvnw verify` | Cada push y PR (`backend-test`) | El PR |
| Unitario y de componentes (frontend) | Junto al fichero: `<nombre>.spec.ts` | Vitest | `pnpm test` | Cada push y PR (`frontend-test`) | El PR |
| Extremo a extremo (E2E) | `frontend/e2e/` | Playwright | `pnpm exec playwright test` | PR de release `develop → main` (`e2e`) | La release |
| Smoke | `scripts/smoke.sh` | `curl` en GitHub Actions | `./scripts/smoke.sh <web> <api> <entorno>` | Después de cada despliegue a `staging` y `prod` | La release (en `staging`); obliga a volver atrás (en `prod`) |
| Rendimiento | `perf/` | k6 | `k6 run perf/public-read.js` | A mano, antes de cada release, contra `staging` | La release, hasta explicar o arreglar la regresión |

La pirámide se respeta: muchos unitarios (rápidos), bastantes de integración, pocos E2E y un único smoke por despliegue.

```mermaid
flowchart LR
  P["Push / PR"] --> U["Unitarios + integración + seguridad + Vitest"]
  R["PR de release develop → main"] --> E["E2E (Playwright)"]
  S["Antes de la release, en staging"] --> K["Rendimiento (k6)"]
  D["Después de cada despliegue"] --> SM["Smoke"]
```

## Reglas comunes

1. **Un test, una conducta.** El nombre dice el resultado y la condición: `should<Resultado>When<Condición>` en Java y `'should <resultado> when <condición>'` en TypeScript.
2. **Dado / Cuando / Entonces.** Cada test tiene esos tres bloques, separados por una línea en blanco o por los comentarios `// Dado`, `// Cuando` y `// Entonces`. Los criterios de aceptación de las historias ya vienen en ese formato y se convierten casi literalmente en tests.
3. **Independientes.** Ningún test depende del orden, de los datos de otro test ni de la hora real. Lo que dependa de la fecha recibe un `Clock` inyectado, y el test usa `Clock.fixed(...)`.
4. **Sin servicios externos.** Ningún test llama a Cloudinary, Brevo, Stripe ni a internet. En el perfil `test`, `ImageStorage` escribe en una carpeta temporal y `EmailSender` guarda los emails en memoria para que el test los compruebe.
5. **Sin datos reales.** Los emails son `@example.com` y las contraseñas de prueba solo existen en la semilla, en los fixtures o en `.env.example`.
6. **Un bug empieza por su test.** Un PR `fix/*` incluye primero el test que reproduce el error. Ese test falla antes del arreglo y pasa después.
7. **Prohibido desactivar tests a la ligera.** `@Disabled`, `it.skip` o `test.skip` solo se usan con un issue `tech-debt` enlazado en el mismo commit.
8. **Un test inestable es un bug.** Si un test falla a veces, se abre un issue y se arregla. No se añaden reintentos para taparlo (la única excepción es el reintento de Playwright en la CI, explicado abajo).

## Unitarios del backend

**Qué cubren:** la lógica de los servicios (cálculo de la clasificación, validaciones de negocio, estados de las cuotas), los validadores y los mappers. Es donde se mide la meta de cobertura del 70 %.

**Cómo se escriben:**

- Sin Spring: `@ExtendWith(MockitoExtension.class)`. La inyección por constructor permite crear el servicio con sus dependencias simuladas.
- Se simula (`@Mock`) solo lo que sale del servicio: repositorios, `ImageStorage`, `EmailSender`. Los `record` y las entidades se crean de verdad.
- Los casos parecidos van en un `@ParameterizedTest`, no en diez métodos copiados.
- Los datos de prueba salen de clases `<Entidad>Fixtures` en `src/test/java/.../support/`, para no repetir constructores largos.

```java
@ExtendWith(MockitoExtension.class)
class StandingServiceTest {

  @Mock private MatchRepository matchRepository;
  @InjectMocks private StandingService standingService;

  @ParameterizedTest
  @CsvSource({"3, 0, 3, 0", "3, 1, 3, 0", "3, 2, 2, 1"})
  void shouldAssignPointsWhenMatchEnds(int homeSets, int awaySets, int homePoints, int awayPoints) {
    // Dado
    var match = MatchFixtures.finished(homeSets, awaySets);

    // Cuando
    var points = standingService.pointsFor(match);

    // Entonces
    assertThat(points.home()).isEqualTo(homePoints);
    assertThat(points.away()).isEqualTo(awayPoints);
  }
}
```

**Cómo se ejecutan** (desde `backend/`; en PowerShell, `.\mvnw`):

```bash
./mvnw test                                                 # todos los unitarios
./mvnw test -Dtest=StandingServiceTest                      # una clase
./mvnw test -Dtest='StandingServiceTest#shouldAssignPoints*' # un método
```

## Integración del backend

**Qué cubren:** el camino completo de una petición: HTTP, controlador, validación, servicio, repositorio y MySQL real. Además, arrancar el contexto con `ddl-auto: validate` comprueba que las entidades JPA y las migraciones Flyway coinciden.

**Cómo se escriben:**

- Todos heredan de una clase base común. Así Spring reutiliza un único contexto y un único contenedor MySQL para toda la suite, y los tests son mucho más rápidos. Por la misma razón, no se añade `@MockitoBean` en un test suelto: cambia la configuración y obliga a crear otro contexto.
- MySQL real con Testcontainers, nunca H2 (regla 16 de Java en las reglas técnicas). Docker tiene que estar arrancado.
- Cada test empieza con la base limpia: `DatabaseCleaner` vacía las tablas de negocio antes de cada test. En las de catálogo que carga una migración (`roles`, `categories`) solo borra las filas que añadieron los tests, así que un test no edita ni borra filas del catálogo: crea las suyas.
- No se usa `@Transactional` en los tests de endpoints. Si el test abre la transacción, el controlador serializa dentro de ella y se ocultan los `LazyInitializationException` que sí saldrían en producción (`open-in-view` está desactivado).
- Para tests de repositorio con consultas propias sí se puede usar `@Transactional` (se deshace al terminar).
- Para autenticarse, el test pide el token al servicio que emite los JWT, no al endpoint de login. El login tiene límite de 20 peticiones por minuto y rompería la suite. Solo los tests del propio login llaman a `/api/v1/auth/login`.
- Los contadores del login (intentos fallidos y peticiones por IP) viven en memoria: `AbstractIntegrationTest` los vacía antes de cada test, igual que la base de datos. Para simular otra IP, la petición lleva `.with(request -> { request.setRemoteAddr("203.0.113.7"); return request; })` (`LoginProtectionIT`). El paso del tiempo (los 15 minutos del bloqueo) se prueba en un test unitario con un `Clock` que avanza a mano (`LoginAttemptsTest`).

```java
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, DatabaseCleaner.class, AuthTokens.class})
public abstract class AbstractIntegrationTest {

  @Autowired protected MockMvc mockMvc;
  @Autowired protected AuthTokens authTokens;
  @Autowired private DatabaseCleaner databaseCleaner;

  @BeforeEach
  void cleanDatabase() {
    databaseCleaner.clean();
  }
}
```

```java
@TestComponent
public class DatabaseCleaner {

  /** Tablas que rellena una migración y que los tests no deben vaciar. */
  private static final Set<String> KEEP = Set.of("flyway_schema_history", "roles", "categories");

  /** Tablas de catálogo con id: el último id que cargaron las migraciones. */
  private static final Set<String> CATALOGS = Set.of("roles", "categories");

  private final JdbcTemplate jdbc;
  private Map<String, Long> baseline;

  public DatabaseCleaner(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public void clean() {
    var tables =
        jdbc.queryForList(
            "SELECT table_name FROM information_schema.tables"
                + " WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'",
            String.class);
    if (baseline == null) {
      baseline = readBaseline(tables);
    }
    // Todas las sentencias van por la misma conexión: FOREIGN_KEY_CHECKS es de sesión.
    jdbc.execute(
        (ConnectionCallback<Void>)
            connection -> {
              try (var statement = connection.createStatement()) {
                statement.execute("SET FOREIGN_KEY_CHECKS = 0");
                for (var table : tables) {
                  if (!KEEP.contains(table)) {
                    statement.execute("TRUNCATE TABLE `" + table + "`");
                  } else if (baseline.containsKey(table)) {
                    statement.execute(
                        "DELETE FROM `" + table + "` WHERE id > " + baseline.get(table));
                  }
                }
                statement.execute("SET FOREIGN_KEY_CHECKS = 1");
              }
              return null;
            });
  }

  private Map<String, Long> readBaseline(Iterable<String> tables) {
    var ids = new HashMap<String, Long>();
    for (var table : tables) {
      if (CATALOGS.contains(table)) {
        var max = jdbc.queryForObject("SELECT MAX(id) FROM `" + table + "`", Long.class);
        ids.put(table, max == null ? 0L : max);
      }
    }
    return ids;
  }
}
```

`AuthTokens` (también un `@TestComponent`) crea usuarios y devuelve access tokens firmados por el mismo servicio que usa la API: `authTokens.admin()` da la cabecera `Authorization` de un administrador, `createUser(email, contraseña, activa)` crea una cuenta y `bearer(id, roles)` firma un token con los roles que se quieran (por ejemplo, ninguno, para probar el 403). Todas estas clases, junto con `TestcontainersConfiguration` (pública), viven en `src/test/java/com/loschicharros/api/support/`:

| Clase | Para qué |
| --- | --- |
| `AbstractIntegrationTest` | Clase base: contexto y MySQL compartidos; antes de cada test limpia la base, el usuario actual y los emails |
| `DatabaseCleaner` | Vacía las tablas de negocio y quita del catálogo las filas que añadieron los tests |
| `AuthTokens` | Usuarios y access tokens para los tests de endpoints (desde #53) |
| `TestCurrentUser` | Usuario de la auditoría: el que fije el propio test (`currentUser.set(7)`) o, si no fija ninguno, el del token de la petición |
| `TempDirImageStorage` | `ImageStorage` que escribe en una carpeta temporal |
| `RecordingEmailSender` | `EmailSender` que guarda los emails en memoria (`emailSender.sent()`) |
| `probe/` | Entidad `AuditProbe` y endpoints `/test/probes` que solo existen en los tests, para probar los errores y la auditoría sin depender de un recurso real. Su tabla la crea `src/test/resources/db/testmigration/`, que solo carga el perfil `test` |
| `dependency_probes` (tabla) | Filas que apuntan a una temporada, una categoría o una instalación, como harán equipos y partidos. Sirve para probar el 409 al borrar algo en uso antes de que existan esas tablas; también la crea `db/testmigration/` |

Un test de endpoint queda así:

```java
class NewsControllerIT extends AbstractIntegrationTest {

  @Test
  void shouldReturnProblemDetailWhenTitleIsBlank() throws Exception {
    // Dado
    var admin = authTokens.admin();

    // Cuando
    var result =
        mockMvc.perform(
            post("/api/v1/news")
                .header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\": \"\", \"body\": \"Ganamos 3-1.\"}"));

    // Entonces
    result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.title").exists());
  }
}
```

**Cómo se ejecutan:**

```bash
./mvnw verify                                                        # unitarios + integración (lo que hace la CI)
./mvnw verify -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false    # solo integración
./mvnw verify -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Dit.test=NewsControllerIT
```

`maven-failsafe-plugin` ejecuta los `*IT` en la fase `verify`, y `maven-surefire-plugin` los `*Test` en la fase `test`.

## Seguridad del backend

**Qué cubren:** cada fila de la matriz de permisos (RNF-12). Quien no tiene sesión recibe 401, quien no tiene el rol recibe 403, y quien solo puede sobre lo propio recibe 403 sobre lo ajeno.

**Cómo se comprueban (T19, #217):** no se escribe un test por ruta y rol. `security/ContractRolesIT` lee el contrato (`docs/05-api/openapi-fase-3.yaml` desde H39, #282) y, con un `@TestFactory`, genera un test por cada operación con `bearerAuth` que ya existe en el código (las de `/v3/api-docs`) y por cada rol:

- Sin sesión: 401.
- Con una cuenta de cada uno de los 7 roles: los de `x-roles` (todos, si la operación no tiene `x-roles`) no reciben ni 401, ni 403, ni un error del servidor; el resto recibe 403.
- Los ids de la ruta no existen (`999999`) y el cuerpo es `{}`: los roles con permiso reciben 404 o 400 y no se toca nada. Basta con un cuerpo vacío porque el permiso se comprueba antes que el cuerpo (`AuthorizeBeforeBindingInterceptor`, H28): sin él, un rol sin permiso recibiría el 400 de la validación.
- Las operaciones del contrato que aún no tienen código se saltan y se cuentan en el log. Quedan fuera `/auth/**`, que usa la cookie, y las rutas solo de test.
- Un caso aparte, en `SPECIAL`: `GET /news` es pública para las noticias publicadas, así que se prueba con `status=all` y sin sesión da 403.

Un fallo dice qué operación y qué rol, por ejemplo: `[POST /seasons con COORDINATOR] expected: 403 but was: 400`.

**Lo propio (`x-own-roles`)** no entra en ese test: cada historia que lo implementa (H32, H33, H34) añade su IT con un registro propio y uno ajeno. Lo mismo pasa con una ruta que exige el rol y además que el registro sea tuyo: `ContractRolesIT` comprueba el rol y el IT de la historia, la propiedad. Es el caso de `/me/dependants` (rol `GUARDIAN`): `DependantIT` comprueba que un menor que no es tuyo da 404.

### Una ruta nueva

1. Se pone en el contrato con su `security` y sus `x-roles` (y `x-own-roles` si alguien puede solo sobre lo suyo), copiados de la matriz de permisos.
2. Su `@PreAuthorize` usa la constante del área en `security/Roles`, o una nueva si el área es nueva.
3. `ContractRolesIT` la prueba solo, sin tocarlo. `OpenApiIT` comprueba que la ruta, el resumen, la etiqueta, la seguridad y los códigos coinciden con el contrato.
4. Si es pública para unos casos y privada para otros, como `GET /news`, se añade a `SPECIAL`.

## Cobertura

JaCoCo está en el `pom.xml`: mide los tests unitarios y los de integración y genera el informe en `backend/target/site/jacoco/index.html` al ejecutar `./mvnw verify`. En la CI, el job `backend-test` escribe en su resumen la cobertura total y la de cada clase `*Service` (script `.github/scripts/jacoco-summary.py`) y sube el informe HTML como artifact `jacoco-report` durante 14 días. La meta no bloquea la CI: es un aviso. La meta orientativa es el 70 % en los servicios. No se escriben tests vacíos para subir el número: un test sin aserciones no cuenta.

## Descargas de Maven en la CI

Maven Central responde a veces **429 (demasiadas peticiones)** y el job falla sin que haya nada mal en el código (pasó dos veces en `backend-test`, al bajar `surefire-junit-platform`). Desde el #271 hay dos defensas:

- **Reintentos con espera.** `backend/.mvn/maven.config` sube los reintentos de Maven Resolver 2 (el de Maven 3.10, propiedades `aether.transport.http.retryHandler.*`) de 3 a 6, con 15 s de espera si el servidor no manda `Retry-After` (si lo manda, se respeta el suyo). Sirve en la CI, en los despliegues y en local, porque `./mvnw` lo lee siempre.
- **Una caché completa.** La caché de Maven (`~/.m2/repository` y `~/.m2/wrapper`, clave `maven-<SO>-<hash de pom.xml y .mvn>`) la guarda solo `backend-test` con `actions/cache`, porque `verify` baja todo: los plugins de esa fase y los proveedores de Surefire y Failsafe. `backend-build` y `e2e` solo la restauran (`actions/cache/restore`). Antes, con `cache: maven` de `setup-java`, la guardaba el job que terminaba antes (`backend-build`, con `package`), y cada `backend-test` volvía a pedir lo que faltaba a Maven Central. Una caché que guarda un PR solo la ven ese PR y sus siguientes runs; la de `develop` la ven todos.
- **Los despliegues, con su propia caché** (#351). `deploy-staging.yml` y `deploy-prod.yml` guardan con `actions/cache` la clave `maven-deploy-<SO>-<hash>`, que lleva el plugin de Flyway; la primera vez parten de la de la CI (`restore-keys`). Antes usaban `cache: maven` de `setup-java`: se guardó una vez con ~9 MB, sin el plugin, y no se renovaba mientras no cambiara el `pom.xml`, así que cada despliegue lo pedía a Maven Central. El 2026-12-15 eso, con 429 seguidos y los reintentos de arriba (unos 5 minutos por fichero), dejó «Migraciones» de `deploy-staging` colgado hasta los 45 minutos del job. Ahora el paso «Migraciones» tiene un límite de 10 minutos: si vuelve a pasar, falla pronto, sin haber tocado la base (el 429 llega antes de conectar), y se relanza.

Si aun así un job falla con un 429: `gh run rerun <id> --failed` (también un despliegue). Con la fusión automática activada, el PR se fusiona solo cuando el job pasa.

## Unitarios y de componentes del frontend

**Qué cubren:** servicios (las peticiones HTTP que hacen y cómo tratan la respuesta), interceptores (sobre todo el de renovar el token), guards, pipes y componentes con lógica: formularios, validaciones y lo que se muestra o se oculta según el rol. No se prueban plantillas sin lógica ni el propio Angular.

**Cómo se escriben:**

- El `.spec.ts` va junto al fichero que prueba (`news-list.ts` → `news-list.spec.ts`).
- `TestBed` con el componente standalone en `imports`.
- HTTP siempre simulado con `provideHttpClient()`, `provideHttpClientTesting()` y `HttpTestingController`, con `verify()` en `afterEach` para que no quede ninguna petición sin comprobar.
- El DOM se consulta por rol, etiqueta o texto, no por clases CSS, que cambian con el diseño.
- El código que depende del navegador se prueba también con `{ provide: PLATFORM_ID, useValue: 'server' }` para comprobar que en SSR no toca `window` ni `localStorage`.

```ts
describe('NewsService', () => {
  let service: NewsService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(NewsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('should request the second page when page is 1', () => {
    service.list({ page: 1 }).subscribe();

    const request = http.expectOne('/api/v1/news?page=1');
    expect(request.request.method).toBe('GET');
    request.flush({ content: [], totalElements: 0 });
  });
});
```

**Cómo se ejecutan** (desde `frontend/`):

```bash
pnpm test                    # modo vigilancia, se relanza al guardar
pnpm test --watch=false      # una sola pasada (lo que hace la CI)
pnpm test --coverage         # con informe de cobertura en frontend/coverage/
```

## Extremo a extremo (E2E)

**Qué cubren:** solo los flujos críticos, uno por fichero en `frontend/e2e/`:

| Fichero | Flujo | Desde la fase |
| --- | --- | --- |
| `login.spec.ts` | Entrar en el panel, verlo y salir; con una contraseña mala no entra | 1 |
| `publicar-noticia.spec.ts` | Publicar una noticia en el panel y verla en `/noticias` y en su página | 1 |
| `resultado.spec.ts` | Criterio de salida de la fase 3: el entrenador pone el resultado set a set de un partido de su equipo en «Mis equipos» y la tabla de `/clasificacion` sale calculada (en las fases 1 y 2, el marcador en `/gestion/partidos`) | 1 |
| `ssr.spec.ts` | Con `javaScriptEnabled: false`, la portada y `/noticias` llegan renderizadas desde el servidor, y una ruta que no existe da 404 | 1 |
| `roles.spec.ts` | Cada rol (socio, tutor, entrenador, coordinación, comunicación y administrador) entra con su cuenta de demo, llega a su área, ve solo sus secciones y, al escribir la ruta de otra, ve que no tiene acceso; las cuentas sin rol de gestión vuelven a «Mi área» si abren el panel | 2 |
| `invitacion.spec.ts` | El administrador crea una cuenta, la invitación llega a Mailpit y, con su enlace, la persona crea su contraseña y entra en «Mi área»; el enlace no sirve dos veces | 2 |
| `correccion.spec.ts` | Coordinación corrige un resultado en `/gestion/partidos`, la clasificación cambia y el administrador ve la corrección, con el resultado anterior y quién la hizo, en el historial del partido | 3 |
| `convocatoria.spec.ts` | El entrenador convoca a su plantilla y a una jugadora de otro equipo del club, el tutor responde por ella con un comentario en «Convocatorias» y el entrenador ve la respuesta | 3 |
| `pase-de-lista.spec.ts` | El entrenador pasa lista en un entrenamiento de su equipo con una ausencia y su motivo; al volver a abrirla está guardada | 3 |

**Montaje** (#93): `@playwright/test` en `frontend`. `frontend/playwright.config.ts` lee la URL de `E2E_BASE_URL` (por defecto `http://localhost:4000`), usa solo Chromium con la zona horaria de Canarias, guarda la traza en el primer reintento (`trace: 'on-first-retry'`) y pone `retries: 0` en local y `1` en la CI. Un test que solo pasa al reintentar sale como *flaky* en el informe y se abre un issue. Los E2E tienen su propio `e2e/tsconfig.json` para que Vitest no los recoja; `pnpm lint` y Prettier sí los revisan.

**Cómo se escriben:**

- Los localizadores, por rol y texto: `getByRole`, `getByLabel`, `getByText`. `data-testid` solo cuando no hay una forma accesible, y entonces probablemente falta una etiqueta.
- Nunca `waitForTimeout`: las aserciones de Playwright (`await expect(...).toBeVisible()`) ya esperan.
- Se importan `test` y `expect` de `e2e/fixtures.ts`, que añade dos fixtures:
  - `admin`: la página con la sesión del administrador abierta. Cada test hace su propio login por la API (una petición) y **no se reutiliza un `storageState` guardado**: el refresh token rota en cada renovación, y dos tests con la misma cookie harían que la API la viera reutilizada y cerrara todas las sesiones (H10).
  - `api`: llamadas a la API como administrador (un login por worker) para preparar los datos; lo registrado con `api.cleanup(ruta)` se borra al acabar, aunque el test falle.
- `loginAs(page, cuenta)` (T23) abre en la página la sesión de cualquier cuenta de demo y sustituye la que hubiera: así un mismo test pasa por varios roles (el entrenador convoca, el tutor responde, el entrenador lo ve). Cada paso entra con la cuenta del rol que lo hace en la web; la API del administrador solo prepara y limpia.
- `e2e/liga.ts` (T23) prepara los datos de la fase 3: `league(api, request)` crea una liga de la temporada activa con el equipo del entrenador de demo y un rival nuevo con un nombre único (para encontrar sus partidos en las listas), y `match(...)` un partido; todo se borra al acabar. La API no borra entrenamientos: `pase-de-lista.spec.ts` cancela el suyo en un `finally`.
- Cada test crea lo que necesita con un nombre único (con `Date.now()`), no depende de otros tests y deja la base como estaba: se puede ejecutar contra la base de `dev` de cada uno.
- Usuarios: las cuentas de demo de cada rol (T18), `<cuenta>@demo.loschicharros.test` (`socio`, `tutor`, `entrenador`, `coordinacion`, `comunicacion`, `tesoreria` y `admin`), con la contraseña de `DEMO_PASSWORD` (en local, del `.env` de la raíz); `demoCredentials(cuenta)` de `fixtures.ts` las da. **El administrador de los E2E es `admin@demo…`, no el de `ADMIN_EMAIL`**: en una base nueva con el perfil `dev`, la semilla de demo crea antes un administrador y `AdminBootstrap` ya no crea el de `ADMIN_EMAIL` (lo descubrió T21; hasta entonces los E2E de la fase 1 no habrían pasado en una base nueva). Las cuentas de demo no existen en `prod`.
- Las cuentas no se pueden borrar por la API: un test que crea una la desactiva al acabar (`PATCH /admin/users/{id}` con `active: false`), en un `finally`.
- `/auth/**` admite 20 peticiones por minuto por IP (H11) y un pase completo gasta unas 10. Si se repite enseguida, el login responde «Demasiados intentos»: esperar un minuto o arrancar la API con `APP_LOGINPROTECTION_REQUESTSPERMINUTE=200`, como hace la CI.
- Los emails de los flujos (invitación, recuperar contraseña) se leen de la API de Mailpit con `lastEmailTo(request, email)` de `fixtures.ts`: busca el último mensaje para esa dirección (`GET /api/v1/search?query=to:"…"`) hasta 15 segundos, porque el envío es asíncrono, y devuelve el asunto y el texto plano (`GET /api/v1/message/{id}`). La URL sale de `MAILPIT_URL` (por defecto `http://localhost:8025`). Del enlace del email se toma solo el token y se abre con la `baseURL` de los E2E, porque el enlace lleva `PUBLIC_URL` (el 4200 de `pnpm start`) y los E2E van contra el SSR del 4000. La persona invitada entra en su propio contexto (`browser.newContext()`), sin las cookies del administrador.
- En la CI, el job `e2e` levanta MySQL y Mailpit con Docker Compose y pasa `DEMO_PASSWORD` y `MAILPIT_URL` (T21).

```ts
import { expect, test } from './fixtures';

test('una noticia publicada en el panel sale en el listado', async ({ admin: page, api }) => {
  const title = `Victoria en casa ${Date.now()}`;

  await page.goto('/gestion/noticias/nueva');
  await page.getByLabel('Título').fill(title);
  // … resumen, tipo y cuerpo
  await page.getByRole('button', { name: 'Publicar' }).click();
  await expect(page.getByText('Publicada', { exact: true })).toBeVisible();
  api.cleanup(`/news/${page.url().split('/').pop()}`);

  await page.goto('/noticias');
  await expect(page.getByRole('link', { name: title })).toBeVisible();
});
```

**Cómo se ejecutan en local** (contra el build de SSR, que es lo más parecido a producción):

```bash
docker compose up -d                                  # MySQL y Mailpit
cd backend && ./mvnw spring-boot:run                  # API con perfil dev y semilla
cd frontend && pnpm build && pnpm serve:ssr:frontend  # SSR en el 4000 (lee el .env de la raíz)
cd frontend && pnpm exec playwright install chromium  # una vez
pnpm exec playwright test                             # todos
pnpm exec playwright test resultado.spec.ts           # uno
pnpm exec playwright test --ui                        # modo visual para depurar
pnpm exec playwright show-report                      # informe del último pase (en la CI)
```

**En la CI:** el job `e2e` de `ci.yml` solo corre en los PR con base `main` y es una comprobación obligatoria de esa rama (`.github/rulesets/main.json`). Levanta MySQL con Docker Compose, arranca el jar de la API con el perfil `dev` (semillas) y el SSR compilado, instala Chromium y ejecuta Playwright; si falla, sube como artefacto `playwright-report` el informe, las trazas y los logs de la API y del SSR.

## Smoke

**Qué es:** una comprobación de menos de un minuto (sin contar el arranque) que responde a una sola pregunta: ¿el despliegue está vivo? No prueba lógica de negocio, no escribe datos y no inicia sesión.

**Qué comprueba:**

| # | Petición | Se espera |
| --- | --- | --- |
| 1 | `GET <api>/actuator/health` | 200 y `"status":"UP"` (incluye la conexión con la base de datos) |
| 2 | `GET <web>/` | 200 y el HTML ya trae un `<h1`: el SSR funciona, no es la página vacía |
| 3 | `GET <web>/api/v1/teams` | 200 y JSON: el proxy del SSR llega a la API y la API a la base |
| 4 | El HTML de la portada | En `staging` contiene `noindex`; en `prod` no lo contiene |

**Arranque en frío:** en el plan gratuito, Render duerme los servicios tras unos minutos sin tráfico y la primera petición puede tardar cerca de un minuto. Por eso el script reintenta las comprobaciones cada 10 segundos durante un máximo de 5 minutos en total; agotado ese tiempo, las que quedan se intentan una sola vez, para que un servicio caído no alargue el smoke a 15 minutos.

**Dónde y cuándo:**

- Script `scripts/smoke.sh <web> <api> <entorno>` con `curl`. En Windows se ejecuta desde Git Bash.
- Workflow `.github/workflows/smoke.yml`. Como el despliegue se lanza desde GitHub Actions (migraciones y después el *deploy hook* de Render), el smoke es el último paso del despliegue (en `deploy-prod.yml`, #95, dentro del mismo job, porque un segundo job con el entorno `prod` pediría otra aprobación). También se puede lanzar a mano (`workflow_dispatch`, eligiendo el entorno).
- En local sirve para comprobar el entorno recién levantado: `./scripts/smoke.sh http://localhost:4000 http://localhost:8080 dev` (el frontend compilado con `node dist/frontend/server/server.mjs`; con `pnpm start` la web va en el 4200). `SMOKE_TIMEOUT` y `SMOKE_INTERVAL` (segundos) acortan la espera. Termina con 0 si todo va bien, 1 si falla alguna comprobación y 2 si los argumentos no valen.
- El workflow lee las URLs de las variables `WEB_URL` y `API_URL` de cada entorno de GitHub (Settings → Environments → `staging` o `prod`), que se crean con el primer despliegue (#94). Sin ellas falla con un mensaje que lo dice.
- No sustituye al monitor externo de caídas del plan: el smoke se ejecuta una vez tras desplegar, y el monitor vigila `prod` de forma continua.

**Si falla:** en `staging`, la release no sigue. En `prod`, se vuelve a la versión anterior con el *Rollback* de Render y se abre un issue para el `hotfix/*`.

## Rendimiento

**Objetivo:** detectar regresiones gordas (consultas N+1, un índice que falta, una página SSR que se vuelve lenta) en las lecturas públicas. No es para medir cuánto aguanta Render gratis.

**Reglas:**

- Solo contra `staging`, desde que exista (al cerrar la fase 1). Nunca contra `prod`.
- Solo peticiones `GET` públicas. Nada de login ni de escrituras.
- Antes, se lanza el smoke para despertar los servicios y no medir el arranque en frío.
- Una pasada de 5 minutos por release: TiDB Cloud Starter tiene una cuota mensual de consumo y Render, horas limitadas.
- Hasta que exista `staging`, se puede ensayar contra Docker Compose en local, pero esos números no se comparan con los de Render.

**Escenario y umbrales** (`perf/public-read.js`, desde el #125): 5 usuarios virtuales (1 minuto de subida, 3 minutos estables y 1 de bajada) que recorren portada, noticias, equipos y clasificación con pausas de 1 a 3 segundos. Cada vuelta pide 4 páginas SSR (`/`, `/noticias`, `/equipos`, `/clasificacion`) y 3 llamadas a la API (`/api/v1/news?page=0`, `/api/v1/teams?ownClub=true` y la clasificación de la primera competición de la temporada activa, que el `setup()` busca al empezar). Son 5 y no 20 porque con 20 los servicios gratuitos de Render (0,1 CPU cada uno) se saturan y la prueba mide su límite, no las regresiones (decidido en el #125, tras la primera pasada en `staging`). La prueba falla si se supera cualquiera de estos umbrales:

| Métrica | Umbral |
| --- | --- |
| Peticiones fallidas | Menos del 1 % |
| p95 de la API (`/api/v1/...`) | Menos de 500 ms |
| p95 de las páginas SSR | Menos de 1 s |

**Cómo se ejecuta** (con Docker, sin instalar nada; imagen fijada en `grafana/k6:2.4.0`), desde la raíz del repositorio en PowerShell:

```powershell
# staging: primero el smoke, que despierta la web y la API, y un minuto de calentamiento que no
# cuenta (la API recién despertada aún no ha optimizado su código y el p95 sale más alto)
$web = gh variable get WEB_URL --env staging
$api = gh variable get API_URL --env staging
& "C:\Program Files\Git\bin\bash.exe" scripts/smoke.sh $web $api staging
docker run --rm -v "${PWD}\perf:/perf" -e BASE_URL=$web grafana/k6:2.4.0 run --quiet --no-thresholds --vus 2 --duration 1m /perf/public-read.js
docker run --rm -v "${PWD}\perf:/perf" -e BASE_URL=$web grafana/k6:2.4.0 run /perf/public-read.js

# Ensayo en local: API en el 8080 y SSR compilado en el 4000, que tiene que aceptar el host del
# contenedor (NG_ALLOWED_HOSTS de la consola manda sobre el del .env)
$env:NG_ALLOWED_HOSTS = 'localhost,host.docker.internal'; pnpm --dir frontend serve:ssr:frontend
docker run --rm -v "${PWD}\perf:/perf" -e BASE_URL=http://host.docker.internal:4000 grafana/k6:2.4.0 run /perf/public-read.js
```

Las peticiones van al frontend, como las de un visitante real: las de la API pasan por el proxy del SSR. Si algún umbral falla, k6 termina con error (código 99) y la release espera hasta que la regresión tenga explicación o arreglo, con su issue. El resumen (los tres umbrales de `THRESHOLDS`: p95 de la API, p95 de las páginas y porcentaje de errores) se pega en la descripción del PR de release; está en la [checklist de la release](despliegue.md#antes-de-cada-release). Los números de local no se comparan con los de Render.

**Resultados** (p95; 5 usuarios; desde Canarias, así que en `staging` cada petición suma la distancia hasta Frankfurt):

| Fecha | Entorno | API | Páginas SSR | Errores | Nota |
| --- | --- | --- | --- | --- | --- |
| 2026-12-06 | `staging` (20 usuarios) | 1,69 s | 3,98 s | 0 % | Antes del #227: el SSR se llamaba a sí mismo por internet. Con 20 usuarios Render gratuito se satura (de ahí los 5) |
| 2026-12-07 | Local | 14 ms | 57 ms | 0 % | Con el arreglo del #227 |
| 2026-12-07 | `staging`, API recién despertada | 566 ms | 1,13 s | 0 % | No pasa: la API aún no había optimizado su código (de ahí el calentamiento) |
| 2026-12-07 | `staging`, API caliente | **308 ms** | **631 ms** | **0 %** | Pasa. Referencia para las releases |

## Qué test acompaña a cada cambio

| Cambio | Tests que lleva el PR |
| --- | --- |
| Endpoint nuevo | IT del caso correcto y de la validación (400), y la operación en el contrato con sus `x-roles`: `ContractRolesIT` comprueba los permisos y `OpenApiIT` que su `@Operation` coincide con el contrato |
| Regla de negocio en un servicio | Unitarios de cada caso, parametrizados si se parecen |
| Migración | La suite de integración ya la aplica; IT de repositorio si hay una consulta propia |
| Cambio de permisos | Matriz de permisos, `x-roles` del contrato y `@PreAuthorize` en el mismo PR (`ContractRolesIT` los compara) |
| Componente con formulario o servicio de Angular | Vitest de la validación, del envío y de la petición HTTP |
| Bug | Primero el test que lo reproduce |
| Cambio en un flujo crítico | Su E2E actualizado |

## Pendiente de montar

Cada punto es un issue propio:

- [x] JaCoCo en el `pom.xml`, con el informe en la CI (#85)
- [x] `AbstractIntegrationTest`, `DatabaseCleaner` y las implementaciones de prueba de `EmailSender` e `ImageStorage` (#87)
- [x] `AuthTokens`, con el login (#53)
- [x] Workflows de la CI: `backend-build`, `backend-test`, `frontend-lint` y `frontend-test` (#12)
- [x] Playwright: dependencia, `playwright.config.ts`, fixtures de sesión y datos, los E2E de la fase 1 y el job `e2e` en el PR de release (#93)
- [x] `scripts/smoke.sh` y `.github/workflows/smoke.yml` (#92)
- [x] `perf/public-read.js` con k6 contra `staging` (#125)
- [x] `ContractRolesIT`: permisos de cada operación desde el contrato (#217)
- [x] E2E por rol con las cuentas de demo y el de la invitación con Mailpit; job `e2e` con Mailpit y `DEMO_PASSWORD` (#219)
