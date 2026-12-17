# Plan de sprints de la fase 3

Última revisión: 2026-12-16.

Cómo se reparte el trabajo de la fase 3 (funciones de equipo) en sprints de dos semanas, sin fechas. Es el entregable del paso 12 de la planificación de la fase 3. Las historias están en [historias de la fase 3](../02-requisitos/historias-fase-3.md); las tareas técnicas, que no son historias, se describen [más abajo](#tareas-técnicas) y se crean como issues con la plantilla de tarea técnica. La numeración de los sprints sigue la de la [fase 2](sprints-fase-2.md).

## Capacidad

- Misma dedicación y **misma velocidad: 13 puntos por sprint** como máximo (los sprints 11 a 17 terminaron completos con 11 a 13 puntos). Si un sprint no termina sus puntos, el siguiente lleva menos.
- Total de la fase: 15 historias (55 puntos) y 3 tareas técnicas (6 puntos), **61 puntos en 6 sprints**, del 18 al 23 (H46 bajó de 3 a 2 al empezar el sprint 21).
- El sprint 18 lleva menos puntos porque H39 cambia el corazón de la clasificación y el contrato de los tests; el 23 es corto a propósito, como el 10, para la release v0.3.0 y sus arreglos.

## Sprints

| Sprint | Objetivo | Trabajo | Puntos |
| --- | --- | --- | --- |
| Sprint 18 | **Clasificación automática.** La tabla se calcula sola a partir de los resultados que ya hay, con su racha, y nadie la edita a mano. | #271 Reintentos de Maven Central en la CI (1)<br>#282 H39 Clasificación automática (8)<br>#295 H52 Racha del equipo (2) | 11 |
| Sprint 19 | **Resultado set a set.** El entrenador introduce los puntos de cada set, la coordinación registra incomparecencias y partidos entre rivales, y el administrador ve el historial. | #281 H38 Introducir el resultado set a set (5)<br>#285 H42 Resultado de un partido entre rivales (2)<br>#284 H41 Registrar una incomparecencia (3)<br>#286 H43 Consultar el historial de cambios (3) | 13 |
| Sprint 20 | **Corregir y convocar.** La coordinación corrige resultados con rastro, y el entrenador convoca y los jugadores o sus tutores responden. | #283 H40 Corregir un resultado con historial de cambios (5)<br>#287 H44 Convocar a un partido (5)<br>#288 H45 Responder a una convocatoria (3) | 13 |
| Sprint 21 | **Respuestas y horario.** El entrenador sigue las respuestas y fija el horario semanal, con sus cambios sueltos. | #289 H46 Seguir las respuestas de una convocatoria (2)<br>#290 H47 Horario semanal de entrenamientos (5)<br>#291 H48 Mover, cancelar o añadir un entrenamiento suelto (3) | 10 |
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
| H41 Incomparecencia | `/gestion/partidos` (21), portada y calendario | `POST /matches/{id}/forfeit`; `GET /matches` con varios `status` | `matches`, `match_sets`, `audit_log`, `standings`, `competitions` | Registrar una incomparecencia |
| H42 Partido entre rivales | `/gestion/partidos` (21) | `PUT /matches/{id}/result` (solo marcador) | `matches`, `audit_log`, `standings` | Introducir resultados de partidos entre rivales; marcador de sets |
| H43 Historial de cambios | `/gestion/configuracion/historial` (22), «Ver historial» en `/gestion/partidos` | `GET /admin/audit-log` (con `action`) | `audit_log`, `matches`, `users`, `people` | Consultar el historial de cambios |
| H44 Convocar | `/mi-area/equipos/{id}` (23), `/gestion/partidos` | `GET /matches/{id}/call-ups/candidates`, `PUT /matches/{id}/call-ups`, `GET /matches/{id}/call-ups` (adelantado de H46) | `call_ups`, `team_memberships` | Convocar jugadores; Convocar a jugadores de otros equipos del club |
| H45 Responder | `/mi-area/convocatorias` (25) | `GET /me/call-ups`, `PUT /call-ups/{id}` | `call_ups`, `guardianships` | Responder a una convocatoria o cambiar la respuesta |
| H46 Seguir las respuestas | `/mi-area/equipos/{id}` (24) | `GET /matches/{id}/call-ups` (ya existe desde H44) | `call_ups`, `people`, `guardianships` | Ver las respuestas; Ver los datos de contacto de un jugador de otro equipo |
| H47 Horario semanal | `/mi-area/equipos/{id}`, Entrenamientos (26) | `GET`, `POST /teams/{id}/training-schedules`, `PUT`, `DELETE /training-schedules/{id}`, `GET /teams/{id}/trainings` | `training_schedules`, `training_sessions` | Gestionar el horario semanal de entrenamientos |
| H48 Entrenamiento suelto | `/mi-area/equipos/{id}`, Entrenamientos (26) | `POST /teams/{id}/trainings`, `PATCH /trainings/{id}` | `training_sessions` | Mover o cancelar un entrenamiento suelto |
| H49 Pasar lista | Pase de lista (27) | `GET`, `PUT /trainings/{id}/attendance` | `attendances`, `training_sessions`, `team_memberships` | Pasar lista en un entrenamiento |
| H50 Asistencia del equipo | `/mi-area/equipos/{id}`, Asistencia (28) | `GET /teams/{id}/stats` | `attendances`, `training_sessions`, `call_ups` | Ver estadísticas de asistencia del equipo y de cada jugador |
| H51 Mi área | `/mi-area/convocatorias` (25) | `GET /me/call-ups`, `GET /me/trainings`, `GET /me/attendance` | `call_ups`, `training_sessions`, `attendances`, `guardianships` | Ver su propia asistencia y convocatorias; Ver los próximos entrenamientos de sus equipos o los de sus menores |
| H52 Racha | `/clasificacion/{id}` (20), `/equipos/{id}` | `GET /competitions/{id}/standings`, `GET /teams/{id}` | `standings`, `matches` | Ver la racha de un equipo |

Las 20 operaciones nuevas del contrato tienen historia, y todas las filas de la fase 3 de la matriz tienen historia o tarea, salvo «Exportar listados de asistencia», que es de la fase 4.

### Hallazgos de la revisión

- **Orden de las migraciones:** el diccionario ponía los sets y el historial antes que las columnas de la clasificación, pero el plan empieza por la clasificación (sprint 18) y el historial llega con el primer resultado set a set (H38), no con la corrección (H40). Se reordena en el diccionario: `V21` clasificación, `V22` sets e incomparecencia, `V23` historial.
- **El contrato de la fase 3 en los tests** no tiene tarea propia: va en el PR de H39, el primero que cambia una ruta, porque cambiar el contrato antes rompería `OpenApiIT` (ver «Cómo se lleva en GitHub»).
- **La incomparecencia en el cálculo:** H39 calcula con los partidos `FINISHED`; los `FORFEITED` y su sanción los añade H41, que es quien trae `forfeited_team_id`. El criterio de H39 sobre incomparecencias se comprueba en H41.
- **Pantallas sin boceto propio:** la convocatoria y los entrenamientos desde el panel (coordinación y administración) reutilizan los componentes del área del entrenador, y la racha de `/equipos/{id}` es la misma de la clasificación, como dicen los wireframes.
- **Sin cambios en el contrato:** el resto de pantallas, rutas, tablas y filas encaja.

## Cierre de cada sprint

Demo y qué mejorar de cada sprint terminado, como en las fases anteriores. Las capturas de la demo van en `docs/assets/demos/`.

### Sprint 18: clasificación automática

Terminado el 2026-12-13 con 11 de 11 puntos. Objetivo cumplido: la clasificación se calcula sola con los resultados, con la racha de cada equipo, y nadie la edita a mano. Con él se cumple ya el criterio de salida de la fase: al introducir un resultado, la clasificación pública cambia sola.

- **Demo** (en `staging`, con los datos de ejemplo):
  - **Clasificación automática (H39):** `/clasificacion/{id}` sale de los partidos jugados y se recalcula en la misma operación que crea, cambia, aplaza o borra un partido, y también al arrancar la API.
    - Ordena por puntos, partidos ganados, cociente de sets, cociente de puntos y, si siguen empatados, los dos cocientes solo entre ellos.
    - Si aún empatan, comparten puesto y la tabla lo avisa.
    - En el móvil salen Pts, PJ, PG y la racha; al tocar un equipo se despliegan sus sets y sus perdidos.
  - **Panel en solo lectura (H39):** la clasificación de `/gestion/competiciones/{id}/clasificacion` ya no se edita: explica que se cambia corrigiendo el resultado en Partidos. Como no edita nada, la ve también la coordinación.
  - **Racha (H52):** cada equipo lleva sus 5 últimos partidos, el más reciente primero, en cuadros G (verde) y P (rojo) con la letra siempre visible.
    - En la clasificación cuenta solo esa competición.
    - En `/equipos/{id}` cuentan todas las competiciones del equipo.
    - Si el equipo aún no ha jugado, no sale nada.
  - **Descargas de Maven en la CI (#271):** la CI reintenta las descargas hasta 6 veces, con 15 segundos entre intentos, y la caché la guarda el job que baja todo lo que usa `verify`. En el PR #314 `backend-test` no bajó nada de Maven Central.

  <img src="../assets/demos/sprint-18-clasificacion-escritorio.png" width="640" alt="Demo del sprint 18: clasificación de la Liga Insular Cadete femenina en escritorio, con la columna Racha">
  <img src="../assets/demos/sprint-18-clasificacion-movil.png" width="320" alt="Demo del sprint 18: la misma clasificación en el móvil, con la racha y Los Chicharros desplegado con sus sets y perdidos">
  <img src="../assets/demos/sprint-18-panel-clasificacion-escritorio.png" width="640" alt="Demo del sprint 18: clasificación del panel en solo lectura, vista por la coordinación">
  <img src="../assets/demos/sprint-18-racha-equipo-movil.png" width="320" alt="Demo del sprint 18: página del equipo Cadete femenina en el móvil, con su racha en la cabecera">

- **Qué mejorar:**
  - **La V21 falló en TiDB y solo se vio al desplegar en `staging`.** Un `ALTER TABLE` con un `AFTER` que nombra una columna añadida en el mismo `ALTER` funciona en MySQL, que usan los tests y la CI, pero TiDB lo rechaza. Flyway dejó la migración marcada como fallida y hubo que hacer `flyway:repair` en `club_staging` antes del arreglo (#315). La regla está ya en el ADR-005 y en las reglas técnicas: una columna por `ALTER`. Antes de cada PR con migraciones, se repasan las diferencias de TiDB.
  - **Se borraron sin querer las opciones del campo Sprint del tablero** al ir a añadir «Sprint 18», y GitHub vació el sprint de todos los issues. Se recreó el campo con un script y se volvieron a asignar todos (también 20 issues que no estaban en los planes). Nunca se borran opciones de ese campo.
  - **Los bloques copiados desde la consola fallaban** porque se colaban los `PS C:\...>` y la salida. Desde este sprint, cada bloque es un `.ps1` en `.git/sprint18/` que se ejecuta con un solo comando.
  - **Render se colgó una vez al arrancar la API** (#316): no pasó de las primeras líneas del log y el despliegue acabó en `update_failed` a los 18 minutos. Relanzar el despliegue bastó; no era un fallo del código.
  - **Lo que salió bien:**
    - Las 68 filas de las 10 clasificaciones calculadas coinciden con `standings.csv`, y las 68 rachas con las sacadas a mano de `matches.csv`.
    - La CI pasó a la primera en los cuatro PR y no volvió el 429 de Maven Central.
    - Las capturas se revisaron antes de cada PR: la racha no cabía en el móvil y se arregló antes de subirla.

### Sprint 19: resultado set a set

Terminado el 2026-12-13 con 13 de 13 puntos. Objetivo cumplido: el entrenador introduce los puntos de cada set, la coordinación registra incomparecencias y partidos entre rivales, y el administrador ve el historial de cambios.

- **Demo** (en local con los datos de ejemplo y las cuentas de demo; las cuatro historias también están en `staging`):
  - **Resultado set a set (H38):** en «Mis equipos › Partidos», el entrenador tiene los partidos que esperan resultado y los introduce set a set.
    - El formulario va diciendo el marcador y marca en rojo el set imposible («Un set se gana con 2 puntos de ventaja.»), igual que la API.
    - Al guardar, el partido queda finalizado, la clasificación se recalcula con los puntos de juego y el historial lo anota, todo en la misma operación.
    - La coordinación lo hace también desde `/gestion/partidos`. Un partido que ya tiene resultado no se corrige hasta H40.
  - **Partidos entre rivales (H42):** cuando no juega el club, basta el marcador (dos desplegables de 0 a 3). Los puntos de cada set son opcionales y, sin ellos, el partido no cuenta para el cociente de puntos.
  - **Incomparecencia (H41):** el panel pregunta qué equipo no se presentó y deja el partido 3-0, con 25-0 en cada set.
    - Si ya tenía resultado, pide confirmar que se sustituye, y el anterior queda en el historial.
    - La clasificación resta la sanción de la competición, aunque los puntos queden en negativo.
    - La portada, el calendario y los últimos resultados dicen quién no se presentó.
  - **Historial de cambios (H43):** pestaña «Historial» de `/gestion/configuracion`, solo del administrador.
    - Para cada cambio dice cuándo, quién (nombre público, email o «Persona eliminada»), qué acción, qué partido, y el antes y el después legibles.
    - Se filtra por acción y, desde «Ver historial» en cada partido, por ese partido, con un chip que quita el filtro.

  <img src="../assets/demos/sprint-19-resultado-sets-movil.png" width="320" alt="Demo del sprint 19: el entrenador introduce el resultado set a set en el móvil; el tercer set, 25-24, sale en rojo con el aviso de los 2 puntos de ventaja">
  <img src="../assets/demos/sprint-19-rivales-marcador-escritorio.png" width="640" alt="Demo del sprint 19: resultado de un partido entre rivales en el panel, solo con el marcador y el error de un 3-3">
  <img src="../assets/demos/sprint-19-incomparecencia-escritorio.png" width="640" alt="Demo del sprint 19: incomparecencia en el panel, con la sanción de la competición y la confirmación para sustituir un resultado 3-0">
  <img src="../assets/demos/sprint-19-incomparecencia-portada-movil.png" width="320" alt="Demo del sprint 19: la portada en el móvil, con un último resultado que dice quién no se presentó">
  <img src="../assets/demos/sprint-19-historial-escritorio.png" width="640" alt="Demo del sprint 19: historial de cambios del administrador en escritorio, con quién, acción, partido, antes y después">
  <img src="../assets/demos/sprint-19-historial-partido-movil.png" width="320" alt="Demo del sprint 19: historial de un partido en el móvil, abierto desde «Ver historial», con su chip">

- **Qué mejorar:**
  - **La V22 volvió a fallar en TiDB**, aunque antes del PR se repasó el ADR-005. TiDB daba por violado un `CHECK` que usa una columna recién añadida en las filas que ya existían, aunque la columna era nula en todas; MySQL lo acepta. Hubo que quitar a mano lo que TiDB sí había aplicado, hacer `flyway:repair` en `club_staging` y rehacer el `CHECK` (#322). La diferencia ya está en el ADR-005. Como cada fallo de este tipo es nuevo, repasar la lista no basta: queda como idea probar las migraciones contra TiDB antes de fusionar, sin decidir todavía.
  - **El primer diagnóstico en TiDB no hizo nada.** PowerShell 5.1 rompía los argumentos que se pasaban a `docker` y `mysql`, que solo enseñaba su ayuda, y el script dio un resultado falso. Desde ahora, el SQL va por la entrada estándar y cada script empieza con un `SELECT 1` de prueba.
  - **Las incomparecencias no salían en «Últimos resultados»**, porque la portada y el área del entrenador pedían solo los partidos finalizados. Se vio en la prueba manual, antes del PR, y obligó a que `GET /matches` acepte varios estados: un cambio del contrato que no estaba en el «Cómo» de H41.
  - **Los PR de Dependabot siguen abiertos** (Maven 3.10.3, lint-staged, Angular, fuentes, jsdom, Playwright y `@types/node`).
  - **Lo que salió bien:**
    - La CI pasó a la primera en los cinco PR, y los despliegues de H42, H41 y H43 a `staging` también.
    - Los 14 E2E pasaron en el sandbox antes de cada PR, y cada historia se probó a mano en escritorio y en el móvil.
    - Las pruebas manuales encontraron problemas antes de los PR: los sets apretaban los nombres en el calendario y las incomparecencias no salían en los últimos resultados.
    - Tests: de 871 a 901 en el backend y de 334 a 348 en el frontend.

### Sprint 20: corregir y convocar

Terminado el 2026-12-14 con 13 de 13 puntos. Objetivo cumplido: la coordinación corrige resultados y la corrección queda en el historial, y el entrenador convoca y los jugadores o sus tutores responden.

- **Demo** (en local con los datos de ejemplo y las cuentas de demo; las tres historias también están en `staging`):
  - **Corregir un resultado (H40):** en `/gestion/partidos`, los partidos finalizados y las incomparecencias tienen «Corregir».
    - El formulario de sets empieza con los sets que tiene el partido (o con el marcador, entre rivales) y dice «ahora 1-3»; una incomparecencia empieza vacía.
    - Al guardar, la clasificación se recalcula y el historial anota la corrección con el resultado anterior y el nuevo, todo en la misma operación: si algo falla a mitad, no cambia nada.
    - Una incomparecencia corregida pasa a finalizada y el equipo pierde la sanción.
    - El entrenador no puede corregir. El enlace al historial del partido solo lo ve el administrador.
  - **Convocar (H44):** en «Mis equipos › Partidos», cada próximo partido tiene «Convocatoria»; la coordinación convoca desde `/gestion/partidos`.
    - La plantilla sale con casillas, toda marcada al empezar, y la fecha límite por defecto es dos días antes a las 20:00 de Canarias.
    - Un buscador añade jugadores de otros equipos del club, con su categoría («Infantil femenina») y la etiqueta «Añadida».
    - La lista se puede cambiar hasta que empieza el partido; quien sigue conserva su respuesta. Si el partido se adelanta, la fecha límite pasa a ser su inicio.
    - La semilla trae la convocatoria del primer partido de cada equipo del club después del corte de los datos de ejemplo.
  - **Responder (H45):** pestaña «Convocatorias» en Mi área, para socios y tutores.
    - Una tarjeta por convocatoria: «Pendiente», de quién es («Tú» o «Nerea, tu menor»), el partido y hasta cuándo se responde.
    - «Asiste» o «No asiste», un comentario opcional y «Enviar respuesta»; «Cambiar respuesta (hasta …)» la vuelve a abrir.
    - Pasado el plazo, la tarjeta queda cerrada; si cierra mientras se responde, lo dice la API con la fecha.
    - El inicio de Mi área tiene la tarjeta «Convocatorias pendientes».

  <img src="../assets/demos/sprint-20-corregir-resultado-escritorio.png" width="640" alt="Demo del sprint 20: corregir un resultado en el panel, con los sets del partido ya escritos, «ahora 1-3» y la nota del historial">
  <img src="../assets/demos/sprint-20-historial-correccion-escritorio.png" width="640" alt="Demo del sprint 20: el historial del partido para el administrador, con la corrección y el resultado anterior y el nuevo">
  <img src="../assets/demos/sprint-20-convocar-movil.png" width="320" alt="Demo del sprint 20: el entrenador convoca en el móvil, con la fecha límite y la plantilla con casillas">
  <img src="../assets/demos/sprint-20-convocar-otros-equipos-movil.png" width="320" alt="Demo del sprint 20: el buscador de otros equipos del club, con una jugadora añadida y su categoría">
  <img src="../assets/demos/sprint-20-convocar-panel-escritorio.png" width="640" alt="Demo del sprint 20: la coordinación convoca desde el panel de partidos">
  <img src="../assets/demos/sprint-20-responder-movil.png" width="320" alt="Demo del sprint 20: el tutor responde «No asiste» por su menor con un comentario">
  <img src="../assets/demos/sprint-20-convocatorias-pendientes-movil.png" width="320" alt="Demo del sprint 20: el inicio de Mi área en el móvil, con la tarjeta de convocatorias pendientes">

- **Qué mejorar:**
  - **Una descripción del contrato rompió el YAML.** Un `: ` dentro de un texto sin comillas hizo que `OpenApiIT` y `ContractRolesIT` no pudieran leer `openapi-fase-3.yaml`. La batería completa lo vio antes del PR de H44. Desde ahora, el contrato se valida como YAML cada vez que se toca.
  - **El formulario de convocatoria recargaba la página al guardar**, porque el `<form>` no tenía un `formGroup` y Angular no recogía el envío. Y en el buscador todos los equipos del club salían como «Los Chicharros V.C.». Los dos se vieron en la prueba manual en el móvil, antes del PR; los tests unitarios no los cogían.
  - **El puente con el ordenador del usuario se cortó** con un reinicio de Windows, y el PR de H45 esperó unas 13 horas. No se perdió nada: el paquete seguía en el sandbox y se copió al reconectar.
  - **H46 queda más pequeña**: su `GET` se adelantó a H44, así que solo le queda la pantalla de respuestas. Se revisa su estimación al empezar el sprint 21.
  - **Los PR de Dependabot siguen abiertos.**
  - **Lo que salió bien:**
    - La V24 entró a la primera en TiDB: la primera migración después de los fallos de la V21 y la V22, con el ADR-005 repasado y una tabla nueva en lugar de un `ALTER`.
    - La CI pasó a la primera en los tres PR, y los tres despliegues a `staging` también.
    - El fallo a mitad de una corrección se prueba de verdad, sin `@MockitoBean`: la escritura del historial falla y se comprueba que no cambia nada.
    - Tests: de 901 a 957 en el backend y de 348 a 367 en el frontend; los 14 E2E pasaron en el sandbox.

### Sprint 21: respuestas y horario

Terminado el 2026-12-14 con 10 de 10 puntos (H46 bajó de 3 a 2 al empezar). Objetivo cumplido: el entrenador sigue las respuestas de su convocatoria y fija el horario semanal, con sus cambios sueltos.

- **Demo** (en local con los datos de ejemplo y las cuentas de demo; las tres historias también están en `staging`):
  - **Seguir las respuestas (H46):** en «Mis equipos › Partidos», cada próximo partido tiene «Respuestas»; la coordinación y la administración las abren desde `/gestion/partidos`.
    - Recuento de asisten, no asisten y pendientes, el plazo para responder y una fila por convocado: primero la plantilla por dorsal y después los de otros equipos, con su respuesta y su comentario.
    - A quien falta por responder se le ve el teléfono de sus tutores si es menor, o el suyo; si no hay ninguno, «Sin teléfono registrado».
    - La nota de que el teléfono de los convocados de otros equipos deja de verse al empezar el partido (RNF-50) solo sale si hay alguno. «Cambiar convocatoria» abre el formulario de H44.
  - **Horario semanal (H47):** pestaña «Entrenamientos» en el área del entrenador y botón «Entrenamientos» en cada equipo del club de `/gestion/equipos`.
    - Las franjas («Lunes · 18:00–19:30», con la instalación) con «Editar» y «Quitar», y el formulario «Añadir un día» (día, hora, duración e instalación).
    - Cada franja crea los entrenamientos de ese día hasta el final de la temporada, en hora de Canarias: las 18:00 siguen siendo las 18:00 después del cambio de hora (RNF-52).
    - Cambiar el miércoles por el jueves quita los miércoles futuros y crea los jueves; los ya pasados y los que tienen la lista pasada no cambian.
    - Dos equipos pueden entrenar a la vez en el mismo pabellón. La semilla trae dos franjas por equipo del club y sus entrenamientos de toda la temporada.
  - **Entrenamientos sueltos (H48):** en «Próximos entrenamientos», «Mover», «Cancelar» y «Reactivar», y el botón «Añadir un entrenamiento suelto».
    - Mover cambia la fecha y hora, la duración o la instalación de ese día; el horario sigue igual. Un cancelado sale tachado con «Cancelado», y los movidos y sueltos con «Fuera del horario».
    - Un entrenamiento con la lista pasada se puede cancelar, pero no mover.

  <img src="../assets/demos/sprint-21-respuestas-movil.png" width="320" alt="Demo del sprint 21: las respuestas de una convocatoria en el móvil, con el recuento, el plazo, un comentario y el teléfono del tutor de quien falta por responder">
  <img src="../assets/demos/sprint-21-respuestas-escritorio.png" width="640" alt="Demo del sprint 21: las respuestas de la convocatoria en el área del entrenador, en escritorio">
  <img src="../assets/demos/sprint-21-respuestas-panel-escritorio.png" width="640" alt="Demo del sprint 21: la coordinación abre las respuestas desde el panel de partidos">
  <img src="../assets/demos/sprint-21-horario-movil.png" width="320" alt="Demo del sprint 21: el horario semanal en el móvil, con tres franjas, el formulario «Añadir un día» y los próximos entrenamientos">
  <img src="../assets/demos/sprint-21-horario-escritorio.png" width="640" alt="Demo del sprint 21: el horario semanal en la pestaña «Entrenamientos» del entrenador, en escritorio">
  <img src="../assets/demos/sprint-21-horario-panel-escritorio.png" width="640" alt="Demo del sprint 21: el horario de un equipo abierto desde «Equipos» en el panel">
  <img src="../assets/demos/sprint-21-entrenamientos-movil.png" width="320" alt="Demo del sprint 21: los próximos entrenamientos en el móvil, con uno cancelado, uno movido y uno suelto">
  <img src="../assets/demos/sprint-21-entrenamientos-mover-escritorio.png" width="640" alt="Demo del sprint 21: el formulario para mover un entrenamiento, con fecha y hora, duración e instalación">

- **Qué mejorar:**
  - **El sandbox no llega a Docker Hub**, así que Testcontainers no arranca MySQL. Los tests de integración se pasaron contra un MySQL 8.0 local en lugar del 8.4 de la CI; la CI los volvió a pasar con el de verdad, sin diferencias.
  - **GraphQL no está disponible en la sesión de Claude**: el campo Sprint y los puntos del tablero los puso el usuario a mano. A petición del usuario, que estaba en el móvil, el PR de H46 se abrió desde el sandbox con la API REST; los otros dos, con el bloque `.ps1` de siempre.
  - **Dos fallos se vieron en la prueba manual y no en los tests:** en escritorio, el campo de fecha y hora se montaba sobre el de duración (afectaba también al formulario de H47), y la nota de RNF-50 decía «convocadas» en un equipo masculino.
  - **Los PR de Dependabot siguen abiertos.**
  - **Lo que salió bien:**
    - La V25 y la semilla de entrenamientos entraron a la primera en TiDB, con el ADR-005 repasado y dos tablas nuevas sin `ALTER`.
    - La CI pasó a la primera en los tres PR, y los tres despliegues a `staging` también.
    - El cambio de hora se comprobó en los tests y en la semilla: las 18:00 de Canarias son las 17:00 UTC en verano y las 18:00 en invierno.
    - Tests: de 957 a 1023 en el backend y de 367 a 387 en el frontend; los 14 E2E pasaron en el sandbox antes de H47 y de H48.

### Sprint 22: pase de lista y asistencia

Terminado el 2026-12-15 con 9 de 9 puntos. Objetivo cumplido: se pasa lista en el pabellón y cada uno ve la asistencia que le toca.

- **Demo** (en local con los datos de ejemplo y las cuentas de demo; las tres historias también están en `staging`):
  - **Pasar lista (H49):** en la pestaña «Entrenamientos», los entrenamientos de hoy tienen «Pasar lista» (o «Corregir lista»), y la sección nueva «Últimos entrenamientos» trae los de las dos últimas semanas con «Lista pasada», «Sin lista» o «Cancelado».
    - La página (boceto 27) enseña la plantilla por dorsal con «Asistió» y «Ausente», el contador «11 de 12 asistieron» y el botón «Todos asistieron» para empezar. Al marcar «Ausente» sale un motivo opcional con el aviso «No escribas datos médicos» (RNF-49).
    - Pide marcar a todos antes de guardar. Se pasa desde el día del entrenamiento, en hora de Canarias, y se corrige después; uno cancelado o de otro día no tiene lista.
    - La coordinación y la administración la abren desde el horario de cada equipo en `/gestion/equipos`. La semilla trae la lista pasada de los entrenamientos ya hechos.
  - **Estadísticas de asistencia (H50):** pestaña «Asistencia» en el área del entrenador (las pestañas quedan Plantilla, Partidos, Entrenamientos, Asistencia y Avisos, como en el boceto 28) y debajo del horario en el panel.
    - El porcentaje del equipo y cuántos entrenamientos tienen la lista pasada; por jugador, por dorsal, su porcentaje, una barra y «Convocatorias aceptadas: X de Y».
    - Por debajo del 70 %, la barra en ámbar y la etiqueta «Baja asistencia». Los cancelados no cuentan, aunque se cancelaran después de pasar lista.
  - **Mi área (H51):** en la pestaña «Convocatorias» (boceto 25), «Ver las pasadas» trae también las convocatorias de partidos ya jugados.
    - Debajo, «Próximos entrenamientos» de la persona y de sus menores, con quién entrena («Infantil femenina (Nerea)», «Sénior masculina (tú)») y los cancelados tachados.
    - Al final, «Asistencia»: el porcentaje de cada uno en cada equipo, con «Solo lo ves tú». Los equipos que se entrenan no salen aquí: están en su pestaña.

  <img src="../assets/demos/sprint-22-pase-de-lista-movil.png" width="320" alt="Demo del sprint 22: pasar lista en el móvil, con 11 de 12 asistieron y una ausencia por viaje familiar">
  <img src="../assets/demos/sprint-22-lista-guardada-movil.png" width="320" alt="Demo del sprint 22: la lista guardada, que pasa a «Corregir lista»">
  <img src="../assets/demos/sprint-22-entrenamientos-escritorio.png" width="640" alt="Demo del sprint 22: la pestaña «Entrenamientos» con «Pasar lista» en el entrenamiento de hoy y los últimos entrenamientos con su lista">
  <img src="../assets/demos/sprint-22-corregir-lista-panel-escritorio.png" width="640" alt="Demo del sprint 22: la coordinación corrige la lista desde el panel">
  <img src="../assets/demos/sprint-22-asistencia-movil.png" width="320" alt="Demo del sprint 22: la pestaña «Asistencia» del entrenador en el móvil, con el porcentaje del equipo y el de cada jugador">
  <img src="../assets/demos/sprint-22-asistencia-panel-escritorio.png" width="640" alt="Demo del sprint 22: la asistencia de Cadete femenina en el panel, con una jugadora en «Baja asistencia»">
  <img src="../assets/demos/sprint-22-mi-area-movil.png" width="320" alt="Demo del sprint 22: la pestaña «Convocatorias» de un tutor, con sus convocatorias, los próximos entrenamientos suyos y de sus menores y su asistencia">
  <img src="../assets/demos/sprint-22-mi-area-escritorio.png" width="640" alt="Demo del sprint 22: la pestaña «Convocatorias» de Mi área en escritorio">

- **Qué mejorar:**
  - **La semilla de asistencia no garantiza la «baja asistencia» en todos los equipos:** quién falta sale de un CRC32, y en el Juvenil masculino y el Sénior masculino el jugador previsto se quedó en el 71 % y el 73 %. La etiqueta se enseña con Cadete femenina desde el panel; no compensa cambiar la semilla, que ya está aplicada en `staging`.
  - **Los datos de ejemplo no tienen convocatorias de partidos ya jugados**, así que «Ver las pasadas» solo se comprobó con el test, no a mano.
  - **Una captura salió mal:** la del panel de H50 era la página entera de `/gestion/equipos` y no se leía; se rehízo capturando solo la sección.
  - **`backend-test` tardó 13 minutos en el PR de H50** (lo normal son 3 o 4). Pasó en verde y en H51 volvió a tardar 3: fue puntual.
  - **El boceto 27 sigue diciendo «Vino / Faltó»**; el texto de `wireframes.md` ya explica el cambio.
  - **Los PR de Dependabot siguen abiertos.**
- **Lo que salió bien:**
  - La V26 y la semilla 14 entraron a la primera en TiDB, con el ADR-005 repasado: una tabla nueva, sin `ALTER`.
  - La CI pasó a la primera en los tres PR, y los tres despliegues a `staging` también.
  - La prueba manual de H49 dio justo el criterio de aceptación: 11 presentes y una ausente por «Viaje familiar».
  - Tests: de 1023 a 1070 en el backend y de 387 a 397 en el frontend; los 14 E2E pasaron en el sandbox antes de H49 y de H51.

### Sprint 23: datos personales y E2E

Terminado el 2026-12-16 con 5 de 5 puntos. Objetivo cumplido en lo que es del sprint: la exportación y el borrado incluyen lo nuevo y los E2E comprueban el criterio de salida. La release v0.3.0 va después del cierre, en #348.

- **Demo** (sin pantallas nuevas, así que sin capturas):
  - **Datos personales (T22, #309):** «Descargar mis datos» trae ahora `callUps` (las convocatorias de la persona y de sus menores, también las pasadas, con el comentario) y `attendance` (una fila por entrenamiento con lista pasada, con el motivo de la ausencia), nunca las de otros. Atender una petición de borrado deja sin texto los comentarios y los motivos de esa persona; sus convocatorias y su asistencia siguen contando para el equipo, sin nombre, y el historial dice «Persona eliminada».
  - **E2E de la fase 3 (T23, #310):** cuatro flujos, cada paso con la cuenta de demo de su rol: el entrenador pone el resultado set a set y la clasificación sale calculada (el criterio de salida); coordinación corrige un resultado y el administrador lo ve en el historial; el entrenador convoca a una jugadora de otro equipo y su tutor responde por ella; el entrenador pasa lista con una ausencia. Cada test crea su propia liga con un rival de nombre único y la borra al acabar.
  - **Antes de la release:** los siete PR de Dependabot (Maven 3.10.3, lint-staged, Angular 22.3.3, Playwright 1.66, jsdom 31.2 y dos menores) y el arreglo de la caché de Maven de los despliegues (#351).
- **Qué mejorar:**
  - **Maven Central volvió a dar 429, ahora en los despliegues:** el `deploy-staging` de T23 se colgó 45 minutos en «Migraciones» y GitHub lo canceló. La caché de `setup-java` de los despliegues no tenía el plugin de Flyway y no se renovaba; #271 solo había arreglado la CI. Arreglado en #351 con una caché propia y un límite de 10 minutos.
  - **jsdom 31.2 colgó un test del editor de noticias** que congela el reloj (`whenStable()` esperaba un temporizador falso). Se arregló con `shouldAdvanceTime: true` en un commit propio en la rama de Dependabot, que ya no puede rehacerla.
  - **Dependabot guardó `backend/mvnw.cmd` con CRLF** (#320), contra el `.gitattributes`: en Windows salía como modificado e impedía cambiar de rama. Se guarda con LF en este cierre.
  - **Un E2E tenía una carrera:** el de `resultado` se iba a la clasificación antes de que la API guardara el resultado (falló 1 de 34 con 4 workers). Ahora espera la respuesta del `PUT`.
  - **El job `e2e` no corre desde la v0.2.0:** los E2E de las fases 1 y 2 se pasaron en el sandbox, pero la CI solo los verá en el PR de la release, con Angular y Playwright recién actualizados.
  - **La API no borra entrenamientos**, así que el E2E del pase de lista deja uno cancelado en cada pasada contra `dev`.
- **Lo que salió bien:**
  - La CI pasó a la primera en T22, T23 y #351; los despliegues de T22 y #351 también.
  - Los tests de T22 fallan sin el cambio en `erase`; los cuatro E2E nuevos pasaron 51 de 51 con 4 workers y cada uno repetido tres veces.
  - El bloque de Dependabot fusionó siete PR seguidos, pidiendo `@dependabot rebase` a cada uno porque `develop` exige la rama al día.
  - Tests: de 1070 a 1072 en el backend, 397 en el frontend y de 14 a 17 E2E.

## Decisiones

- **La clasificación se recalcula al arrancar la API** (el usuario, 2026-12-12), además de con cada cambio de un partido. Rellena las tablas de `dev` y `staging` con los datos de ejemplo y sustituye en `prod` las que se escribieron a mano, en el primer arranque de la v0.3.0.
- **La racha de `/equipos/{id}` cuenta todas las competiciones del equipo** (el usuario, 2026-12-12); la de cada fila de la clasificación, solo esa competición.
- **Los equipos que aún no han jugado no cuentan como empatados**, **la coordinación ve la clasificación del panel** y **los puntos de juego no se muestran mientras no haya** (propuestas de Claude en H39, confirmadas por el usuario el 2026-12-13).
- **Los partidos `FORFEITED` no cuentan todavía** ni en la clasificación ni en la racha: entran con H41, que guarda quién no se presentó.
- **La velocidad sigue en 13**: el sprint 18 terminó todo lo planificado.
- **Hasta H40 no se corrige un resultado** (el usuario, 2026-12-13): `PUT /matches/{id}/result` sobre un partido que ya lo tiene da 409 a la coordinación y 403 al entrenador, y el panel no enseña «Corregir». El contrato gana el `409` con H38.
- **El historial se filtra por acción** (el usuario, 2026-12-13): `GET /admin/audit-log` gana el parámetro `action` con H43; el partido solo se filtra desde «Ver historial», con un chip en lugar del desplegable del boceto 22.
- **«Quién» en el historial es el nombre público** (el usuario, 2026-12-13): «Marta L.» si la cuenta tiene persona, su email si no, y «Persona eliminada» si se anonimizó; sin rol, porque no se guarda con cuál se hizo el cambio.
- **Al quitar el resultado de un partido finalizado** (aplazarlo, cancelarlo o reprogramarlo con `PATCH`) se borran sus sets y el historial lo anota como `RESULT_CORRECTED` (H38, propuesta de Claude).
- **Partido entre rivales sin sets** (H42, propuesta de Claude): el panel enseña dos desplegables de 0 a 3 y un enlace «Añadir los puntos de cada set»; sin sets, la petición lleva solo `homeSets` y `awaySets` (no `sets: []`, que el contrato pide con 3 a 5). Un marcador imposible da 400 en `homeSets`, y si falta uno de los dos, en el que falta.
- **Incomparecencia** (H41, propuesta de Claude): `POST /matches/{id}/forfeit` exige un partido ya empezado (400) y da 409 si está aplazado o cancelado (al contrato). El panel la ofrece en cualquier partido empezado, también con resultado: entonces pide confirmar «Se sustituye el resultado 3-1» antes de enviar. La clasificación resta la sanción de la competición por cada incomparecencia y los puntos pueden quedar en negativo. En el calendario sale el 3-0 con «Incomparecencia: <equipo> no se presentó» en vez de los sets.
- **Historial** (H43, propuesta de Claude): la pestaña es `/gestion/configuracion/historial` (la sección ya es solo del administrador) con «Temporadas e instalaciones» e «Historial» como pestañas; «Ver historial» en cada partido abre `?entityId=`. El orden es fijo (lo más reciente primero, se ignora `sort`). En un partido borrado, el resumen dice «Partido borrado»; en una incomparecencia, el valor dice si no se presentó el local o el visitante (el historial guarda el id del equipo, no su nombre).
- **`GET /matches` acepta varios `status`** (H41, propuesta de Claude): `status=FINISHED&status=FORFEITED`, para que los últimos resultados de la portada y del área del entrenador incluyan las incomparecencias. Sin ninguno, todos los estados, como antes.
- **La velocidad sigue en 13**: el sprint 19 también terminó todo lo planificado.
- **Corregir un resultado** (H40): la coordinación y la administración corrigen con `PUT /matches/{id}/result` un partido finalizado o una incomparecencia; el entrenador recibe 403. Una incomparecencia corregida pasa a finalizada sin sanción (el usuario, 2026-12-14). Si el resultado nuevo es igual al que hay, 200 sin recalcular ni anotar nada, y el enlace al historial del partido solo sale al administrador (propuestas de Claude).
- **La convocatoria se cambia hasta que empieza el partido** (el usuario, 2026-12-14): con el plazo ya pasado, cambiar la lista pide una fecha límite nueva, que reabre el plazo a todos. Convocar a un partido empezado, aplazado o cancelado da 409, y si el partido se adelanta a antes de la fecha límite, esta pasa a ser su inicio (propuestas de Claude).
- **`GET /matches/{id}/call-ups` llega con H44** (el usuario, 2026-12-14), entero (contactos y RNF-50), porque hace falta para volver a abrir la convocatoria; H46 se queda con la pantalla de respuestas (boceto 24).
- **El dorsal en la convocatoria** (H44, propuesta de Claude): `shirtNumber` en `CallUpCandidate` y `CallUpEntry`, porque el boceto 23 lo enseña.
- **La pestaña «Convocatorias» solo trae las convocatorias** (el usuario, 2026-12-14): los próximos entrenamientos y la asistencia del boceto 25 llegan con H51. Para responder hay que pulsar «Enviar respuesta», para poder escribir antes el comentario (propuesta de Claude).
- **La velocidad sigue en 13**: el sprint 20 también terminó todo lo planificado.
- **Un pabellón puede tener varios equipos a la vez** (el usuario, 2026-12-14): ni el horario ni los entrenamientos sueltos se bloquean por instalación, igual que los partidos de categorías distintas.
- **Un entrenamiento con la lista pasada se puede cancelar, pero no mover** (el usuario, 2026-12-14): queda cancelado, conserva la lista y deja de contar para la asistencia; moverlo da 409.
- **H46 vale 2 puntos** (el usuario, 2026-12-14), porque su `GET` llegó con H44; el sprint 21 pasó de 11 a 10 puntos.
- **Las respuestas también en el panel** (H46, propuesta de Claude): la coordinación y la administración las abren desde `/gestion/partidos`, porque la matriz les da la historia. A quien falta por responder sin ningún teléfono se le marca «Sin teléfono registrado».
- **Dónde se gestiona el horario** (H47, propuesta de Claude): un solo componente (`shared/training`) en la pestaña «Entrenamientos» del entrenador y en el botón «Entrenamientos» de los equipos del club en `/gestion/equipos`. Debajo del horario salen los 8 próximos entrenamientos.
- **Mover o añadir un entrenamiento** (H48, propuestas de Claude): la fecha nueva tiene que ser futura y caer dentro de la temporada del equipo (400 en `startsAt`). Cualquier cambio a mano, también cancelar, separa el entrenamiento del horario, para que cambiar la franja no lo rehaga; en la lista sale «Fuera del horario».
- **La velocidad sigue en 13**: el sprint 21 también terminó todo lo planificado.
- **Botones del pase de lista «Asistió» y «Ausente»** (el usuario, 2026-12-14), en lugar del «Vino / Faltó» del boceto 27; el contador dice «N de M asistieron» y el botón para empezar, «Todos asistieron».
- **Quién cuenta en la asistencia** (H49, propuestas de Claude): quien no está en la lista de un entrenamiento (porque entró en la plantilla después) no tiene fila y no cuenta ni a favor ni en contra. Pasar lista sustituye la lista entera; al corregir, solo quedan filas de quien sigue en la plantilla. `attendance_taken_at` guarda la primera vez que se pasó.
- **Cuándo se pasa lista** (H49, propuestas de Claude): desde el día del entrenamiento en hora de Canarias, y nunca en uno cancelado (409). Un motivo con «Asistió» da 400. La pantalla pide marcar a todos antes de guardar, y el horario enseña los entrenamientos de las dos últimas semanas para poder corregirlos.
- **Las estadísticas, por dorsal** (el usuario, 2026-12-14); la etiqueta «Baja asistencia» ya destaca a quien baja del 70 %. `TeamStats` gana `sessions` (entrenamientos con lista pasada) para el texto del boceto 28, y la coordinación y la administración ven la asistencia debajo del horario en `/gestion/equipos` (propuestas de Claude).
- **Mi área** (el usuario, 2026-12-14): las convocatorias pasadas se ven con el botón «Ver las pasadas»; los próximos entrenamientos y la asistencia van en la pestaña «Convocatorias», como en el boceto 25, e Inicio no cambia. `GET /me/trainings` y `GET /me/attendance` son solo como jugador o tutor: los equipos que se entrenan se ven en su pestaña. La asistencia de Mi área es la de los equipos de la temporada activa (propuesta de Claude).
- **La semilla de asistencia llega hasta el corte de los datos de ejemplo o hasta hoy, si es antes** (H49, propuesta de Claude), para que `staging` no tenga listas pasadas de entrenamientos que aún no se han hecho.
- **La velocidad sigue en 13**: el sprint 22 también terminó todo lo planificado.
- **En el borrado de datos se quedan los comentarios que un tutor escribió por su menor** (el usuario, 2026-12-15): son de la convocatoria del menor, que sigue en el club. Solo se borran el comentario y el motivo de ausencia de las filas de la persona borrada (T22).
- **La exportación trae todas las convocatorias, también las pasadas, y la asistencia entrenamiento a entrenamiento** de la persona y de sus menores (T22, propuesta de Claude), con `ExportedAttendance` del contrato.
- **Cada paso de los E2E entra con la cuenta de su rol** (el usuario, 2026-12-15); la API del administrador solo prepara y limpia. Cada test crea su liga con un rival de nombre único; el entrenamiento del pase de lista se cancela al acabar, porque la API no los borra (T23, propuestas de Claude).
- **Dependabot se fusiona antes de la release** (el usuario, 2026-12-15), de uno en uno, para que el job `e2e` del PR a `main` pruebe todo junto.
- **Los despliegues tienen su propia caché de Maven y un límite de 10 minutos en «Migraciones»**, y `deploy-staging` no se lanza con cambios solo en `frontend/e2e/**` (#351, el usuario aprobó la propuesta de Claude el 2026-12-15).
- **La velocidad sigue en 13**: el sprint 23 también terminó todo lo planificado. La fase 3 terminó sus 61 puntos en los seis sprints previstos.
