# Diccionario de datos de la fase 2

Última revisión: 2026-12-09.

Las tablas y columnas que añade o cambia la fase 2, con su tipo, si admiten nulos y sus reglas. Es el entregable del paso 7 de la planificación y la base de las migraciones de la fase: si una migración cambia algo de aquí, el diccionario se actualiza en el mismo PR. Las tablas de la fase 1 están en el [diccionario de la fase 1](diccionario-fase-1.md), que sigue valiendo, y el diagrama en el [modelo entidad-relación](modelo-er.md). Cada tabla dice qué historias la usan ([historias de la fase 2](../02-requisitos/historias-fase-2.md)).

## Convenciones comunes

Las mismas de la fase 1: `InnoDB`, `utf8mb4_0900_ai_ci`, `id BIGINT UNSIGNED AUTO_INCREMENT`, fechas en UTC con `DATETIME(6)`, estados y tipos en `VARCHAR(30)` con `CHECK`, y columnas de auditoría (`created_at`, `updated_at`, `created_by`, `updated_by`) salvo donde se diga otra cosa.

**Claves ajenas que salen en un `CHECK`.** TiDB rechaza una clave ajena con acción referencial (`ON DELETE …`) si su columna aparece en un `CHECK` (error 3823, [ADR-005](../adr/005-migraciones-compatibles-tidb.md)). Esas claves van sin `ON DELETE`: el comportamiento por defecto ya impide borrar la fila apuntada, y lo que haya que borrar en cadena lo hace el servicio.

## Cambios en tablas de la fase 1

### `users` (usuarios)

| Columna | Cambio | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- | --- |
| `person_id` | Nueva | `BIGINT UNSIGNED` | Sí | FK `people`; único (`uk_users_person`) | Persona de la cuenta; nula solo en el administrador inicial ([ADR-003](../adr/003-person-user-split.md)) |
| `password_hash` | Admite nulo | `VARCHAR(100)` | Sí | BCrypt | Nula mientras la invitación está pendiente: esa cuenta no puede iniciar sesión |

Una persona menor no puede tener cuenta (RNF-19): lo comprueba el servicio con su fecha de nacimiento, porque la edad cambia con el tiempo y un `CHECK` no la puede calcular. Historias: H22, H23, H26.

### `people` (personas)

| Columna | Cambio | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- | --- |
| `phone` | Nueva | `VARCHAR(20)` | Sí | Formato internacional o nacional, validado en la API | Teléfono de contacto; nunca sale en público (RNF-17) |

Historias: H29, H32, H33.

## Tablas nuevas

### `user_roles` (roles de cada cuenta)

Solo `created_at` y `created_by` de auditoría: una fila no se modifica, se crea o se borra.

| Columna | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- |
| `user_id` | `BIGINT UNSIGNED` | No | FK `users`, `ON DELETE CASCADE` | Cuenta |
| `role` | `VARCHAR(30)` | No | `ck_user_roles_role`: `MEMBER`, `GUARDIAN`, `COACH`, `COORDINATOR`, `COMMUNICATIONS`, `TREASURER`, `ADMIN` | Rol |

Único: (`user_id`, `role`) en `uk_user_roles_user_role`. El rol `GUARDIAN` lo pone y lo quita el servicio de tutelas (H31); los demás, el administrador (H22, H26). Siempre tiene que quedar al menos un `ADMIN` activo (H26).

### `account_tokens` (tokens de cuenta)

Sin columnas de auditoría: tiene sus propias fechas, como `refresh_tokens`.

| Columna | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- |
| `user_id` | `BIGINT UNSIGNED` | No | FK `users`, `ON DELETE CASCADE` | Cuenta |
| `type` | `VARCHAR(30)` | No | `ck_account_tokens_type`: `INVITATION`, `PASSWORD_RESET` | Para qué sirve |
| `token_hash` | `CHAR(64)` | No | Único (`uk_account_tokens_token_hash`) | SHA-256 del token; el token solo viaja en el enlace del email (RNF-37) |
| `created_at` | `DATETIME(6)` | No | | Cuándo se emitió |
| `expires_at` | `DATETIME(6)` | No | | 7 días (invitación) o 1 hora (recuperación) desde su emisión |
| `used_at` | `DATETIME(6)` | Sí | | Cuándo se usó o se anuló; un token con valor ya no sirve |

Índice: `idx_account_tokens_user_type` (`user_id`, `type`). Al emitir uno nuevo, los anteriores del mismo tipo y la misma cuenta se anulan (`used_at`). Historias: H22, H23, H24.

### `guardianships` (tutelas)

| Columna | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- |
| `guardian_id` | `BIGINT UNSIGNED` | No | FK `people` (sin `ON DELETE`) | Tutor: un adulto |
| `minor_id` | `BIGINT UNSIGNED` | No | FK `people` (sin `ON DELETE`) | Menor a su cargo |
| `relationship` | `VARCHAR(30)` | No | `ck_guardianships_relationship`: `MOTHER`, `FATHER`, `LEGAL_GUARDIAN` | Madre, padre o tutor legal |

