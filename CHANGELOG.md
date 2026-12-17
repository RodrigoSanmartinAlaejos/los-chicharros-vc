# Changelog

Los cambios de cada versión de la web de Los Chicharros V.C. La lista de PRs de cada una está en su [release de GitHub](https://github.com/RodrigoSanmartinAlaejos/los-chicharros-vc/releases).

El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/), y las versiones, [versionado semántico](https://semver.org/lang/es/). Mientras la versión sea 0.x, cada fase del [plan](docs/00-plan/plan-proyecto.md) sube el número del medio y los arreglos entre fases, el último.

## [0.3.0] - 2026-12-16

Fase 3: funciones de equipo. Sprints 18 a 23 ([plan de sprints](docs/00-plan/sprints-fase-3.md)).

### Añadido

- **Clasificación automática.** La tabla de cada competición se calcula sola con cada resultado, y nadie la edita a mano (H39). Cada equipo enseña su racha (H52).
- **Resultado set a set.** El entrenador y la coordinación introducen los puntos de cada set (H38). Los partidos entre dos rivales admiten solo el marcador de sets (H42).
- **Incomparecencias**, con la sanción de puntos de la competición (H41).
- **Corregir un resultado**, con el valor anterior y el nuevo en el historial de cambios (H40). El administrador consulta el historial en `/gestion/configuracion/historial` (H43).
- **Convocatorias.** El entrenador convoca a un partido, también a jugadores de otros equipos del club, con una fecha límite (H44). Los jugadores o sus tutores responden con un comentario (H45) y el entrenador sigue las respuestas (H46).
- **Entrenamientos.** Horario semanal que genera las sesiones (H47); mover, cancelar o añadir un entrenamiento suelto (H48).
- **Asistencia.** Pasar lista en un entrenamiento (H49), las estadísticas de asistencia del equipo (H50) y, en Mi área, mis convocatorias, mis próximos entrenamientos y mi asistencia (H51).
- E2E de la fase 3 con Playwright, cada paso con la cuenta de su rol (T23).

### Cambiado

- La exportación de mis datos incluye las convocatorias y la asistencia, y el borrado deja sin texto los comentarios y los motivos de ausencia (T22).
- La clasificación ya no se escribe a mano: `PUT /competitions/{id}/standings` desaparece (H39).
- Dependencias al día: Maven 3.10.3, Angular 22.3.3, Playwright 1.66, jsdom 31.2 y otras menores.

### Corregido

- En TiDB (`staging` y `prod`) fallaban con 500 la renovación de la sesión, aceptar una invitación o recuperar la contraseña, quitar el rol de administrador y atender una petición de borrado: Hibernate bloqueaba las filas con `FOR UPDATE OF <alias>`, que TiDB no entiende. Ahora usa `FOR UPDATE` a secas (#356).
- La migración V22 no entraba en TiDB por un `CHECK` sobre una columna recién añadida (#322).
- Los despliegues se colgaban cuando Maven Central respondía 429: ahora tienen su propia caché de Maven (#351). La CI ya tenía reintentos y caché desde #271.

### Migraciones

V21 a V26: las columnas calculadas de la clasificación, los sets de cada partido, el historial de cambios, las convocatorias, los horarios y sesiones de entrenamiento y la asistencia.

### Para desplegar

Sin variables nuevas. En el primer arranque, la API recalcula la clasificación de todas las competiciones y sustituye las tablas que se escribieron a mano en `prod`: comprobarlas después del despliegue.

## [0.2.0] - 2026-12-10

Fase 2: cuentas para cada persona del club, roles y áreas privadas. Sprints 11 a 17 ([plan de sprints](docs/00-plan/sprints-fase-2.md)).

### Añadido

- **Cuentas e invitaciones.** El administrador crea la cuenta de una persona del club y le envía una invitación por email. La persona crea su contraseña desde el enlace (H22, H23).
- **Recuperar la contraseña** con un enlace por email de una hora. La respuesta no dice si la cuenta existe (H24).
- **Aviso por email** al dueño de la cuenta cuando hay intentos de entrada fallidos (H25).
- **Usuarios y roles** en `/gestion/usuarios`: buscar cuentas, ver su ficha, desactivarlas y cambiar sus roles (H26).
- **Entrar con la cuenta propia** y llegar al área de cada rol (H27). El panel de gestión muestra solo lo que cada rol puede hacer (H28).
- **Mi área:** mi perfil y cambiar la contraseña (H29), mis equipos y mis próximos partidos (H30), y mis avisos (H35).
- **Tutelas de menores.** La coordinación registra quién es tutor de cada menor (H31). El tutor ve y edita los datos de sus menores y su consentimiento de imagen (H32).
- **Área de entrenador** con la plantilla privada de su equipo, sus datos deportivos, las fotos de los jugadores y el escudo (H33).
- **Avisos** privados al club, a un equipo o a una persona, desde Mi área y desde el panel (H34).
- **Mis datos personales:** descargar todos mis datos en JSON (H36) y pedir que se borren. El administrador atiende las peticiones de borrado en `/gestion/usuarios/peticiones` (H37).
- Envío de emails con Brevo, y Mailpit en local (T17).
- Limpieza diaria de los tokens caducados (T20).
- Entorno `staging` que se despliega con cada cambio en `develop` (T16), con cuentas de demo de cada rol (T18).
- Tests de permisos de cada operación y cada rol, a partir del contrato OpenAPI (T19).
- Prueba de rendimiento con k6 de las lecturas públicas, en la checklist de cada release (#125).
- E2E con Playwright de cada rol y de la invitación, con el email leído en Mailpit (T21).

### Cambiado

- Las cuentas que ya existían pasan a tener el rol de administrador (migración V15).
- Los E2E entran con el administrador de demo, porque la semilla de demo ya crea uno (#268).

### Corregido

- El SSR pedía los datos a su propia URL pública en lugar de a `API_URL` (#227).
- La plantilla del entrenador y el filtro de avisos no estaban alineados (#262).

### Migraciones

V14 a V20: la persona de cada cuenta, los roles, los tokens de cuenta, el teléfono de las personas, las tutelas, los avisos y las peticiones de borrado.

### Para desplegar

La API de `prod` necesita `MAIL_API_KEY` y `MAIL_FROM` (Brevo): sin ellas no arranca. `PUBLIC_URL` es la base de los enlaces de los emails.

## [0.1.1] - 2026-12-05

### Corregido

- La línea de memoria de la API vuelve a salir en el log de producción (#178).
- El monitor de caídas vuelve a ejecutarse cada hora (#179).

### Documentación

- Cierre de la fase 1 y planificación de la fase 2: historias, requisitos no funcionales, diccionario de datos, contrato OpenAPI, flujos, wireframes y plan de sprints.

## [0.1.0] - 2026-12-05

Fase 1: la web pública y el panel de gestión del administrador. Sprints 0 a 10.

### Añadido

- **Web pública:** inicio con las últimas noticias, próximos partidos y resultados; noticias con filtro por tipo y detalle para compartir; equipos y su plantilla; calendario con filtros por equipo y pabellón; clasificaciones y resultados por jornada; páginas del club; privacidad, aviso legal y cookies.
- **Panel de gestión del administrador:** temporadas, categorías, pabellones, personas, equipos y plantillas, competiciones, jornadas, partidos, resultados por sets, clasificaciones, noticias con editor Markdown e imágenes.
- **Seguridad:** entrada con email y contraseña, sesión con refresh token rotado, bloqueo por intentos fallidos y límite de peticiones en la autenticación.
- **Despliegue** en Render y TiDB Cloud con aprobación manual, copia cifrada antes de cada despliegue, migraciones y smoke.
- Copia semanal cifrada de `club_prod` y monitor de caídas cada hora.
- API documentada con Swagger UI y E2E de los flujos de la fase 1.

[0.2.0]: https://github.com/RodrigoSanmartinAlaejos/los-chicharros-vc/compare/v0.1.1...v0.2.0
[0.1.1]: https://github.com/RodrigoSanmartinAlaejos/los-chicharros-vc/compare/v0.1.0...v0.1.1
[0.1.0]: https://github.com/RodrigoSanmartinAlaejos/los-chicharros-vc/releases/tag/v0.1.0
