# Secuencia: horario, entrenamientos y pase de lista

Última revisión: 2026-12-12.

Cómo el horario semanal de un equipo genera sus entrenamientos, cómo se mueve o cancela uno suelto y cómo se pasa lista (historias H47, H48 y H49). Las horas del horario son de Canarias y las sesiones se guardan en UTC (RNF-52).

```mermaid
sequenceDiagram
    autonumber
    participant E as Entrenador
    participant N as Navegador (mi área)
    participant API as API (TrainingService)
    participant DB as Base de datos
    E->>N: Pestaña «Entrenamientos»: lunes 18:00, 90 min, Pabellón del Puerto
    N->>API: POST /api/v1/teams/{id}/training-schedules {dayOfWeek: 1, startTime: "18:00", …}
    API->>API: Permiso: uno de sus equipos (Coaching), duración de 15 a 300 min
    API->>DB: Guarda la franja
    loop Cada lunes desde hoy hasta el final de la temporada
        API->>API: 18:00 en Atlantic/Canary → instante UTC de ese día
        API->>DB: Inserta la sesión (si ya existe con esa franja y hora, no la duplica)
    end
    API-->>N: 201 con la franja
    E->>N: Cambia el lunes por el martes
    N->>API: PUT /api/v1/training-schedules/{id}
    API->>DB: Borra las sesiones futuras de la franja sin lista pasada y crea las de los martes
    API-->>N: 200
    E->>N: Cancela el entrenamiento del 8 de diciembre (festivo)
    N->>API: PATCH /api/v1/trainings/{id} {cancelled: true}
    API->>DB: Lo marca cancelado y le quita la franja, para que no se rehaga
    API-->>N: 200
    E->>N: El día del entrenamiento abre la lista
    N->>API: GET /api/v1/trainings/{id}/attendance
    API-->>N: Jugadores de la plantilla por dorsal, sin marcar
    E->>N: Marca 11 presentes y 1 ausente («viaje familiar»)
    N->>API: PUT /api/v1/trainings/{id}/attendance [{personId, present, absenceReason}, …]
    alt Sesión futura o cancelada
        API-->>N: 409
    else Alguien no es jugador de la plantilla o motivo con presente
        API-->>N: 400 con el error en la fila
    else Válido
        API->>DB: Sustituye las filas de la sesión y pone attendance_taken_at la primera vez
        API-->>N: 200 con la lista
    end
```

- Las estadísticas de H50 (`GET /teams/{id}/stats`) y la asistencia de H51 (`GET /me/attendance`) cuentan solo las sesiones no canceladas con lista pasada.
- El coordinador y el administrador usan las mismas rutas desde el panel, para cualquier equipo.

## Estados de un entrenamiento

Una sesión de `training_sessions` no tiene columna de estado: estos estados salen de `schedule_id`, `cancelled` y `attendance_taken_at`.

```mermaid
stateDiagram-v2
    [*] --> DelHorario: La genera una franja
    [*] --> Suelta: El entrenador la añade
    DelHorario --> Suelta: Se mueve (cambia día, hora, duración o pabellón)
    DelHorario --> Cancelada: Se cancela
    Suelta --> Cancelada: Se cancela
    Cancelada --> Suelta: Se reactiva
    DelHorario --> ListaPasada: Se pasa lista (desde su día)
    Suelta --> ListaPasada: Se pasa lista (desde su día)
    ListaPasada --> ListaPasada: Se corrige la lista
    DelHorario --> [*]: Se cambia o quita su franja (solo si es futura)
```

| Estado | Cómo se reconoce | ¿Cuenta para la asistencia? |
| --- | --- | --- |
| Del horario | `schedule_id` con valor, sin cancelar ni lista | No, todavía |
| Suelta | `schedule_id` nulo, sin cancelar ni lista | No, todavía |
| Cancelada | `cancelled = true` | Nunca |
| Lista pasada | `attendance_taken_at` con valor | Sí; ya no se puede mover (409) |
