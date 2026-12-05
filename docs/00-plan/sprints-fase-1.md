# Plan de sprints de la fase 1

Última revisión: 2026-12-05.

Cómo se reparte el trabajo de la fase 1 (MVP público) en sprints de dos semanas, sin fechas. Es el entregable del paso 12 de la planificación y cierra la fase 0. Las historias están en [historias de la fase 1](../02-requisitos/historias-fase-1.md); las tareas técnicas, que no son historias, se crean como issues con la plantilla de tarea técnica.

## Capacidad

- Dedicación: de 5 a 10 horas por semana, es decir, de 10 a 20 horas por sprint.
- Estimación inicial: **1 punto ≈ 1,5 horas**, así que caben **de 7 a 13 puntos por sprint**; el plan apunta a la parte alta y se recorta si no da tiempo.
- **Desde el cierre del sprint 2 se planifica por velocidad**: cada sprint lleva como mucho los puntos terminados en el anterior (ahora 13: los sprints 0 a 10 terminaron completos con 8, 13, 13, 12, 13, 12, 13, 13, 12, 10 y 5 puntos). Un sprint que termina todo lo planificado no baja la velocidad aunque llevara menos puntos: el sprint 3 llevaba 12 porque no cabía otra historia sin pasar de 13. La equivalencia de 1,5 horas por punto queda solo como referencia para el trabajo sin ayuda: el sprint 2 se hizo en unas 1,5 horas de reloj, así que convertir puntos en horas no sirve para planificar. Si un sprint no termina sus puntos, el siguiente lleva menos.
- Total de la fase: 21 historias y 15 tareas técnicas, **124 puntos** en 11 sprints.

## Sprints

| Sprint | Objetivo | Trabajo | Puntos |
| --- | --- | --- | --- |
| Sprint 0 | **Herramientas de calidad y datos de ejemplo.** Cierra la fase 0: formato y cobertura automáticos y los datos para la demo. | #83 Spotless y Checkstyle en el backend (2)<br>#84 Husky y lint-staged (pre-commit) (2)<br>#85 JaCoCo y cobertura en la CI (1)<br>#86 Datos de ejemplo e imágenes libres (3) | 8 |
| Sprint 1 | **Bases del backend y del frontend.** Esqueleto de todo lo demás y la primera pantalla de configuración. | #87 Base del backend: errores, auditoría y tests de integración (3)<br>#88 Base del frontend: tokens, fuentes, layout y navegación (3)<br>#89 Proxy de /api en el SSR y configuración por entorno (3)<br>#91 Actuator y despertar de la API desde el SSR (1)<br>#59 Temporadas, categorías e instalaciones (3) | 13 |
| Sprint 2 | **Login y sesión.** El administrador entra, trabaja sin perder la sesión y la cierra. | #53 Iniciar sesión (5)<br>#54 Mantener y cerrar la sesión (8) | 13 |
| Sprint 3 | **Personas y equipos.** Seguridad del login y alta de la estructura del club. | #55 Bloquear intentos repetidos de login (3)<br>#60 Gestionar personas (3)<br>#61 Gestionar equipos y plantillas (5)<br>#90 Swagger con springdoc (1) | 12 |
| Sprint 4 | **Competiciones, partidos y resultados.** Todo el calendario y la clasificación se gestionan desde el panel. | #62 Gestionar competiciones y jornadas (3)<br>#63 Gestionar partidos (5)<br>#64 Introducir el marcador de sets (2)<br>#65 Editar la clasificación a mano (3) | 13 |
| Sprint 5 | **Noticias e imágenes.** Publicar noticias con imagen y comprobar cada despliegue. | #56 Gestionar noticias (5)<br>#58 Subir imágenes (5)<br>#92 Smoke tras desplegar (2) | 12 |
| Sprint 6 | **Editor y portada.** Editor Markdown y la primera pantalla pública. | #57 Editor Markdown de noticias (5)<br>#45 Portada con lo último del club (5)<br>#46 Listado de noticias (3) | 13 |
| Sprint 7 | **Noticia, equipos y calendario públicos.** La web pública casi completa. | #47 Detalle de noticia (3)<br>#48 Equipos y su plantilla (5)<br>#49 Calendario de partidos (5) | 13 |
| Sprint 8 | **Clasificación, club y pruebas de la release.** Web pública completa y E2E. | #50 Clasificación y resultados (5)<br>#51 Páginas del club (2)<br>#52 Páginas legales (2)<br>#93 Playwright y E2E de la release (3) | 12 |
| Sprint 9 | **Despliegue.** La web online en Render y TiDB, con despliegue seguro. | #94 Primer despliegue en Render y TiDB Cloud Starter (5)<br>#95 Workflow de despliegue a producción (5) | 10 |
| Sprint 10 | **Copias, monitor y release v0.1.0.** Copias, vigilancia y la primera versión publicada; el margen sobrante es para arreglos de la release. | #96 Copias de seguridad de club_prod (3)<br>#97 Monitor de caídas y memoria de la API (2) | 5 |

