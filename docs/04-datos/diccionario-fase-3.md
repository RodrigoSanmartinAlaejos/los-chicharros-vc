# Diccionario de datos de la fase 3

Última revisión: 2026-12-13.

Las tablas y columnas que añade o cambia la fase 3, con su tipo, si admiten nulos y sus reglas. Es el entregable del paso 7 de la planificación y la base de las migraciones de la fase: si una migración cambia algo de aquí, el diccionario se actualiza en el mismo PR. Las tablas de las fases anteriores están en los diccionarios de la [fase 1](diccionario-fase-1.md) y la [fase 2](diccionario-fase-2.md), que siguen valiendo, y el diagrama en el [modelo entidad-relación](modelo-er.md). Cada tabla dice qué historias la usan ([historias de la fase 3](../02-requisitos/historias-fase-3.md)).

## Convenciones comunes

Las mismas de las fases anteriores: `InnoDB`, `utf8mb4_0900_ai_ci`, `id BIGINT UNSIGNED AUTO_INCREMENT`, fechas en UTC con `DATETIME(6)`, estados y tipos en `VARCHAR(30)` con `CHECK`, y columnas de auditoría (`created_at`, `updated_at`, `created_by`, `updated_by`) salvo donde se diga otra cosa.

**Claves ajenas que salen en un `CHECK`.** Como en la fase 2, una clave ajena cuya columna aparece en un `CHECK` va sin `ON DELETE` (error 3823 de TiDB, [ADR-005](../adr/005-migraciones-compatibles-tidb.md)); lo que haya que borrar en cadena lo hace el servicio.

**Hora de Canarias.** Las horas que el usuario escribe como «hora del reloj» (el horario semanal) se guardan como hora local de `Atlantic/Canary`; todo lo que es un instante (inicio de una sesión, fecha límite, cambios del historial) va en UTC (RNF-29, RNF-52).

## Cambios en tablas anteriores

### `matches` (partidos)

| Columna | Cambio | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- | --- |
| `forfeited_team_id` | Nueva | `BIGINT UNSIGNED` | Sí | FK `teams` (sin `ON DELETE`) | Equipo que no se presentó, si el estado es `FORFEITED` |
| `home_sets`, `away_sets` | Se calculan | `TINYINT UNSIGNED` | Sí | Como en la fase 1 | En los partidos con sets, los calcula el servicio a partir de `match_sets`; en los partidos entre rivales sin sets, se escriben a mano |

