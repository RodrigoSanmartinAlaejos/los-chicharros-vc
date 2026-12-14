# Historias de usuario de la fase 3

Última revisión: 2026-12-13.

Backlog de la fase 3 (funciones de equipo), entregable del paso 5 de la planificación. Cada historia es también un issue en GitHub con la plantilla de historia de usuario, en el milestone «Fase 3: Funciones de equipo». Siguen la numeración de la [fase 2](historias-fase-2.md). Los permisos de cada acción están en la [matriz de permisos](matriz-permisos.md) y los casos de uso en el [diagrama por rol](../06-diagramas/casos-de-uso.md).

Las rutas de pantalla y de API son una propuesta: se fijan en el contrato OpenAPI (paso 9) y en los wireframes (paso 11). Las tareas técnicas de la fase (semillas de sets, convocatorias y entrenamientos, recálculo de las clasificaciones guardadas, E2E y la deuda técnica #271) no son historias: se crean en el paso 12, al planificar los sprints.

## Resumen

| Id | Historia | MoSCoW | Puntos |
| --- | --- | --- | --- |
| H38 | Introducir el resultado set a set | Must | 5 |
| H39 | Clasificación automática | Must | 8 |
| H40 | Corregir un resultado con historial de cambios | Must | 5 |
| H41 | Registrar una incomparecencia | Must | 3 |
| H42 | Resultado de un partido entre rivales | Must | 2 |
| H43 | Consultar el historial de cambios | Should | 3 |
| H44 | Convocar a un partido | Must | 5 |
| H45 | Responder a una convocatoria | Must | 3 |
| H46 | Seguir las respuestas de una convocatoria | Must | 2 |
| H47 | Horario semanal de entrenamientos | Must | 5 |
| H48 | Mover, cancelar o añadir un entrenamiento suelto | Should | 3 |
| H49 | Pasar lista en un entrenamiento | Must | 3 |
| H50 | Estadísticas de asistencia del equipo | Should | 3 |
| H51 | Mis convocatorias, entrenamientos y asistencia | Should | 3 |
| H52 | Racha del equipo | Should | 2 |

Total: 15 historias y 55 puntos (41 de ellos Must). H46 bajó de 3 a 2 al empezar el sprint 21, porque su `GET` llegó con H44.

## H38. Introducir el resultado set a set

Como **entrenador** de un equipo del club quiero **introducir los puntos de cada set de su partido** para **que el resultado quede publicado en cuanto acaba**.

**MoSCoW:** Must · **Puntos:** 5

**Diseño:** Formulario de sets en `/mi-area/equipos/{id}` (próximos y últimos partidos) y en `/gestion/partidos`; `PUT /api/v1/matches/{id}/result` (el contrato fijó `PUT`) con la lista de sets; tabla nueva `match_sets` y `matches.home_sets`/`away_sets` calculados a partir de ellos; el partido pasa a `FINISHED`. Validación: sets 1 a 4 a 25 y el quinto a 15, con 2 de diferencia (más allá de 25 o 15 solo con 2 exactos); gana quien llega a 3 y no hay sets después. El entrenador solo puede la primera vez y solo en los partidos de sus equipos que ya han empezado. Matriz: «Introducir el resultado set a set, con validación y recálculo de la clasificación» (Ent ●, Coo, Adm).

**Criterios de aceptación**

- **Dado** que soy entrenador de un equipo y su partido ya ha empezado, **cuando** introduzco 25-20, 23-25, 25-18 y 25-22, **entonces** el partido queda finalizado 3-1 con esos sets y aparece así en el calendario y en la página del equipo.
- **Dado** que escribo un set imposible (25-24, 26-20 o un quinto set a 25), **cuando** guardo, **entonces** veo el error en ese set y no se guarda nada.
- **Dado** que el marcador ya llegó a 3 sets, **cuando** añado otro set, **entonces** veo un error: el partido ya estaba decidido.
- **Dado** que el resultado ya está introducido, **cuando** intento cambiarlo como entrenador, **entonces** recibo 403 y veo que solo el coordinador puede corregirlo.
- **Dado** que el partido es de otro equipo, **cuando** intento introducir su resultado como entrenador, **entonces** recibo 403.

## H39. Clasificación automática

Como **aficionado o familia** quiero **ver una clasificación que se actualiza sola con cada resultado** para **saber cómo va el equipo sin esperar a que alguien la edite**.

**MoSCoW:** Must · **Puntos:** 8

**Diseño:** `StandingService` calcula la tabla de una competición a partir de sus partidos `FINISHED` y `FORFEITED`: 3-0 y 3-1 dan 3 y 0 puntos; 3-2, 2 y 1; incomparecencia, 3 al rival y 0 menos la sanción. Desempate: puntos, partidos ganados, cociente de sets, cociente de puntos (solo con los partidos que tienen puntos por set) y, si persiste, los dos cocientes solo con los partidos entre los empatados; si aún empatan, comparten posición con el aviso «Empate pendiente de resolver por la federación». Se recalcula en la misma transacción que guarda, corrige o anula un resultado; `standings` queda como caché regenerable. Se retira `PUT /api/v1/competitions/{id}/standings` y la edición a mano de `/gestion/competiciones/{id}/clasificacion`, que pasa a ser de solo lectura; al desplegar se recalculan las clasificaciones existentes. `/clasificacion/{id}` enseña los puntos de sanción y los cocientes. Tests unitarios de cada caso. Matriz: «Ver… clasificación» (todos); retira «Editar la clasificación a mano».

**Criterios de aceptación**

- **Dado** que un equipo gana 3-1 y otro 3-2, **cuando** se guardan los resultados, **entonces** el primero suma 3 puntos, el segundo 2 y su rival 1, y la tabla pública lo muestra al recargar.
- **Dado** que dos equipos empatan a puntos y a partidos ganados, **cuando** se ordena la tabla, **entonces** queda delante el de mejor cociente de sets y, si siguen igual, el de mejor cociente de puntos.
- **Dado** que dos equipos empatan también en los dos cocientes, **cuando** se ordena la tabla, **entonces** deciden los cocientes de sets y de puntos de los partidos entre ellos y, si tampoco, aparecen en la misma posición con el aviso de empate pendiente.
- **Dado** que un partido está aplazado o cancelado, **cuando** se calcula la tabla, **entonces** no suma nada a ninguno de los dos equipos.
- **Dado** que soy administrador, **cuando** abro la clasificación de una competición en el panel, **entonces** la veo pero ya no puedo editarla, y la API de edición a mano ya no existe.
- **Dado** que hay clasificaciones guardadas a mano antes de esta versión, **cuando** se despliega, **entonces** se recalculan a partir de los partidos.

## H40. Corregir un resultado con historial de cambios

Como **coordinador** quiero **corregir un resultado ya finalizado** para **arreglar un error sin perder el rastro de qué había antes**.

**MoSCoW:** Must · **Puntos:** 5

**Diseño:** «Corregir resultado» en `/gestion/partidos`; `PUT /api/v1/matches/{id}/result` (o el mismo `POST` sobre un partido finalizado, se decide en el contrato) con la misma validación que H38; recalcula la clasificación (H39). Tabla nueva `audit_log` (`entity_type` `MATCH`, `entity_id`, `action` `RESULT_ENTERED`, `RESULT_CORRECTED`, `FORFEIT_RECORDED`, `old_value` y `new_value` en JSON, `changed_by`, `changed_at`), escrita en la misma transacción; también se anota el primer resultado de H38 y la incomparecencia de H41. Matriz: «Corregir un resultado ya finalizado» (Coo, Adm).

**Criterios de aceptación**

- **Dado** que un partido terminó 3-1, **cuando** lo corrijo a 3-2 con sus sets, **entonces** el resultado cambia, la clasificación se recalcula y queda anotado quién lo cambió, cuándo, el valor anterior y el nuevo.
- **Dado** que guardo la corrección, **cuando** otra petición falla en mitad del recálculo, **entonces** no cambia ni el resultado, ni la clasificación, ni el historial.
- **Dado** que soy entrenador, **cuando** intento corregir un resultado finalizado, **entonces** recibo 403.

## H41. Registrar una incomparecencia

Como **coordinador** quiero **registrar que un equipo no se presentó** para **que la clasificación le reste los puntos de sanción de la competición**.

**MoSCoW:** Must · **Puntos:** 3

**Diseño:** Acción «Incomparecencia» en `/gestion/partidos` eligiendo el equipo que no se presentó; `POST /api/v1/matches/{id}/forfeit`; `matches` gana `forfeited_team_id`, estado `FORFEITED`, 3-0 y sets 25-0 para el que se presentó. La sanción es `competitions.forfeit_penalty_points` (1 por defecto) y la tabla la muestra como puntos de sanción. Se anota en el historial (H40). Matriz: «Registrar una incomparecencia» (Coo, Adm).

**Criterios de aceptación**

- **Dado** que un equipo no se presenta, **cuando** registro la incomparecencia, **entonces** el partido queda 3-0 (25-0 en cada set) para el rival, que suma 3 puntos, y al que no se presentó se le resta la sanción de la competición.
- **Dado** que la competición tiene una sanción de 2 puntos, **cuando** se calcula la tabla, **entonces** el equipo aparece con 2 puntos de sanción y su total los descuenta.
- **Dado** que el partido ya tenía resultado, **cuando** registro la incomparecencia, **entonces** se sustituye el resultado y el historial guarda el anterior.

## H42. Resultado de un partido entre rivales

Como **coordinador** quiero **introducir el resultado de un partido entre dos equipos rivales solo con el marcador de sets** para **mantener la clasificación completa sin buscar los puntos de cada set**.

**MoSCoW:** Must · **Puntos:** 2

**Diseño:** En `/gestion/partidos`, si ninguno de los dos equipos es del club (`ownClub`), el formulario pide el marcador (3-1) y deja los sets opcionales; en los partidos del club los sets son obligatorios. Misma ruta que H38 y H40. El cociente de puntos de H39 solo usa los partidos con puntos por set. Matriz: «Introducir resultados de partidos entre rivales» (Coo, Adm) y «Introducir el marcador de sets… (desde la fase 3, solo en partidos entre rivales)».

**Criterios de aceptación**

- **Dado** que el partido es entre dos rivales, **cuando** guardo 3-1 sin sets, **entonces** el partido queda finalizado y suma en la clasificación.
- **Dado** que el partido es del club, **cuando** intento guardar solo el marcador, **entonces** veo que faltan los puntos de cada set.
- **Dado** que un partido entre rivales no tiene puntos por set, **cuando** se calcula el cociente de puntos, **entonces** ese partido no cuenta para él.

## H43. Consultar el historial de cambios

Como **administrador** quiero **ver quién cambió cada resultado y qué había antes** para **resolver una reclamación con datos**.

**MoSCoW:** Should · **Puntos:** 3

**Diseño:** Pestaña «Historial» de `/gestion/configuracion` (y enlace «Ver historial» en cada partido de `/gestion/partidos` para el administrador); `GET /api/v1/admin/audit-log?entityType=&entityId=` paginado, del más reciente al más antiguo; enseña la fecha, la cuenta (o «Persona eliminada»), la acción y los valores anterior y nuevo en lenguaje legible (sets y estado). Matriz: «Consultar el historial de cambios» (Adm).

**Criterios de aceptación**

- **Dado** que se corrigió un resultado, **cuando** abro el historial, **entonces** veo la fecha, quién lo hizo, el resultado anterior y el nuevo.
- **Dado** que abro el historial desde un partido, **cuando** carga, **entonces** solo veo los cambios de ese partido.
- **Dado** que soy coordinador, **cuando** llamo a la API del historial, **entonces** recibo 403.

## H44. Convocar a un partido

Como **entrenador** quiero **convocar a los jugadores para un partido, también de otros equipos del club, con una fecha límite para responder** para **saber con tiempo con quién cuento**.

**MoSCoW:** Must · **Puntos:** 5

**Diseño:** «Convocatoria» en cada próximo partido de `/mi-area/equipos/{id}` (y en `/gestion/partidos` para el coordinador y el administrador, con el mismo componente); `POST /api/v1/matches/{id}/call-ups` con las personas y `respondBy`, y quitar a un convocado antes de la fecha límite; tabla nueva `call_ups` (`response` `PENDING`, `ATTENDING`, `NOT_ATTENDING`, `comment`, `respond_by`). La lista parte de la plantilla y un buscador añade jugadores de otros equipos del club de la temporada; la fecha límite es anterior al partido y posterior a ahora. Solo partidos de sus equipos sin empezar. Matriz: «Convocar jugadores a un partido, con fecha límite» y «Convocar a jugadores de otros equipos del club» (Ent ●, Coo, Adm).

**Criterios de aceptación**

- **Dado** que tengo un partido el sábado, **cuando** convoco a 10 jugadores de mi plantilla con fecha límite el jueves, **entonces** cada uno (o su tutor) ve la convocatoria pendiente en su área.
- **Dado** que me falta una jugadora, **cuando** busco a una del equipo de la categoría inferior y la añado, **entonces** queda convocada como las demás.
- **Dado** que pongo una fecha límite posterior al partido o ya pasada, **cuando** guardo, **entonces** veo el error en la fecha.
- **Dado** que el partido es de otro equipo, **cuando** intento convocar como entrenador, **entonces** recibo 403.

## H45. Responder a una convocatoria

Como **jugador o tutor de un menor** quiero **responder «asisto» o «no asisto» a una convocatoria** para **que el entrenador sepa si cuenta conmigo**.

**MoSCoW:** Must · **Puntos:** 3

**Diseño:** Tarjeta «Convocatorias pendientes» en `/mi-area` y página `/mi-area/convocatorias`; `PUT /api/v1/call-ups/{id}` con la respuesta y un comentario opcional (200 caracteres); se puede cambiar hasta `respond_by`; después, 409 con la fecha. El tutor responde por sus menores; nadie más (lo ajeno da 404). Matriz: «Responder a una convocatoria o cambiar la respuesta hasta la fecha límite» (Soc ●, Tut ●).

**Criterios de aceptación**

- **Dado** que estoy convocado, **cuando** respondo «no asisto» con el comentario «tengo examen», **entonces** el entrenador ve mi respuesta y el comentario.
- **Dado** que soy tutor de un menor convocado, **cuando** respondo por él, **entonces** la respuesta queda en su convocatoria.
- **Dado** que ya respondí y no ha pasado la fecha límite, **cuando** cambio a «asisto», **entonces** se guarda la nueva respuesta.
- **Dado** que pasó la fecha límite, **cuando** intento cambiar la respuesta, **entonces** veo que el plazo cerró y no cambia nada.

## H46. Seguir las respuestas de una convocatoria

Como **entrenador** quiero **ver quién ha respondido y cómo contactar con los que faltan** para **cerrar la lista antes del partido**.

**MoSCoW:** Must · **Puntos:** 2 (eran 3; su `GET` llegó con H44)

**Diseño:** En la convocatoria de H44: recuento (asisten, no asisten, pendientes), lista con respuesta, comentario y teléfono del jugador o de sus tutores si es menor, también de los convocados de otros equipos mientras dura la convocatoria; `GET /api/v1/matches/{id}/call-ups`. Matriz: «Ver las respuestas de una convocatoria» y «Ver los datos de contacto de un jugador de otro equipo mientras está convocado con el suyo» (Ent ●, Coo, Adm).

**Criterios de aceptación**

- **Dado** que convoqué a 10 jugadores, **cuando** abro la convocatoria, **entonces** veo cuántos asisten, cuántos no y cuántos faltan por responder, con sus comentarios.
- **Dado** que un menor no ha respondido, **cuando** miro su fila, **entonces** veo el teléfono de su tutor.
- **Dado** que convoqué a un jugador de otro equipo, **cuando** termina el partido, **entonces** deja de verse su teléfono en mi área.

## H47. Horario semanal de entrenamientos

Como **entrenador** quiero **fijar los días, la hora y la instalación en que entrena mi equipo cada semana** para **no tener que crear cada entrenamiento a mano**.

**MoSCoW:** Must · **Puntos:** 5

**Diseño:** Pestaña «Entrenamientos» de `/mi-area/equipos/{id}` (y en `/gestion/equipos` para el coordinador y el administrador); CRUD de `/api/v1/teams/{id}/training-schedules` (`day_of_week`, `start_time`, `duration_minutes`, `venue_id`); cada franja genera las sesiones (`training_sessions`) desde hoy hasta el final de la temporada. Cambiar o quitar una franja rehace las sesiones futuras que aún no tienen pase de lista; las pasadas no se tocan. Matriz: «Gestionar el horario semanal de entrenamientos» (Ent ●, Coo, Adm).

**Criterios de aceptación**

- **Dado** que mi equipo entrena lunes y miércoles de 18:00 a 19:30 en el Pabellón del Puerto, **cuando** guardo el horario, **entonces** aparecen todos los entrenamientos de esos días hasta el final de la temporada.
- **Dado** que cambio el miércoles por el jueves, **cuando** guardo, **entonces** los miércoles futuros desaparecen y aparecen los jueves; los entrenamientos ya pasados siguen igual.
- **Dado** que el equipo es de otro entrenador, **cuando** intento cambiar su horario, **entonces** recibo 403.

## H48. Mover, cancelar o añadir un entrenamiento suelto

Como **entrenador** quiero **mover o cancelar un entrenamiento concreto, o añadir uno fuera del horario** para **reflejar festivos y cambios de pabellón**.

**MoSCoW:** Should · **Puntos:** 3

**Diseño:** En la lista de entrenamientos de H47; `PATCH /api/v1/trainings/{id}` (fecha, hora, duración, instalación o `cancelled`) y `POST /api/v1/teams/{id}/trainings` para uno suelto sin franja. Una sesión movida o cancelada deja de depender del horario y no la rehace H47. Un entrenamiento cancelado no cuenta para la asistencia. Matriz: «Mover o cancelar un entrenamiento suelto» (Ent ●, Coo, Adm).

**Criterios de aceptación**

- **Dado** que el 8 de diciembre es festivo, **cuando** cancelo ese entrenamiento, **entonces** aparece cancelado y no cuenta en las estadísticas de asistencia.
- **Dado** que el pabellón está ocupado un día, **cuando** muevo ese entrenamiento a otra instalación y hora, **entonces** el cambio solo afecta a ese día.
- **Dado** que hay un partido importante, **cuando** añado un entrenamiento el viernes, **entonces** aparece en la lista y se puede pasar lista en él.

## H49. Pasar lista en un entrenamiento

Como **entrenador** quiero **marcar quién vino a cada entrenamiento y por qué faltó quien no vino** para **tener un registro fiable de la asistencia**.

**MoSCoW:** Must · **Puntos:** 3

**Diseño:** En cada entrenamiento de H47, desde el día de la sesión: lista de la plantilla (jugadores) con presente o ausente y motivo opcional; `PUT /api/v1/trainings/{id}/attendance` con toda la lista; tabla nueva `attendances` (`present`, `absence_reason`). Se puede corregir después. No se pasa lista en un entrenamiento cancelado ni futuro. Matriz: «Pasar lista en un entrenamiento» (Ent ●, Coo, Adm).

**Criterios de aceptación**

- **Dado** que hoy hay entrenamiento, **cuando** marco a 11 presentes y a 1 ausente con el motivo «viaje familiar», **entonces** queda guardado y la sesión aparece como «lista pasada».
- **Dado** que me equivoqué ayer, **cuando** corrijo una ausencia, **entonces** se guarda la corrección.
- **Dado** que el entrenamiento es de la semana que viene o está cancelado, **cuando** intento pasar lista, **entonces** veo que no se puede.

## H50. Estadísticas de asistencia del equipo

Como **entrenador** quiero **ver el porcentaje de asistencia de cada jugador y del equipo** para **detectar a tiempo a quien está dejando de venir**.

**MoSCoW:** Should · **Puntos:** 3

**Diseño:** Pestaña «Asistencia» de `/mi-area/equipos/{id}`; `GET /api/v1/teams/{id}/stats`: por jugador, entrenamientos con lista pasada, asistencias y porcentaje, y convocatorias aceptadas; total del equipo. Solo cuentan los entrenamientos no cancelados con lista pasada. Matriz: «Ver estadísticas de asistencia del equipo y de cada jugador» (Ent ●, Coo, Adm).

**Criterios de aceptación**

- **Dado** que se ha pasado lista en 10 entrenamientos y una jugadora vino a 7, **cuando** abro la asistencia, **entonces** veo su 70 % y el porcentaje del equipo.
- **Dado** que hubo un entrenamiento cancelado, **cuando** se calculan los porcentajes, **entonces** no cuenta.
- **Dado** que soy tesorero o entrenador de otro equipo, **cuando** llamo a la API de estadísticas, **entonces** recibo 403.

## H51. Mis convocatorias, entrenamientos y asistencia

Como **jugador o tutor de un menor** quiero **ver mis convocatorias, mis próximos entrenamientos y mi asistencia (o los de mis menores)** para **organizarme y saber cómo voy**.

**MoSCoW:** Should · **Puntos:** 3

**Diseño:** En `/mi-area` y `/mi-area/convocatorias`: convocatorias pendientes y pasadas con su respuesta, próximos entrenamientos de mis equipos y de los de mis menores, y porcentaje de asistencia de cada uno; `GET /api/v1/me/call-ups`, `GET /api/v1/me/trainings` y la asistencia en la respuesta de `/me/teams` o en una ruta propia (se fija en el contrato). Matriz: «Ver su propia asistencia y convocatorias» (Soc ●, Tut ●) y «Ver los próximos entrenamientos de sus equipos o los de sus menores».

**Criterios de aceptación**

- **Dado** que tengo dos entrenamientos esta semana, **cuando** abro mi área, **entonces** los veo con la fecha, la hora y la instalación, y los cancelados aparecen como cancelados.
- **Dado** que soy tutor de dos menores, **cuando** abro las convocatorias, **entonces** veo las de los dos, cada una con su nombre.
- **Dado** que se ha pasado lista en mis entrenamientos, **cuando** miro mi asistencia, **entonces** veo mi porcentaje, pero no el de mis compañeros.

## H52. Racha del equipo

Como **aficionado o familia** quiero **ver los últimos resultados de un equipo de un vistazo** para **saber si está en buena racha**.

**MoSCoW:** Should · **Puntos:** 2

**Diseño:** Últimos 5 partidos `FINISHED` o `FORFEITED` (G/P, del más reciente al más antiguo) en cada fila de `/clasificacion/{id}` y en `/equipos/{id}`; campo calculado en las respuestas públicas de la clasificación y del equipo. Sin datos personales. Matriz: «Ver la racha de un equipo» (todos).

**Criterios de aceptación**

- **Dado** que un equipo ganó los tres últimos y perdió los dos anteriores, **cuando** abro la clasificación, **entonces** veo G G G P P en su fila.
- **Dado** que un equipo aún no ha jugado, **cuando** abro su página, **entonces** no se muestra racha.
- **Dado** que un partido está aplazado, **cuando** se calcula la racha, **entonces** no aparece en ella.
