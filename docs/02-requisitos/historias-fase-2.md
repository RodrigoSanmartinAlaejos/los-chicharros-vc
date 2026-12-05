# Historias de usuario de la fase 2

Última revisión: 2026-12-05.

Backlog de la fase 2 (autenticación y roles), entregable del paso 5 de la planificación. Cada historia es también un issue en GitHub con la plantilla de historia de usuario, en el milestone «Fase 2: Autenticación y roles». Siguen la numeración de la [fase 1](historias-fase-1.md). Los permisos de cada acción están en la [matriz de permisos](matriz-permisos.md) y los casos de uso en el [diagrama por rol](../06-diagramas/casos-de-uso.md).

Las rutas de pantalla y de API son una propuesta: se fijan en el contrato OpenAPI (paso 9) y en los wireframes (paso 11). Las tareas técnicas de la fase (`staging`, envío de emails con Brevo, tests de seguridad por rol, usuarios de demo y E2E) no son historias: se crean en el paso 12, al planificar los sprints.

## Resumen

| Id | Historia | MoSCoW | Puntos |
| --- | --- | --- | --- |
| H22 | Invitar a una persona a crear su cuenta | Must | 5 |
| H23 | Aceptar la invitación y crear la contraseña | Must | 3 |
| H24 | Recuperar la contraseña | Must | 3 |
| H25 | Aviso por email de intentos fallidos | Should | 2 |
| H26 | Gestionar usuarios y roles | Must | 5 |
| H27 | Entrar con mi cuenta y llegar a mi área | Must | 3 |
| H28 | Panel de gestión según el rol | Must | 8 |
| H29 | Ver y editar mi perfil | Must | 3 |
| H30 | Mis equipos y mis próximos partidos | Must | 3 |
| H31 | Registrar tutelas | Must | 3 |
| H32 | Gestionar a mis menores | Must | 5 |
| H33 | Área de entrenador | Must | 5 |
| H34 | Publicar avisos | Must | 5 |
| H35 | Leer mis avisos | Must | 3 |
| H36 | Exportar mis datos | Should | 3 |
| H37 | Pedir y atender el borrado de mis datos | Should | 5 |

Total: 16 historias y 64 puntos.

## H22. Invitar a una persona a crear su cuenta

Como **administrador** quiero **crear la cuenta de una persona del club e invitarla por email** para **que entre en la web sin que yo conozca su contraseña**.

**MoSCoW:** Must · **Puntos:** 5

**Diseño:** `/gestion/usuarios`; `POST /api/v1/admin/users` (persona, email y roles) y `POST /api/v1/admin/users/{id}/invitation` para reenviar; tablas `users` (con `person_id`), `user_roles` y `account_tokens` (tipo `INVITATION`, 7 días, se guarda solo su hash); email con el enlace `/invitacion?token=…`. Matriz: «Crear, desactivar e invitar usuarios» (Adm).

**Criterios de aceptación**

- **Dado** que una persona adulta no tiene cuenta, **cuando** creo su usuario con su email y el rol de socio, **entonces** se crea la cuenta sin contraseña y le llega un email con un enlace para crearla.
- **Dado** que la persona es menor, **cuando** intento crearle una cuenta, **entonces** veo un error: los menores no tienen cuenta (RNF-19).
- **Dado** que el email ya lo usa otra cuenta, **cuando** guardo, **entonces** veo un error en el campo y no se crea nada.
- **Dado** que la invitación ha caducado o se perdió, **cuando** pulso «Reenviar invitación», **entonces** llega un enlace nuevo y el anterior deja de servir.

## H23. Aceptar la invitación y crear la contraseña

Como **persona invitada** quiero **crear mi contraseña desde el enlace del email** para **empezar a usar mi cuenta**.

**MoSCoW:** Must · **Puntos:** 3

**Diseño:** Página `/invitacion?token=…`; `POST /api/v1/auth/invitation/accept` con el token y la contraseña (12 caracteres o más); el token se marca como usado. Matriz: «Aceptar su invitación y crear su contraseña».

**Criterios de aceptación**

