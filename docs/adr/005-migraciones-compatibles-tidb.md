# ADR-005: Migraciones y carga de datos compatibles con MySQL y TiDB

Última revisión: 2026-12-13.

- **Estado:** Aceptado
- **Fecha:** 2026-12-01

## Contexto

En local y en los tests la base es MySQL 8.4; en `staging` y `prod`, TiDB Cloud Starter (v8.5.3). Las reglas técnicas piden las mismas migraciones en todos los entornos y, si algo no funciona en TiDB, una forma compatible con los dos anotada en un ADR. En el primer despliegue (#94) aparecieron dos diferencias:

- `V11__create_matches.sql` falló en TiDB con el error 3823: una columna usada en un `CHECK` (`home_team_id` y `away_team_id` en `ck_matches_teams`) no puede estar en una clave ajena con acción referencial declarada, y las dos tenían `ON DELETE RESTRICT`. MySQL solo lo prohíbe para `CASCADE`, `SET NULL` y `SET DEFAULT`.
- Flyway con `baselineOnMigrate` crea su tabla de historial con `CREATE TABLE ... SELECT`, que TiDB no admite. Era la forma prevista de cargar una sola vez los datos de ejemplo en `prod` con su propia tabla de historial.

En la fase 3 apareció otra (2026-12-13, #314):

- `V21__add_calculated_columns_to_standings.sql` añadía cinco columnas en un solo `ALTER TABLE` y cada una iba `AFTER` la anterior. TiDB falló con el error 1054 («Unknown column 'game_points_won'»): en un mismo `ALTER`, un `AFTER` no puede nombrar una columna que se añade en ese `ALTER`. MySQL sí lo admite, por eso la CI no lo vio.

- `V22__create_match_sets.sql` añadía `matches.forfeited_team_id` y después `ck_matches_forfeit`, que exigía `forfeited_team_id IS NULL` en los partidos que no son `FORFEITED`. TiDB dio el error 3819 («Check constraint 'ck_matches_forfeit' is violated») al validar las filas que ya existían, aunque todas tenían la columna a `NULL`; MySQL la acepta con las mismas filas. Las sentencias anteriores del fichero (columna, índice y clave ajena) sí se aplicaron (#319).

- No solo las migraciones: con el dialecto de MySQL 8, Hibernate escribe los bloqueos de `@Lock(PESSIMISTIC_WRITE)` como `FOR UPDATE OF <alias>`, y TiDB toma el alias por una tabla (error 1146, «Table 'club_staging.rt1_0' doesn't exist»). Lo vio la prueba a mano de la release v0.3.0 en `staging` el 2026-12-16: renovar la sesión daba 500 y cada recarga devolvía a `/login`. Fallaban igual aceptar una invitación o recuperar la contraseña, quitar el rol de administrador y atender una petición de borrado (#356).

## Decisión

- Las claves ajenas de columnas que usa un `CHECK` no declaran `ON DELETE` ni `ON UPDATE`: el valor por defecto (`NO ACTION`) impide igualmente borrar la fila referenciada, en MySQL y en TiDB. `V11` se corrige así antes de llegar a ninguna base desplegada; las bases locales que ya la tenían alinean su checksum con `flyway:repair` (guía de despliegue).
- Los datos de ejemplo de `prod` se cargan una sola vez con el cliente `mysql` (imagen `mysql:8.4` de Docker), ejecutando los ficheros de `db/seed` en orden, sin Flyway ni tabla de historial.
- Los `CHECK` se mantienen: `tidb_enable_check_constraint` se puede activar en TiDB Cloud Starter (comprobado el 2026-12-01).
- Para añadir varias columnas en un orden concreto se usa un `ALTER TABLE` por columna, cada uno con su `AFTER` (`V21`, arreglado tras el #314). `V21` falló en `staging` antes de llegar a `prod`: se corrige, se hace `flyway:repair` en `club_staging` y se vuelve a migrar.

- La API usa el dialecto `TiDbCompatibleMySqlDialect`, el de MySQL sin bloqueos por alias: `FOR UPDATE` a secas, que MySQL y TiDB entienden igual. Va en `application.yml` para todos los entornos, también los tests, y `PessimisticLockSqlIT` comprueba el SQL (#356).
- Un `CHECK` que se añade a una tabla con filas no se apoya en el valor de una columna añadida en la misma migración: `ck_matches_forfeit` solo exige el equipo y el 3-0 cuando el partido es `FORFEITED`, y que los demás estados lo lleven nulo lo garantiza el servicio (`V22`, arreglado tras el #319). Antes de reintentar se deshace a mano lo que TiDB sí aplicó (clave ajena, índice y columna) y se hace `flyway:repair`.

## Alternativas descartadas

- **Quitar `ck_matches_teams` y validar solo en Java:** la API ya lo valida, pero se perdería la garantía en la base sin necesidad.
- **Una migración distinta para TiDB:** las reglas lo prohíben; el esquema saldría de dos fuentes.
- **Cargar la semilla con Flyway en el historial principal:** el workflow de producción, que solo lee `db/migration`, vería esas migraciones como desaparecidas y fallaría al validar.

## Consecuencias

- Las migraciones nuevas se escriben para los dos motores: nada de acciones referenciales en columnas con `CHECK`, nada de `CREATE TABLE ... SELECT` y ningún `AFTER` que nombre una columna añadida en el mismo `ALTER`. Antes de cada release, las migraciones nuevas se ejecutan contra TiDB.
- El SQL que genera Hibernate también puede chocar con TiDB aunque MySQL lo acepte: un cambio de dialecto o de versión de Hibernate se prueba en `staging` con la sesión, la invitación y la recuperación de la contraseña.
- TiDB no deshace el DDL que falla a medias: si una migración falla, se arregla, se ejecuta `flyway:repair` (quita la fila fallida del historial) y se vuelve a migrar.
- La carga única de la semilla en `prod` no queda en ningún historial: si hubiera que repetirla, sus sentencias son idempotentes (`INSERT IGNORE` y `NOT EXISTS`).
