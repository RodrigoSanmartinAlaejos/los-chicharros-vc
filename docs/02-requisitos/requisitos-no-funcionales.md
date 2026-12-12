# Requisitos no funcionales

Última revisión: 2026-12-12.

Cómo de bien tiene que funcionar la web, con medidas que se puedan comprobar. Es el entregable del paso 6 de la planificación y vale para todo el proyecto; la columna «Desde» indica la fase en la que empieza a exigirse. El detalle técnico de cada regla está en las [reglas técnicas](../07-desarrollo/reglas-tecnicas.md) y el de las pruebas en la [guía de tests](../07-desarrollo/guia-tests.md).

## Rendimiento

| Id | Requisito | Medida | Cómo se comprueba | Desde |
| --- | --- | --- | --- | --- |
| RNF-01 | Lectura pública rápida con la web despierta | p95 de la API por debajo de 500 ms y p95 de las páginas SSR por debajo de 1 s, con 5 usuarios simultáneos | k6 contra `staging` antes de cada release | F1 |
| RNF-02 | Pocos errores bajo carga | Menos del 1 % de peticiones fallidas en la misma prueba | k6 | F1 |
| RNF-03 | Arranque en frío aceptable | La primera visita tras estar dormida carga en menos de 2 minutos | Monitor de caídas (`monitor-prod.yml`, 120 s de espera) | F1 |
| RNF-04 | Páginas ligeras en móvil | Puntuación de rendimiento de Lighthouse (móvil) de al menos 80 en portada, noticias y clasificación | Lighthouse en Chrome, antes de cada release | F1 |
| RNF-05 | API dentro de la memoria del plan gratuito | Menos del 80 % de 512 MB (unos 410 MB) en uso normal | Línea `Memoria:` del log de la API tras cada despliegue (el panel gratuito de Render no enseña la gráfica) | F1 |
| RNF-44 | Guardar un resultado es rápido | Guardar o corregir un resultado responde en menos de 1 s en `staging`, con el recálculo de la clasificación incluido, en una liga de 8 equipos con todas sus jornadas jugadas | Prueba en `staging` antes de la release (tiempo de la petición en las herramientas del navegador) | F3 |

## Disponibilidad y copias

| Id | Requisito | Medida | Cómo se comprueba | Desde |
| --- | --- | --- | --- | --- |
| RNF-06 | Saber cuándo se cae | Aviso por email tras 2 fallos seguidos del monitor, que comprueba `prod` como mucho una vez por hora | Workflow `monitor-prod.yml` de GitHub Actions | F1 |
| RNF-07 | Recuperar los datos | Copia diaria de TiDB (1 día) y exportación cifrada semanal y antes de cada release (30 días) | Restauración completa en local una vez por fase | F1 |
| RNF-08 | Despliegues seguros | Ningún despliegue a `prod` sin aprobación manual, migraciones correctas y smoke en verde | Workflow de despliegue y `scripts/smoke.sh` | F1 |

## Seguridad