- **Dado** que abro el enlace de mi invitación, **cuando** escribo una contraseña válida dos veces y la guardo, **entonces** mi cuenta queda activa y entro con mi sesión iniciada.
- **Dado** que el enlace ha caducado o ya se usó, **cuando** lo abro, **entonces** veo un mensaje que me pide una invitación nueva al club, sin decir si el email existe.
- **Dado** que la contraseña tiene menos de 12 caracteres, **cuando** la guardo, **entonces** veo el error junto al campo.

## H24. Recuperar la contraseña

Como **usuario con cuenta** quiero **poner una contraseña nueva si olvido la mía** para **volver a entrar sin pedírselo al administrador**.

**MoSCoW:** Must · **Puntos:** 3

**Diseño:** Páginas `/recuperar-contrasena` y `/nueva-contrasena?token=…`; `POST /api/v1/auth/password-reset` (siempre 202) y `POST /api/v1/auth/password-reset/confirm`; `account_tokens` de tipo `PASSWORD_RESET` (1 hora, un solo uso); al cambiarla se cierran todas las sesiones abiertas. Matriz: «Recuperar su contraseña por email».

**Criterios de aceptación**

- **Dado** que escribo el email de mi cuenta, **cuando** pido recuperar la contraseña, **entonces** me llega un enlace que caduca en una hora.
- **Dado** que escribo un email que no tiene cuenta, **cuando** lo pido, **entonces** veo el mismo mensaje que si existiera y no se envía nada.
- **Dado** que pongo una contraseña nueva desde el enlace, **cuando** la guardo, **entonces** puedo entrar con ella y las sesiones que tenía abiertas en otros dispositivos se cierran.

## H25. Aviso por email de intentos fallidos

Como **usuario con cuenta** quiero **recibir un email si alguien falla varias veces al entrar con mi email** para **cambiar la contraseña si no fui yo**.

**MoSCoW:** Should · **Puntos:** 2

**Diseño:** Se engancha al bloqueo de H11 (`LoginAttempts`): al quinto fallo seguido se envía un email con la fecha y un enlace a `/recuperar-contrasena`; como mucho uno por cuenta cada 15 minutos. Sin la IP ni la contraseña probada (RNF-21).

**Criterios de aceptación**

- **Dado** que alguien falla 5 veces seguidas con mi email, **cuando** se bloquea el acceso, **entonces** me llega un email que lo avisa y enlaza a la recuperación de contraseña.
- **Dado** que siguen fallando durante el bloqueo, **cuando** pasan los intentos, **entonces** no me llega más de un email cada 15 minutos.
- **Dado** que el email no tiene cuenta, **cuando** fallan 5 veces con él, **entonces** no se envía nada.

## H26. Gestionar usuarios y roles

Como **administrador** quiero **ver las cuentas, desactivarlas y cambiar sus roles** para **que cada persona tenga solo los permisos que necesita**.

**MoSCoW:** Must · **Puntos:** 5

**Diseño:** `/gestion/usuarios` (solo admin); `GET`, `PATCH` de `/api/v1/admin/users` y `PUT /api/v1/admin/users/{id}/roles`; desactivar revoca sus refresh tokens. Matriz: «Crear, desactivar e invitar usuarios» y «Asignar y quitar roles» (Adm).

**Criterios de aceptación**

- **Dado** que hay cuentas, **cuando** abro la lista, **entonces** veo el nombre, el email, los roles, si está activa y si tiene la invitación pendiente, y puedo buscar por nombre o email.
- **Dado** que desactivo una cuenta, **cuando** su dueño intenta entrar o renovar la sesión, **entonces** recibe 401 y sus sesiones abiertas dejan de servir.
- **Dado** que añado el rol de entrenador a una cuenta, **cuando** su dueño vuelve a entrar, **entonces** ve también el área de entrenador.
- **Dado** que soy el único administrador activo, **cuando** intento quitarme el rol o desactivarme, **entonces** veo un error y no cambia nada.

## H27. Entrar con mi cuenta y llegar a mi área

Como **usuario con cuenta** quiero **entrar con mi email y mi contraseña y llegar a lo que me corresponde** para **no tener que buscarlo**.

