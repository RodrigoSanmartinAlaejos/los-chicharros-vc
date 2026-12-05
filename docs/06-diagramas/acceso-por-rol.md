# Flujo: acceso por rol

Última revisión: 2026-12-05.

Qué comprueba cada capa cuando alguien con sesión abre una página o llama a la API (historias H27, H28 y H33; RNF-12 y RNF-40). Los roles posibles son `ADMIN`, `COORDINATOR`, `COMMUNICATIONS`, `TREASURER`, `COACH`, `GUARDIAN` y `MEMBER`; una cuenta puede tener varios. Qué puede hacer cada uno está en la [matriz de permisos](../02-requisitos/matriz-permisos.md) y, por operación, en `x-roles` y `x-own-roles` del [contrato](../05-api/openapi-fase-2.yaml).

## Después de entrar

```mermaid
flowchart TD
    L["Login o invitación aceptada<br/>access token con todos los roles"] --> R{"¿Venía de una página protegida?<br/>(returnUrl)"}
    R -- "Sí, y sus roles la permiten" --> V["Vuelve a esa página"]
    R -- "No" --> G{"¿Tiene un rol de gestión?<br/>ADMIN, COORDINATOR,<br/>COMMUNICATIONS o TREASURER"}
    G -- "Sí" --> P["/gestion<br/>menú filtrado por rol"]
    G -- "No" --> MA["/mi-area"]
    P -. "también COACH, GUARDIAN o MEMBER" .-> MA
```

- La cabecera pública muestra «Mi área» con sesión; el menú de `/gestion` enlaza a `/mi-area` si la cuenta tiene también roles personales.
- La primera sección de `/gestion` es la primera del menú que permiten sus roles (comunicación llega a Noticias; coordinador, a Equipos).

## Cada petición a la API

```mermaid
flowchart TD
    Q["Petición a /api/v1/…"] --> PUB{"¿Ruta pública?<br/>(GET públicos y /auth/**)"}
    PUB -- "Sí" --> OK["Se atiende"]
    PUB -- "No" --> T{"¿Access token válido?<br/>firma, emisor y caducidad"}
    T -- "No" --> E401["401"]
    T -- "Sí" --> X{"¿Tiene un rol de x-roles?<br/>(@PreAuthorize)"}
    X -- "Sí" --> OK
    X -- "No" --> O{"¿Tiene un rol de x-own-roles?"}
    O -- "No" --> E403["403"]
    O -- "Sí" --> S{"El servicio comprueba<br/>que el registro es suyo"}
    S -- "Su equipo, su menor<br/>o lo que escribió" --> OK
    S -- "Equipo o aviso ajeno" --> E403
    S -- "Menor ajeno" --> E404["404 (no confirma que exista)"]
```

## Ejemplo: entrenador que abre la plantilla de un equipo

```mermaid
sequenceDiagram
    autonumber
    actor E as Entrenador
    participant N as Navegador (Angular)
    participant API as API (Spring Boot)
    participant DB as Base de datos
    E->>N: Abre /mi-area/equipos/12
    N->>N: Guarda de ruta: ¿sesión con COACH, COORDINATOR o ADMIN?
    alt Sin sesión
        N-->>E: /login?returnUrl=/mi-area/equipos/12
    else Con el rol
        N->>API: GET /api/v1/teams/12/roster (Bearer)
        API->>API: JWT válido y COACH está en x-own-roles
        API->>DB: ¿Tiene una pertenencia COACH en el equipo 12?
        alt Es su equipo
            API->>DB: Plantilla con apellidos, teléfonos y tutores
            API-->>N: 200
            N-->>E: Plantilla con dorsal y posición editables
        else No lo es
            API-->>N: 403
            N-->>E: «No tienes acceso a este equipo»
        end
    end
```

- **Los roles viajan en el access token** y se leen al entrar: un rol añadido o quitado se nota al volver a entrar o, como mucho, al renovar el token (15 minutos). Desactivar una cuenta revoca sus refresh tokens, así que deja de renovar en ese momento (H26).
- **La guarda del frontend solo es comodidad:** esconde menús y páginas, pero quien decide es la API. Por eso cada fila de la matriz tiene su test de seguridad en el backend (RNF-12) y lo propio se prueba con un equipo o un menor ajeno (RNF-40).
- **Lo propio se comprueba en el servicio**, no en el controlador, porque depende de los datos: pertenencias `COACH` para los equipos, tutelas para los menores y el autor para los avisos.
