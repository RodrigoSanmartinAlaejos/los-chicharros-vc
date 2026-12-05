# Secuencia: recuperar la contraseña

Última revisión: 2026-12-05.

Cómo pone una contraseña nueva quien ha olvidado la suya (historia H24) y cómo llega el aviso de intentos fallidos que enlaza aquí (H25). El proxy del SSR no se dibuja.

```mermaid
sequenceDiagram
    autonumber
    actor U as Usuario
    participant N as Navegador (Angular)
    participant API as API (Spring Boot)
    participant DB as Base de datos
    participant M as Envío de emails (EmailSender)
    U->>N: En /recuperar-contrasena escribe su email
    N->>API: POST /api/v1/auth/password-reset {email}
    API->>API: Límite de 20 peticiones por minuto en /auth/**
    API->>DB: Busca una cuenta activa con contraseña y ese email
    opt Existe
        API->>DB: Anula los tokens PASSWORD_RESET anteriores
        API->>DB: Guarda el hash de un token nuevo (1 hora)
        API-)M: Encola el email con /nueva-contrasena?token=…
    end
    API-->>N: 202 siempre, exista o no
    N-->>U: «Si el email tiene cuenta, te hemos enviado un enlace»
    M-)U: Email con el enlace (solo si existe)
    U->>N: Abre /nueva-contrasena?token=… y escribe la nueva dos veces
    N->>API: POST /api/v1/auth/password-reset/confirm {token, password}
    API->>DB: Busca el hash del token (tipo PASSWORD_RESET)
    alt No existe, caducado o ya usado
        API-->>N: 400 en «token»
        N-->>U: «El enlace ha caducado: pide otro» (enlace a /recuperar-contrasena)
    else Válido
        API->>DB: Guarda el nuevo hash BCrypt y marca el token como usado
        API->>DB: Revoca todos los refresh tokens de la cuenta
        API->>API: Pone a cero los fallos de login de ese email
        API-->>N: 204
        N-->>U: Lleva a /login con «Contraseña cambiada: ya puedes entrar»
    end
```

## Aviso de intentos fallidos (H25)

```mermaid
sequenceDiagram
    autonumber
    actor X as Quien intenta entrar
    actor U as Dueño de la cuenta
    participant API as API (Spring Boot)
    participant DB as Base de datos
    participant M as Envío de emails (EmailSender)
    X->>API: POST /api/v1/auth/login (5.º fallo seguido con el mismo email e IP)
    API->>API: LoginAttempts bloquea email + IP 15 minutos
    API->>DB: ¿Hay una cuenta activa con ese email?
    opt Existe y no se avisó en los últimos 15 minutos
        API-)M: Encola el aviso: fecha y enlace a /recuperar-contrasena
        M-)U: Email «Alguien ha intentado entrar con tu email»
    end
    API-->>X: 401 genérico (igual que cualquier fallo)
```

- **Nada revela si el email tiene cuenta** (RNF-38): la petición de recuperación responde 202 siempre y tarda lo mismo, porque el email se envía en segundo plano; un token malo da el mismo 400 por cualquier motivo.
- **Recuperar no inicia la sesión**: quien cambia la contraseña entra después con ella por el [login](secuencia-login.md). Cambiarla cierra las demás sesiones (RNF-39), también la que pudiera tener quien la robó.
- **Solo cuentas que ya tienen contraseña**: con la invitación pendiente no se envía nada; esa persona necesita que le reenvíen la invitación.
- **El aviso no lleva la IP ni la contraseña probada** (RNF-21) y sale como mucho una vez por cuenta cada 15 minutos (RNF-42). La marca de cuándo se avisó vive en memoria, como los contadores del login.