`ck_matches_forfeit`: un partido `FORFEITED` lleva `forfeited_team_id`, que es el local o el visitante, y un marcador de 3-0 para el otro equipo. Que cualquier otro estado lo lleve nulo lo garantiza el servicio y no el `CHECK`: TiDB dio por violada esa parte al añadir la restricción sobre las filas que ya existían ([ADR-005](../adr/005-migraciones-compatibles-tidb.md), #319). Índice: `idx_matches_forfeited_team_id`. Los partidos finalizados antes de esta fase, sin sets, se quedan como están: la obligación de introducir los puntos de cada set en los partidos del club solo se aplica a los resultados nuevos (H38, H42). Historias: H38, H40, H41, H42.

### `standings` (clasificación)

Deja de editarse: es una caché que el servicio regenera entera para una competición cada vez que cambia uno de sus resultados (RNF-45, RNF-46). Gana estas columnas:

| Columna | Cambio | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- | --- |
| `game_points_won` | Nueva | `INT UNSIGNED` | No | Por defecto 0 | Puntos de juego a favor, solo de los partidos con puntos por set (para el cociente de puntos) |
| `game_points_lost` | Nueva | `INT UNSIGNED` | No | Por defecto 0 | Puntos de juego en contra, con el mismo criterio |
| `position` | Nueva | `SMALLINT UNSIGNED` | No | Por defecto 0 | Puesto tras aplicar los desempates; los empatados sin resolver comparten puesto |
| `tie_unresolved` | Nueva | `BOOLEAN` | No | Por defecto `false` | Empata en todos los criterios con otro equipo: la tabla muestra «Empate pendiente de resolver por la federación» |
| `form` | Nueva | `VARCHAR(5)` | Sí | Solo `W` y `L`, validado en el servicio | Racha: resultado de los últimos 5 partidos, del más reciente al más antiguo; nula si aún no ha jugado (H52) |

`penalty_points` ya existe desde la fase 1 y ahora la rellena el cálculo con la sanción de cada incomparecencia. Se retira la edición a mano (`PUT …/standings`) y la semilla `R__seed_06_standings.sql` se queda sin filas, porque la tabla sale de los partidos (Flyway no deja quitar una migración repetible ya aplicada). Al desplegar la fase se regeneran las clasificaciones existentes. Historias: H39, H41, H52.

## Tablas nuevas

### `match_sets` (sets)

Sin columnas de auditoría: los sets se guardan y se sustituyen siempre junto con su partido, que ya lleva `updated_by`, y el historial de cambios (`audit_log`) guarda el valor anterior.

| Columna | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- |
| `match_id` | `BIGINT UNSIGNED` | No | FK `matches`, `ON DELETE CASCADE` | Partido |
| `number` | `TINYINT UNSIGNED` | No | `ck_match_sets_number`: de 1 a 5 | Número del set |
| `home_points` | `SMALLINT UNSIGNED` | No | | Puntos del local |
| `away_points` | `SMALLINT UNSIGNED` | No | | Puntos del visitante |

Único: (`match_id`, `number`) en `uk_match_sets_match_number`. `ck_match_sets_points`: el que gana el set llega a 25 (15 en el quinto) con al menos 2 de ventaja, o pasa de esa cifra con exactamente 2 (RNF-48). Que los sets sean consecutivos, que el ganador llegue a 3 y que no haya sets después lo comprueba el servicio, porque un `CHECK` no ve otras filas. Una incomparecencia guarda tres sets de 25-0. Historias: H38, H40, H41, H42.

### `audit_log` (historial de cambios)

Sin columnas de auditoría: la fila ya dice quién y cuándo. Solo se inserta; no hay ruta para editarla ni borrarla (RNF-47).

| Columna | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- |
| `entity_type` | `VARCHAR(30)` | No | `ck_audit_log_entity_type`: `MATCH` | Qué tipo de registro cambió; las cuotas de la fase 4 añadirán el suyo |
| `entity_id` | `BIGINT UNSIGNED` | No | | Id del registro, sin clave ajena: el historial se conserva aunque el registro se borre |
| `action` | `VARCHAR(30)` | No | `ck_audit_log_action`: `RESULT_ENTERED`, `RESULT_CORRECTED`, `FORFEIT_RECORDED` | Qué se hizo |
| `old_value` | `JSON` | Sí | | Estado, marcador, sets y equipo que no se presentó antes del cambio; nulo en el primer resultado |
| `new_value` | `JSON` | No | | Lo mismo después del cambio |
| `changed_by` | `BIGINT UNSIGNED` | No | FK `users` | Cuenta que hizo el cambio; si se anonimiza, se muestra «Persona eliminada» |
| `changed_at` | `DATETIME(6)` | No | | Cuándo |

Índices: `idx_audit_log_entity` (`entity_type`, `entity_id`, `changed_at`) para el historial de un partido y `idx_audit_log_changed_at` para el historial completo. Se escribe en la misma transacción que el resultado y el recálculo (RNF-45). Historias: H38, H40, H41, H43.

### `call_ups` (convocatorias)

| Columna | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- |
| `match_id` | `BIGINT UNSIGNED` | No | FK `matches`, `ON DELETE CASCADE` | Partido |
| `team_id` | `BIGINT UNSIGNED` | No | FK `teams` | Equipo del club con el que se convoca; uno de los dos del partido |
| `person_id` | `BIGINT UNSIGNED` | No | FK `people` | Jugador convocado, de la plantilla o de otro equipo del club |
| `response` | `VARCHAR(30)` | No | `ck_call_ups_response`: `PENDING`, `ATTENDING`, `NOT_ATTENDING`; por defecto `PENDING` | Respuesta |
| `comment` | `VARCHAR(200)` | Sí | | Comentario de quien responde |
| `respond_by` | `DATETIME(6)` | No | Posterior a la convocatoria y anterior al inicio del partido, validado en el servicio | Fecha límite para responder o cambiar la respuesta |
| `responded_at` | `DATETIME(6)` | Sí | | Cuándo se respondió por última vez |
| `responded_by` | `BIGINT UNSIGNED` | Sí | FK `users`, `ON DELETE SET NULL` | Cuenta que respondió: el jugador o uno de sus tutores |

Único: (`match_id`, `person_id`) en `uk_call_ups_match_person`. Índices: `idx_call_ups_person_id` (mis convocatorias) e `idx_call_ups_team_id`. Todos los convocados de un partido y equipo comparten la fecha límite, pero se guarda en cada fila para poder añadir a alguien después. Quitar a un convocado borra su fila. El teléfono de un convocado de otro equipo solo se ve hasta el inicio del partido (RNF-50). Historias: H44, H45, H46, H50, H51.

### `training_schedules` (horario semanal)

| Columna | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- |
| `team_id` | `BIGINT UNSIGNED` | No | FK `teams`, `ON DELETE CASCADE` | Equipo |
| `venue_id` | `BIGINT UNSIGNED` | No | FK `venues` | Instalación |
| `day_of_week` | `TINYINT UNSIGNED` | No | `ck_training_schedules_day`: de 1 (lunes) a 7 (domingo), como ISO 8601 | Día de la semana |
| `start_time` | `TIME` | No | Hora de Canarias | Hora de inicio |
| `duration_minutes` | `SMALLINT UNSIGNED` | No | `ck_training_schedules_duration`: de 15 a 300 | Duración |

Índice: `idx_training_schedules_team_id`. Guardar, cambiar o quitar una franja genera o rehace las sesiones futuras de esa franja hasta el final de la temporada (H47). Historias: H47.

### `training_sessions` (entrenamientos)

| Columna | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- |
| `team_id` | `BIGINT UNSIGNED` | No | FK `teams`, `ON DELETE CASCADE` | Equipo |
| `schedule_id` | `BIGINT UNSIGNED` | Sí | FK `training_schedules`, `ON DELETE SET NULL` | Franja que la generó; nula si es suelta o si se movió o canceló a mano |
| `venue_id` | `BIGINT UNSIGNED` | No | FK `venues` | Instalación |
| `starts_at` | `DATETIME(6)` | No | UTC | Inicio |
| `duration_minutes` | `SMALLINT UNSIGNED` | No | `ck_training_sessions_duration`: de 15 a 300 | Duración |
| `cancelled` | `BOOLEAN` | No | Por defecto `false` | Cancelada: no se pasa lista ni cuenta para la asistencia |
| `attendance_taken_at` | `DATETIME(6)` | Sí | | Cuándo se pasó lista por primera vez; nula si aún no |

Índices: `idx_training_sessions_team_starts` (`team_id`, `starts_at`) para la lista de un equipo y `idx_training_sessions_schedule_id`. Único: (`schedule_id`, `starts_at`) en `uk_training_sessions_schedule_starts`, para que rehacer un horario no duplique sesiones (los nulos no chocan). Rehacer un horario solo toca las sesiones futuras de la franja que no tienen pase de lista; mover o cancelar una sesión le quita la franja para que no se rehaga (H48). Historias: H47, H48, H49, H50, H51.

### `attendances` (asistencia)

| Columna | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- |
| `session_id` | `BIGINT UNSIGNED` | No | FK `training_sessions`, `ON DELETE CASCADE` | Entrenamiento |
| `person_id` | `BIGINT UNSIGNED` | No | FK `people` | Jugador de la plantilla |
| `present` | `BOOLEAN` | No | | Si vino |
| `absence_reason` | `VARCHAR(100)` | Sí | `ck_attendances_reason`: nulo si `present` | Motivo de la ausencia, opcional y sin datos médicos (RNF-49) |

Único: (`session_id`, `person_id`) en `uk_attendances_session_person`. Índice: `idx_attendances_person_id` (mi asistencia). El pase de lista sustituye todas las filas de la sesión. Historias: H49, H50, H51.

## Datos personales y borrado

La asistencia, sus motivos y las respuestas a convocatorias son datos personales (RNF-49). Atender una petición de borrado (H37) anonimiza a la persona, así que sus filas de `call_ups` y `attendances` se quedan sin nombre y siguen contando en las estadísticas del equipo; además, la petición borra los motivos de ausencia (`absence_reason`) y los comentarios de convocatoria (`comment`) de esa persona, que son texto libre. La exportación de mis datos (H36) gana sus convocatorias y su asistencia. En `audit_log`, quien cambió un resultado pasa a mostrarse como «Persona eliminada».

## Orden de las migraciones

Siguen la numeración de la fase 2:

| Migración | Cambio |
| --- | --- |
| `V21__add_calculated_columns_to_standings.sql` | Columnas nuevas de `standings` (H39, sprint 18) |
| `V22__create_match_sets.sql` | `match_sets` y `matches.forfeited_team_id` con `ck_matches_forfeit` (H38, sprint 19) |
| `V23__create_audit_log.sql` | `audit_log` (H38, sprint 19: el primer resultado ya se anota) |
| `V24__create_call_ups.sql` | `call_ups` (H44, sprint 20) |
| `V25__create_training_schedules.sql` | `training_schedules` y `training_sessions` (H47, sprint 21) |
| `V26__create_attendances.sql` | `attendances` (H49, sprint 22) |

Cada historia trae su migración, así que el número final puede cambiar si el orden de los sprints lo pide; lo que importa es que `V21` a `V23` van antes que las convocatorias y los entrenamientos, porque los resultados y la clasificación son la base de la fase. El orden se ajustó al [plan de sprints](../00-plan/sprints-fase-3.md) (2026-12-12): la clasificación calculada va primero y el historial llega con el primer resultado set a set. Las semillas de `dev` y `staging` ganan sets para los partidos del club ya jugados, convocatorias, horarios, sesiones y asistencia, generadas por `scripts/datos-ejemplo/semillas.mjs` (regla 4 de bases de datos); nunca llegan a `prod`.

## Decisiones

Tomadas al redactar el diccionario (2026-12-12), pendientes de confirmar con el PR del paso 7:

- **Clasificación como caché con sus propios datos:** `standings` guarda también los puntos de juego, el puesto, el empate sin resolver y la racha, para que la tabla pública y la página del equipo se lean sin recalcular (RNF-01).
- **Sets sin auditoría propia:** el historial de cambios guarda los sets anteriores en JSON; la tabla `match_sets` solo tiene los actuales.
- **Historial sin clave ajena a la entidad:** `entity_id` no apunta a ninguna tabla, para que el historial no impida borrar un partido y sirva también para las cuotas de la fase 4.
- **Convocatoria con equipo:** `call_ups.team_id` dice con qué equipo del club se convoca, porque un jugador puede venir de otro equipo y el permiso del entrenador se comprueba contra ese equipo.
- **Horario en hora local:** `start_time` es la hora del reloj en Canarias y las sesiones se generan convirtiendo cada fecha a UTC, para que el cambio de hora no mueva los entrenamientos (RNF-52).
- **Partidos antiguos sin sets:** los resultados anteriores a la fase 3 se conservan con solo el marcador; la regla de los sets obligatorios vale para los nuevos.