| Id | Requisito | Medida | Cómo se comprueba | Desde |
| --- | --- | --- | --- | --- |
| RNF-09 | Contraseñas protegidas | BCrypt; nunca en logs ni en respuestas | Revisión de código y test de seguridad | F1 |
| RNF-10 | Sesión segura | Access token de 15 min solo en memoria; refresh token en cookie `HttpOnly`, `Secure`, `SameSite=Strict`, con rotación; sesión de 2 h sin actividad y 7 días como máximo | Tests de integración de autenticación | F1 |
| RNF-11 | Frenar la fuerza bruta | 5 fallos por email + IP bloquean 15 min; 20 peticiones por minuto por IP en `/api/v1/auth/**`; respuesta siempre 401 genérica | Tests de integración | F1 |
| RNF-12 | Control de acceso | Cada fila de la [matriz de permisos](matriz-permisos.md) tiene su test que devuelve 401 o 403 a quien no debe | Tests de seguridad (MockMvc) en la CI | F1 |
| RNF-13 | Contenido sin XSS | El HTML de las noticias se sanea en el backend con lista blanca; nunca `bypassSecurityTrustHtml` | Test con `<script>` en el cuerpo (H13) | F1 |
| RNF-14 | Ningún secreto en el repositorio | Secretos solo en variables de entorno; *push protection* activo | Secret scanning de GitHub | F0 |
| RNF-15 | Dependencias al día | Ninguna alerta de seguridad alta o crítica abierta más de 7 días | Alertas de Dependabot | F0 |
| RNF-16 | Revisión antes de publicar | OWASP Top 10 revisado en cada release | Checklist de la release | F1 |
| RNF-37 | Enlaces de cuenta seguros | Los tokens de invitación y de recuperación son aleatorios (256 bits), se guardan solo como hash y sirven una vez; caducan a los 7 días (invitación) y a la hora (recuperación) | Tests de integración (H22, H23, H24) | F2 |
| RNF-38 | No revelar qué emails tienen cuenta | Pedir la recuperación, abrir una invitación caducada y el login responden igual exista o no la cuenta | Tests de integración (H23, H24) | F2 |
| RNF-39 | Contraseñas de todas las cuentas | 12 caracteres o más; cambiarla o recuperarla cierra las demás sesiones | Tests de integración (H23, H24, H29) | F2 |
| RNF-40 | Lo propio se comprueba en el servicio | Un entrenador o un tutor que pide un equipo o un menor que no es suyo recibe 403 o 404, aunque tenga el rol | Tests de integración (H32, H33, H34) | F2 |

## Resultados y clasificación

| Id | Requisito | Medida | Cómo se comprueba | Desde |
| --- | --- | --- | --- | --- |
| RNF-45 | Resultado, clasificación e historial a la vez | Guardar, corregir o anular un resultado, recalcular la clasificación y anotar el historial ocurren en una sola transacción: si algo falla, no cambia nada | Test de integración con un fallo provocado en el recálculo (H40) | F3 |
| RNF-46 | Clasificación reproducible | Recalcular una competición desde cero da exactamente la tabla guardada; los equipos empatados en todos los criterios comparten posición, se muestran por nombre y el resultado nunca depende del orden de la base de datos | Tests unitarios de `StandingService` con cada caso del plan y test de integración que regenera y compara (H39) | F3 |
| RNF-47 | Historial inalterable | El historial de cambios solo se añade: no hay ruta ni pantalla para editarlo o borrarlo, y se conserva aunque se anonimice a quien hizo el cambio (aparece como «Persona eliminada») | Revisión del contrato y test de integración (H40, H43) | F3 |
| RNF-48 | Resultados válidos siempre | Ningún resultado guardado incumple las reglas del set (25 o 15 puntos con 2 de diferencia) ni del partido (gana quien llega a 3); la base de datos lo refuerza con `CHECK` donde se puede | Tests unitarios de la validación y de integración con resultados imposibles (H38) | F3 |

## Emails

| Id | Requisito | Medida | Cómo se comprueba | Desde |
| --- | --- | --- | --- | --- |
| RNF-41 | El envío no bloquea | Los emails se envían en segundo plano; si el proveedor falla, la acción del usuario termina bien y el fallo queda en el log sin datos personales | Test de integración con un `EmailSender` que falla | F2 |
| RNF-42 | Dentro del plan gratuito | Como mucho 300 emails al día entre todos los entornos (límite del plan gratuito de Brevo); el aviso de intentos fallidos, uno por cuenta cada 15 minutos | Panel de Brevo | F2 |
| RNF-43 | Nadie real recibe emails de pruebas | En local van a Mailpit y en `staging` al modo de pruebas de Brevo; solo `prod` los entrega | Configuración por entorno y revisión tras desplegar `staging` | F2 |

## Privacidad (RGPD y menores)

