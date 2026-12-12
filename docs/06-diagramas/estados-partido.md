# Estados: partido

Última revisión: 2026-12-12.

Estados por los que pasa un partido (`matches.status`) y quién los cambia. En la fase 1 todos los cambios los hacía el administrador; desde la fase 2, también el coordinador, y desde la fase 3 el entrenador introduce el primer resultado de los partidos de sus equipos.

```mermaid
stateDiagram-v2
    [*] --> SCHEDULED: Crear partido
    SCHEDULED --> IN_PROGRESS: Empieza (opcional)
    SCHEDULED --> FINISHED: Introducir el resultado (ya empezado)
    IN_PROGRESS --> FINISHED: Introducir el resultado
    SCHEDULED --> POSTPONED: Aplazar
    POSTPONED --> SCHEDULED: Nueva fecha
    SCHEDULED --> CANCELLED: Cancelar
    POSTPONED --> CANCELLED: Cancelar
    SCHEDULED --> FORFEITED: Incomparecencia
    FINISHED --> FORFEITED: Incomparecencia (sustituye el resultado)
    FINISHED --> FINISHED: Corregir el resultado
    FORFEITED --> FINISHED: Corregir el resultado
    FINISHED --> POSTPONED: Anular el resultado y aplazar
    FINISHED --> CANCELLED: Anular el resultado y cancelar
    FINISHED --> [*]
    CANCELLED --> [*]
    FORFEITED --> [*]
```

| Estado | Significado | ¿Cuenta en la clasificación? |
| --- | --- | --- |
| `SCHEDULED` | Programado | No |
| `IN_PROGRESS` | En juego | No |
| `FINISHED` | Terminado, con marcador de sets | Sí |
| `POSTPONED` | Aplazado; espera nueva fecha | No |
| `CANCELLED` | No se jugará | No |
| `FORFEITED` | Un equipo no se presentó: 3-0 (25-0 por set) y puntos de sanción | Sí |

Desde la fase 3:

| Cambio | Quién | Ruta | Historial |
| --- | --- | --- | --- |
| Introducir el resultado por primera vez | Entrenador de uno de los equipos, coordinador o administrador | `PUT /matches/{id}/result` | `RESULT_ENTERED` |
| Corregir un resultado o una incomparecencia | Coordinador o administrador | `PUT /matches/{id}/result` | `RESULT_CORRECTED` |
| Registrar una incomparecencia | Coordinador o administrador | `POST /matches/{id}/forfeit` | `FORFEIT_RECORDED` |
| Aplazar, cancelar o volver a programar | Coordinador o administrador | `PATCH /matches/{id}` | `RESULT_CORRECTED` si tenía resultado |

Cada cambio que entra o sale de `FINISHED` o `FORFEITED` recalcula la clasificación de la competición en la misma transacción (RNF-45).