Único: (`guardian_id`, `minor_id`) en `uk_guardianships_guardian_minor`. Índice: `idx_guardianships_minor_id`, para listar los tutores de un menor. `ck_guardianships_distinct_people`: el tutor y el menor no son la misma persona. Que el tutor sea adulto y el menor no lo sea lo comprueba el servicio con las fechas de nacimiento. Las personas se borran con borrado lógico, así que sus tutelas se quedan para el historial y las consultas las excluyen. Historias: H31, H32, H35.

### `announcements` (avisos)

| Columna | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- |
| `author_id` | `BIGINT UNSIGNED` | No | FK `users` | Cuenta que lo escribe |
| `author_name` | `VARCHAR(60)` | No | | Firma con la que se publicó: el nombre corto del entrenador o el área del panel («Coordinación»); se guarda para que no cambie si cambian los roles de la cuenta |
| `audience` | `VARCHAR(30)` | No | `CLUB`, `TEAM`, `PERSON` | Destinatario |
| `team_id` | `BIGINT UNSIGNED` | Sí | FK `teams` (sin `ON DELETE`) | Equipo, si `audience` es `TEAM` |
| `recipient_id` | `BIGINT UNSIGNED` | Sí | FK `people` (sin `ON DELETE`) | Persona, si `audience` es `PERSON` |
| `title` | `VARCHAR(150)` | No | | Título |
| `body` | `TEXT` | No | Hasta 5 000 caracteres, validado en la API; texto plano | Mensaje |
| `published_at` | `DATETIME(6)` | No | | Cuándo se publicó |

`ck_announcements_audience`: `CLUB` sin equipo ni persona, `TEAM` solo con `team_id` y `PERSON` solo con `recipient_id`. Índices: `idx_announcements_team_id`, `idx_announcements_recipient_id`, `idx_announcements_published_at` y `idx_announcements_author_id`. Borrar un aviso lo borra de verdad; borrar un equipo borra antes sus avisos (lo hace el servicio, porque la clave no lleva `ON DELETE`). Historias: H34, H35.

### `deletion_requests` (peticiones de borrado)

Sin columnas de auditoría: tiene sus propias fechas y quién la atendió.

| Columna | Tipo | Nulo | Reglas | Significado |
| --- | --- | --- | --- | --- |
| `user_id` | `BIGINT UNSIGNED` | No | FK `users` | Cuenta que la pide |
| `requested_at` | `DATETIME(6)` | No | | Cuándo se pidió |
| `due_at` | `DATETIME(6)` | No | 30 días después de `requested_at` (RNF-20) | Fecha límite para atenderla |
| `completed_at` | `DATETIME(6)` | Sí | | Cuándo se atendió |
| `completed_by` | `BIGINT UNSIGNED` | Sí | FK `users` | Administrador que la atendió |

Índice: `idx_deletion_requests_completed_at` para listar las pendientes. Solo puede haber una pendiente por cuenta (lo comprueba el servicio). Atenderla anonimiza la persona de la cuenta (nombre «Persona eliminada», sin apellidos, fecha de nacimiento, teléfono ni foto, y sin consentimiento de imagen), desactiva la cuenta, cambia su email por uno que no se puede usar (`borrada-<id>@cuenta-borrada.invalid`) y borra sus roles, tokens y sesiones. También borra sus tutelas (sus menores se quedan, con sus otros tutores si los tienen) y los avisos dirigidos a esa persona; en los avisos que publicó con su nombre corto, la firma pasa a «Persona eliminada» (decidido el 2026-12-10). La cuenta del único administrador activo no se puede atender (409). Partidos, plantillas pasadas y clasificaciones se quedan. Historia: H37.

## Orden de las migraciones

Siguen la numeración de la fase 1:

| Migración | Cambio |
| --- | --- |
| `V14__add_person_to_users.sql` | `users.person_id` y `password_hash` que admite nulo |
| `V15__create_user_roles.sql` | `user_roles`, con el rol `ADMIN` para las cuentas que ya existen (el administrador de la fase 1) |
| `V16__create_account_tokens.sql` | `account_tokens` |
| `V17__add_phone_to_people.sql` | `people.phone` |
| `V18__create_guardianships.sql` | `guardianships` |
| `V19__create_announcements.sql` | `announcements` |
| `V20__create_deletion_requests.sql` | `deletion_requests` |

Cada historia trae su migración, así que el número final puede cambiar si el orden de los sprints lo pide; lo que importa es que `V14` y `V15` van antes que las demás, porque el resto de la fase depende de las cuentas con persona y roles. Los usuarios de demo de cada rol para `dev` y `staging` van en una semilla repetible nueva, no en una migración, y nunca llegan a `prod` (regla 4 de bases de datos).

## Decisiones

Tomadas al redactar el diccionario y confirmadas con el PR del paso 7 (2026-12-05):

- **Roles sin tabla propia:** el rol es una columna de `user_roles` con un `CHECK`, como los demás tipos del proyecto, en lugar de la tabla `roles` del plan. Los roles son fijos y los usa el código; una tabla solo añadiría una unión.
- **Invitación pendiente = contraseña nula:** no hace falta un estado aparte; la cuenta se activa al guardar la primera contraseña.
- **Tutelas sin borrado en cadena:** las claves de `guardianships` y `announcements` no llevan `ON DELETE` por el error 3823 de TiDB; el servicio se encarga.
- **Borrar es anonimizar:** la fila de la persona se queda para no romper partidos, plantillas y clasificaciones, y la petición de borrado guarda cuándo y quién la atendió.
