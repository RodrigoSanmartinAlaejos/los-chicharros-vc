# Secuencia: invitación y alta de la cuenta

Última revisión: 2026-12-05.

Cómo crea el administrador la cuenta de una persona del club y cómo la activa esa persona desde el email (historias H22 y H23). Todas las peticiones del navegador pasan por el proxy del SSR ([ADR-004](../adr/004-ssr-api-proxy.md)), que aquí no se dibuja.

```mermaid
sequenceDiagram
    autonumber
    actor A as Administrador
    actor I as Persona invitada
    participant N as Navegador (Angular)
    participant API as API (Spring Boot)
    participant DB as Base de datos
    participant M as Envío de emails (EmailSender)
    A->>N: En /gestion/usuarios elige la persona, escribe el email y marca los roles
    N->>API: POST /api/v1/admin/users {personId, email, roles}
    API->>API: Comprueba el rol ADMIN (x-roles)
    API->>DB: Busca la persona y el email
    alt Persona menor, ya con cuenta o email repetido
        API-->>N: 400 o 409 con el error en su campo
    else Válido
        API->>DB: Crea users (password_hash nulo) y user_roles
        API->>API: Genera un token aleatorio de 256 bits
        API->>DB: Guarda su hash SHA-256 en account_tokens (INVITATION, 7 días)
        API-)M: Encola el email con /invitacion?token=…
        API-->>N: 201 con la cuenta («Invitación pendiente»)
        M-)I: Email con el enlace (en segundo plano)
    end
    I->>N: Abre /invitacion?token=…
    N-->>I: Formulario: contraseña dos veces
    I->>N: Escribe la contraseña y pulsa «Crear contraseña»
    N->>N: Comprueba que coinciden y que tiene 12 caracteres o más
    N->>API: POST /api/v1/auth/invitation/accept {token, password}
    API->>API: Límite de 20 peticiones por minuto en /auth/**
    API->>DB: Busca el hash del token (tipo INVITATION)
    alt No existe, caducado o ya usado
        API-->>N: 400 en «token» (el mismo para los tres casos)
        N-->>I: «El enlace no sirve: pide una invitación nueva al club»
    else Válido y cuenta activa
        API->>DB: Guarda el hash BCrypt de la contraseña y marca el token como usado
        API->>DB: Guarda el hash del refresh token
        API-->>N: 200 {accessToken, expiresIn: 900} y Set-Cookie refresh_token
        N-->>I: Abre su destino según los roles (ver «Acceso por rol»)
    end
```

- **Reenviar la invitación** (`POST /api/v1/admin/users/{id}/invitation`) genera un token nuevo y anula los anteriores del mismo tipo (`used_at`), así que el enlace viejo deja de servir. Solo se puede mientras la contraseña sigue nula (si no, 409).
- **El email no bloquea** (RNF-41): la API responde aunque el proveedor falle; el fallo queda en el log sin datos personales y el administrador puede reenviar. En local los emails van a Mailpit y en `staging` al modo de pruebas de Brevo (RNF-43).
- **El token solo viaja en el enlace** (RNF-37): la base guarda su hash, como los refresh tokens, y la página `/invitacion` lleva `noindex` y no envía la URL a terceros (`Referrer-Policy`).
- **Aceptar inicia la sesión** igual que el login ([secuencia del login](secuencia-login.md)), porque quien abre el enlace ya demostró que controla el email.