El orden sigue las dependencias: primero las bases y el login, después lo que el panel necesita para tener datos (configuración, personas, equipos, competiciones, partidos), luego las noticias y, al final, las páginas públicas que muestran todo eso y el despliegue. Cada sprint termina con algo que se puede enseñar en la demo.

## Cómo se lleva en GitHub

- Cada historia y tarea técnica es un issue del milestone «Fase 1: MVP público», salvo las del sprint 0, que van en «Fase 0: Preparación».
- El tablero tiene dos campos más: **Sprint** (de «Sprint 0» a «Sprint 10») y **Puntos**. Se filtra la vista por el sprint en curso.
- Al empezar un sprint: se escribe su objetivo en el tablero y sus issues pasan de Backlog a **Listo**.
- Al terminarlo: demo (captura o vídeo corto), nota de qué mejorar y, si dos sprints seguidos no cumplen su objetivo, se recorta alcance de la fase en lugar de alargarla (pautas).

## Cierre de cada sprint

Demo y qué mejorar de cada sprint terminado. Las capturas de la demo están en `docs/assets/demos/`.

### Sprint 0: herramientas de calidad y datos de ejemplo

Terminado el 2026-11-23 con 8 de 8 puntos; objetivo cumplido.

- **Demo:** un `.java` y un `.ts` mal formateados se corrigen solos al hacer commit (Husky y lint-staged); `mvnw verify` falla si falta formato o Javadoc; la CI publica la cobertura en el resumen del job; el generador de datos de ejemplo da los mismos CSV en Linux y en Windows.
- **Qué mejorar:**
  - Python no está instalado en Windows, así que los scripts de `.github/scripts/` solo se prueban en la CI: los scripts que tengan que ejecutarse en local se escriben en Node.
  - Si Dependabot no reacciona a `@dependabot rebase`, usar `@dependabot recreate` en vez de esperar (pasó con el #36).

### Sprint 1: bases del backend y del frontend

Terminado el 2026-11-23 con 13 de 13 puntos; objetivo cumplido.

- **Demo:** `/gestion/configuracion` con la temporada 2026-27 activa, las diez categorías y los dos pabellones de la semilla; activar otra temporada desactiva la anterior y borrar una categoría con equipos da 409 con su mensaje. Lighthouse da 100 en accesibilidad.

  <img src="../assets/demos/sprint-1-configuracion-escritorio.png" width="640" alt="Demo del sprint 1: configuración del panel en escritorio">
  <img src="../assets/demos/sprint-1-configuracion-movil.png" width="200" alt="Demo del sprint 1: configuración del panel en móvil">

- **Qué mejorar:**
  - Probar siempre el SSR compilado (`node dist/frontend/server/server.mjs`), no solo `pnpm start`: dos fallos solo aparecieron así (el `Host` no permitido sin `NG_ALLOWED_HOSTS` y el `Location` de los 201 sin puerto).
  - Revisar la Definition of Ready al empezar el sprint y no al coger la historia: el #59 aún tenía sin marcar el diseño aunque ya estaba definido.
  - Los estilos que se repiten (botones, campos, avisos) van en `src/styles/_controls.scss` desde el principio: cada componente tiene un límite de 4 kB de estilos.

### Sprint 2: login y sesión

Terminado el 2026-11-24 con 13 de 13 puntos; objetivo cumplido.

- **Demo:** `/gestion` sin sesión lleva a `/login` y, tras entrar, vuelve a la página pedida; con una contraseña mala sale «Email o contraseña incorrectos». Al recargar la página la sesión sigue abierta, porque el navegador guarda el refresh token en una cookie `HttpOnly` que JavaScript no puede leer. «Cerrar sesión» lleva a la portada, borra la cookie y `/gestion` vuelve a pedir el login. Si se reutiliza un refresh token ya usado, se cierran todas las sesiones del usuario (`SessionIT`).

  <img src="../assets/demos/sprint-2-login-escritorio.png" width="640" alt="Demo del sprint 2: página de login del panel en escritorio">
  <img src="../assets/demos/sprint-2-sesion-movil.png" width="200" alt="Demo del sprint 2: menú del panel en móvil con la sesión iniciada después de recargar">

- **Qué mejorar:**
  - Comprobar la configuración real además de los tests: el bloque `app:` no había entrado en `application.yml` y los tests pasaban porque `application-test.yml` lo define; solo la prueba de punta a punta lo detectó.
  - Cada variable nueva se documenta en `.env.example` con sus mínimos y se valida al arrancar con un mensaje que diga si falta o si no cumple el mínimo: un `ADMIN_PASSWORD` de menos de 12 caracteres en el `.env` paró la API al probarla en local.
  - No repetir un bloque de comandos ya ejecutado aunque no se haya pegado la salida: crea issues y ramas duplicados (pasó con el #114). Antes de repetirlo, comprobar con `git log --oneline -1` y `gh pr list`.

### Sprint 3: personas y equipos

Terminado el 2026-11-26 con 12 de 12 puntos; objetivo cumplido.

- **Demo:** `/gestion/equipos` con los 68 equipos de la semilla filtrados por temporada y categoría; la plantilla de Cadete femenina muestra dorsal, jugadora («Lucía R.», como se verá en la web pública) y posición, rechaza un dorsal ocupado con 409 y acepta el 99. `/gestion/personas` busca sin distinguir mayúsculas ni tildes y pagina las 124 personas, también en móvil. Tras 5 contraseñas malas, el login de ese email desde esa IP queda bloqueado 15 minutos con el mismo mensaje genérico; con más de 20 peticiones por minuto a `/auth/**` la API responde 429 y el login avisa «Demasiados intentos». Swagger (`/swagger-ui`) documenta toda la API y `OpenApiIT` comprueba que coincide con el contrato.

  <img src="../assets/demos/sprint-3-plantilla-escritorio.png" width="640" alt="Demo del sprint 3: plantilla de un equipo en el panel en escritorio">
  <img src="../assets/demos/sprint-3-personas-movil.png" width="200" alt="Demo del sprint 3: listado de personas del panel en móvil">
  <img src="../assets/demos/sprint-3-login-limite-escritorio.png" width="640" alt="Demo del sprint 3: aviso de demasiados intentos en la página de login">

- **Qué mejorar:**
  - Probar las anotaciones de Hibernate con datos que cambian con el tiempo: `@SQLRestriction` en `Person` quitaba a las personas borradas también de las plantillas de temporadas pasadas; lo detectó `TeamControllerIT` y se sustituyó por filtros explícitos en el repositorio (regla 18 de Java).
  - En las pruebas a mano de un límite de peticiones, tener en cuenta cómo se recarga: con `refillGreedy` el cubo recupera un permiso cada 3 segundos, así que unas peticiones espaciadas no lo agotan y pareció que el 429 no saltaba. Se comprueba con ráfagas o mirando las respuestas, no solo la pantalla.
  - El bloqueo por IP depende de que la API sepa la IP real del usuario: antes del despliegue (sprint 9) hay que decidir cómo se fía del `X-Forwarded-For` del SSR en Render; si no, todos los usuarios comparten la IP del SSR y el límite.

### Sprint 4: competiciones, partidos y resultados

Terminado el 2026-11-28 con 13 de 13 puntos; objetivo cumplido.

- **Demo:** `/gestion/competiciones` con las diez ligas de la semilla; al añadir jornadas, el formulario propone el siguiente número y la siguiente fecha (con el intervalo de las dos últimas) y rechaza una fecha fuera de la temporada. `/gestion/partidos` muestra cada jornada con sus partidos en la hora de Canarias, aunque la API las guarde en UTC; un partido se aplaza, se cancela o se reprograma desde su fila, y el marcador en sets se introduce o se corrige solo si el partido ya ha empezado (un 3-3 se rechaza antes de enviarlo). `/gestion/competiciones/:id/clasificacion` deja escribir la tabla de cada liga: una fila incoherente (ganados y perdidos que no suman los jugados) se marca sin enviar nada, y al guardar la tabla vuelve ordenada por puntos, ganados y cociente de sets. Todo se lee sin sesión desde la API (`GET /competitions`, `/matches`, `/competitions/{id}/standings`) para las páginas públicas de los sprints 7 y 8.

  <img src="../assets/demos/sprint-4-jornadas-escritorio.png" width="640" alt="Demo del sprint 4: jornadas de una competición con la siguiente jornada propuesta en el panel">
  <img src="../assets/demos/sprint-4-partidos-escritorio.png" width="640" alt="Demo del sprint 4: partidos de dos jornadas con sus resultados y el formulario para corregir un marcador">
  <img src="../assets/demos/sprint-4-clasificacion-escritorio.png" width="640" alt="Demo del sprint 4: clasificación editable con el aviso de una fila incoherente">
  <img src="../assets/demos/sprint-4-clasificacion-movil.png" width="200" alt="Demo del sprint 4: clasificación editable en móvil">

- **Qué mejorar:**
  - Todo `<form>` con `(ngSubmit)` lleva `[formGroup]`: sin él, el envío no hace nada y solo lo detectaron los tests, dos veces (en el #63 y en el #65). Queda en la regla 8 de TypeScript y Angular.
  - No usar `@Modifying(clearAutomatically = true)` si después se usan entidades ya cargadas: las desconecta y su relación perezosa falla con `LazyInitializationException` (#65). Queda en la regla 8 de Java.
  - Las horas viajan en UTC y los días se cuentan en la hora de Canarias, siempre con `ClubTime` en el backend y `club-time.ts` en el panel, nunca con la zona del servidor ni la del navegador. Queda en la regla 7 de Java, antes de que la fase 3 calcule la clasificación con las fechas de los partidos.
  - Al terminar, la nueva página de clasificación tenía un borde de más bajo el nombre del último equipo: `crud-panel.scss` no contemplaba cabeceras de fila (`<th scope="row">`) en el cuerpo de la tabla. Corregido en el cierre; las tablas de las páginas públicas tendrán que tenerlo en cuenta.

### Sprint 5: noticias e imágenes

Terminado el 2026-11-28 con 12 de 12 puntos; objetivo cumplido. Antes del cierre se añadió el #136 (quitar imágenes, escudo del club en los equipos de la semilla y avisos visibles en el editor), pedido al revisar la demo.

- **Demo:** `/gestion/noticias` es ahora la primera pantalla del panel: todas las noticias, las publicadas o los borradores, con la estrella de las destacadas y su estado (Borrador, Programada si su fecha aún no ha llegado, Publicada). El editor guarda borradores, publica y retira; el cuerpo en Markdown se guarda tal cual y la API lo devuelve en HTML saneado (un `<script>` desaparece). La imagen de una noticia, la foto de una persona y el escudo de un equipo se eligen o se arrastran, se suben al momento sin perder lo que se está escribiendo y se pueden quitar; un GIF con nombre de PNG da 400 y una de más de 5 MB, 413. En `dev` se guardan en disco y en `staging` y `prod` en Cloudinary, probado con la cuenta real. Tras cada despliegue, `scripts/smoke.sh` comprueba en segundos que la API, el SSR, el proxy y el `noindex` funcionan:

  ```text
  ✔ 1. La API está viva y llega a la base de datos
  ✔ 2. La portada se renderiza en el servidor (trae su <h1>)
  ✔ 3. El proxy del SSR llega a la API y la API a la base (GET /api/v1/teams)
  ✔ 4. La portada de dev lleva noindex: no sale en los buscadores
  Smoke de dev: todo bien
  ```

  <img src="../assets/demos/sprint-5-noticias-escritorio.png" width="640" alt="Demo del sprint 5: listado de noticias del panel con borradores, programadas y publicadas">
  <img src="../assets/demos/sprint-5-editor-escritorio.png" width="640" alt="Demo del sprint 5: editor de noticia con su imagen y el aviso de imagen cambiada abajo">
  <img src="../assets/demos/sprint-5-foto-movil.png" width="200" alt="Demo del sprint 5: foto de una persona en el panel en móvil">

- **Qué mejorar:**
  - Con un servicio externo, probar con la cuenta real antes del PR: los tests con un servidor simulado pasaban, pero las cuentas nuevas de Cloudinary usan carpetas dinámicas y la carpeta va aparte (`asset_folder`); solo se vio subiendo una imagen de verdad.
  - Al copiar un valor de ejemplo de un panel externo se pueden quedar los huecos (`<your_api_key>`): la API ya lo detecta al arrancar, y cualquier variable nueva debe rechazar los valores de ejemplo con un mensaje claro.
  - Los avisos tienen que verse donde se está mirando: el del editor salía arriba del todo y no se veía al pulsar los botones del final; ahora sale abajo, fijo.
  - Al copiar ficheros a la carpeta del usuario se comprueba siempre el md5: una vez llegó una versión anterior, y las imágenes cambian de bytes (metadatos) aunque no de píxeles.
  - Un tiempo de espera por paso se multiplica por los pasos: el smoke esperaba 5 minutos por comprobación y, con todo apagado, tardaba 15; ahora son 5 minutos en total.

### Sprint 6: editor y portada

Terminado el 2026-11-29 con 13 de 13 puntos; objetivo cumplido.

- **Demo:** la portada (`/`) ya es la de verdad: la noticia principal (las destacadas primero) y dos más, los 5 próximos partidos del club y sus 5 últimos resultados, cada sección con su propio aviso si falla o está vacía y una bienvenida si aún no hay nada. Al compartirla, las redes ven el nombre y la descripción del club con la imagen `og-image.png`. `/noticias` lista las publicadas de 10 en 10 con filtros por tipo y paginación en la URL (`?tipo=cronicas&pagina=2`), y una página que no existe responde 404. Las dos se pintan en el servidor y el navegador no repite las peticiones al cargar. En el panel, el editor enseña al lado la vista previa del cuerpo, con el mismo HTML saneado que se publicará (`POST /news/preview`), y guarda en el navegador lo que no se ha guardado: al volver a abrir la noticia, ofrece recuperarlo.

  <img src="../assets/demos/sprint-6-portada-escritorio.png" width="640" alt="Demo del sprint 6: portada con la noticia principal, más noticias, próximos partidos y últimos resultados">
  <img src="../assets/demos/sprint-6-noticias-movil.png" width="200" alt="Demo del sprint 6: listado público de noticias con los filtros por tipo en móvil">
  <img src="../assets/demos/sprint-6-editor-escritorio.png" width="640" alt="Demo del sprint 6: editor de noticia con el Markdown a la izquierda y la vista previa a la derecha">

- **Qué mejorar:**
  - Comprobar en el navegador que una página pintada en el servidor no repite sus peticiones al hidratar: los tests pasaban, pero Angular no guardaba las respuestas porque Spring Security las marca con `no-store` y porque la URL absoluta de la API cambiaba la clave. Queda en la regla 8 de SSR.
  - Las primeras páginas públicas usan modelos del panel (partidos y equipos): las historias de equipos (#48) y calendario (#49) los pasan a `features/` antes de añadir más páginas que dependan de ellos.
  - Los datos de ejemplo de `dev` se generan con la fecha de corte por defecto (20 de diciembre): hoy hay partidos de diciembre ya finalizados y los próximos de la portada empiezan en enero. Para una demo con la fecha real, regenerar los datos con `node scripts/datos-ejemplo/generar.mjs --corte=<hoy>` y después las semillas.
  - Las imágenes nuevas para la carpeta del usuario se copian como texto en base64 y se decodifican allí: escribir el base64 a mano en un comando perdió caracteres.

### Sprint 7: noticia, equipos y calendario públicos

Terminado el 2026-11-30 con 13 de 13 puntos; objetivo cumplido.

- **Demo:** cada noticia tiene su página (`/noticias/{slug}`) con imagen, fecha, entradilla y cuerpo, un botón «Compartir» (el menú del sistema en el móvil o copiar el enlace) y, al compartirla, el título, el resumen y la imagen de la noticia; un borrador o un enlace que no existe responden 404. `/equipos` reúne los diez equipos del club de la temporada activa, de alevín a sénior, y la ficha de cada uno (`/equipos/{id}`) enseña la temporada y la liga, los entrenadores aparte y la plantilla por dorsal con nombre, inicial del apellido y posición; sin consentimiento de imagen sale un avatar genérico. `/calendario` lista los partidos del club desde hoy agrupados por día, con la hora de Canarias, los aplazados y cancelados marcados, filtros de equipo y pabellón en la URL y «Ver más partidos»; «Ver calendario» en la ficha de un equipo lo abre ya filtrado. Todo se pinta en el servidor sin repetir peticiones al cargar, y los modelos de configuración, equipos, competiciones y partidos ya están en la parte pública.

  <img src="../assets/demos/sprint-7-noticia-movil.png" width="200" alt="Demo del sprint 7: detalle de una noticia en móvil">
  <img src="../assets/demos/sprint-7-equipo-movil.png" width="200" alt="Demo del sprint 7: ficha de equipo con entrenador y plantilla en móvil">
  <img src="../assets/demos/sprint-7-calendario-escritorio.png" width="640" alt="Demo del sprint 7: calendario filtrado por el cadete femenino, agrupado por días">

- **Qué mejorar:**
  - Tras `gh pr merge --auto`, `gh pr checks --watch` dice «no checks reported» si la CI aún no ha arrancado y sale al momento; pasó en el #48 y en el #49, y el `git pull` llegó antes del merge. Los comandos de cada PR esperan ahora unos segundos antes de vigilar los checks.
  - No copiar una historia a la carpeta del usuario sobre un `develop` viejo: el #49 tocaba ficheros del #48 y el `git pull` habría chocado con ellos. Antes de copiar se comprueba que el `develop` local está al día.
  - Las ramas locales se acumulaban porque `--delete-branch` solo borra la remota cuando el merge es automático: se borraron 17 y ahora los comandos terminan con `git branch -D`.
  - Mover modelos del panel a la parte pública en tres historias seguidas hizo diffs grandes con muchos `import` cambiados; cuando una pantalla pública vaya a usar algo del panel, conviene moverlo en la primera historia que lo necesite.

### Sprint 8: clasificación, club y pruebas de la release

Terminado el 2026-11-30 con 12 de 12 puntos; objetivo cumplido: la web pública está completa y la release tiene sus E2E.

- **Demo:** `/clasificacion` enseña la tabla de cada liga de la temporada activa con la fila del club resaltada (y la sanción, si alguna la tiene) y debajo los resultados de una jornada, por defecto la última jugada, con flechas a la anterior y la siguiente (`?jornada=`); la ficha de cada equipo enlaza a la clasificación de su liga. `/club` cuenta la historia, el escudo y los colores, con pestañas a `/club/instalaciones` (los pabellones con su dirección) y `/club/apuntate` (categorías de la temporada por año de nacimiento y el correo de contacto); el correo y las redes son ficticios y están en una sola constante que también usa el pie. `/privacidad`, `/aviso-legal` y `/cookies` sustituyen a las últimas páginas provisionales: qué datos se guardan de los menores y que el consentimiento de imagen lo da el tutor, que el club es inventado, y que la web pública no usa cookies. Playwright recorre los flujos de la fase 1 (login, publicar una noticia, poner un resultado y verlo en la clasificación, y páginas pintadas en el servidor sin JavaScript) y el job `e2e` es obligatorio en los PR hacia `main`; se probó con un PR `develop` → `main` en borrador, cerrado sin fusionar.

  <img src="../assets/demos/sprint-8-clasificacion-escritorio.png" width="640" alt="Demo del sprint 8: clasificación de la liga cadete femenina con la fila del club resaltada y los resultados de la jornada 6">
  <img src="../assets/demos/sprint-8-apuntate-movil.png" width="200" alt="Demo del sprint 8: página Apúntate con las categorías por año de nacimiento en móvil">
  <img src="../assets/demos/sprint-8-e2e-escritorio.png" width="640" alt="Demo del sprint 8: informe de Playwright con los 6 E2E en verde">

- **Qué mejorar:**
  - El diseño de los E2E daba por hecho que una sesión guardada (`storageState`) se puede reutilizar, pero el refresh token rota y su reutilización cierra todas las sesiones (H10). Al diseñar una tarea que usa otra parte del sistema, repasar antes las reglas de esa parte: aquí bastaba con leer el diagrama de la sesión.
  - El límite de 20 peticiones por minuto de `/auth/**` (H11) se nota al repetir los E2E: una pasada gasta unas 10. La CI lo sube con `APP_LOGINPROTECTION_REQUESTSPERMINUTE`; en local, esperar un minuto entre pasadas.
  - Los textos legales describen un club ficticio y no los ha revisado nadie de derecho: si el proyecto se adapta a un club real, hay que rehacerlos con sus datos y revisarlos antes de publicar.
  - En PowerShell, un `--jq` con comillas dobles escapadas se rompe en varios argumentos; las comprobaciones de la API se hacen mejor desde la sesión de Claude o con comillas simples.

### Sprint 9: despliegue

Terminado el 2026-12-02 con 10 de 10 puntos; objetivo cumplido: la web está en internet y cada versión se despliega con aprobación, copia y comprobación.

- **Demo:** la web pública está en https://los-chicharros-web.onrender.com y la API en https://los-chicharros-api.onrender.com (Render, plan gratuito, Frankfurt, descritos en `render.yaml`), con la base `club_prod` en TiDB Cloud Starter (las 13 migraciones, los `CHECK` activos y los datos de ejemplo cargados una vez) y las imágenes en la carpeta `los-chicharros/prod` de Cloudinary. El administrador entra en `/gestion`, la búsqueda de personas ignora las tildes y el bloqueo del login ve la IP real de cada visitante, aunque delante haya Cloudflare y el proxy de Render. Cada versión se despliega con `deploy-prod.yml`: espera la aprobación del usuario, guarda una copia cifrada de la base (30 días), aplica las migraciones y despliega la API y la web con el commit exacto de la etiqueta, esperando a cada una, y termina con el smoke; en unos 6 minutos. Se probó con una etiqueta de prueba: el despliegue completo, el rechazo (no se ejecuta ningún paso) y una migración que falla (no se toca Render), y la copia se abrió en Windows con la clave privada.

  <img src="../assets/demos/sprint-9-produccion-escritorio.png" width="640" alt="Demo del sprint 9: portada de la web en producción en Render">
  <img src="../assets/demos/sprint-9-despliegue-escritorio.png" width="640" alt="Demo del sprint 9: run del workflow de despliegue en verde con la copia, las migraciones, la API, la web y el smoke">

- **Qué mejorar:**
  - La protección del entorno `prod` (*Required reviewers*) no se guardó desde la pantalla y los primeros despliegues no esperaban a nadie; solo se vio al probar el rechazo. Lo que protege producción se comprueba con la API justo después de configurarlo, como los rulesets, y se prueba también el caso que debe fallar.
  - El primer contacto con los servicios reales sacó lo que no se veía en local: TiDB rechaza `ON DELETE RESTRICT` junto a un `CHECK` y el `CREATE TABLE ... SELECT` de Flyway (ADR-005), Dumpling se cuelga al fijar la instantánea, delante de la web hay tres saltos de proxy y no uno, y el health check de `/` caducaba con la API dormida. Hicieron falta seis PR de arreglos en el #94 y dos en el #95: lo que depende de un servicio externo se prueba contra él cuanto antes, aunque sea con una prueba pequeña.
  - Los secretos se escriben solo cuando la consola los pide (`Read-Host -AsSecureString`, `gh secret set`), nunca dentro de un comando: una contraseña acabó en la consola y hubo que cambiarla. Y se copian en una sola línea: `CLOUDINARY_URL` llevaba un salto de línea y cada subida daba 500; ahora la API no arranca si la variable tiene espacios.
  - age 1.4 crea claves post-cuánticas que el age 1.1 de Ubuntu no entiende: las herramientas que cifran en un lado y descifran en otro van con la misma versión fijada y su checksum.
  - Un despliegue se lanzó antes de que se fusionara su arreglo (el PR seguía `OPEN`): no seguir hasta ver `MERGED`.

### Sprint 10: copias, monitor y release v0.1.0

Terminado el 2026-12-05 con 5 de 5 puntos; objetivo cumplido: producción tiene copias semanales, un monitor que avisa de las caídas y la primera versión publicada, **v0.1.0**. Con él termina la fase 1.

- **Demo:** cada lunes `backup-prod.yml` guarda una copia cifrada de `club_prod` (la misma acción que usa el despliegue, en el entorno `prod-backup`, sin aprobación y con el usuario de solo lectura); la primera, lanzada a mano, tardó 32 s y se restauró en local con `scripts/restaurar-copia.mjs`: las 14 tablas con las mismas filas que producción. `monitor-prod.yml` comprueba cada hora la portada y la salud de la API, con 120 s para el arranque en frío, y solo con dos fallos seguidos sale en rojo y GitHub manda un email; se probó con una caída simulada y el email llegó. La API escribe su memoria en el log al arrancar y cada 10 minutos: unos 358 MB de RSS de los 512 del plan gratuito, por debajo del 80 %, así que no hubo que tocar la JVM. La release v0.1.0 se publicó en GitHub y lanzó el despliegue, que esperó la aprobación y terminó en verde en 5 min 42 s: el primer despliegue real con el workflow.

  <img src="../assets/demos/sprint-10-release-escritorio.png" width="640" alt="Demo del sprint 10: release v0.1.0 en GitHub con la etiqueta Latest y el texto de la versión">
  <img src="../assets/demos/sprint-10-despliegue-escritorio.png" width="640" alt="Demo del sprint 10: run del despliegue de la v0.1.0 en verde con la copia, las migraciones, la API, la web y el smoke">

- **Qué mejorar:**
  - La línea de memoria se probó solo en `dev`, donde el log está en `debug`; en `prod` el log está en `warn` y la línea no salía. Lo que tiene que verse en producción se prueba con la configuración de producción (el perfil `prod` en local, o el log de Render nada más desplegar).
  - GitHub no lanzó ningún run programado del monitor en las 9 horas siguientes al merge, y no se vio hasta la sesión siguiente. Al añadir un `schedule` se comprueba con la API que aparece el primer run con evento `schedule`; si no, se cambia el `cron` para que GitHub lo registre de nuevo.
  - `gh pr merge --auto` dejó varios PR en `OPEN` con todo en verde (#174 y #177), y Dependabot no respondió a `rebase` ni a `recreate` en el #175. Con los checks en verde y el PR sin fusionar, se fusiona a mano; con Dependabot callado, `gh pr update-branch` y fusionar enseguida.
  - Una edición de un fichero desde la sesión de Claude falló a medias y lo dejó vacío; se restauró desde git antes del commit. Revisar siempre `git status --short` y el diff antes de cada commit, como se hizo.

## Tareas técnicas

| Id | Tarea | Puntos | Sprint |
| --- | --- | --- | --- |
| T01 | #83 Spotless y Checkstyle en el backend | 2 | Sprint 0 |
| T02 | #84 Husky y lint-staged (pre-commit) | 2 | Sprint 0 |
| T03 | #85 JaCoCo y cobertura en la CI | 1 | Sprint 0 |
| T04 | #86 Datos de ejemplo e imágenes libres | 3 | Sprint 0 |
| T05 | #87 Base del backend: errores, auditoría y tests de integración | 3 | Sprint 1 |
| T06 | #88 Base del frontend: tokens, fuentes, layout y navegación | 3 | Sprint 1 |
| T07 | #89 Proxy de /api en el SSR y configuración por entorno | 3 | Sprint 1 |
| T08 | #90 Swagger con springdoc | 1 | Sprint 3 |
| T09 | #91 Actuator y despertar de la API desde el SSR | 1 | Sprint 1 |
| T10 | #92 Smoke tras desplegar | 2 | Sprint 5 |
| T11 | #93 Playwright y E2E de la release | 3 | Sprint 8 |
| T12 | #94 Primer despliegue en Render y TiDB Cloud Starter | 5 | Sprint 9 |
| T13 | #95 Workflow de despliegue a producción | 5 | Sprint 9 |
| T14 | #96 Copias de seguridad de club_prod | 3 | Sprint 10 |
| T15 | #97 Monitor de caídas y memoria de la API | 2 | Sprint 10 |

## Decisiones

- **1 punto ≈ 1,5 horas** como punto de partida, a recalibrar tras el sprint 1. Se mantuvo al cerrar el sprint 1 (decidido el 2026-11-23) porque los dos primeros sprints no son representativos. Al cerrar el sprint 2 (decidido el 2026-11-24) se deja de recalibrar en horas y **se planifica por velocidad** (puntos terminados por sprint, ahora 13); las horas por punto quedan solo como referencia. Al cerrar el sprint 3 (decidido el 2026-11-26) la velocidad sigue en 13: un sprint que termina todo lo planificado no la baja aunque llevara menos puntos. Al cerrar el sprint 4 (2026-11-28) se mantiene en 13, y al cerrar los sprints 5 (2026-11-28), 6 (2026-11-29), 7 y 8 (2026-11-30) y 9 (2026-12-02), también.
- **Sprint 0** para cerrar la fase 0 con las herramientas de calidad (Spotless, Checkstyle, Husky, JaCoCo) y los datos de ejemplo antes de escribir código de negocio.
- **Sprint y puntos como campos del tablero**, no como etiquetas: un campo de selección «Sprint» y un campo numérico «Puntos».
- **El despliegue va al final**, en los sprints 9 y 10; hasta entonces la demo de cada sprint se hace en local. Desde el sprint 9 (2026-12-02) la web está en producción en Render y la demo puede hacerse allí. El sprint 10 es corto a propósito, para dejar margen a los arreglos de la release.