| Id | Requisito | Medida | Cómo se comprueba | Desde |
| --- | --- | --- | --- | --- |
| RNF-17 | Datos mínimos en público | Las personas salen siempre con nombre e inicial del apellido; nunca fecha de nacimiento, teléfono ni email | Test de los DTOs públicos | F1 |
| RNF-18 | Fotos con consentimiento | Sin consentimiento de imagen se muestra un avatar genérico | Test de integración (H04, H14) | F1 |
| RNF-19 | Menores sin cuenta | Un menor nunca tiene `User`; lo gestiona su tutor | Restricción en el modelo ([ADR-003](../adr/003-person-user-split.md)) | F2 |
| RNF-20 | Derecho de acceso y supresión | Exportar los datos de una persona y anonimizarla en menos de 30 días desde la petición | Funcionalidad de la fase 2 y su test | F2 |
| RNF-21 | Logs sin datos personales | Ni contraseñas, ni tokens, ni datos de personas en logs ni en Sentry | Revisión de código | F1 |
| RNF-49 | Asistencia y convocatorias privadas | La asistencia, el motivo de una ausencia y la respuesta a una convocatoria solo los ven el entrenador del equipo, el coordinador, el administrador y la propia persona o su tutor; nunca la parte pública, el tesorero ni los compañeros. El motivo de ausencia es opcional, de 100 caracteres como mucho, y el formulario pide no escribir datos médicos | Tests de los DTOs y de integración por rol (H46, H49, H50, H51) | F3 |
| RNF-50 | Contacto de convocados de otros equipos solo mientras dura | El entrenador ve el teléfono de un jugador de otro equipo (o de sus tutores) solo desde que lo convoca hasta que se juega el partido | Test de integración (H46) | F3 |
| RNF-22 | Información legal | Páginas de privacidad, aviso legal y cookies enlazadas en el pie | H08 | F1 |

## Accesibilidad

| Id | Requisito | Medida | Cómo se comprueba | Desde |
| --- | --- | --- | --- | --- |
| RNF-23 | Nivel WCAG 2.1 AA | Contraste de al menos 4,5:1 en texto y 3:1 en elementos de interfaz ([paleta](paleta-colores.md)) | Paleta comprobada y Lighthouse | F1 |
| RNF-24 | Uso con teclado | Todo se puede usar con teclado, con el foco siempre visible | Prueba manual en cada pantalla nueva | F1 |
| RNF-25 | Puntuación de accesibilidad | Lighthouse (accesibilidad) de al menos 95 en las páginas públicas | Lighthouse antes de cada release | F1 |
| RNF-51 | Pase de lista y resultado en el pabellón | El pase de lista, la convocatoria y el formulario de sets se completan desde un móvil de 360 px, con zonas táctiles de al menos 44 × 44 px y sin teclear más que los puntos de cada set | Prueba manual en móvil y E2E a 390 px | F3 |
| RNF-26 | Plantillas accesibles | Sin errores de `templateAccessibility` de angular-eslint | `frontend-lint` en la CI | F0 |

## Compatibilidad

| Id | Requisito | Medida | Cómo se comprueba | Desde |
| --- | --- | --- | --- | --- |
| RNF-27 | Navegadores | Las dos últimas versiones de Chrome, Edge, Firefox y Safari, y Chrome y Safari en móvil | Prueba manual antes de cada release | F1 |
| RNF-28 | Móvil primero | Todo se ve y se usa bien desde 360 px de ancho, sin desplazamiento horizontal | Herramientas de desarrollo y E2E | F1 |
| RNF-29 | Hora local | Las fechas se guardan en UTC y se muestran en la hora local, también en las páginas renderizadas en el servidor | Test de componentes | F1 |
| RNF-52 | Horario estable con el cambio de hora | El horario semanal se guarda en hora de Canarias (`Atlantic/Canary`): un entrenamiento de las 18:00 sigue a las 18:00 después del cambio de hora; la fecha límite de una convocatoria se cumple a la hora que puso el entrenador | Tests unitarios de la generación de sesiones con fechas a los dos lados del cambio de hora (H47) y de la fecha límite (H45) | F3 |

