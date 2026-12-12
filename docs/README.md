# Documentación del proyecto

Última revisión: 2026-12-12.

Toda la documentación del club vive aquí, en Markdown, y se cambia con un PR como el código.

| Documento | Qué contiene |
| --- | --- |
| [Plan del proyecto](00-plan/plan-proyecto.md) | Qué se construye: fases, modelo de datos, endpoints y decisiones |
| [Pautas del proyecto](00-plan/pautas-proyecto.md) | Cómo se trabaja: issues, ramas, PRs, documentación y Definition of Done |
| [Plan de sprints de la fase 1](00-plan/sprints-fase-1.md) | Capacidad, sprints con su objetivo y puntos, y tareas técnicas |
| [Plan de sprints de la fase 2](00-plan/sprints-fase-2.md) | Sprints 11 a 17, tareas técnicas T16-T21 y revisión completa de la fase 2 |
| [Plan de sprints de la fase 3](00-plan/sprints-fase-3.md) | Sprints 18 a 23, tareas técnicas T22-T23 y revisión completa de la fase 3 |
| [Visión y alcance](01-vision/vision.md) | Problema, objetivos, usuarios, alcance por fases y criterios de éxito |
| [Ficha del club](01-vision/club.md) | Datos del club ficticio, escudo, pabellones, categorías, competiciones y rivales de ejemplo |
| [Glosario](01-vision/glosario.md) | Términos del dominio y su nombre en el código |
| [Historias de usuario de la fase 1](02-requisitos/historias-fase-1.md) | Backlog del MVP: 21 historias con criterios de aceptación, prioridad y puntos |
| [Historias de usuario de la fase 2](02-requisitos/historias-fase-2.md) | Backlog de autenticación y roles: 16 historias con criterios de aceptación, prioridad y puntos |
| [Historias de usuario de la fase 3](02-requisitos/historias-fase-3.md) | Backlog de funciones de equipo: 15 historias con criterios de aceptación, prioridad y puntos |
| [Matriz de permisos](02-requisitos/matriz-permisos.md) | Qué puede hacer cada rol |
| [Requisitos no funcionales](02-requisitos/requisitos-no-funcionales.md) | Rendimiento, seguridad, privacidad, accesibilidad, compatibilidad, SEO y mantenibilidad, con medidas comprobables |
| [Casos de uso por rol](06-diagramas/casos-de-uso.md) | Diagramas de lo que puede hacer cada rol, con la fase en la que llega cada caso |
| [Diagramas de flujos y estados](06-diagramas/README.md) | Secuencias de login, sesión, publicar noticia e introducir resultado; estados de partido y noticia |
| [Paleta de colores](02-requisitos/paleta-colores.md) | Colores Atlántico y arena, variables CSS y reglas de contraste |
| [Wireframes y guía visual](02-requisitos/wireframes.md) | Bocetos de las pantallas de la fase 1, navegación y tipografía |
| [Arquitectura](03-arquitectura/arquitectura.md) | Diagramas C4 de contexto y contenedores, capas del backend y estructura del frontend |
| [Modelo entidad-relación](04-datos/modelo-er.md) | Diagrama de todas las tablas del proyecto, por fases |
| [Diccionario de datos de la fase 1](04-datos/diccionario-fase-1.md) | Cada tabla y columna de la fase 1, con tipos, reglas y orden de las migraciones |
| [Diccionario de datos de la fase 2](04-datos/diccionario-fase-2.md) | Tablas nuevas y cambiadas de la fase 2 (cuentas, roles, tutelas, avisos y peticiones de borrado) |
| [Diccionario de datos de la fase 3](04-datos/diccionario-fase-3.md) | Tablas nuevas y cambiadas de la fase 3 (sets, historial de cambios, convocatorias, horario, entrenamientos y asistencia; clasificación calculada) |
| [Datos de ejemplo](04-datos/datos-ejemplo.md) | Temporada 2026-27 ficticia en CSV (equipos, personas, partidos, clasificación y noticias), su generador y sus reglas |
| [Imágenes de ejemplo](assets/imagenes/README.md) | Ilustraciones propias para portada, equipos, personas y noticias, con su licencia |
| [API REST](05-api/README.md) | Convenciones, errores y contrato OpenAPI vigente (hasta la fase 3) |
| [Reglas técnicas](07-desarrollo/reglas-tecnicas.md) | Cómo se escribe el código, entornos, ramas y bases de datos |
| [Decisiones de arquitectura (ADR)](adr/README.md) | Por qué se tomó cada decisión técnica importante |
| [Guía de tests](07-desarrollo/guia-tests.md) | Cómo se escriben y se ejecutan los tests: unitarios, integración, seguridad, frontend, E2E, smoke y rendimiento |
| [Despliegue](07-desarrollo/despliegue.md) | Producción en Render y TiDB Cloud Starter: cuentas, base de datos, servicios, variables y primer despliegue |
