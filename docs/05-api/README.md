# API REST

Última revisión: 2026-12-12.

Convenciones de la API y contrato de cada fase. Es el entregable del paso 9 de la planificación. El contrato vigente, con cada ruta, sus parámetros, sus DTOs, sus errores y los roles que pueden usarla, está en [`openapi-fase-3.yaml`](openapi-fase-3.yaml) (OpenAPI 3.1): las rutas de las fases 1 y 2 y las de la fase 3. [`openapi-fase-1.yaml`](openapi-fase-1.yaml) y [`openapi-fase-2.yaml`](openapi-fase-2.yaml) se quedan como estaban al cerrar su fase; `OpenApiIT` y `ContractRolesIT` usan el de la fase 2 hasta que la primera historia de la fase 3 que añade o cambia una ruta los pase al de la fase 3. Se puede abrir en [Swagger Editor](https://editor.swagger.io) pegando el fichero, o con la extensión *OpenAPI (Swagger) Editor* de VS Code. Desde el #90 (T08), la API genera la misma documentación a partir del código con springdoc, en `/swagger-ui` (JSON en `/v3/api-docs`), con solo las rutas que ya existen; `OpenApiIT` comprueba que coinciden con este contrato en etiquetas, resúmenes, seguridad y códigos de respuesta. En `prod` es solo de lectura.

## Convenciones

Resumen de las [reglas técnicas](../07-desarrollo/reglas-tecnicas.md), que son las que mandan:

- Todas las rutas cuelgan de `/api/v1`, en inglés, en plural y en `kebab-case`. El navegador siempre llama a través del proxy del SSR ([ADR-004](../adr/004-ssr-api-proxy.md)).
- JSON en `camelCase`; fechas con hora en ISO 8601 y UTC (`2026-11-14T17:30:00Z`); fechas sin hora como `2026-11-14`.
- Paginación con `?page=0&size=20&sort=publishedAt,desc`; tamaño máximo 100. La respuesta trae `content`, `page`, `size`, `totalElements` y `totalPages`.
- Lectura pública y gestión comparten ruta; quién puede escribir lo decide la [matriz de permisos](../02-requisitos/matriz-permisos.md). En la fase 1 solo escribe el administrador. Desde la fase 2, cada operación del contrato lleva en `x-roles` los roles que la pueden usar sobre cualquier registro y en `x-own-roles` los que solo pueden sobre lo suyo (sus equipos, sus menores o lo que han escrito), que comprueba el servicio; los tests de seguridad salen de ahí (RNF-12, RNF-40). Lo propio que no es suyo da 403 en los equipos y 404 en los menores, para no confirmar que existen. Desde #53 la escritura exige el access token en `Authorization: Bearer`; sin token, o con uno caducado o falso, la respuesta es 401, y con sesión pero sin el rol, 403. Bajo `/api/v1` toda ruta exige sesión salvo el login y las lecturas públicas.
- Las respuestas públicas muestran las personas como `displayName` («Lucía M.») y la foto solo con consentimiento de imagen.

## Métodos y códigos

| Operación | Método | Éxito | Errores habituales |
| --- | --- | --- | --- |
| Listar | `GET /recursos` | 200 | 400 |
| Obtener uno | `GET /recursos/{id}` | 200 | 404 |
| Crear | `POST /recursos` | 201 + cabecera `Location` | 400, 409 |
| Sustituir | `PUT /recursos/{id}` | 200 | 400, 404, 409 |
| Modificar en parte | `PATCH /recursos/{id}` | 200 | 400, 404 |
| Borrar | `DELETE /recursos/{id}` | 204 | 404, 409 si tiene dependencias |
| Subir imagen | `PUT /recursos/{id}/image` (multipart) | 200 | 400, 404, 413 |
| Quitar imagen | `DELETE /recursos/{id}/image` | 204 | 404 |
| Sin sesión o sin permiso | cualquiera | — | 401, 403, 429 |

## Errores

Todos los errores siguen RFC 7807 (`application/problem+json`). En los de validación, `errors` detalla cada campo:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "La petición tiene campos no válidos",
  "instance": "/api/v1/news",
  "errors": [
    { "field": "title", "message": "no debe estar vacío" }
  ]
}
```

El login fallido devuelve siempre el mismo 401, exista o no el email y esté o no bloqueado, para no dar pistas.

## Rutas de la fase 1

| Área | Rutas |
| --- | --- |
| Autenticación | `POST /auth/login`, `/auth/refresh`, `/auth/logout` |
| Noticias | `GET, POST /news` · `POST /news/preview` · `GET /news/by-slug/{slug}` · `GET, PUT, PATCH, DELETE /news/{id}` · `PUT, DELETE /news/{id}/image` |
| Equipos | `GET, POST /teams` · `GET, PUT, DELETE /teams/{id}` · `PUT, DELETE /teams/{id}/crest` · `POST /teams/{id}/roster` · `PATCH, DELETE /teams/{id}/roster/{membershipId}` |
| Personas | `GET, POST /people` · `GET, PUT, DELETE /people/{id}` · `PUT, DELETE /people/{id}/photo` |
| Competiciones | `GET, POST /competitions` · `GET, PUT, DELETE /competitions/{id}` · `GET /competitions/{id}/standings` (calculada desde H39; el `PUT` se retiró en el #282) · `GET /competitions/{id}/matchdays` · `POST /matchdays` · `PUT, DELETE /matchdays/{id}` |
| Partidos | `GET, POST /matches` · `GET, PUT, PATCH, DELETE /matches/{id}` |
| Configuración | `GET, POST /seasons`, `/categories`, `/venues` · `PUT, DELETE` sobre cada `{id}` |

Fuera de `/api/v1` queda `/actuator/health`, que solo devuelve el estado.

## Rutas de la fase 2

| Área | Rutas |
| --- | --- |
| Autenticación | `POST /auth/invitation/accept` · `POST /auth/password-reset` · `POST /auth/password-reset/confirm` |
| Mi cuenta | `GET, PUT /me` · `PUT /me/password` · `GET /me/teams`, `/me/matches`, `/me/announcements` · `GET /me/dependants` · `PUT /me/dependants/{id}` · `GET /me/export` · `POST /me/deletion-request` |
| Avisos | `GET, POST /announcements` · `DELETE /announcements/{id}` |
| Equipos | `GET /teams/{id}/roster` (plantilla con datos privados) |
| Personas | `GET, POST /people/{id}/guardians` · `DELETE /people/{id}/guardians/{guardianshipId}` |
| Usuarios | `GET, POST /admin/users` · `GET, PATCH /admin/users/{id}` · `PUT /admin/users/{id}/roles` · `POST /admin/users/{id}/invitation` · `GET /admin/deletion-requests` · `POST /admin/deletion-requests/{id}/complete` |

Las rutas de la fase 1 no cambian, salvo quién puede usarlas (`x-roles`, según la matriz) y el teléfono, que se añade a las personas (`phone`).

## Rutas de la fase 3

| Área | Rutas |
| --- | --- |
| Partidos | `PUT /matches/{id}/result` · `POST /matches/{id}/forfeit` |
| Convocatorias | `GET, PUT /matches/{id}/call-ups` · `GET /matches/{id}/call-ups/candidates` · `PUT /call-ups/{id}` |
| Entrenamientos | `GET, POST /teams/{id}/training-schedules` · `PUT, DELETE /training-schedules/{id}` · `GET, POST /teams/{id}/trainings` · `PATCH /trainings/{id}` · `GET, PUT /trainings/{id}/attendance` · `GET /teams/{id}/stats` |
| Mi cuenta | `GET /me/call-ups`, `/me/trainings`, `/me/attendance` |
| Historial | `GET /admin/audit-log` |

Cambian: `PATCH /matches/{id}` ya no registra el marcador (solo el estado); `GET /competitions/{id}/standings` se calcula sola y trae puntos de juego, empate sin resolver y racha, y `GET /teams/{id}` también la racha; `MatchResponse` trae los sets y el equipo que no se presentó; `GET /me/export` añade convocatorias y asistencia. Desaparece `PUT /competitions/{id}/standings`. Son 20 operaciones nuevas, 1 retirada y 107 en total.

## Decisiones

Decisiones tomadas al escribir el contrato que cambian o completan el [plan](../00-plan/plan-proyecto.md); confirmadas el 2026-11-23 y ya llevadas al plan:

- **`GET /news/by-slug/{slug}` en lugar de `GET /news/{slug}`.** OpenAPI no permite dos rutas iguales con distinto parámetro (`/news/{slug}` para leer y `/news/{id}` para editar), y editar por slug es frágil porque el slug cambia si cambia el título. La URL de la web sigue siendo `/noticias/{slug}`.
- **Rutas que el plan no listaba:** `GET /news/{id}` (el panel edita borradores), `GET /competitions` (para elegir liga en la clasificación) y `GET /matches/{id}`.
- **`GET /matches` paginado**, con filtros por equipo, pabellón, fechas y estado.
- **Tamaño de página por defecto: 20**; las noticias de la web piden 10 (H02).
- **Imágenes JPG, PNG o WebP de 5 MB como máximo**; 413 si se pasa.
- **Listados con parámetros: 400 si no son válidos** (añadido el 2026-11-26, en el #60). La tabla «Métodos y códigos» ya lo decía, pero el contrato solo lo recogía en `GET /news`; ahora también en `GET /people`, `/teams`, `/competitions` y `/matches`. Por ejemplo, ordenar por un campo que no se puede ordenar (`?sort=password`) devuelve 400 con `errors` en el campo `sort`.
- **Límite de peticiones** (#55, 2026-11-26): el 429 de `/auth/**` lleva la cabecera `Retry-After` con los segundos que hay que esperar. El bloqueo por intentos fallidos no tiene código propio: es el mismo 401 genérico, para no confirmar que el email existe.
- **Plantillas** (#61, 2026-11-26): un entrenador no lleva dorsal ni posición (400). `PATCH /teams/{id}/roster/{membershipId}` cambia el dorsal y la posición a la vez: el campo que no llega queda vacío. El dorsal repetido o la misma persona dos veces con el mismo papel dan 409 con un mensaje que nombra a quien ya lo tiene. Borrar un equipo borra su plantilla (409 solo si tiene partidos o clasificaciones), y borrar una persona la quita de las plantillas de las temporadas que no han terminado.
- **Competiciones y jornadas** (#62, 2026-11-28): `GET /competitions` sin `seasonId` devuelve las de la temporada activa (ninguna si no hay temporada activa). El nombre de una competición no se repite en la misma temporada y categoría (409). Las jornadas van del 1 al 99, su número no se repite en la competición (409) y su fecha, si llega, tiene que caer dentro de la temporada (400 en `scheduledDate`). Borrar una competición borra sus jornadas y su clasificación; borrar una jornada o una competición con partidos da 409. `GET /competitions/{id}/matchdays` devuelve cada jornada con sus partidos (`matches`) desde el #63; el alta y la edición de una jornada la devuelven sin ellos.
- **Partidos** (#63, 2026-11-28): las fechas con hora viajan en UTC, pero los días son los de Canarias (`Atlantic/Canary`): `GET /matches?from=2026-10-25&to=2026-10-25` incluye un partido a las 23:30 UTC del 24, que en Canarias ya es día 25, y la fecha de un partido tiene que caer dentro de su temporada contando así. Los dos equipos tienen que ser de la temporada y la categoría de la competición y distintos entre sí (400 en `homeTeamId` o `awayTeamId`); un equipo no puede jugar dos partidos en la misma jornada (409). `GET /matches` ordena por `startsAt` (el único campo ordenable). Desde el #45, `ownClub=true` deja solo los partidos en los que juega un equipo del club (de local o de visitante) y `ownClub=false`, los que no tienen ninguno; la portada pide así los próximos (`status=SCHEDULED&from=<hoy>`) y los últimos resultados (`status=FINISHED&to=<hoy>&sort=startsAt,desc`). `PATCH /matches/{id}` aplaza (`POSTPONED`), cancela (`CANCELLED`) o vuelve a programar (`SCHEDULED`, con `startsAt` si cambia la hora); al dejar de estar finalizado, el partido pierde el marcador. `FINISHED` no se pone a mano (400 en `status`): llega con el marcador.
- **Marcador** (#64, 2026-11-28): `PATCH /matches/{id}` con `homeSets` y `awaySets` (de 0 a 3, los dos a la vez) registra el resultado y deja el partido en `FINISHED`; se puede corregir con otro `PATCH`. Uno de los dos tiene que llegar a 3 y el otro quedarse por debajo (3-3, 2-1 o 4-0 dan 400 en `homeSets`). No se admite junto a otro estado ni a `startsAt`, ni en un partido que todavía no ha empezado. Los puntos de cada set llegan en la fase 3.
- **Noticias** (#56, 2026-11-28): una noticia se ve en la web si tiene `publishedAt` y esa fecha ya ha llegado; con una fecha futura queda programada (en el panel, «Programada»). `GET /news` sin sesión solo admite `status=published` (por defecto, de la más reciente a la más antigua); `status=draft` (borradores, por última edición) y `status=all` (todas, por fecha de alta) piden sesión de administrador, y sin ella dan 403. Se puede ordenar por `publishedAt`, `createdAt`, `title` o, desde el #45, `featured` (`sort=featured,desc&sort=publishedAt,desc` pone las destacadas primero, como en la portada). El slug sale del título sin tildes ni signos («¡Victoria en Güímar!» → `victoria-en-guimar`) y, si ya existe, lleva «-2», «-3»…; mientras la noticia es un borrador cambia con el título, y una vez publicada se conserva para no romper enlaces. El slug de una noticia borrada no se reutiliza. `PATCH /news/{id}` publica con la fecha que llegue, retira con `"publishedAt": null` o destaca con `featured`; lo que no llega no cambia. Crear o editar nunca da 409. `contentHtml` es el Markdown convertido y saneado (reglas técnicas, regla 15 de Java); `contentMarkdown` solo sale en `GET /news/{id}` y en las respuestas de escritura, que son del panel. El cuerpo admite hasta 50 000 caracteres.
- **Imágenes** (#58, 2026-11-28): `PUT /news/{id}/image`, `/people/{id}/photo` y `/teams/{id}/crest` reciben el fichero en el campo `file` (multipart) y devuelven el recurso con su nueva URL. El tipo se comprueba por el contenido, no por el nombre: un GIF llamado `foto.png` da 400 en `file`, igual que no enviar nada. Más de 5 MB da 413 con «La imagen pesa más de 5 MB». La imagen anterior se borra. En `dev` las URLs son `/api/images/...` (las sirve la API, sin sesión, y el proxy del SSR las reenvía); en `staging` y `prod`, de Cloudinary (`https://res.cloudinary.com/...`). Las de la semilla son `/assets/imagenes/...`, ficheros del frontend. Borrar un equipo borra su escudo; las fotos de personas y las imágenes de noticias se conservan con su borrado lógico. Desde el cierre del sprint 5, `DELETE` en esas mismas rutas quita la imagen y borra el fichero (204, también si no tenía).
- **Vista previa del cuerpo** (#57, 2026-11-29): `POST /news/preview` recibe `{"content": "..."}` y devuelve `{"html": "..."}`, el mismo HTML convertido y saneado que tendría `contentHtml`, sin guardar nada. Solo para administradores (401 sin sesión, 403 sin el rol) y con el mismo límite de 50 000 caracteres (400 en `content`). El editor la pide cuando se deja de escribir; así la vista previa coincide siempre con lo que se publicará, en lugar de convertir el Markdown con otra biblioteca en el navegador.
- **Clasificación** (#65, 2026-11-28): `GET /competitions/{id}/standings` es público y devuelve las filas ya ordenadas, con su `position`: por puntos, partidos ganados y cociente de sets, de mayor a menor, y a igualdad, por el nombre del equipo. `PUT /competitions/{id}/standings` sustituye la clasificación entera por la lista que llega (una lista vacía la borra). Cada equipo tiene que ser de la temporada y la categoría de la competición y aparecer una sola vez; los ganados y los perdidos suman los jugados. Los errores de una fila llegan con su índice en `field` (`[2].played`). Los puntos pueden ser negativos por sanciones; las demás cifras, no. Desaparece en la fase 3, cuando la clasificación se calcule sola.
- **Búsqueda de personas** (`GET /people?search=`): busca el texto dentro del nombre, de los apellidos y del nombre completo, sin distinguir mayúsculas ni tildes («lucia» encuentra a «Lucía»). Ordena por apellidos y nombre si no se pide otro orden; se puede ordenar por `firstName`, `lastName` o `birthDate`.

Decisiones del contrato de la fase 2, tomadas al escribirlo (2026-12-05):

- **Un contrato por fase, completo:** `openapi-fase-2.yaml` repite las rutas de la fase 1 para que `OpenApiIT` y Swagger tengan un solo fichero; el de la fase 1 no se toca.
- **Roles en el propio contrato** (`x-roles` y `x-own-roles`), en lugar de solo en la matriz: así cada operación dice quién puede usarla y los tests de seguridad se pueden comprobar contra él.
- **La plantilla privada en `GET /teams/{id}/roster`**, la misma ruta donde ya se añade a la plantilla (`POST`), en lugar de una ruta aparte. La ficha pública sigue siendo `GET /teams/{id}`.
- **Aceptar una invitación inicia la sesión**, como el login (200 con el access token y la cookie); recuperar la contraseña no, porque la persona entra después con la nueva.
- **Tokens de cuenta no válidos: 400 en `token`**, sea porque caducaron, porque ya se usaron o porque no existen, para no confirmar nada (RNF-38). `POST /auth/password-reset` responde siempre 202.
- **Mis avisos y los que gestiono, separados:** `GET /me/announcements` es lo que me llega; `GET /announcements`, lo que puedo gestionar (todos para el coordinador y el administrador, los suyos para el resto).
- **El rol de tutor no se asigna a mano:** `PUT /admin/users/{id}/roles` con `GUARDIAN` da 400, porque lo ponen y lo quitan las tutelas.
- **No dejar el club sin administrador:** quitar el último `ADMIN` activo o desactivarlo da 409.
- **Invitaciones** (#186, 2026-12-07): `POST /admin/users` solo admite personas adultas y con fecha de nacimiento (si falta, 400 en `personId`: sin ella no se puede comprobar la edad). Un email o una persona que ya tienen cuenta dan 409 con `errors` en `email` o en `personId`, para que el formulario lo muestre junto al campo: es el único 409 con `errors`. El email se guarda en minúsculas. `UserResponse` lleva `invitationExpiresAt`, porque la lista enseña cuándo caduca; una invitación caducada sigue pendiente, pero sin fecha. Reenviar responde 204 y anula el enlace anterior. `GET /admin/users` ordena por email y, hasta H26, no busca ni filtra. Aceptar (`POST /auth/invitation/accept`, #187) no pide sesión y cuenta en el límite de `/auth/**`; un enlace que no existe, caducado, usado o anulado, o de una cuenta desactivada o que ya tiene contraseña, da siempre el mismo 400 en `token`, y la contraseña corta o larga, 400 en `password` sin gastar el enlace.
- **Recuperar la contraseña** (#188, 2026-12-08): `POST /auth/password-reset` responde 202 siempre y solo envía el enlace (1 hora) a una cuenta activa que ya tiene contraseña; con la invitación pendiente no se envía nada. `POST /auth/password-reset/confirm` responde 204, cierra todas las sesiones de la cuenta y olvida sus fallos de login, pero no inicia la sesión. Un enlace que no sirve, o de tipo `INVITATION`, da el mismo 400 en `token`.
- **Aviso de intentos fallidos** (#189, 2026-12-08): el fallo que bloquea un acceso (el 5.º seguido desde la misma IP) envía un email al titular, si la cuenta existe y está activa, con la hora en horario de Canarias y un enlace a `/recuperar-contrasena`. No incluye la IP. Se envía como mucho uno cada 15 minutos por cuenta, aunque los intentos vengan de varias IP. La respuesta del login no cambia: sigue siendo el mismo 401.
- **Gestionar cuentas** (#190, 2026-12-08): `GET /admin/users` busca con `search` en el email y en el nombre, los apellidos y el nombre completo de la persona (sin distinguir mayúsculas ni tildes) y filtra con `role`; un valor que no se puede convertir, como un rol que no existe, da 400 con `errors` en ese parámetro (vale para toda la API). `PATCH /admin/users/{id}` cambia `email` o `active` (al menos uno); desactivar revoca todas sus sesiones y reactivar no las devuelve. `PUT /admin/users/{id}/roles` sustituye los roles: `GUARDIAN` en la petición da 400 y, si la cuenta ya lo tenía, se conserva; sin ningún rol, 400. Desactivar o quitar el rol al último `ADMIN` activo da 409 (`active` o `roles`); las cuentas de administrador se bloquean mientras se comprueba, para que dos cambios a la vez no dejen el club sin ninguno. Los roles nuevos valen desde el siguiente access token.
- **Mi perfil** (#193, 2026-12-08): `GET /me` devuelve la cuenta, sus roles y su persona con todos sus datos; `PUT /me` cambia el teléfono y el consentimiento de imagen (el email solo lo cambia el administrador; una cuenta sin persona da 400). `people.phone` (V17) es opcional, vacío se guarda como `null`, sale en `/people` y nunca en las respuestas públicas. `PUT /me/password` pide la actual: equivocada da 400 en `currentPassword` y cuenta como un fallo de login (5 seguidos bloquean también el perfil y envían el aviso de H25). Como la cookie de refresco solo viaja a `/api/v1/auth`, no se puede saber cuál es «esta» sesión: se **borran** todas las de la cuenta (no se revocan, para que el token de otro dispositivo dé un 401 sin disparar la detección de reutilización) y el 204 trae la cookie de una sesión nueva para este navegador. El access token que ya tiene sigue valiendo hasta que caduca.
- **Panel por rol** (#192, 2026-12-08): cada operación de la fase 1 pide los roles de sus `x-roles` en el contrato (constantes de `security/Roles`): noticias, `COMMUNICATIONS` y `ADMIN` (también para ver borradores con `GET /news?status=draft|all`); personas, equipos, plantillas, competiciones, jornadas y partidos, `COORDINATOR` y `ADMIN`; foto de una persona y escudo de un equipo, además `COMMUNICATIONS`; temporadas, categorías, instalaciones, clasificación a mano y usuarios, solo `ADMIN`. El tesorero no tiene ninguna todavía y el entrenador tendrá «lo suyo» en H33. **El permiso se comprueba antes que el cuerpo**: `security/AuthorizeBeforeBindingInterceptor` evalúa el `@PreAuthorize` antes de leer y validar la petición, así que una cuenta sin permiso recibe siempre 403, nunca los errores de validación de una operación que no puede hacer.

Decisiones del contrato de la fase 3, tomadas al escribirlo (2026-12-12):

- **Un solo `PUT /matches/{id}/result` para registrar y corregir**, en lugar del `POST` del plan: guardar el mismo resultado dos veces deja lo mismo, y quién puede usarlo depende de si el partido ya tenía resultado (el entrenador solo la primera vez, en partidos de sus equipos ya empezados; corregir, solo coordinador y administrador). El marcador sale de `sets`, obligatorios si juega un equipo del club; entre rivales basta `homeSets` y `awaySets`. Los errores de un set llegan en `sets[n]`.
- **La incomparecencia, aparte** (`POST /matches/{id}/forfeit`), porque solo la registran el coordinador y el administrador y no lleva sets: los pone el servicio (25-0).
- **La convocatoria se sustituye entera** (`PUT /matches/{id}/call-ups`) con el equipo, la fecha límite y la lista de personas; así añadir y quitar convocados es una sola operación. Quien sigue en la lista conserva su respuesta.
- **Responder es `PUT /call-ups/{id}`** con solo `x-own-roles` (socio y tutor): no hay nadie que pueda responder por otro, ni el administrador. Lo ajeno da 404 y responder después de la fecha límite, 409 con la fecha.
- **Candidatos a la convocatoria en su propia ruta** (`GET /matches/{id}/call-ups/candidates`), porque el entrenador no puede usar `GET /people` (da teléfonos de todo el club) y solo necesita a los jugadores de la temporada.
- **El teléfono de un convocado de otro equipo llega a `null`** en cuanto empieza el partido (RNF-50), en lugar de quitar la fila: la respuesta sigue contando.
- **Horario y sesiones separados:** el horario se edita en `/teams/{id}/training-schedules` y `/training-schedules/{id}`, y las sesiones que genera en `/teams/{id}/trainings` y `/trainings/{id}`. La hora del horario es un texto `HH:mm` en hora de Canarias; el inicio de una sesión, un instante en UTC (RNF-52).
- **Pasar lista sustituye la lista entera** (`PUT /trainings/{id}/attendance`): el formulario siempre envía toda la plantilla. Antes del día del entrenamiento o en uno cancelado da 409; una sesión con lista pasada no se mueve (409).
- **El historial devuelve el resultado anterior y el nuevo como objetos** (`MatchResultSnapshot`) y el nombre de quien lo cambió ya resuelto, para no exponer ids de cuentas.
- **Clasificación calculada** (#282, 2026-12-13, H39): `GET /competitions/{id}/standings` devuelve la tabla que guarda la API, ordenada por `position`, y se regenera entera en la misma transacción que crea, cambia, aplaza o borra un partido de la competición, y al arrancar la API. Juegan los equipos con algún partido en ella (los que aún no han jugado, a cero, por nombre y sin `tieUnresolved`). Hasta H38, `gamePointsWon` y `gamePointsLost` son 0 y el cociente de puntos no desempata; `form` llega vacía hasta H52. Se retira `PUT /competitions/{id}/standings` (405) y `PATCH /matches/{id}` pasa a llamarse «Cambiar el estado de un partido», aunque hasta H38 siga aceptando el marcador. `OpenApiIT` y `ContractRolesIT` comprueban ya el contrato de la fase 3.
- **Racha** (#295, 2026-12-13, H52): `form` son los 5 últimos partidos `FINISHED` del equipo, del más reciente al más antiguo (`startsAt` y, a igual hora, `id`), como `W` o `L`, y una lista vacía si aún no ha jugado. En `GET /competitions/{id}/standings` cuenta solo esa competición y se guarda con la tabla; en `GET /teams/{id}` cuenta todas las competiciones del equipo y se calcula al pedirla. Las dos salen de `MatchForm`, así que coinciden cuando el equipo juega una sola competición. Los partidos `FORFEITED` entrarán con H41, que guarda quién no se presentó; hasta entonces no cuentan, igual que en la clasificación.