**MoSCoW:** Must · **Puntos:** 3

**Diseño:** La página `/login` de H09 sirve a todos los roles; el access token lleva todos los roles de la cuenta; tras entrar, los roles de gestión van a `/gestion` y el resto a `/mi-area`; la cabecera pública muestra «Mi área» con sesión. Se apoya en H09, H10 y H11.

**Criterios de aceptación**

- **Dado** que soy socio, **cuando** entro, **entonces** llego a `/mi-area` y no veo el enlace al panel de gestión.
- **Dado** que soy coordinador y entrenador, **cuando** entro, **entonces** llego a `/gestion` y puedo pasar a mi área de entrenador desde el menú.
- **Dado** que no he iniciado sesión, **cuando** abro `/mi-area`, **entonces** me lleva a `/login` y, al entrar, vuelvo a donde iba.

## H28. Panel de gestión según el rol

Como **coordinador, comunicación o tesorero** quiero **entrar al panel y ver solo mis secciones** para **trabajar en lo mío sin tocar lo de otros**.

**MoSCoW:** Must · **Puntos:** 8

**Diseño:** `ADMIN_NAV` filtrado por rol; guardas de ruta por rol en `/gestion`; `@PreAuthorize` de cada endpoint de la fase 1 cambiado de solo admin a los roles de la matriz (comunicación: noticias e imágenes; coordinador: personas, equipos, plantillas, entrenadores, competiciones, partidos; tesorero: nada de la fase 1 todavía); test de seguridad de cada fila de la matriz.

**Criterios de aceptación**

- **Dado** que soy de comunicación, **cuando** entro al panel, **entonces** solo veo «Noticias» y puedo crear, publicar y retirar noticias.
- **Dado** que soy coordinador, **cuando** entro al panel, **entonces** veo personas, equipos, competiciones y partidos, pero no noticias ni configuración.
- **Dado** que soy de comunicación, **cuando** llamo a la API para crear un partido, **entonces** recibo 403.
- **Dado** que soy coordinador, **cuando** abro `/gestion/configuracion` escribiendo la ruta, **entonces** veo que no tengo acceso y la API responde 403.

## H29. Ver y editar mi perfil

Como **usuario con cuenta** quiero **ver y corregir mis datos y cambiar mi contraseña** para **que el club tenga mis datos al día**.

**MoSCoW:** Must · **Puntos:** 3

**Diseño:** `/mi-area/perfil`; `GET` y `PUT /api/v1/me` (teléfono y datos de contacto de su persona; el email lo cambia el administrador) y `PUT /api/v1/me/password` (pide la actual; cierra las demás sesiones); `people` gana `phone`. Matriz: «Ver y editar su perfil y cambiar su contraseña».

**Criterios de aceptación**

- **Dado** que entro en mi perfil, **cuando** cambio mi teléfono y guardo, **entonces** el cambio queda guardado y lo ve el coordinador.
- **Dado** que cambio mi contraseña escribiendo bien la actual, **cuando** guardo, **entonces** la nueva sirve y las sesiones de otros dispositivos se cierran.
- **Dado** que escribo mal la contraseña actual, **cuando** guardo, **entonces** veo un error y no cambia.

## H30. Mis equipos y mis próximos partidos

Como **socio o tutor** quiero **ver en mi área mis equipos y mis próximos partidos** (o los de mis menores) para **saber cuándo y dónde se juega**.

**MoSCoW:** Must · **Puntos:** 3

**Diseño:** `/mi-area`; `GET /api/v1/me/teams` y `/api/v1/me/matches`: los equipos donde la persona de la cuenta, o un menor a su cargo, tiene una pertenencia en la temporada activa. Matriz: «Ver sus equipos y próximos partidos».

**Criterios de aceptación**

- **Dado** que juego en un equipo, **cuando** abro mi área, **entonces** veo el equipo y sus próximos 5 partidos con fecha, hora, rival y pabellón.
- **Dado** que soy tutor de dos menores en equipos distintos, **cuando** abro mi área, **entonces** veo los dos equipos y sus partidos, con el nombre de cada menor.
- **Dado** que no estoy en ningún equipo de la temporada activa, **cuando** abro mi área, **entonces** veo un mensaje que lo explica.

