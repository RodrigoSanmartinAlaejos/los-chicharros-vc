# Secuencia: convocatoria y respuesta

Última revisión: 2026-12-12.

Cómo convoca el entrenador a un partido, cómo responde el jugador o su tutor y cómo sigue el entrenador las respuestas (historias H44, H45 y H46). Las reglas de privacidad son las de RNF-49 y RNF-50.

```mermaid
sequenceDiagram
    autonumber
    participant E as Entrenador
    participant NE as Navegador del entrenador
    participant API as API (CallUpService)
    participant DB as Base de datos
    participant T as Jugador o tutor
    participant NT as Navegador del jugador o tutor
    E->>NE: Abre un próximo partido de su equipo y pulsa «Convocatoria»
    NE->>API: GET /api/v1/matches/{id}/call-ups/candidates?teamId=…
    API->>API: Permiso: partido sin empezar de uno de sus equipos (Coaching)
    API-->>NE: Su plantilla (marcada) y, al buscar, jugadores de otros equipos del club
    E->>NE: Elige 10 de su plantilla y 1 de la categoría inferior y pone la fecha límite
    NE->>API: PUT /api/v1/matches/{id}/call-ups {teamId, respondBy, personIds}
    API->>API: Fecha límite posterior a ahora y anterior al partido, jugadores del club de la temporada
    alt Fecha o jugador no válidos
        API-->>NE: 400 con el error en el campo
    else Válido
        API->>DB: Añade los nuevos (PENDING), quita los que ya no están y cambia la fecha límite
        API-->>NE: 200 con la convocatoria y el recuento
    end
    T->>NT: Abre su área
    NT->>API: GET /api/v1/me/call-ups?status=pending
    API->>DB: Convocatorias de su persona y de sus menores
    API-->>NT: Pendientes, con partido, equipo y fecha límite
    T->>NT: Responde «No asisto» con el comentario «tengo examen»
    NT->>API: PUT /api/v1/call-ups/{id} {response: NOT_ATTENDING, comment}
    API->>API: Es suya o de un menor a su cargo (si no, 404)
    alt Pasó la fecha límite
        API-->>NT: 409 «El plazo para responder terminó el …»
    else Dentro del plazo
        API->>DB: Guarda respuesta, comentario, respondedAt y responded_by
        API-->>NT: 200
    end
    E->>NE: Vuelve a abrir la convocatoria
    NE->>API: GET /api/v1/matches/{id}/call-ups
    API->>DB: Convocados con su respuesta, comentario y tutores
    API->>API: Teléfonos de los de otros equipos solo si el partido no ha empezado
    API-->>NE: Recuento (asisten, no asisten, pendientes) y lista con contactos
```

- Cambiar la convocatoria (añadir o quitar convocados, mover la fecha límite) es la misma `PUT`; quien sigue en la lista conserva su respuesta.
- El coordinador y el administrador usan las mismas rutas desde el panel, para cualquier equipo del club.
- Los recordatorios por email de las convocatorias llegan en la fase 4.

## Estados de una convocatoria

Estados de cada fila de `call_ups`.

```mermaid
stateDiagram-v2
    [*] --> PENDING: El entrenador convoca
    PENDING --> ATTENDING: Responde «Asisto»
    PENDING --> NOT_ATTENDING: Responde «No asisto»
    ATTENDING --> NOT_ATTENDING: Cambia de opinión (antes de la fecha límite)
    NOT_ATTENDING --> ATTENDING: Cambia de opinión (antes de la fecha límite)
    PENDING --> [*]: El entrenador lo quita de la lista
    ATTENDING --> [*]: El entrenador lo quita de la lista
    NOT_ATTENDING --> [*]: El entrenador lo quita de la lista
```

| Momento | Qué cambia |
| --- | --- |
| Hasta la fecha límite | El jugador o su tutor puede responder y cambiar la respuesta |
| Después de la fecha límite | La respuesta queda fija (409); una convocatoria sin responder se queda en `PENDING` |
| Desde el inicio del partido | Ya no se puede cambiar la lista y deja de verse el teléfono de los convocados de otros equipos (RNF-50) |
