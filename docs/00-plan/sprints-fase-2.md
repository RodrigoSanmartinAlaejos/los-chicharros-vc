# Plan de sprints de la fase 2

Última revisión: 2026-12-09.

Cómo se reparte el trabajo de la fase 2 (autenticación y roles) en sprints de dos semanas, sin fechas. Es el entregable del paso 12 de la planificación de la fase 2. Las historias están en [historias de la fase 2](../02-requisitos/historias-fase-2.md); las tareas técnicas, que no son historias, se describen [más abajo](#tareas-técnicas) y se crean como issues con la plantilla de tarea técnica. La numeración de los sprints sigue la de la [fase 1](sprints-fase-1.md).

## Capacidad

- Misma dedicación que en la fase 1 y **misma velocidad: 13 puntos por sprint** como máximo (los sprints 1 a 10 terminaron completos con 12 o 13 puntos, salvo los cortos a propósito). Si un sprint no termina sus puntos, el siguiente lleva menos.
- Total de la fase: 16 historias (64 puntos) y 7 tareas técnicas (18 puntos), **82 puntos en 7 sprints**, del 11 al 17.
- Cada sprint deja algo de margen (11 o 12 puntos) en los que tienen piezas nuevas, como el primer entorno de `staging` o el primer test de seguridad generado del contrato.

## Antes del sprint 11: release v0.1.1

Sin puntos. Lleva a `prod` lo fusionado en `develop` desde la v0.1.0: la línea de memoria del log (#178) y la documentación de la fase 2. Después se borra la variable temporal `LOGGING_LEVEL_COM_LOSCHICHARROS_API_COMMON_MONITORING` del servicio de la API en Render. Así la fase 2 empieza con `main` y `develop` alineados.

## Sprints

| Sprint | Objetivo | Trabajo | Puntos |
| --- | --- | --- | --- |
| Sprint 11 | **Staging y emails.** `develop` se despliega sola en `staging` y la API ya sabe enviar emails sin que nadie real los reciba. | #214 Entorno `staging` con despliegue automático de `develop` (5)<br>#215 Envío de emails con Brevo y Mailpit (3)<br>#125 Prueba de rendimiento con k6 (2)<br>#218 Limpieza de tokens caducados (1) | 11 |
| Sprint 12 | **Cuentas con roles.** Cualquier rol entra con su cuenta, y el administrador invita a una persona que crea su contraseña. | #191 H27 Entrar con mi cuenta y llegar a mi área (3)<br>#216 Usuarios de demo de cada rol (1)<br>#186 H22 Invitar a una persona a crear su cuenta (5)<br>#187 H23 Aceptar la invitación y crear la contraseña (3) | 12 |
| Sprint 13 | **Contraseñas, usuarios y perfil.** Recuperar la contraseña, gestionar cuentas y roles, y que cada uno mantenga sus datos. | #188 H24 Recuperar la contraseña (3)<br>#189 H25 Aviso por email de intentos fallidos (2)<br>#190 H26 Gestionar usuarios y roles (5)<br>#193 H29 Ver y editar mi perfil (3) | 13 |
| Sprint 14 | **Panel por rol.** Coordinación, comunicación y tesorería entran al panel y solo ven y tocan lo suyo, con un test por cada fila de la matriz. | #192 H28 Panel de gestión según el rol (8)<br>#217 Tests de seguridad por rol desde el contrato (3) | 11 |
| Sprint 15 | **Tutelas y área del socio.** El tutor ve a sus menores, sus equipos y sus partidos. | #195 H31 Registrar tutelas (3)<br>#194 H30 Mis equipos y mis próximos partidos (3)<br>#196 H32 Gestionar a mis menores (5) | 11 |
| Sprint 16 | **Entrenador y avisos.** El entrenador gestiona su plantilla y todos se comunican con avisos privados. | #197 H33 Área de entrenador (5)<br>#198 H34 Publicar avisos (5)<br>#199 H35 Leer mis avisos (3) | 13 |
| Sprint 17 | **Datos personales, E2E y release v0.2.0.** Exportar y borrar datos, E2E de cada rol y la versión de la fase 2; el margen es para los arreglos de la release. | #200 H36 Exportar mis datos (3)<br>#201 H37 Pedir y atender el borrado de mis datos (5)<br>#219 E2E por rol con Playwright (3) | 11 |

El orden sigue las dependencias:

- **Primero la infraestructura** (sprint 11): las historias de cuentas necesitan enviar emails, y probarlas en un entorno real necesita `staging`. k6 también va contra `staging`.
- **Después las cuentas** (sprints 12 y 13). H27 va la primera porque trae las migraciones `V14` y `V15` (cuentas con persona y roles), de las que depende todo lo demás. Los usuarios de demo van justo detrás, para probar cada rol desde el principio.
- **Luego los permisos** (sprint 14), cuando ya hay cuentas de cada rol con las que probarlos.
- **Por último, las áreas privadas** (sprints 15 a 17), que leen tutelas, plantillas y avisos. Dentro del sprint 15, H31 va antes que H30, porque los partidos de los menores salen de sus tutelas.

## Cómo se lleva en GitHub

- Cada historia y tarea técnica es un issue del milestone «Fase 2: Autenticación y roles».
- En el tablero se añaden las opciones «Sprint 11» a «Sprint 17» al campo **Sprint**; el campo **Puntos** ya existe.
- Al empezar un sprint, al cerrarlo y si dos sprints seguidos no cumplen su objetivo, lo mismo que en la [fase 1](sprints-fase-1.md#cómo-se-lleva-en-github).
- La demo de cada sprint se hace en `staging` desde el sprint 11, con los usuarios de demo desde el sprint 12. `prod` solo recibe las releases.

## Tareas técnicas

| Id | Tarea | Puntos | Sprint |
| --- | --- | --- | --- |
| T16 | #214 Entorno `staging` con despliegue automático de `develop` | 5 | Sprint 11 |
| T17 | #215 Envío de emails con Brevo y Mailpit | 3 | Sprint 11 |
| T18 | #216 Usuarios de demo de cada rol | 1 | Sprint 12 |
| T19 | #217 Tests de seguridad por rol desde el contrato | 3 | Sprint 14 |
| T20 | #218 Limpieza de tokens caducados | 1 | Sprint 11 |
| T21 | #219 E2E por rol con Playwright | 3 | Sprint 17 |
| — | #125 Prueba de rendimiento con k6 (creada en la fase 1) | 2 | Sprint 11 |

<!-- tarea T16 -->
### T16. Entorno `staging` con despliegue automático de `develop`

**Qué hay que hacer.** Desplegar `staging` con los mismos pasos que `prod` ([guía de despliegue](../07-desarrollo/despliegue.md)): su propia instancia de TiDB Cloud Starter con la base `club_staging` y sus usuarios `app`, `migrator` y `readonly`, y dos servicios en Render (API y web) en el plan gratuito, con `APP_ENV=staging` y Cloudinary en `los-chicharros/staging`. Un workflow despliega cada push a `develop`: migraciones con Flyway, deploy hooks de Render y smoke (`smoke.yml` con el entorno `staging`). Sin aprobación manual, a diferencia de `prod`. Los datos de ejemplo se cargan en `staging` y se pueden volver a cargar.

**Por qué.** Las historias de cuentas y emails necesitan probarse en un entorno real antes de llegar a `prod`, y la prueba de rendimiento (#125) va contra `staging`.

**Cuándo está terminada.**

- [ ] Un push a `develop` acaba con `staging` actualizada y el smoke de `staging` en verde
- [ ] `staging` lleva `noindex` y su propio `JWT_SECRET`, administrador y `PROXY_SECRET`
- [ ] La guía de despliegue explica `staging` y el consumo de las 750 horas de Render con 4 servicios
<!-- fin -->

<!-- tarea T17 -->
### T17. Envío de emails con Brevo y Mailpit

**Qué hay que hacer.** Implementar la interfaz `mail/EmailSender` que existe desde el #87: SMTP a Mailpit en local (servicio nuevo en Docker Compose) y la API HTTP de Brevo en `staging` y `prod`, porque el plan gratuito de Render bloquea SMTP. Plantillas Thymeleaf en HTML y texto, envío asíncrono (al final con un ejecutor propio en vez de `@Async`, ver la regla 14 de Java), clave en `MAIL_API_KEY` y remitente en `MAIL_FROM`, validadas al arrancar. En `staging`, el modo de pruebas de Brevo (RNF-43). Un fallo del proveedor queda en el log sin datos personales y no rompe la acción del usuario (RNF-41).

**Por qué.** La invitación (H22), la recuperación de contraseña (H24) y el aviso de intentos fallidos (H25) envían emails.

**Cuándo está terminada.**

- [ ] En local, un email de prueba llega a Mailpit con su versión HTML y de texto
- [ ] Un test de integración con un `EmailSender` que falla comprueba que la petición termina bien (RNF-41)
- [ ] `.env.example`, reglas técnicas y guía de despliegue con las variables nuevas
<!-- fin -->

<!-- tarea T18 -->
### T18. Usuarios de demo de cada rol

**Qué hay que hacer.** Una semilla repetible nueva crea una cuenta de demo por rol (socio, tutor con dos menores, entrenador de un equipo, coordinador, comunicación, tesorero y administrador), enlazadas a personas de los datos de ejemplo, con contraseñas que solo se cargan en `dev` y `staging`. La semilla nunca llega a `prod` (regla 4 de bases de datos). Se amplía a medida que llegan las tutelas (H31) y los avisos (H34).

**Por qué.** Probar cada rol en local y en `staging` desde que existen las cuentas, y tener los usuarios con los que la fase 5 enseñará el proyecto.

**Cuándo está terminada.**

- [ ] Con `dev` arrancado, cada usuario de demo entra y llega a su destino (`/gestion` o `/mi-area`)
- [ ] El README lista los usuarios de demo y dice dónde está su contraseña
<!-- fin -->

<!-- tarea T19 -->
### T19. Tests de seguridad por rol desde el contrato

**Qué hay que hacer.** Un test de integración lee `docs/05-api/openapi-fase-2.yaml` y, para cada operación con sesión, llama con un usuario de cada rol: los roles de `x-roles` no reciben 401 ni 403, el resto recibe 403 (o 401 sin sesión). Los de `x-own-roles` se prueban aparte, con un registro suyo y uno ajeno (RNF-40). `OpenApiIT` pasa a comparar con el contrato de la fase 2.

**Por qué.** Que cada fila de la matriz tenga su test (RNF-12) sin escribir uno a mano por ruta y rol, y que el contrato y el código no se separen.

**Cuándo está terminada.**

- [ ] El test cubre todas las operaciones con sesión del contrato y falla si una ruta del código no está en el contrato
- [ ] `OpenApiIT` usa `openapi-fase-2.yaml`
- [ ] La guía de tests explica cómo se añade una ruta nueva
<!-- fin -->

<!-- tarea T20 -->
### T20. Limpieza de tokens caducados

**Qué hay que hacer.** Una tarea programada diaria borra los refresh tokens caducados o revocados hace más de 7 días y los tokens de cuenta caducados o usados hace más de 30.

**Por qué.** Las filas de `refresh_tokens` no se borran nunca desde la fase 1 (pendiente apuntado en el sprint 2), y `account_tokens` crecerá igual con cada invitación y recuperación.

**Cuándo está terminada.**

- [ ] Un test con reloj fijo comprueba qué filas se borran y cuáles no
- [ ] El log deja una línea con cuántas filas borró, sin datos personales
<!-- fin -->

<!-- tarea T21 -->
### T21. E2E por rol con Playwright

**Qué hay que hacer.** E2E nuevos en `frontend/e2e/` con los usuarios de demo: cada rol entra y llega a su área, no ve las secciones de otros y, al escribir una ruta ajena, ve que no tiene acceso. Más el flujo de invitación de punta a punta, con el email leído en Mailpit. Corren en el job `e2e` de los PR hacia `main`.

**Por qué.** Es el criterio de salida de la fase 2: un socio, un tutor, un entrenador y un administrador de prueba entran y cada uno ve solo su área.

**Cuándo está terminada.**

- [ ] Un E2E por rol (socio, tutor, entrenador, coordinador, comunicación y administrador) y el de la invitación, en verde en la CI
- [ ] La guía de tests explica cómo leer los emails de Mailpit en los E2E
<!-- fin -->

## Revisión completa

Cada historia con su pantalla, sus rutas de la API, sus tablas y su fila en la [matriz](../02-requisitos/matriz-permisos.md). Pantallas en los [wireframes](../02-requisitos/wireframes.md#fase-2-área-privada-entrenador-usuarios-y-cuenta) (número del boceto), rutas en el [contrato](../05-api/openapi-fase-2.yaml) y tablas en el [diccionario](../04-datos/diccionario-fase-2.md).

| Historia | Pantalla | API (`/api/v1`) | Tablas | Matriz |
| --- | --- | --- | --- | --- |
| H22 Invitar | `/gestion/usuarios` (16, 17) | `POST /admin/users`, `POST /admin/users/{id}/invitation` | `users`, `user_roles`, `account_tokens` | Crear, desactivar e invitar usuarios |
| H23 Aceptar la invitación | `/invitacion` (18) | `POST /auth/invitation/accept` | `account_tokens`, `users`, `refresh_tokens` | Aceptar su invitación y crear su contraseña |
| H24 Recuperar la contraseña | `/recuperar-contrasena`, `/nueva-contrasena` (18) | `POST /auth/password-reset`, `POST /auth/password-reset/confirm` | `account_tokens`, `users`, `refresh_tokens` | Recuperar su contraseña por email |
| H25 Aviso de intentos fallidos | Solo email | `POST /auth/login` (sin cambios) | `users` | Decisión de la matriz: el aviso va al dueño de la cuenta |
| H26 Usuarios y roles | `/gestion/usuarios` (16, 17) | `GET /admin/users`, `GET`, `PATCH /admin/users/{id}`, `PUT /admin/users/{id}/roles` | `users`, `user_roles`, `refresh_tokens` | Crear, desactivar e invitar usuarios; Asignar y quitar roles |
| H27 Entrar y llegar a mi área | `/login` (07), `/mi-area` (11) | `POST /auth/login`, `POST /auth/refresh` | `users`, `user_roles` | Todas las filas «●» de cuenta |
| H28 Panel por rol | `/gestion` con el menú por rol (16) | Rutas de la fase 1 con sus `x-roles` | Las de la fase 1 | Filas de la fase 1 con coordinador y comunicación |
| H29 Mi perfil | `/mi-area/perfil` (15) | `GET`, `PUT /me`, `PUT /me/password` | `people` (`phone`), `users`, `refresh_tokens` | Ver y editar su perfil; Dar o retirar el consentimiento de imagen |
| H30 Mis equipos y partidos | `/mi-area` (11) | `GET /me/teams`, `GET /me/matches` | `team_memberships`, `guardianships`, `matches` | Ver sus equipos y próximos partidos |
| H31 Registrar tutelas | Ficha de `/gestion/personas` (patrón de la fase 1) | `GET`, `POST /people/{id}/guardians`, `DELETE /people/{id}/guardians/{guardianshipId}` | `guardianships`, `user_roles` | Registrar tutelas |
| H32 Mis menores | `/mi-area/menores` (12) | `GET /me/dependants`, `PUT /me/dependants/{id}` | `people`, `guardianships` | Ver y editar los datos de sus menores; Dar o retirar el consentimiento de imagen |
| H33 Área de entrenador | `/mi-area/equipos/{id}` (13) | `GET /teams/{id}/roster`, `PATCH /teams/{id}/roster/{membershipId}`, `PUT`, `DELETE /people/{id}/photo` y `/teams/{id}/crest` | `team_memberships`, `people`, `guardianships`, `teams` | Ver la plantilla con datos privados; Editar datos deportivos; Subir foto de un jugador o escudo |
| H34 Publicar avisos | `/mi-area/equipos/{id}` (14), `/gestion/avisos` | `POST`, `GET /announcements`, `DELETE /announcements/{id}` | `announcements` | Publicar un aviso general, a un equipo o a una persona |
| H35 Leer mis avisos | `/mi-area`, `/mi-area/avisos` (11) | `GET /me/announcements` | `announcements`, `team_memberships`, `guardianships` | Ver los avisos privados que le corresponden |
| H36 Exportar mis datos | `/mi-area/perfil` (15) | `GET /me/export` | Las de la persona, sin contraseña ni tokens | Pedir la exportación o el borrado de sus datos |
| H37 Borrado de mis datos | `/mi-area/perfil` (15), `/gestion/usuarios` (16) | `POST /me/deletion-request`, `GET /admin/deletion-requests`, `POST /admin/deletion-requests/{id}/complete` | `deletion_requests`, `people`, `users`, `refresh_tokens`, `guardianships`, `announcements` | Pedir la exportación o el borrado; Atender una petición |

Las 28 operaciones nuevas del contrato tienen historia, y todas las filas de la fase 2 de la matriz tienen historia o tarea. «Asignar entrenadores a equipos» no necesita una propia: es añadir una pertenencia `COACH` a la plantilla, que existe desde H17, y H28 da ese permiso al coordinador.

### Hallazgos de la revisión

- **La foto de un jugador y el escudo por su entrenador** estaban en la matriz («Subir foto de un jugador o escudo de un equipo», ● para el entrenador) y en el contrato (`x-own-roles: COACH`), pero en ninguna historia. Se añade a H33 un criterio de aceptación, sin cambiar los puntos: el entrenador cambia la foto de un jugador de su equipo y el escudo de su equipo, y en otro equipo recibe 403. La foto solo se ve en la web pública si hay consentimiento de imagen, como desde la fase 1.
- **Pantallas sin boceto propio:** `/gestion/avisos` y las tutelas en la ficha de la persona siguen patrones ya dibujados (listado con filtros y formulario), como se dice en los wireframes.
- **Sin cambios en el contrato:** el resto de pantallas, rutas, tablas y filas encaja.

## Cierre de cada sprint

Demo y qué mejorar de cada sprint terminado, como en la fase 1. Las capturas de la demo van en `docs/assets/demos/`.

### Sprint 11: staging y emails

Terminado el 2026-12-07 con 11 de 11 puntos. Objetivo cumplido: `develop` se despliega sola en `staging` y la API ya sabe enviar emails sin que nadie real los reciba.

- **Demo:**
  - **`staging`:** tiene su propia instancia de TiDB (`club-staging`) y sus servicios en Render. Cada push a `develop` que cambia código migra la base, recarga los datos de ejemplo, despliega la API y la web y pasa el smoke. Hubo cinco despliegues seguidos en verde, todos en unos 8 minutos. La web lleva `noindex` y la franja «Entorno de pruebas».
  - **Emails:** la API los envía con plantillas en HTML y en texto. En local llegan a Mailpit; en `staging` van a Brevo en modo de pruebas, que comprueba el envío sin entregarlo; en `prod` se enviarán de verdad. Si un envío falla, la petición del usuario termina bien y solo queda un aviso en el log, sin el destinatario.
  - **Sesiones caducadas:** se borran cada noche y al arrancar la API. En local, el primer arranque borró 13.
  - **Rendimiento:** k6 con 5 usuarios contra `staging`, con la API caliente, da un p95 de 308 ms en la API y de 631 ms en las páginas, sin errores. Esa prueba encontró un fallo que venía de la fase 1 (#227): el SSR pedía los datos a su propia dirección pública y en Render salía a internet para volver a entrar.

  <img src="../assets/demos/sprint-11-staging-escritorio.png" width="640" alt="Demo del sprint 11: portada de staging con la franja «Entorno de pruebas»">
  <img src="../assets/demos/sprint-11-mailpit-escritorio.png" width="640" alt="Demo del sprint 11: email de prueba del club en Mailpit, en su versión HTML">

- **Qué mejorar:**
  - **Prueba de rendimiento desde el principio.** El fallo del SSR llevaba desde la fase 1 sin verse, porque en local la web se probaba siempre desde `localhost`, donde funcionaba. Una prueba contra el entorno desplegado (o desde un contenedor) lo habría encontrado antes. Desde ahora, k6 va en la checklist de cada release.
  - **SQL con los valores reales.** Al montar `staging` se ejecutó un SQL con `<prefijo>` y `…` sin sustituir, y una `DB_URL` pegada con algo delante. Hubo que cambiar contraseñas y repetir pasos. Los comandos se dan ya con los valores reales, y la guía avisa de los errores.
  - **Bases locales tras cambiar una migración aplicada.** El cambio de `V11` del #162 rompió el arranque en local días después (checksum distinto). Cuando se toca una migración ya aplicada, se hace `flyway:repair` también en `club_dev`, en el mismo momento.
  - **Tests en local antes del push.** El test nuevo del #227 configuraba Angular dos veces en un solo caso y falló en la CI. Además, el mismo commit se llevó tres documentos que se estaban editando a la vez desde la sesión de Claude. Se corrigió con un segundo commit. Desde ahora no se edita la carpeta mientras se ejecuta un bloque, y los tests del frontend se pasan antes de subir.
  - **Lo que salió bien:** las variables de Brevo se pusieron en Render antes del merge, y `staging` arrancó a la primera con los emails.

### Sprint 12: cuentas con roles

Terminado el 2026-12-07 con 12 de 12 puntos. Objetivo cumplido: cualquier rol entra con su cuenta, y el administrador invita a una persona que crea su contraseña.

- **Demo:**
  - **Entrar con la cuenta de cada rol (H27):** las cuentas tienen una persona y uno o más roles, y el token los lleva todos. Al entrar, los roles de gestión van al panel y solo ven en el menú sus secciones; el resto va a «Mi área». La cabecera de la web cambia «Entrar» por «Mi área» cuando hay sesión.
  - **Usuarios de demo (T18):** siete cuentas `<rol>@demo.loschicharros.test`, una por rol, en local y en `staging` (nunca en `prod`). Su contraseña sale de la variable `DEMO_PASSWORD`, así que no está en el repositorio.
  - **Invitar (H22):** en **Usuarios**, el administrador elige a una persona adulta, escribe su email y marca sus roles. La cuenta se crea sin contraseña y le llega un email con un enlace que dura 7 días. Los menores no pueden tener cuenta y el rol de tutor no se pone a mano. «Reenviar invitación» manda un enlace nuevo y anula el anterior. En `staging` se creó una cuenta y quedó como «Invitación pendiente» con su caducidad.
  - **Aceptar la invitación (H23):** el enlace abre «Crea tu contraseña», que quita el token de la barra de direcciones. Con la contraseña repetida (12 caracteres o más), la cuenta queda activa y la persona entra con la sesión iniciada. El mismo enlace ya no sirve: un enlace caducado, usado o anulado da siempre el mismo aviso, sin decir si la cuenta existe. Probado de punta a punta en local, del email de Mailpit a la sesión iniciada.

  <img src="../assets/demos/sprint-12-mi-area-escritorio.png" width="640" alt="Demo del sprint 12: «Mi área» con la sesión iniciada como el socio de demo">
  <img src="../assets/demos/sprint-12-usuarios-staging-escritorio.png" width="640" alt="Demo del sprint 12: pantalla «Usuarios» de staging con una invitación pendiente y su caducidad">
  <img src="../assets/demos/sprint-12-email-invitacion-escritorio.png" width="640" alt="Demo del sprint 12: email «Crea tu contraseña» en Mailpit, con el botón y la caducidad">
  <img src="../assets/demos/sprint-12-invitacion-escritorio.png" width="640" alt="Demo del sprint 12: página «Crea tu contraseña» con el error junto al campo">
  <img src="../assets/demos/sprint-12-invitacion-usada-escritorio.png" width="640" alt="Demo del sprint 12: aviso «Este enlace no sirve» al abrir un enlace ya usado">

- **Qué mejorar:**
  - **Variables de Render antes del merge.** `DEMO_PASSWORD` se creó después de desplegar, y la API no la leyó hasta un despliegue manual. En el sprint 11 se hizo bien con Brevo: las variables nuevas se crean antes de fusionar.
  - **Cambios en los Blueprints.** Al cambiar `render-staging.yaml` (H22), Render desplegó la API por su cuenta a la vez que el workflow, y el paso «Despliega la API» falló. Bastó con repetirlo. Ahora está en la guía: si cambia un `render*.yaml`, se espera ese fallo y se repite el job.
  - **La prueba manual antes del PR.** La prueba de punta a punta de H22 y H23 se hizo después de fusionar, y fue la que encontró el enlace con el puerto equivocado: `PUBLIC_URL` estaba en el `.env` local con el puerto del SSR compilado. No era un fallo del código, pero se habría visto antes. La comprobación en local va antes del bloque del PR.
  - **Capturas sin datos personales.** El repositorio es público y dos capturas de «Usuarios» enseñaban un email personal; hubo que recortarlas. Las capturas de la demo se hacen con las cuentas de demo.
  - **Lo que salió bien:** desde H22, los tests de integración del backend se pasan antes de subir (183 en verde con un MySQL local, sin esperar a la CI), y la CI pasó a la primera en los cuatro PR del sprint.

### Sprint 13: contraseñas, usuarios y perfil

Terminado el 2026-12-08 con 13 de 13 puntos. Objetivo cumplido: se puede recuperar la contraseña, el administrador gestiona las cuentas y sus roles, y cada uno mantiene sus datos.

- **Demo:**
  - **Recuperar la contraseña (H24):** el login tiene «¿Has olvidado tu contraseña?». La página responde siempre lo mismo, exista o no la cuenta, y a una cuenta activa le llega un enlace que dura 1 hora. Al poner la contraseña nueva se cierran todas sus sesiones y vuelve al login con el aviso «Contraseña cambiada».
  - **Aviso de intentos fallidos (H25):** el quinto fallo seguido, el que bloquea ese acceso 15 minutos, envía un email al titular con la hora (de Canarias) y un botón para cambiar la contraseña. No lleva la IP y llega como mucho uno cada 15 minutos aunque los intentos vengan de varios sitios. La respuesta del login no cambia.
  - **Gestionar cuentas (H26):** **Usuarios** busca por nombre o email sin distinguir tildes y filtra por rol. La ficha de cada cuenta (wireframe 17) cambia el email y los roles, reenvía la invitación y desactiva o activa la cuenta. Desactivarla cierra sus sesiones al momento, y un rol nuevo vale desde su siguiente entrada. El club no se puede quedar sin administrador activo, y el rol de tutor no se toca a mano. También quedó arreglado lo visto en `staging` en el sprint 12: los emails ya no se cortan a mitad de palabra y la insignia «Invitación pendiente» va en una línea.
  - **Mi perfil (H29):** «Mi área» tiene pestañas, y en «Perfil» cada uno ve su nombre y su email, cambia su teléfono y su consentimiento de imagen, y cambia la contraseña escribiendo la actual. Al cambiarla, las sesiones de los demás dispositivos se cierran y la de este sigue abierta. El teléfono (`V17`) también está en el panel de Personas y nunca sale en la web pública.
  - **Cómo se probó:** cada historia se probó de punta a punta en local antes de su PR, con las cuentas de demo, un buzón de pruebas y Chrome, y desde ahí salieron las capturas. Las de sesiones se hicieron con dos ventanas: el administrador desactiva al socio mientras este tiene la sesión abierta, y el socio cambia la contraseña en el móvil mientras sigue dentro en el portátil.

  <img src="../assets/demos/sprint-13-recuperar-escritorio.png" width="640" alt="Demo del sprint 13: página «Recuperar la contraseña» tras pedir el enlace">
  <img src="../assets/demos/sprint-13-email-recuperar-escritorio.png" width="640" alt="Demo del sprint 13: email con el enlace para poner una contraseña nueva">
  <img src="../assets/demos/sprint-13-login-cambiada-escritorio.png" width="640" alt="Demo del sprint 13: login con el aviso «Contraseña cambiada»">
  <img src="../assets/demos/sprint-13-email-intentos-escritorio.png" width="640" alt="Demo del sprint 13: email de aviso de intentos fallidos con la hora y el botón «Cambiar mi contraseña»">
  <img src="../assets/demos/sprint-13-usuarios-buscar-escritorio.png" width="640" alt="Demo del sprint 13: lista de usuarios buscando «herrera», con roles y una invitación pendiente">
  <img src="../assets/demos/sprint-13-usuario-ficha-escritorio.png" width="640" alt="Demo del sprint 13: ficha de una cuenta con el email repetido marcado, la invitación reenviada y «Desactivar cuenta»">
  <img src="../assets/demos/sprint-13-perfil-movil.png" width="320" alt="Demo del sprint 13: «Mi perfil» en el móvil con los datos guardados y el error de la contraseña actual">

- **Qué mejorar:**
  - **Revisar las cookies al diseñar.** El issue de H29 pedía conservar «la sesión de la cookie de esta petición», pero la cookie de refresco solo viaja a `/api/v1/auth` y no llega a `/api/v1/me/password`. Además, revocar las demás sesiones habría hecho que la detección de tokens reutilizados cerrase también la nueva. Se resolvió borrando todas las sesiones y abriendo una nueva para este navegador, con el mismo resultado para el usuario. Al diseñar algo que toca la sesión, se mira antes a qué rutas llega cada cookie.
  - **Un parámetro con un valor que no existe.** Hasta H26, `?role=CAPITAN` (o un id que no es un número) daba un 400 sin decir qué campo fallaba. Ahora vale para toda la API, pero salió por casualidad al escribir un criterio de aceptación: conviene probar los valores no válidos de cada filtro nuevo.
  - **El texto del login.** Sigue titulado «Panel de gestión · Acceso solo para el club», aunque desde H27 entra cualquier rol. Queda para H28, que cambia el panel por rol.
  - **Lo que salió bien:** las pruebas en local antes de cada PR encontraron dos fallos visuales que los tests no veían (un botón repetido en H24 y la ficha de H26 más ancha que la página), y la CI pasó a la primera en los cuatro PR. Las capturas ya no dependen de buscar a mano qué pantalla sacar: salen de la misma prueba.

### Sprint 14: panel por rol

Terminado el 2026-12-08 con 11 de 11 puntos. Objetivo cumplido: coordinación, comunicación y tesorería entran al panel y solo ven y tocan lo suyo, con un test por cada fila de la matriz.

- **Demo:**
  - **Panel según el rol (H28):** comunicación solo ve «Noticias», y crea, publica y retira noticias. Coordinación ve Equipos, Personas, Competiciones y Partidos, pero no la clasificación a mano, que sigue siendo del administrador. Tesorería llega al inicio del panel con el aviso de que sus cuotas y pagos llegarán más adelante. Quien escribe la ruta de una sección que no es suya ve «No tienes acceso a esta sección», con las suyas, sin cambiar de URL, y la API le responde 403. El login ya no dice «Panel de gestión · Acceso solo para el club», sino «Entrar», para cualquier cuenta.
  - **El permiso, antes que el cuerpo:** al escribir el test de H28 salió que comunicación, al crear un partido con un cuerpo incompleto, recibía 400 con los campos del partido en vez de 403, porque Spring valida el cuerpo antes de comprobar el `@PreAuthorize`. Ahora un interceptor comprueba el permiso antes de leer el cuerpo, en toda la API.
  - **Permisos desde el contrato (T19):** un test lee el contrato y, para cada una de las 53 operaciones con sesión que ya existen, llama sin sesión y con una cuenta de cada rol: 419 comprobaciones sin escribir ninguna a mano. Gracias al interceptor basta con un cuerpo vacío. Para comprobar que detecta errores, se abrieron a propósito las temporadas al coordinador y falló con «POST /seasons con COORDINATOR: esperaba 403 y llegó 400».

  <img src="../assets/demos/sprint-14-panel-comunicacion-escritorio.png" width="640" alt="Demo del sprint 14: panel de comunicación, solo con la sección «Noticias»">
  <img src="../assets/demos/sprint-14-panel-coordinacion-escritorio.png" width="640" alt="Demo del sprint 14: panel del coordinador en Competiciones, sin el enlace a la clasificación">
  <img src="../assets/demos/sprint-14-sin-acceso-escritorio.png" width="640" alt="Demo del sprint 14: «No tienes acceso a esta sección» al abrir la configuración como coordinador">

- **Qué mejorar:**
  - **Confirmar el alcance antes de empezar.** Se pidió «el cierre» cuando aún faltaba T19. Se preguntó antes de cerrar con 8 de 11 puntos, y el sprint terminó completo. Ante una petición que se salta trabajo pendiente, se confirma primero.
  - **El contrato, fiel al código.** `GET /news` está en el contrato como operación con sesión, pero es pública para las noticias publicadas; el test la trata como caso aparte. Las operaciones con un token opcional se marcarán así en el contrato cuando se toque esa ruta.
  - **Lo que salió bien:** un fallo encontrado por un test (la validación antes que el permiso) se arregló de raíz en vez de esquivarlo, y eso simplificó la tarea siguiente. La CI pasó a la primera en los dos PR.

### Sprint 15: tutelas y área del socio

Terminado el 2026-12-09 con 11 de 11 puntos. Objetivo cumplido: el tutor ve a sus menores, sus equipos y sus partidos.

- **Demo:**
  - **Tutelas (H31):** al editar un menor en Personas, la coordinación ve la tarjeta «Tutores».
    - Lista quién es su madre, padre o tutor legal y si tiene cuenta.
    - Deja quitar un tutor y añadir otro buscando entre los adultos con fecha de nacimiento.
    - El rol de tutor ya no se pone a mano: la cuenta lo gana con su primera tutela y lo pierde con la última, o si se borra su único menor. Una cuenta creada para alguien que ya es tutor nace con él.
    - En la demo, Eduardo García Linares (`tutor@demo`) es padre de Nerea (infantil) y de Atteneri (juvenil).
  - **Mi área (H30):** el inicio saluda por el nombre, con los roles encima.
    - Los próximos partidos de mis equipos y los de mis menores llevan «juega Nerea», con el equipo del club por su categoría y en negrita.
    - «Mis equipos» enseña la categoría y el dorsal.
    - La fecha lleva el mes («sáb 9 ene»), porque los partidos saltan de mes.
  - **Mis menores (H32):** la pestaña solo sale a quien es tutor. La ficha de cada menor enseña su edad, sus equipos con el dorsal, la posición y quién entrena, y deja cambiar el teléfono de contacto y el consentimiento de imagen. Al retirar el consentimiento, la foto deja de verse en la ficha pública del equipo en el momento.
  - **Solo lo suyo:** no basta con el rol. Un menor que no es tuyo da 404, también si existe, para no revelarlo. El test de la historia lo comprueba con un menor propio y uno ajeno; el del contrato sigue comprobando el rol (475 comprobaciones).

  <img src="../assets/demos/sprint-15-tutores-escritorio.png" width="640" alt="Demo del sprint 15: tarjeta «Tutores» de un menor en el panel de Personas, con un padre con cuenta y un tutor legal sin cuenta">
  <img src="../assets/demos/sprint-15-mi-area-tutor-movil.png" width="320" alt="Demo del sprint 15: inicio de «Mi área» del tutor en el móvil, con sus próximos partidos y sus equipos">
  <img src="../assets/demos/sprint-15-mi-menor-movil.png" width="320" alt="Demo del sprint 15: ficha de un menor en el móvil, con su equipo, el teléfono y el consentimiento retirado">

- **Qué mejorar:**
  - **El contrato también cambia con la pantalla.** Los wireframes 11 y 12 piden el dorsal, la posición y los entrenadores, y el contrato no los tenía. Se añadieron en el mismo PR (`MyTeam.shirtNumber` y `DependantTeam`). Al preparar cada historia, se cruza el wireframe con los esquemas del contrato antes de empezar.
  - **Probar con datos que se parezcan a los reales.** Los datos de demo no traen fotos, así que para ver que la foto desaparece hubo que poner una ilustración a mano y quitarla después. Si la release lo pide, se añadirán ilustraciones de demo.
  - **Lo que salió bien:** las tres historias encadenadas (las tutelas primero) se probaron cada una con las cuentas de demo de la anterior. La CI pasó a la primera en los tres PR.

### Sprint 16: entrenador y avisos

Terminado el 2026-12-09 con 13 de 13 puntos. Objetivo cumplido: el entrenador gestiona su plantilla y todos se comunican con avisos privados.

- **Demo:**
  - **Área de entrenador (H33):** el entrenador tiene la pestaña «Mis equipos» en «Mi área». La plantilla de cada equipo (wireframe 13) enseña:
    - los apellidos, la edad y la posición de cada uno;
    - a quién llamar: su teléfono o, si es menor, los de sus tutores, como enlace para llamar;
    - el dorsal, la posición y la foto, que se cambian en la propia fila. Un dorsal ocupado avisa debajo del campo de quién lo lleva.
    
    El escudo se cambia desde la cabecera. Las altas y bajas siguen siendo de la coordinación. En la demo, Raúl Cabrera (`entrenador@demo`) entrena el juvenil masculino, con tres menores que tienen tutores ficticios.
  - **Publicar avisos (H34):** «Avisos» en el panel para coordinación, comunicación, tesorería y administración, y una pestaña «Avisos» en la plantilla del entrenador.
    - «Para» solo ofrece lo que permite cada rol: el club, un equipo o una persona.
    - La firma es el área de quien publica desde el panel («Coordinación») o el nombre corto del entrenador («Raúl C.»).
    - «Publicados» tiene filtro, y desde ahí se borra con confirmación.
    - Tesorería, que hasta ahora no tenía sección, entra directamente a «Avisos».
  - **Leer mis avisos (H35):** pestaña «Avisos» en «Mi área» para todos, y los tres últimos en el inicio.
    - Cada cuenta ve los del club, los de sus equipos y los de los equipos de sus menores, y los dirigidos a ella o a sus menores.
    - Lo que llega por un menor lo dice («para Nerea G.»).
  - **Solo lo suyo:** el entrenador solo ve y cambia sus equipos y avisa a su gente. El buscador de destinatarios no da teléfonos ni fechas de nacimiento. Los tests de las historias lo comprueban con un equipo propio y uno ajeno; el del contrato llega a 517 comprobaciones.

  <img src="../assets/demos/sprint-16-entrenador-plantilla-movil.png" width="320" alt="Demo del sprint 16: plantilla del entrenador en el móvil, con dorsal, edad, posición y tutores de cada jugador">
  <img src="../assets/demos/sprint-16-entrenador-avisos-movil.png" width="320" alt="Demo del sprint 16: pestaña «Avisos» de la plantilla del entrenador, con el formulario y sus avisos publicados">
  <img src="../assets/demos/sprint-16-panel-avisos-escritorio.png" width="640" alt="Demo del sprint 16: «Avisos» en el panel de la coordinación, con el formulario y los publicados de todos con su firma">
  <img src="../assets/demos/sprint-16-mi-area-avisos-movil.png" width="320" alt="Demo del sprint 16: inicio de «Mi área» del tutor con los últimos avisos, uno de ellos para su hija">

- **Qué mejorar:**
  - **Mirar las capturas antes de dar el PR por bueno.** El usuario vio en las capturas que la plantilla y el filtro de avisos estaban mal alineados. Hizo falta un PR más (#262). Desde ahora, cada captura se revisa con ojo de usuario, no solo como prueba de que la pantalla carga.
  - **No tocar la carpeta del usuario mientras ejecuta un bloque.** El retoque se copió con el bloque del #261 en marcha, y su `git switch develop` falló. Antes de copiar se comprueba la rama actual y que no haya PR abiertos.
  - **Las ramas locales no se borraban.** Con la fusión automática, `--delete-branch` solo borra la rama de GitHub. Ahora el bloque del PR termina con `git branch -D`.
  - **Lo que salió bien:** las tres historias encadenadas se probaron con las cuentas de demo, y cada una se apoyó en la anterior (el permiso del entrenador de H33 sirvió para los avisos de H34). La CI pasó a la primera en los cuatro PR.

### Sprint 17: datos personales y E2E

Terminado el 2026-12-10 con 11 de 11 puntos. Objetivo cumplido: cada persona descarga sus datos y pide borrarlos, el administrador atiende las peticiones, y cada rol tiene su E2E. Con él terminan todas las historias y tareas de la fase 2; queda la release v0.2.0.

- **Demo:**
  - **Descargar mis datos (H36):** «Mi perfil» tiene una tarjeta nueva, «Mis datos personales» (wireframe 15). «Descargar mis datos (JSON)» baja `mis-datos.json` con:
    - la cuenta, sus roles y su persona;
    - las pertenencias propias y las de los menores, de **todas las temporadas**;
    - los menores y los avisos que le llegan.

    No lleva la contraseña, los tokens ni datos privados de otras personas.
  - **Pedir el borrado (H37):** desde la misma tarjeta, con confirmación. Después el perfil dice cuándo se pidió y la fecha límite del club, 30 días más tarde.
  - **Atender el borrado (H37):** en «Usuarios», un aviso cuenta las peticiones pendientes y la que más lleva (wireframe 16), en ámbar si pasa de 25 días. La fila de la cuenta lleva «Pidió el borrado». «Ver peticiones» lleva a una página con las pendientes o todas, los días que llevan y «Atender» con confirmación. Al atenderla:
    - la persona pasa a ser «Persona eliminada», sin apellidos, fecha, teléfono ni foto;
    - la cuenta queda desactivada, con un email que no sirve y sin roles ni sesiones;
    - se borran sus tutelas y los avisos dirigidos a ella, y en los que firmó con su nombre la firma pasa a «Persona eliminada»;
    - las plantillas y los resultados se quedan.

    La cuenta del único administrador activo no se puede atender.
  - **E2E por rol (T21):** socio, tutor, entrenador, coordinación, comunicación y administrador entran con su cuenta de demo y llegan a su área. Ven solo sus secciones y, al escribir la ruta de otro rol, ven que no tienen acceso. Otro E2E recorre la invitación de punta a punta y lee el email en Mailpit. El job `e2e` de la release levanta Mailpit.

  <img src="../assets/demos/sprint-17-descargar-datos-movil.png" width="320" alt="Demo del sprint 17: tarjeta «Mis datos personales» del perfil en el móvil, con «Descargar mis datos (JSON)»">
  <img src="../assets/demos/sprint-17-pedir-borrado-movil.png" width="320" alt="Demo del sprint 17: confirmación de «Pedir el borrado de mis datos» en el perfil del socio">
  <img src="../assets/demos/sprint-17-aviso-peticiones-escritorio.png" width="640" alt="Demo del sprint 17: lista de usuarios con el aviso de dos peticiones de borrado, una de 27 días en ámbar, y una cuenta ya anonimizada">
  <img src="../assets/demos/sprint-17-peticiones-borrado-escritorio.png" width="640" alt="Demo del sprint 17: página de peticiones de borrado con los días que lleva cada una y la confirmación de «Atender»">

- **Qué mejorar:**
  - **Los E2E solo corrían en la release, y llevaban rotos desde el sprint 12.** En una base nueva, la semilla de demo (#240) crea un administrador antes que `AdminBootstrap`, que ya no crea el de `ADMIN_EMAIL`. Además, H28 cambió el título del login. Lo descubrió T21 al ejecutarlos en local; se arreglaron en el #268, y los E2E entran ahora con el administrador de demo. Desde ahora, Claude ejecuta los E2E en su entorno cuando una historia toca el login, los roles o las semillas, aunque el job `e2e` solo corra hacia `main`.
  - **Los cuerpos de los issues salieron con otro formato.** La sesión empezó sin contexto y los escribió con encabezados distintos a los de siempre; hubo que rehacerlos. Antes de escribirlos, se mira un issue anterior del mismo tipo (#199 para historias, #218 para tareas).
  - **Maven Central devolvió un 429 por segunda vez** (en el #267, antes en el #252). Se relanzó el job a mano. Queda un issue de deuda técnica, #271, para que la CI reintente las descargas.
  - **Lo que salió bien:**
    - Cruzar los bocetos con el contrato al empezar el sprint destapó cuatro huecos antes de escribir código: las pertenencias de otras temporadas, la fecha de la petición en el perfil y qué pasa con tutelas y avisos. El usuario los decidió en una sola pregunta.
    - Las capturas se revisaron antes de cada PR, y tres retoques de diseño de H37 salieron en el mismo PR.
    - La CI pasó en todos los PR; el único rojo fue el 429.

## Decisiones

- **Sprints numerados desde el 11**, siguiendo la fase 1, para que el tablero y los cierres no repitan nombres.
- **Velocidad de 13** heredada de la fase 1, sin recalibrar: las historias de la fase 2 se estimaron con la misma escala.
- **Release v0.1.1 antes de empezar**, para que la fase 2 parta de `main` y `develop` alineados y quitar la variable temporal de Render.
- **`staging` en el primer sprint**, en lugar de al final como `prod` en la fase 1: desde aquí la demo de cada sprint se hace en `staging`.
- **Los tests de seguridad se generan del contrato** (T19) en lugar de escribirse a mano ruta por ruta, porque el contrato ya dice los roles de cada operación.
- **Velocidad tras el sprint 11** (2026-12-07): sigue en 13. El sprint terminó todo lo planificado (11 puntos), y uno completo no baja la velocidad.
- **Velocidad tras el sprint 12** (2026-12-07): sigue en 13. El sprint terminó todo lo planificado (12 puntos).
- **Velocidad tras el sprint 13** (2026-12-08): sigue en 13. El sprint terminó todo lo planificado (13 puntos).
- **Velocidad tras el sprint 14** (2026-12-08): sigue en 13. El sprint terminó todo lo planificado (11 puntos).
- **Velocidad tras el sprint 15** (2026-12-09): sigue en 13. El sprint terminó todo lo planificado (11 puntos).
- **Velocidad tras el sprint 16** (2026-12-09): sigue en 13. El sprint terminó todo lo planificado (13 puntos).
- **El permiso se comprueba antes que el cuerpo** (2026-12-08, H28): un interceptor adelanta el `@PreAuthorize` para que una cuenta sin permiso reciba siempre 403 y no los errores de validación. Por eso los tests de permisos (T19) mandan un cuerpo vacío.
- **El rol de tutor sale de las tutelas** (2026-12-09, H31): nadie lo pone a mano. Se gana con la primera tutela y se pierde con la última, y solo cuentan los menores sin borrar.
- **Lo ajeno da 404 si su existencia es privada** (2026-12-09, H32; afinada en H33): en las rutas de «solo lo mío», un registro privado que no es tuyo, como un menor, responde igual que uno que no existe. Lo que ya es público, como un equipo, da 403: decir que existe no revela nada.
- **El permiso del entrenador se comprueba en el servicio** (2026-12-09, H33): el rol deja pasar y `Coaching` comprueba que entrena ese equipo en la temporada activa, porque el interceptor de H28 se ejecuta antes de tener los parámetros.
- **Los avisos guardan su firma** (2026-12-09, H34): el área del panel o el nombre corto del entrenador, en la columna `author_name`, para que no cambie si cambian los roles de la cuenta.
- **Velocidad tras el sprint 17** (2026-12-10): sigue en 13. El sprint terminó todo lo planificado (11 puntos).
- **La exportación lleva todas las temporadas** (2026-12-10, H36): el derecho de acceso es a todo lo que se guarda, no solo a la temporada activa. Por eso hay un esquema propio, `ExportedMembership`, con la temporada.
- **Qué borra una petición de borrado** (2026-12-10, H37): la persona se anonimiza, pero su fila se queda, para que los resultados y las plantillas pasadas sigan intactos. Se borran sus tutelas (los menores se quedan) y los avisos dirigidos a ella, y en los que firmó con su nombre la firma pasa a «Persona eliminada». La cuenta del único administrador activo no se puede atender. El perfil sabe si hay una petición pendiente por `MeResponse.deletionRequestedAt`.
- **Los E2E entran con las cuentas de demo** (2026-12-10, T21), también el administrador, porque son las que siempre existen en una base nueva con el perfil `dev`.
- **Release v0.2.0 al cerrar el sprint 17**, con k6 contra `staging` y los E2E por rol en verde; cumple el criterio de salida de la fase 2.