## H31. Registrar tutelas

Como **coordinador** quiero **indicar qué adulto es tutor de cada menor** para **que el tutor gestione a sus menores desde su cuenta**.

**MoSCoW:** Must · **Puntos:** 3

**Diseño:** En la ficha de la persona en `/gestion/personas`; `GET`, `POST` y `DELETE` de `/api/v1/people/{id}/guardians`; tabla `guardianships` (tutor adulto, menor, relación); al tener una tutela, la cuenta del tutor recibe el rol `GUARDIAN`. Matriz: «Registrar tutelas» (Coo, Adm).

**Criterios de aceptación**

- **Dado** que un menor no tiene tutor, **cuando** le asigno un adulto como madre, padre o tutor legal, **entonces** la tutela queda guardada y el adulto ve al menor en su área.
- **Dado** que intento poner como tutor a otro menor, **cuando** guardo, **entonces** veo un error.
- **Dado** que quito la última tutela de un adulto, **cuando** guardo, **entonces** su cuenta pierde el rol de tutor.

## H32. Gestionar a mis menores

Como **tutor** quiero **ver y corregir los datos de mis menores y dar o retirar su consentimiento de imagen** para **decidir lo que el club guarda y muestra de ellos**.

**MoSCoW:** Must · **Puntos:** 5

**Diseño:** `/mi-area/menores`; `GET /api/v1/me/dependants` y `PUT /api/v1/me/dependants/{id}` (datos de contacto y `imageConsent`); el servicio comprueba la tutela, no basta con el rol. El socio adulto da o retira su propio consentimiento desde su perfil. Matriz: «Ver y editar los datos de sus menores a cargo» y «Dar o retirar el consentimiento de imagen».

**Criterios de aceptación**

- **Dado** que soy tutor de un menor, **cuando** abro mis menores, **entonces** veo sus datos, sus equipos y si hay consentimiento de imagen.
- **Dado** que retiro el consentimiento de imagen, **cuando** guardo, **entonces** la web pública deja de mostrar su foto y enseña el avatar genérico.
- **Dado** que pido por la API los datos de un menor que no es mío, **cuando** llega la petición, **entonces** recibo 404.

## H33. Área de entrenador

Como **entrenador** quiero **ver mis equipos con los datos privados de la plantilla y cambiar dorsales y posiciones** para **organizar al equipo y saber a quién llamar**.

**MoSCoW:** Must · **Puntos:** 5

**Diseño:** `/mi-area/equipos/{id}`; `GET /api/v1/teams/{id}/roster` (apellidos, teléfono y tutores) y `PATCH` del dorsal y la posición de H17; `PUT` y `DELETE` de `/api/v1/people/{id}/photo` y `/api/v1/teams/{id}/crest` de H14; el servicio comprueba que es entrenador de ese equipo (pertenencia `COACH`). Matriz: «Ver la plantilla con datos privados», «Editar datos deportivos de un jugador» y «Subir foto de un jugador o escudo de un equipo» (Ent sobre lo suyo, Coo, Adm).

**Criterios de aceptación**

- **Dado** que entreno un equipo, **cuando** abro su plantilla, **entonces** veo cada jugador con apellidos, teléfono y, si es menor, el teléfono de sus tutores.
- **Dado** que cambio el dorsal de un jugador a uno libre, **cuando** guardo, **entonces** se ve también en la ficha pública del equipo.
- **Dado** que pido la plantilla de un equipo que no entreno, **cuando** llega la petición, **entonces** recibo 403.
- **Dado** que entreno un equipo, **cuando** cambio la foto de uno de sus jugadores o su escudo, **entonces** se guarda, y en un equipo que no entreno recibo 403.

## H34. Publicar avisos

Como **entrenador, coordinador, comunicación o tesorero** quiero **publicar un aviso al club, a un equipo o a una persona** para **comunicar algo privado sin usar grupos de mensajería**.

**MoSCoW:** Must · **Puntos:** 5

