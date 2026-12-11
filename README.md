# Los Chicharros V.C.

Web del club de voleibol ficticio Los Chicharros V.C.: proyecto fullstack de portfolio con
Spring Boot 4.2 (Java 25), Angular 22 con SSR y MySQL.

La documentación del proyecto está en [docs/](docs/). Cómo arrancar el backend:
[backend/README.md](backend/README.md); el frontend: [frontend/README.md](frontend/README.md).
Los cambios de cada versión están en el [CHANGELOG](CHANGELOG.md).

## Usuarios de demo

En `dev` y en `staging` hay una cuenta de demo por rol, para probar cada área sin invitar a nadie.
Las crea la semilla `backend/src/main/resources/db/demo/` y cada una es de una persona de los datos
de ejemplo:

| Email | Rol | Llega a |
| --- | --- | --- |
| `socio@demo.loschicharros.test` | Socio | `/mi-area` |
| `tutor@demo.loschicharros.test` | Tutor de dos menores: Nerea (infantil) y Atteneri (juvenil) | `/mi-area` |
| `entrenador@demo.loschicharros.test` | Entrenador del juvenil masculino | `/mi-area` |
| `coordinacion@demo.loschicharros.test` | Coordinación | `/gestion` |
| `comunicacion@demo.loschicharros.test` | Comunicación | `/gestion` |
| `tesoreria@demo.loschicharros.test` | Tesorería | `/gestion` |
| `admin@demo.loschicharros.test` | Administración | `/gestion` |

**La contraseña no está en el repositorio.** Es la misma para todas y sale de la variable
`DEMO_PASSWORD` (12 caracteres o más): en local, en tu `.env`; en `staging`, en las variables del
servicio `los-chicharros-api-staging` de Render. Al arrancar, la API se la pone a estas cuentas; si
la cambias, basta con reiniciar la API. Sin la variable, la API avisa en el log y las cuentas no
pueden entrar. Estas cuentas nunca llegan a `prod`.

## Pre-commit

Antes de cada commit, [Husky](https://typicode.github.io/husky/) y
[lint-staged](https://github.com/lint-staged/lint-staged) formatean y revisan solo los ficheros
del commit:

| Ficheros | Herramienta |
| --- | --- |
| `frontend/**/*.ts`, `*.html` | ESLint con `--fix` |
| todo `frontend/` | Prettier |
| `backend/src/**/*.java` | Spotless (google-java-format) |

Si una herramienta corrige algo, el cambio entra en el mismo commit; si ESLint encuentra un error
que no sabe arreglar, el commit se cancela y muestra el error. La CI vuelve a comprobarlo todo.

Se activa una vez por clon, en la raíz del repositorio (necesita Node 24 y pnpm):

```sh
pnpm install
```

La configuración está en `lint-staged.config.mjs` y `.husky/pre-commit`;
`scripts/pre-commit.mjs` lanza cada herramienta desde su carpeta y funciona igual en Windows.
