# Plan de sprints de la fase 3

Última revisión: 2026-12-12.

Cómo se reparte el trabajo de la fase 3 (funciones de equipo) en sprints de dos semanas, sin fechas. Es el entregable del paso 12 de la planificación de la fase 3. Las historias están en [historias de la fase 3](../02-requisitos/historias-fase-3.md); las tareas técnicas, que no son historias, se describen [más abajo](#tareas-técnicas) y se crean como issues con la plantilla de tarea técnica. La numeración de los sprints sigue la de la [fase 2](sprints-fase-2.md).

## Capacidad

- Misma dedicación y **misma velocidad: 13 puntos por sprint** como máximo (los sprints 11 a 17 terminaron completos con 11 a 13 puntos). Si un sprint no termina sus puntos, el siguiente lleva menos.
- Total de la fase: 15 historias (56 puntos) y 3 tareas técnicas (6 puntos), **62 puntos en 6 sprints**, del 18 al 23.
- El sprint 18 lleva menos puntos porque H39 cambia el corazón de la clasificación y el contrato de los tests; el 23 es corto a propósito, como el 10, para la release v0.3.0 y sus arreglos.

## Sprints

| Sprint | Objetivo | Trabajo | Puntos |
| --- | --- | --- | --- |
| Sprint 18 | **Clasificación automática.** La tabla se calcula sola a partir de los resultados que ya hay, con su racha, y nadie la edita a mano. | #271 Reintentos de Maven Central en la CI (1)<br>#282 H39 Clasificación automática (8)<br>#295 H52 Racha del equipo (2) | 11 |
| Sprint 19 | **Resultado set a set.** El entrenador introduce los puntos de cada set, la coordinación registra incomparecencias y partidos entre rivales, y el administrador ve el historial. | #281 H38 Introducir el resultado set a set (5)<br>#285 H42 Resultado de un partido entre rivales (2)<br>#284 H41 Registrar una incomparecencia (3)<br>#286 H43 Consultar el historial de cambios (3) | 13 |
| Sprint 20 | **Corregir y convocar.** La coordinación corrige resultados con rastro, y el entrenador convoca y los jugadores o sus tutores responden. | #283 H40 Corregir un resultado con historial de cambios (5)<br>#287 H44 Convocar a un partido (5)<br>#288 H45 Responder a una convocatoria (3) | 13 |
| Sprint 21 | **Respuestas y horario.** El entrenador sigue las respuestas y fija el horario semanal, con sus cambios sueltos. | #289 H46 Seguir las respuestas de una convocatoria (3)<br>#290 H47 Horario semanal de entrenamientos (5)<br>#291 H48 Mover, cancelar o añadir un entrenamiento suelto (3) | 11 |
| Sprint 22 | **Pase de lista y asistencia.** Se pasa lista en el pabellón y cada uno ve la asistencia que le toca. | #292 H49 Pasar lista en un entrenamiento (3)<br>#293 H50 Estadísticas de asistencia del equipo (3)<br>#294 H51 Mis convocatorias, entrenamientos y asistencia (3) | 9 |
| Sprint 23 | **Datos personales, E2E y release v0.3.0.** La exportación y el borrado incluyen lo nuevo, los E2E comprueban el criterio de salida y la fase sale a `prod`; el margen es para los arreglos de la release. | #309 T22 Convocatorias y asistencia en la exportación y el borrado de datos (2)<br>#310 T23 E2E de la fase 3 con Playwright (3) | 5 |

El orden sigue las dependencias:

- **Primero la clasificación** (sprint 18): H39 se calcula con los resultados que ya existen (el marcador de sets de la fase 1), así que el criterio de salida de la fase («al introducir un resultado, la clasificación pública cambia sola») se cumple desde el primer sprint, y la racha (H52) sale del mismo cálculo. #271 va aquí para que el resto de la fase no pierda tiempo con los 429 de Maven Central.
- **Después los resultados** (sprints 19 y 20): H38 trae los sets y el historial de cambios; con ellos, la incomparecencia (H41), los partidos entre rivales (H42), la consulta del historial (H43) y la corrección (H40).
- **Luego las convocatorias** (sprints 20 y 21): convocar (H44) antes que responder (H45) y que seguir las respuestas (H46).
- **Por último los entrenamientos** (sprints 21 y 22): el horario (H47) genera las sesiones que se mueven (H48) y en las que se pasa lista (H49); con la lista pasada salen las estadísticas (H50) y la asistencia de cada uno (H51).
- **El cierre** (sprint 23): la exportación y el borrado necesitan ya todas las tablas nuevas, y los E2E todas las pantallas.

## Cómo se lleva en GitHub

- Cada historia y tarea técnica es un issue del milestone «Fase 3: Funciones de equipo».
- En el tablero se añaden las opciones «Sprint 18» a «Sprint 23» al campo **Sprint**.
- Al empezar un sprint, al cerrarlo y si dos sprints seguidos no cumplen su objetivo, lo mismo que en la [fase 1](sprints-fase-1.md#cómo-se-lleva-en-github). Al empezar cada sprint se cruzan los bocetos con el contrato antes de escribir el «Cómo» de los issues (aprendido en el sprint 17).
- La demo de cada sprint se hace en `staging` con los usuarios de demo; `prod` solo recibe la release v0.3.0.
- **El contrato de la fase 3 entra en los tests con H39:** `OpenApiIT` y `ContractRolesIT` pasan de `openapi-fase-2.yaml` a `openapi-fase-3.yaml` en el mismo PR que retira `PUT /competitions/{id}/standings`, porque antes de ese cambio el código y el contrato nuevo no coinciden. `ContractRolesIT` ya solo prueba las operaciones que existen, así que cada historia suma las suyas.

## Tareas técnicas

| Id | Tarea | Puntos | Sprint |
| --- | --- | --- | --- |
| T22 | #309 Convocatorias y asistencia en la exportación y el borrado de datos | 2 | Sprint 23 |
| T23 | #310 E2E de la fase 3 con Playwright | 3 | Sprint 23 |
| — | #271 Reintentos de Maven Central en la CI (creada en el cierre del sprint 17) | 1 | Sprint 18 |

Las semillas de `dev` y `staging` no son una tarea aparte: cada historia que crea una tabla añade su semilla a `scripts/datos-ejemplo/semillas.mjs` (sets de los partidos del club ya jugados con H38, convocatorias con H44, horarios y sesiones con H47, asistencia con H49), como en las fases anteriores.

<!-- tarea T22 -->
### T22. Convocatorias y asistencia en la exportación y el borrado de datos

**Qué hay que hacer.** La exportación de mis datos (`GET /me/export`, H36) añade `callUps` y `attendance`, míos y de mis menores, como dice el contrato de la fase 3. Atender una petición de borrado (H37) deja las convocatorias y la asistencia de la persona anonimizadas, porque siguen contando en las estadísticas de su equipo, y borra sus motivos de ausencia (`absence_reason`) y sus comentarios de convocatoria (`comment`), que son texto libre. En `audit_log`, quien cambió un resultado pasa a mostrarse como «Persona eliminada». Lo decidió el [diccionario de la fase 3](../04-datos/diccionario-fase-3.md#datos-personales-y-borrado).

**Por qué.** RNF-20 y RNF-49: lo nuevo de la fase 3 también son datos personales, y la exportación tiene que tenerlo todo y el borrado no dejar texto libre de la persona.

**Cuándo está terminada.**

- [ ] `MyDataExportIT` comprueba que el fichero trae las convocatorias y la asistencia propias y de los menores, y ninguna de otras personas
- [ ] `DeletionRequestIT` comprueba que, tras atender la petición, no quedan ni motivos ni comentarios de la persona y que las estadísticas del equipo no cambian
<!-- fin -->

<!-- tarea T23 -->
### T23. E2E de la fase 3 con Playwright

**Qué hay que hacer.** E2E nuevos en `frontend/e2e/` con los usuarios de demo: el entrenador introduce un resultado set a set y la clasificación pública cambia; la coordinación lo corrige y el administrador lo ve en el historial; el entrenador convoca y el tutor responde por su menor; el entrenador pasa lista en un entrenamiento. Corren en el job `e2e` de los PR hacia `main`, como los de la fase 2.

**Por qué.** Es el criterio de salida de la fase 3 (la clasificación cambia sola al introducir un resultado), más los dos flujos nuevos que cruzan roles: la convocatoria y el pase de lista.

**Cuándo está terminada.**

- [ ] Los E2E del resultado con la clasificación, de la corrección con el historial, de la convocatoria con la respuesta y del pase de lista, en verde en la CI
- [ ] Los E2E dejan los datos de demo como estaban (o trabajan sobre datos que crean ellos mismos)
<!-- fin -->

## Revisión completa

Cada historia con su pantalla, sus rutas de la API, sus tablas y su fila en la [matriz](../02-requisitos/matriz-permisos.md). Pantallas en los [wireframes](../02-requisitos/wireframes.md#fase-3-resultados-convocatorias-y-entrenamientos) (número del boceto), rutas en el [contrato](../05-api/openapi-fase-3.yaml) y tablas en el [diccionario](../04-datos/diccionario-fase-3.md).

| Historia | Pantalla | API (`/api/v1`) | Tablas | Matriz |
| --- | --- | --- | --- | --- |
| H38 Resultado set a set | `/mi-area/equipos/{id}` (19), `/gestion/partidos` (21) | `PUT /matches/{id}/result` | `match_sets`, `matches`, `audit_log`, `standings` | Introducir el resultado set a set |
| H39 Clasificación automática | `/clasificacion/{id}` (20), clasificación del panel en solo lectura | `GET /competitions/{id}/standings`; se retira `PUT` | `standings`, `matches`, `match_sets` | Ver… clasificación; se retira «Editar la clasificación a mano» |
| H40 Corregir con historial | `/gestion/partidos` (21) | `PUT /matches/{id}/result`, `PATCH /matches/{id}` | `match_sets`, `matches`, `audit_log`, `standings` | Corregir un resultado ya finalizado |
| H41 Incomparecencia | `/gestion/partidos` (21) | `POST /matches/{id}/forfeit` | `matches`, `match_sets`, `audit_log`, `standings`, `competitions` | Registrar una incomparecencia |
| H42 Partido entre rivales | `/gestion/partidos` (21) | `PUT /matches/{id}/result` (solo marcador) | `matches`, `audit_log`, `standings` | Introducir resultados de partidos entre rivales; marcador de sets |
| H43 Historial de cambios | `/gestion/configuracion`, pestaña Historial (22) | `GET /admin/audit-log` | `audit_log`, `users`, `people` | Consultar el historial de cambios |
| H44 Convocar | `/mi-area/equipos/{id}` (23), `/gestion/partidos` | `GET /matches/{id}/call-ups/candidates`, `PUT /matches/{id}/call-ups` | `call_ups`, `team_memberships` | Convocar jugadores; Convocar a jugadores de otros equipos del club |
| H45 Responder | `/mi-area/convocatorias` (25) | `GET /me/call-ups`, `PUT /call-ups/{id}` | `call_ups`, `guardianships` | Responder a una convocatoria o cambiar la respuesta |
| H46 Seguir las respuestas | `/mi-area/equipos/{id}` (24) | `GET /matches/{id}/call-ups` | `call_ups`, `people`, `guardianships` | Ver las respuestas; Ver los datos de contacto de un jugador de otro equipo |
| H47 Horario semanal | `/mi-area/equipos/{id}`, Entrenamientos (26) | `GET`, `POST /teams/{id}/training-schedules`, `PUT`, `DELETE /training-schedules/{id}`, `GET /teams/{id}/trainings` | `training_schedules`, `training_sessions` | Gestionar el horario semanal de entrenamientos |
| H48 Entrenamiento suelto | `/mi-area/equipos/{id}`, Entrenamientos (26) | `POST /teams/{id}/trainings`, `PATCH /trainings/{id}` | `training_sessions` | Mover o cancelar un entrenamiento suelto |
| H49 Pasar lista | Pase de lista (27) | `GET`, `PUT /trainings/{id}/attendance` | `attendances`, `training_sessions`, `team_memberships` | Pasar lista en un entrenamiento |
| H50 Asistencia del equipo | `/mi-area/equipos/{id}`, Asistencia (28) | `GET /teams/{id}/stats` | `attendances`, `training_sessions`, `call_ups` | Ver estadísticas de asistencia del equipo y de cada jugador |
| H51 Mi área | `/mi-area/convocatorias` (25) | `GET /me/call-ups`, `GET /me/trainings`, `GET /me/attendance` | `call_ups`, `training_sessions`, `attendances`, `guardianships` | Ver su propia asistencia y convocatorias; Ver los próximos entrenamientos de sus equipos o los de sus menores |
| H52 Racha | `/clasificacion/{id}` (20), `/equipos/{id}` | `GET /competitions/{id}/standings`, `GET /teams/{id}` | `standings` | Ver la racha de un equipo |

Las 20 operaciones nuevas del contrato tienen historia, y todas las filas de la fase 3 de la matriz tienen historia o tarea, salvo «Exportar listados de asistencia», que es de la fase 4.

### Hallazgos de la revisión

- **Orden de las migraciones:** el diccionario ponía los sets y el historial antes que las columnas de la clasificación, pero el plan empieza por la clasificación (sprint 18) y el historial llega con el primer resultado set a set (H38), no con la corrección (H40). Se reordena en el diccionario: `V21` clasificación, `V22` sets e incomparecencia, `V23` historial.
- **El contrato de la fase 3 en los tests** no tiene tarea propia: va en el PR de H39, el primero que cambia una ruta, porque cambiar el contrato antes rompería `OpenApiIT` (ver «Cómo se lleva en GitHub»).
- **La incomparecencia en el cálculo:** H39 calcula con los partidos `FINISHED`; los `FORFEITED` y su sanción los añade H41, que es quien trae `forfeited_team_id`. El criterio de H39 sobre incomparecencias se comprueba en H41.
- **Pantallas sin boceto propio:** la convocatoria y los entrenamientos desde el panel (coordinación y administración) reutilizan los componentes del área del entrenador, y la racha de `/equipos/{id}` es la misma de la clasificación, como dicen los wireframes.
- **Sin cambios en el contrato:** el resto de pantallas, rutas, tablas y filas encaja.

## Cierre de cada sprint

Demo y qué mejorar de cada sprint terminado, como en las fases anteriores. Las capturas de la demo van en `docs/assets/demos/`.
