# Diagramas

Última revisión: 2026-12-12.

Diagramas en Mermaid: GitHub los dibuja al abrir cada fichero. Si un PR cambia un flujo, actualiza su diagrama en el mismo PR.

| Diagrama | Tipo | Fase |
| --- | --- | --- |
| [Casos de uso por rol](casos-de-uso.md) | `flowchart` | Todas |
| [Login del administrador](secuencia-login.md) | `sequenceDiagram` | 1 |
| [Renovación y cierre de sesión](secuencia-sesion.md) | `sequenceDiagram` | 1 |
| [Publicar una noticia](secuencia-publicar-noticia.md) | `sequenceDiagram` | 1 |
| [Introducir un resultado](secuencia-resultado.md) | `sequenceDiagram` | 1 y 3 |
| [Estados de un partido](estados-partido.md) | `stateDiagram-v2` | 1 y 3 |
| [Estados de una noticia](estados-noticia.md) | `stateDiagram-v2` | 1 |
| [Invitación y alta de la cuenta](secuencia-invitacion.md) | `sequenceDiagram` | 2 |
| [Recuperar la contraseña y aviso de intentos fallidos](secuencia-recuperar-contrasena.md) | `sequenceDiagram` | 2 |
| [Acceso por rol](acceso-por-rol.md) | `flowchart` y `sequenceDiagram` | 2 |
| [Convocatoria y respuesta](secuencia-convocatoria.md) | `sequenceDiagram` y `stateDiagram-v2` | 3 |
| [Horario, entrenamientos y pase de lista](secuencia-entrenamientos.md) | `sequenceDiagram` y `stateDiagram-v2` | 3 |

La arquitectura (C4 y capas) está en [03-arquitectura](../03-arquitectura/arquitectura.md) y el modelo de datos en [04-datos](../04-datos/modelo-er.md).
