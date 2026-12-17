# Secuencia: introducir un resultado

Última revisión: 2026-12-12.

Cómo se registra el resultado de un partido y cómo cambia la clasificación. La fase 1 (historias H20 y H21) lo hacía en dos pasos a mano; desde la fase 3 el resultado es set a set y la clasificación se recalcula sola (H38 a H42).

## Fase 1

```mermaid
sequenceDiagram
    autonumber
    participant A as Administrador
    participant N as Navegador (panel)
    participant API as API
    participant DB as Base de datos
    participant V as Visitante
    A->>N: Abre el partido jugado e introduce 3-1
    N->>API: PATCH /api/v1/matches/{id} {status: FINISHED, homeSets: 3, awaySets: 1}
    API->>API: Uno llega a 3 sets y el otro a menos de 3
    alt Marcador imposible
        API-->>N: 400 con el error en el campo
    else Válido
        API->>DB: Guarda estado y sets (y created_by / updated_by)
        API-->>N: 200
    end
    A->>N: Abre la clasificación de la competición y corrige la tabla
    N->>API: PUT /api/v1/competitions/{id}/standings
    API->>API: Valida que no haya números negativos salvo los puntos
    API->>DB: Sustituye las filas de la competición
    API-->>N: 200 con la tabla ordenada
    V->>API: GET /api/v1/competitions/{id}/standings (a través del SSR)
    API-->>V: Tabla por puntos, ganados y cociente de sets
```

- En la fase 1 la clasificación se edita a mano; el resultado y la tabla son dos pasos separados.
- Desde la fase 3, guardar el resultado recalcula la tabla en el servicio de clasificación y deja rastro en el historial de cambios.

## Fase 3: resultado set a set

El entrenador introduce el resultado de su partido la primera vez; el coordinador o el administrador lo corrigen después o registran una incomparecencia. Todo pasa en una sola transacción (RNF-45).

```mermaid
sequenceDiagram
    autonumber
    participant E as Entrenador
    participant N as Navegador (mi área)
    participant API as API (MatchResultService)
    participant SS as StandingService
    participant DB as Base de datos
    participant V as Visitante
    E->>N: Abre el partido de su equipo y escribe los puntos de cada set
    N->>API: PUT /api/v1/matches/{id}/result {sets: [25-20, 23-25, 25-18, 25-22]}
    API->>API: Permiso: rol y partido de uno de sus equipos (Coaching)
    alt No es su equipo, el partido no ha empezado o ya tenía resultado
        API-->>N: 403 (corregir es del coordinador)
    else Puede
        API->>API: Valida cada set (25 o 15 con 2 de ventaja) y que gana quien llega a 3
        alt Set imposible o sets de más
            API-->>N: 400 con el error en sets[n]
        else Válido
            API->>DB: Empieza la transacción
            API->>DB: Sustituye match_sets, calcula homeSets/awaySets y pone FINISHED
            API->>DB: Inserta en audit_log (RESULT_ENTERED, antes null, después el resultado)
            API->>SS: Recalcula la competición del partido
            SS->>DB: Lee sus partidos FINISHED y FORFEITED
            SS->>SS: Puntos, ganados, cocientes, enfrentamientos directos, empates sin resolver y racha
            SS->>DB: Sustituye las filas de standings
            API->>DB: Confirma (si algo falla, no cambia nada)
            API-->>N: 200 con el partido y sus sets
        end
    end
    V->>API: GET /api/v1/competitions/{id}/standings (a través del SSR)
    API-->>V: Tabla ya recalculada, con racha y puntos de sanción
```

- **Corregir** (H40): el coordinador o el administrador usan la misma ruta sobre un partido finalizado; la fila del historial es `RESULT_CORRECTED` y guarda el resultado anterior.
- **Incomparecencia** (H41): `POST /api/v1/matches/{id}/forfeit` con el equipo que no se presentó; el servicio pone 3-0 y 25-0 en cada set, el estado `FORFEITED` y anota `FORFEIT_RECORDED`. El cálculo resta la sanción de la competición.
- **Partido entre rivales** (H42): el coordinador puede enviar solo `homeSets` y `awaySets`; ese partido no cuenta para el cociente de puntos.
- **Anular** un resultado (aplazar o cancelar un partido finalizado con `PATCH /matches/{id}`) también recalcula y deja rastro en el historial.