**Diseño:** `/gestion/avisos` y, para el entrenador, desde su equipo en `/mi-area`; `POST`, `GET` y `DELETE` de `/api/v1/announcements`; tabla `announcements` con `audience` y su `CHECK`; texto plano, sin imágenes. Quién puede a qué destinatario, según la matriz: club (Coo, Com, Adm), equipo (Ent en lo suyo, Coo, Adm), persona (Ent en lo suyo, Coo, Tes, Adm).

**Criterios de aceptación**

- **Dado** que soy entrenador de un equipo, **cuando** publico un aviso a ese equipo, **entonces** lo ven sus jugadores, los tutores de sus menores y sus entrenadores.
- **Dado** que soy entrenador, **cuando** intento publicar un aviso a todo el club o a un equipo que no entreno, **entonces** recibo 403.
- **Dado** que publico un aviso a un menor, **cuando** se guarda, **entonces** lo ven sus tutores.
- **Dado** que me equivoqué, **cuando** borro un aviso mío, **entonces** deja de verse.

## H35. Leer mis avisos

Como **usuario con cuenta** quiero **ver los avisos que me corresponden en mi área** para **no perderme nada del club ni de mi equipo**.

**MoSCoW:** Must · **Puntos:** 3

**Diseño:** `/mi-area` (los últimos) y `/mi-area/avisos` (todos, paginados); `GET /api/v1/me/announcements`: los del club, los de mis equipos y los de mis menores, y los dirigidos a mí o a mis menores. Matriz: «Ver los avisos privados que le corresponden».

**Criterios de aceptación**

- **Dado** que hay avisos al club, a mi equipo y a otro equipo, **cuando** abro mis avisos, **entonces** veo los del club y los de mi equipo, pero no los del otro.
- **Dado** que soy tutor, **cuando** abro mis avisos, **entonces** veo también los de los equipos de mis menores y los dirigidos a ellos, con el nombre del menor.
- **Dado** que no he iniciado sesión, **cuando** pido los avisos a la API, **entonces** recibo 401.

## H36. Exportar mis datos

Como **usuario con cuenta** quiero **descargar todo lo que el club guarda de mí y de mis menores** para **ejercer mi derecho de acceso**.

**MoSCoW:** Should · **Puntos:** 3

**Diseño:** Botón en `/mi-area/perfil`; `GET /api/v1/me/export` devuelve un JSON con mi persona, mi cuenta (sin la contraseña), mis pertenencias, mis tutelas, mis menores y los avisos dirigidos a mí. RNF-20. Matriz: «Pedir la exportación o el borrado de sus datos».

**Criterios de aceptación**

- **Dado** que pulso «Descargar mis datos», **cuando** termina, **entonces** recibo un fichero JSON con mis datos y los de mis menores.
- **Dado** que reviso el fichero, **cuando** lo abro, **entonces** no aparecen la contraseña, los tokens ni datos de otras personas.

## H37. Pedir y atender el borrado de mis datos

Como **usuario con cuenta** quiero **pedir que el club borre mis datos** para **ejercer mi derecho de supresión**, y como **administrador** quiero **atender esas peticiones** para **cumplir en menos de 30 días**.

**MoSCoW:** Should · **Puntos:** 5

**Diseño:** Botón en `/mi-area/perfil` y lista en `/gestion/usuarios`; `POST /api/v1/me/deletion-request` y `POST /api/v1/admin/deletion-requests/{id}/complete`; atenderla anonimiza la persona (nombre «Persona eliminada», sin teléfono, fecha ni foto), desactiva la cuenta y conserva los partidos y clasificaciones. RNF-20. Matriz: «Atender una petición de exportación o borrado de datos» (Adm).

**Criterios de aceptación**

- **Dado** que pido el borrado de mis datos, **cuando** lo confirmo, **entonces** el administrador ve la petición con su fecha y el plazo de 30 días.
- **Dado** que el administrador atiende la petición, **cuando** termina, **entonces** mi cuenta queda desactivada, mi nombre ya no aparece en ningún sitio y los resultados de mis equipos siguen intactos.
- **Dado** que una petición lleva más de 25 días sin atender, **cuando** el administrador abre la lista, **entonces** la ve destacada.