## SEO

| Id | Requisito | Medida | Cómo se comprueba | Desde |
| --- | --- | --- | --- | --- |
| RNF-30 | Páginas públicas indexables | Las páginas públicas llegan renderizadas desde el servidor con título y descripción propios | Ver el HTML recibido sin JavaScript | F1 |
| RNF-31 | Vista previa al compartir | Las noticias llevan Open Graph (título, resumen e imagen) | Depurador de vista previa de una red social | F1 |
| RNF-32 | `staging` fuera de los buscadores | `noindex` y franja visible «Entorno de pruebas» | Revisión tras desplegar `staging` | F2 |

## Mantenibilidad

| Id | Requisito | Medida | Cómo se comprueba | Desde |
| --- | --- | --- | --- | --- |
| RNF-33 | Tests suficientes | Cobertura de al menos el 70 % en los servicios del backend | JaCoCo en la CI | F1 |
| RNF-34 | Nada entra sin CI | `main` y `develop` solo aceptan PR con las 4 comprobaciones en verde | Rulesets de GitHub | F0 |
| RNF-35 | Fácil de arrancar | Alguien nuevo lo tiene funcionando en menos de 15 minutos siguiendo el README | Prueba en un equipo limpio antes de la v1.0.0 | F5 |
| RNF-36 | Fácil de cambiar de proveedor | Toda la configuración entra por variables de entorno; nada atado al proveedor en el código | Revisión de código | F1 |

## Decisiones

La mayoría de las medidas salen del plan, las pautas, las reglas técnicas y la guía de tests. Estas se añadieron al redactar el documento y se confirmaron el 2026-11-22:

- **RNF-04 y RNF-25:** puntuaciones mínimas de Lighthouse (80 en rendimiento y 95 en accesibilidad).
- **RNF-15:** 7 días como máximo para una alerta de seguridad alta o crítica.
- **RNF-20:** 30 días para atender una petición de acceso o supresión (es el plazo general del RGPD).
- **RNF-27 y RNF-28:** navegadores soportados y ancho mínimo de 360 px.

Revisadas al planificar la fase 2 (2026-12-05):

- **RNF-37 a RNF-43:** nuevos, para las cuentas, la comprobación de lo propio y los emails. Los plazos de los enlaces y la longitud de la contraseña salen de las historias H22 a H24.
- **RNF-03, RNF-05 y RNF-06:** dicen cómo se comprueban de verdad desde la fase 1: el monitor es un workflow de GitHub Actions y la memoria se lee en el log de la API.

Revisada con la primera prueba de k6 (2026-12-06, #125):

- **RNF-01:** 5 usuarios simultáneos en lugar de 20. Con 20, los servicios gratuitos de Render (0,1 CPU cada uno) se saturaban: sin errores, pero con un p95 de 1,7 s en la API y de 4 s en las páginas. Con 5, la prueba sigue midiendo la rapidez con una carga propia de un club pequeño, y gasta menos horas de Render y cuota de TiDB.

Revisadas al planificar la fase 3 (2026-12-12):

- **RNF-44 a RNF-52:** nuevos, para los resultados, la clasificación calculada, el historial de cambios, la privacidad de la asistencia y las convocatorias, el uso en el pabellón y el horario semanal.
- **RNF-46:** el plan no decía qué pasa si dos equipos empatan en todos los criterios. Se sigue la RFEVB, que la Federación Canaria aplica en lo que no regula: tras los cuatro criterios, los cocientes de sets y de puntos solo con los partidos entre los empatados; si aún empatan, comparten posición con el aviso «Empate pendiente de resolver por la federación» (el partido único lo organiza la federación) y se muestran por nombre.
- **RNF-01 y RNF-04:** la clasificación pública con la racha sigue dentro de las mismas medidas; la prueba de k6 de la release ya la incluye.
- **RNF-12:** cubre también las filas nuevas de la matriz de la fase 3 (`ContractRolesIT` las comprueba desde el contrato).
