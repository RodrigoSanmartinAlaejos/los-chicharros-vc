# Despliegue en producción

Última revisión: 2026-12-07.

Cómo está montada la web en producción, cómo se hizo el primer despliegue (#94) y cómo se despliega cada versión con el workflow de producción (#95). `staging` se despliega desde el #214 (fase 2) con estos mismos pasos y su propia instancia de TiDB: ver [Staging](#staging).

| Pieza | Qué es | Dónde |
| --- | --- | --- |
| `los-chicharros-web` | Servidor SSR de Angular (Node 24), que también hace de proxy de `/api` (ADR-004) | Render, plan gratuito, Frankfurt |
| `los-chicharros-api` | API de Spring Boot en Docker (`backend/Dockerfile`) | Render, plan gratuito, Frankfurt |
| `club-prod` | Instancia de TiDB Cloud Starter (v8.5.3) con la base `club_prod` | AWS Frankfurt (`eu-central-1`), límite de gasto 0 |
| Imágenes | Carpeta `los-chicharros/prod` de Cloudinary | Cuenta de Cloudinary del proyecto |

Los dos servicios están descritos en `render.yaml` (Blueprint), sin despliegue automático: se despliegan con sus deploy hooks después de las migraciones. Los secretos nunca están en el repositorio: se escriben en el panel de Render y, para el workflow, en el entorno `prod` de GitHub.

## Cuentas

Render y TiDB Cloud se crean gratis y sin tarjeta, entrando con la cuenta de GitHub. Render necesita además acceso al repositorio: al conectarlo, basta con darle acceso solo a `los-chicharros-vc`.

## Base de datos en TiDB Cloud Starter

1. **Create Resource** → plan **Starter** → AWS, **Frankfurt (eu-central-1)** → nombre `club-prod` → límite de gasto **0**.
2. En el **SQL Editor** de la instancia, activar los `CHECK` y comprobarlo. Cada sentencia se ejecuta **por separado**: con varias a la vez, el editor solo enseña el resultado de la última y el primer intento no activó la variable.

   ```sql
   SET GLOBAL tidb_enable_check_constraint = ON;
   ```

   ```sql
   SHOW GLOBAL VARIABLES LIKE 'tidb_enable_check_constraint';  -- ON
   ```

3. Crear la base: `CREATE DATABASE club_prod;`
4. Crear los usuarios. En TiDB Starter todos llevan delante el **prefijo de la instancia** (lo que sale antes del primer punto en `SELECT CURRENT_USER();` o en el campo «User» del botón **Connect**). Los nombres son cortos porque, con el prefijo, `club_prod_migrator` pasaría del límite de 32 caracteres de MySQL; la instancia solo tiene `club_prod`, así que no hay confusión.

   ```sql
   CREATE USER '<prefijo>.app'@'%' IDENTIFIED BY '<contraseña>';
   GRANT SELECT, INSERT, UPDATE, DELETE ON club_prod.* TO '<prefijo>.app'@'%';

   CREATE USER '<prefijo>.migrator'@'%' IDENTIFIED BY '<contraseña>';
   GRANT ALL PRIVILEGES ON club_prod.* TO '<prefijo>.migrator'@'%';

   CREATE USER '<prefijo>.readonly'@'%' IDENTIFIED BY '<contraseña>';
   GRANT SELECT, SHOW VIEW ON club_prod.* TO '<prefijo>.readonly'@'%';
   ```

   | Usuario | Lo usa | Para qué |
   | --- | --- | --- |
   | `<prefijo>.app` | La API en Render | Leer y escribir datos; no puede cambiar el esquema |
   | `<prefijo>.migrator` | Flyway (a mano en el primer despliegue, después el workflow del #95) | Cambiar el esquema con las migraciones |
   | `<prefijo>.readonly` | Dumpling (workflow del #95 y copia semanal del #96) | Exportar la base |

   Las contraseñas se generan en PowerShell (32 caracteres) y se guardan en un gestor de contraseñas:

   ```powershell
   -join ((48..57) + (65..90) + (97..122) | Get-Random -Count 32 | ForEach-Object { [char]$_ })
   ```

5. La conexión es siempre con TLS. El host sale del botón **Connect** (`gateway01.eu-central-1.prod.aws.tidbcloud.com` o parecido) y el puerto es el 4000:

   ```text
   jdbc:mysql://<host>:4000/club_prod?sslMode=VERIFY_IDENTITY
   ```

## Migraciones

El perfil `prod` de la API no ejecuta Flyway al arrancar (su usuario no puede cambiar el esquema): las migraciones se ejecutan desde fuera con `<prefijo>.migrator` y `flyway-maven-plugin`, que solo lee `db/migration`. En el primer despliegue se hace a mano desde `backend/`; las credenciales van en variables de la consola, nunca en un fichero:

```powershell
cd backend
$env:FLYWAY_URL = "jdbc:mysql://<host>:4000/club_prod?sslMode=VERIFY_IDENTITY"
$env:FLYWAY_USER = "<prefijo>.migrator"
$env:FLYWAY_PASSWORD = [Net.NetworkCredential]::new('', (Read-Host -AsSecureString "Contraseña de migrator")).Password
.\mvnw.cmd -B flyway:migrate
Remove-Item Env:FLYWAY_PASSWORD, Env:FLYWAY_USER, Env:FLYWAY_URL
```

TiDB no deshace el DDL de una migración que falla: Flyway deja la fila fallida en el historial. Tras arreglar la migración, se quita con `.\mvnw.cmd -B flyway:repair` (con las mismas variables) y se vuelve a migrar. Las diferencias con MySQL encontradas hasta ahora están en el [ADR-005](../adr/005-migraciones-compatibles-tidb.md).

Después, en el SQL Editor, comprobar que los `CHECK` se han creado (si TiDB los ignorara, no aparecerían):

```sql
SELECT COUNT(*) FROM information_schema.check_constraints WHERE constraint_schema = 'club_prod';
```

## Datos de ejemplo (una sola vez)

La regla 4 de bases de datos dice que la semilla nunca llega a producción. **Excepción decidida el 2026-12-01:** la web es un portfolio y no puede salir vacía, así que en el primer despliegue se cargan una vez los datos de ejemplo tal como están en `db/seed`. Desde ese momento son datos de producción: se tratan como reales y no se vuelven a cargar.

Se cargan con el cliente `mysql` de la imagen `mysql:8.4` (la misma de Docker Compose), fichero a fichero y en orden, con TLS. La contraseña pasa por la variable `MYSQL_PWD`, que no queda en el historial de la consola (ADR-005: Flyway no sirve aquí porque TiDB no admite el `CREATE TABLE ... SELECT` de su línea base):

```powershell
$env:MYSQL_PWD = [Net.NetworkCredential]::new('', (Read-Host -AsSecureString "Contraseña de migrator")).Password
docker run --rm -e MYSQL_PWD -v "${PWD}\backend\src\main\resources\db\seed:/seed:ro" mysql:8.4 sh -c 'for f in /seed/R__seed_*.sql; do echo "$f"; mysql --host=<host> --port=4000 --user=<prefijo>.migrator --ssl-mode=VERIFY_IDENTITY --ssl-ca=/etc/pki/tls/certs/ca-bundle.crt --default-character-set=utf8mb4 club_prod < "$f" || exit 1; done'
Remove-Item Env:MYSQL_PWD
```

Comprobación: `SELECT (SELECT COUNT(*) FROM club_prod.teams), (SELECT COUNT(*) FROM club_prod.matches), (SELECT COUNT(*) FROM club_prod.news_articles);` da 68, 404 y 8.

## Servicios en Render

1. En Render, **New → Blueprint**, conectar el repositorio `los-chicharros-vc`, rama `main`. Render lee `render.yaml` y enseña los dos servicios.
2. Rellenar los valores que pide (`sync: false`):

   | Variable | Valor |
   | --- | --- |
   | `DB_URL` | La URL JDBC de arriba |
   | `DB_USER` / `DB_PASSWORD` | `<prefijo>.app` y su contraseña |
   | `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Administrador inicial (contraseña de 12 caracteres o más, distinta de la de `dev`) |
   | `CLOUDINARY_URL` | Una clave de API propia de producción (Cloudinary → *Settings* → *API Keys* → *Generate New API Key*), en formato `cloudinary://<key>:<secret>@<cloud>` |
   | `MAIL_API_KEY` / `MAIL_FROM` | La clave de API de Brevo `los-chicharros-prod` y el remitente verificado (ver [Emails con Brevo](#emails-con-brevo)) |

   `JWT_SECRET` y `PROXY_SECRET` los genera Render; `API_URL` y el `PROXY_SECRET` del SSR salen de la API. `NG_ALLOWED_HOSTS` va escrito en `render.yaml` (`los-chicharros-web.onrender.com`): si el servicio tuviera otro nombre, hay que cambiarlo, porque Angular rechaza las peticiones a cualquier otro host («Header "host" ... is not allowed»).
3. **Apply**. Render construye y arranca los dos servicios (la API tarda varios minutos en construir la imagen la primera vez).
4. Comprobar `https://<api>.onrender.com/actuator/health` (`{"status":"UP"}`) y la portada en `https://<web>.onrender.com`.
5. En cada servicio, **Settings → Deploy Hook**: copiar la URL y guardarla como secreto del entorno `prod` de GitHub (#95). Quien tiene esa URL puede desplegar: no se comparte.

## Antes de cada release

Con `develop` congelado y desplegado en `staging`, antes de abrir el PR `develop → main` (reglas técnicas, «Release»):

- [ ] `deploy-staging.yml` del último commit de `develop` en verde, con su smoke.
- [ ] Probado a mano en `staging` lo que cambia en la versión.
- [ ] **Rendimiento:** `perf/public-read.js` con k6 contra `staging` en verde, como dice la [guía de tests](guia-tests.md#rendimiento) (un minuto de calentamiento y una pasada de 5 minutos). Los tres umbrales del resumen (p95 de la API, p95 de las páginas y errores) se pegan en la descripción del PR de release.
- [ ] OWASP Top 10 revisado en lo que cambia (RNF-16).
- [ ] `CHANGELOG.md` con la versión y la fecha.
- [ ] En el PR de release, el job `e2e` en verde.

## Desplegar una versión (workflow)

Desde el #95, cada versión la despliega `.github/workflows/deploy-prod.yml`. Se lanza solo al publicar una release con etiqueta `vX.Y.Z` (la etiqueta tiene que estar en `main`), o a mano para repetir un despliegue:

```powershell
gh workflow run deploy-prod.yml -f tag=v0.1.0
```

El job usa el entorno `prod` de GitHub, que pide aprobación (*Required reviewers*): hasta que se aprueba en **Actions → el run → Review deployments**, no empieza, y si se rechaza no se despliega nada. Después hace, en orden y cada paso solo si el anterior ha ido bien:

1. **Copia de `club_prod`** con Dumpling y el usuario `readonly`, comprimida y cifrada con la clave pública de age. Queda como artefacto del run 30 días. Va con `--consistency none`: en TiDB Cloud Starter, fijar la instantánea (el valor por defecto) a veces se quedaba colgado unos 5 minutos y terminaba en `invalid connection`. Sin instantánea la copia no es atómica, pero mientras se despliega nadie escribe en la base. Cada intento tiene 3 minutos y hay 3. Los avisos de Dumpling por no poder leer tablas del sistema (`cluster_info`, `mysql.tidb`, `placement_policies`) son normales en TiDB Cloud.
2. **Migraciones** de la etiqueta con `flyway:migrate` y el usuario `migrator`. Si una falla, no se despliega nada: se arregla como en [Migraciones](#migraciones) y se repite.
3. **Despliegue en Render** del commit de la etiqueta (`?ref=<commit>` en el deploy hook), primero la API y después la web. `scripts/render-deploy.sh` espera con la API de Render a que cada uno esté en marcha (hasta 20 minutos) y falla si el despliegue falla.
4. **Smoke** de `prod` (`scripts/smoke.sh`). Se ejecuta en el mismo job, no con el workflow Smoke, porque ese usa también el entorno `prod` y pediría otra aprobación.

El resumen del run dice qué paso falló. Probado el 2026-12-02 con la etiqueta `v0.0.1-test` (borrada después): despliegue completo en unos 6 minutos, rechazo sin ningún paso ejecutado y migración fallida (usuario `migrator` inexistente) sin llamar a los deploy hooks.

Lo que necesita el entorno `prod` de GitHub (*Settings → Environments → prod*):

| Tipo | Nombre | Valor |
| --- | --- | --- |
| Protección | *Required reviewers* | El usuario (sin *Prevent self-review*) |
| Variable | `TIDB_HOST`, `TIDB_DATABASE` | Host de la instancia y `club_prod` |
| Variable | `MIGRATOR_USER`, `READONLY_USER` | `<prefijo>.migrator` y `<prefijo>.readonly` |
| Variable | `AGE_RECIPIENT` | Clave pública de age (`age1…`) |
| Variable | `WEB_URL`, `API_URL` | URLs públicas de los dos servicios |
| Secreto | `MIGRATOR_PASSWORD`, `READONLY_PASSWORD` | Contraseñas de esos usuarios |
| Secreto | `RENDER_DEPLOY_HOOK_API`, `RENDER_DEPLOY_HOOK_WEB` | Deploy hooks (*Settings → Deploy Hook* de cada servicio) |
| Secreto | `RENDER_API_KEY` | Clave de la API de Render (*Account Settings → API Keys*), para esperar a los despliegues |

Los secretos se guardan con `gh secret set <NOMBRE> --env prod`, que pide el valor sin enseñarlo.

**Clave de age.** Se crea una vez con `age-keygen -o "$HOME\club-prod-backup.key"` (age se instala con `winget install --id FiloSottile.age -e`). Desde age 1.4 la clave es post-cuántica (`age1pq1…`, muy larga) y el age de Ubuntu no la entiende: el workflow instala la 1.4.0 desde GitHub comprobando su SHA-256. La línea `Public key: age1…` va en `AGE_RECIPIENT`; el fichero es la clave privada y se guarda fuera del repositorio y de GitHub (gestor de contraseñas o USB): sin él las copias no se pueden abrir.

**La aprobación, comprobada.** La primera vez, *Required reviewers* no quedó guardada desde la pantalla de GitHub y los despliegues empezaban sin esperar a nadie. Se activa (o se comprueba) con la API; la última orden tiene que mostrar `required_reviewers`:

```powershell
$uid = gh api user -q .id
"{""prevent_self_review"":false,""reviewers"":[{""type"":""User"",""id"":$uid}]}" | gh api -X PUT repos/RodrigoSanmartinAlaejos/los-chicharros-vc/environments/prod --input -
gh api repos/RodrigoSanmartinAlaejos/los-chicharros-vc/environments/prod -q '.protection_rules[].type'
```

**Restaurar una copia.** `gh run download` deja cada artefacto en una carpeta con su nombre, y el fichero cifrado va dentro (por eso `-File`). Todo se hace en una carpeta temporal fuera del repositorio, para que nada acabe en un commit. Se descifra con la clave privada, se descomprime y `scripts/restaurar-copia.mjs` lo carga en una base nueva del MySQL de Docker Compose (`docker compose up -d` antes):

```powershell
$c = "$env:TEMP\copia-club"
gh run download <id del run> --dir $c
$f = Get-ChildItem $c -Recurse -File -Filter *.age | Select-Object -First 1
age --decrypt --identity "$HOME\club-prod-backup.key" --output "$c\club_prod.tar.gz" $f.FullName
New-Item -ItemType Directory "$c\sql" | Out-Null
tar -xzf "$c\club_prod.tar.gz" -C "$c\sql"
node scripts/restaurar-copia.mjs "$c\sql"
```

Dumpling deja `club_prod-schema-create.sql`, un `club_prod.<tabla>-schema.sql` por tabla y los datos en `club_prod.<tabla>.*.sql`. El script crea la base `club_restore` (otro nombre como segundo argumento; si ya existe no toca nada, así que no puede pisar `club_dev`), carga el esquema y después los datos con las claves ajenas desactivadas y termina con las filas de cada tabla, para compararlas con producción. La contraseña de root la pone el propio contenedor. Con `--solo-sql` escribe el SQL en lugar de cargarlo.

La copia descifrada y la base restaurada tienen datos de producción (personas, usuarios, hashes de contraseñas): se borran en cuanto dejan de hacer falta (el script dice cómo al terminar):

```powershell
Remove-Item -Recurse -Force $c
'DROP DATABASE club_restore;' | docker compose exec -T mysql sh -c 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
```

Sin comillas dobles dentro del `sh -c`: PowerShell 5.1 las quita al pasar el comando a Docker y MySQL recibe la orden cortada (pasó en la primera prueba). Probado el 2026-12-05 con la copia semanal (run 47472168164): 14 tablas con las mismas filas que producción.

## Copias semanales

`.github/workflows/backup-prod.yml` hace cada lunes a las 03:23 UTC la misma copia que el primer paso del despliegue (los dos usan la acción `.github/actions/backup-club-prod`) y la guarda 30 días como artefacto. Se lanza también a mano con `gh workflow run backup-prod.yml`. Si falla, el run sale en rojo y GitHub avisa por email. Junto con la copia diaria automática de TiDB Cloud Starter (1 día) y la de cada despliegue, cumple RNF-07.

Usa el entorno `prod-backup` de GitHub, no `prod`: `prod` pide aprobación y cada copia semanal se quedaría esperando. `prod-backup` no pide aprobación, solo se puede usar desde `develop` (la rama de los `schedule`) y solo tiene lo que necesita la copia; nada que escriba en la base ni despliegue:

| Tipo | Nombre | Valor |
| --- | --- | --- |
| Protección | Ramas | Solo `develop` |
| Variable | `TIDB_HOST`, `TIDB_DATABASE`, `READONLY_USER`, `AGE_RECIPIENT` | Los mismos que en `prod` |
| Secreto | `READONLY_PASSWORD` | La contraseña de `readonly` |

GitHub desactiva los `schedule` de un repositorio público tras 60 días sin actividad: si pasa, se reactiva en **Actions → Backup prod → Enable workflow**. La restauración se prueba en local una vez por fase (RNF-07).

## Comprobaciones tras el despliegue

- Smoke: variables `WEB_URL` y `API_URL` en el entorno `prod` de GitHub (*Settings → Environments → prod → Variables*) y **Actions → Smoke → Run workflow** con `prod`.
- Login del administrador en `/gestion` y subida de una imagen (llega a `los-chicharros/prod` en Cloudinary).
- Búsqueda de personas con y sin tildes (colación `utf8mb4_0900_ai_ci`).
- IP real: 6 intentos de login seguidos con un email inventado; el sexto deja en los logs de la API `Login rechazado: demasiados intentos fallidos desde <IP>`, y esa IP tiene que ser la pública del equipo (https://ifconfig.me). Una `10.x` es el proxy interno de Render y una `104.x` o `172.6x.x` es Cloudflare: `TRUST_PROXY` cuenta mal los saltos. La página siempre dice «Email o contraseña incorrectos», también bloqueada.
- Memoria de la API: el panel del plan gratuito no enseña la gráfica, así que la API la escribe en su log al arrancar y cada 10 minutos (`Memoria: RSS … MB; heap … de … MB; fuera del heap … MB`, #97). El dato que cuenta es el RSS: si pasa del 80 % de 512 MB (unos 410 MB), se ajustan las opciones de la JVM del `Dockerfile`. En `prod` el log va en `warn`, así que `application-prod.yml` sube a `info` solo el paquete `common.monitoring`; hasta la v0.1.1 la línea sale gracias a la variable `LOGGING_LEVEL_COM_LOSCHICHARROS_API_COMMON_MONITORING=INFO` del servicio de la API en Render (se borra después).

## Monitor de caídas

`.github/workflows/monitor-prod.yml` (#97, RNF-06) comprueba `prod` cada hora, en el minuto 47: pide la portada de la web, que despierta los dos servicios, y `/actuator/health` de la API, esperando hasta 120 s. Si falla, lo repite a los 5 minutos, y solo con **2 fallos seguidos** el run sale en rojo y GitHub manda un email. Corre en GitHub Actions, fuera de Render, sin secretos ni entorno (las URL son públicas). Una comprobación por hora deja los servicios despiertos unos 15 minutos de cada hora: unas 360 de las 750 horas gratuitas al mes.

- **El email** de un run programado que falla le llega a quien cambió el `schedule` por última vez, y el de uno lanzado a mano, a quien lo lanzó; tiene que estar activado en *GitHub → Settings → Notifications → Actions* («Only notify for failed workflows», por email).
- **Probar el aviso**: `gh workflow run monitor-prod.yml -f simular_caida=true` comprueba una página que no existe; tiene que acabar en rojo a los 5 minutos y llegar el email.
- Igual que las copias semanales, GitHub desactiva los `schedule` tras 60 días sin actividad en el repositorio: se reactiva en **Actions → Monitor prod → Enable workflow**.

## Staging

Desde el #214, `develop` se despliega sola en el entorno de pruebas. Es igual que `prod`, con estas diferencias:

| Pieza | `staging` | `prod` |
| --- | --- | --- |
| Base de datos | Instancia `club-staging` (prefijo `2VUYBinZtKAUHZ8`), base `club_staging` con `utf8mb4_0900_ai_ci` | `club-prod`, `club_prod` |
| Servicios de Render | `los-chicharros-api-staging` y `los-chicharros-web-staging`, rama `develop` | `los-chicharros-api` y `los-chicharros-web`, rama `main` |
| Blueprint | `render-staging.yaml`, un segundo Blueprint creado desde `develop` | `render.yaml`, desde `main` |
| Workflow | `deploy-staging.yml`, en cada push a `develop` que cambia código, sin aprobación | `deploy-prod.yml`, al publicar una release, con aprobación |
| Datos | Los de ejemplo, que se vuelven a cargar en cada despliegue sin duplicar filas | Cargados una vez y tratados como reales |
| Copias | No | Semanales y antes de cada release |
| Web | `noindex` y franja «Entorno de pruebas» (`APP_ENV=staging`) | Sin `noindex` |
| Imágenes | `los-chicharros/staging` en Cloudinary | `los-chicharros/prod` |
| Emails | Brevo en modo de pruebas (`X-Sib-Sandbox: drop`): no llega ninguno | Brevo, de verdad |

**Puesta en marcha (una vez):**

1. **TiDB:** instancia `club-staging` (Starter, AWS Frankfurt, límite de gasto 0), `tidb_enable_check_constraint` en `ON`, base `club_staging` y usuarios `.app`, `.migrator` y `.readonly`, como en [Base de datos](#base-de-datos-en-tidb-cloud-starter). Hecho el 2026-12-05.
2. **Render:** **New → Blueprint**, el mismo repositorio, rama **`develop`** y **Blueprint Path `render-staging.yaml`**. Los valores que pide son los de `prod`, pero de `staging`: `DB_URL` con `club_staging`, el usuario `<prefijo de club-staging>.app`, un administrador propio y la misma `CLOUDINARY_URL` (la carpeta la pone `application-staging.yml`). Si Render cambia el nombre de la web, hay que cambiar `NG_ALLOWED_HOSTS` en `render-staging.yaml`. **Al hacer *Apply*, la API falla** (`Schema validation: missing table`): `club_staging` aún no tiene tablas y la API arranca con Flyway desactivado. Render corta ahí la sincronización y **la web no se crea**: se crea después con **Manual Sync** en el Blueprint, cuando el primer despliegue (paso 5) ya ha dejado la API en marcha. Si el error es `'url' must start with "jdbc"`, `DB_URL` se pegó con algo delante: se vuelve a escribir en una sola línea.
3. **Deploy hooks:** en cada servicio de `staging`, **Settings → Build & Deploy → Deploy Hook**, como secretos `RENDER_DEPLOY_HOOK_API` y `RENDER_DEPLOY_HOOK_WEB` del entorno `staging` de GitHub. El de la web, cuando exista.
4. **Entorno `staging` de GitHub:** sin *Required reviewers* y solo para la rama `develop`. Variables `TIDB_HOST`, `TIDB_DATABASE` (`club_staging`), `MIGRATOR_USER`, `WEB_URL` y `API_URL`; secretos `MIGRATOR_PASSWORD`, `RENDER_API_KEY` y los dos deploy hooks. `RENDER_API_KEY` no es un secreto del repositorio sino de cada entorno: está en `prod` y hay que ponerla también en `staging` (la misma clave u otra nueva de *Account Settings → API Keys*). Los secretos se escriben en el aviso de `gh secret set <NOMBRE> --env staging`, nunca en el comando.
5. **Primer despliegue:** `gh workflow run deploy-staging.yml --ref develop`. Mientras falten `TIDB_HOST` o `WEB_URL`, el workflow solo avisa y no despliega nada, para no fallar en cada push a `develop`. Sin la web creada, el run deja la API en marcha y falla en «Despliega la web» (falta el hook); tras el *Manual Sync* y el hook de la web, se repite y queda todo en verde. Hecho el 2026-12-05 (runs 47555723460 y 47556914171).

**Usuarios de demo (T18):** `staging` tiene las cuentas de demo de cada rol (lista en el README de la raíz). Su contraseña es la variable `DEMO_PASSWORD` del servicio `los-chicharros-api-staging` (12 caracteres o más), que se escribe en el panel de Render y nunca en el repositorio; al cambiarla, se reinicia la API. `prod` nunca tiene esas cuentas: `db/demo` no está en `db/seed`.

**Enlaces de los emails (H22):** la API construye el enlace de las invitaciones con `PUBLIC_URL`, la URL de la web. No es secreta: está en `render-staging.yaml` y `render.yaml` y, por si el servicio ya existía y el Blueprint no la añade, también como valor por defecto en `application-staging.yml` y `application-prod.yml`. Si cambia el nombre de la web en Render, hay que cambiarla en los dos sitios. La API no arranca si está vacía o no es una URL `http` o `https` sin ruta.

**Cambios en `render-staging.yaml`:** al fusionarlos, el Blueprint de `staging` despliega la API por su cuenta, a la vez que el deploy hook del workflow, y Render descarta uno de los dos. El paso «Despliega la API» falla con «Render no creó el despliegue». La migración y los datos ya están aplicados: cuando acabe el despliegue del Blueprint, se repite el job con `gh run rerun <id> --failed` (pasó con el #241).

**Cada push a `develop`** que cambia código lanza `deploy-staging.yml`: migraciones con `migrator`, datos de ejemplo y usuarios de demo (`db/seed` y `db/demo`) con el cliente `mysql` (igual que la carga única de `prod`, porque Flyway no puede crear su tabla de historial de la semilla en TiDB, #162), despliegue de la API y la web con `?ref=<commit>` y smoke de `staging`. Los cambios que solo tocan documentación (`docs/**` y `*.md`) no despliegan. Dos despliegues nunca se solapan: el segundo espera.

**Horas de Render:** con `staging` hay 4 servicios gratuitos que comparten las 750 horas al mes de la cuenta. Los de `staging` solo están despiertos mientras alguien prueba (se duermen a los 15 minutos) y el monitor solo vigila `prod`; aun así, conviene mirar el consumo en el panel de Render a mitad de mes.

## Emails con Brevo

Desde el #215, `staging` y `prod` envían los emails con la API HTTP de Brevo (plan gratuito, 300 emails al día). La API no arranca sin `MAIL_API_KEY` y `MAIL_FROM`, así que **se ponen en Render antes de desplegar una versión que los necesite**.

1. **Cuenta y remitente (una vez):** cuenta Free en Brevo y el remitente «Los Chicharros V.C.» verificado en *Senders, Domains & Dedicated IPs → Senders*. Hecho el 2026-12-06. Sin dominio propio, los emails que salen desde un Gmail pueden acabar en spam (riesgo aceptado en el plan).
2. **Claves (una por entorno):** *SMTP & API → API Keys*, con acceso **Restricted** y solo **Read/write** en los emails transaccionales; el resto, en *None*. `los-chicharros-staging` y `los-chicharros-prod`, cada una en su servicio: si hay que revocar una, la otra sigue. Sin caducidad, pero Brevo desactiva una clave tras 90 días sin ninguna llamada correcta: si la API de `prod` deja un `WARN` «No se ha podido enviar el email … HTTP 401» después de una temporada sin emails, hay que crear otra. No se activa el bloqueo por IP de Brevo: Render gratuito no tiene una IP de salida fija.
3. **Render:** en cada API, *Environment*: `MAIL_API_KEY` con su clave y `MAIL_FROM` con el email del remitente. Están en los Blueprints con `sync: false`, pero en servicios que ya existen se escriben a mano en el panel.
4. **Comprobar:** con `MAIL_TEST_TO` en el panel, la API envía un email de prueba al arrancar. En `staging` no llega (modo de pruebas), pero si Brevo rechaza la clave o el remitente sale un `WARN` en el log; sin `WARN`, funciona. Después se borra `MAIL_TEST_TO`.

## Problemas del primer despliegue

- **«Header "host" … is not allowed»**: `NG_ALLOWED_HOSTS` vacía. Se creó sacándola de `RENDER_EXTERNAL_HOSTNAME` del propio servicio y Render la añadió después del primer arranque; ahora va escrita en `render.yaml`. El servidor solo la lee al arrancar: tras cambiarla, hay que volver a desplegar.
- **Despliegue colgado en «in progress» con `Request for: http://…/ was aborted` cada 5 segundos**: la comprobación de salud pedía `/`, que el SSR pinta llamando a la API; si la API está dormida tarda casi un minuto en despertar y Render corta a los 5 segundos. La comprobación pide ahora `/escudo.svg`, que sirve Express sin Angular ni API.
- **`ADMIN_EMAIL` mal escrito**: el administrador se crea solo en el primer arranque de la API; cambiar después `ADMIN_EMAIL` o `ADMIN_PASSWORD` no cambia la cuenta. Se corrigió el email con un `UPDATE club_prod.users SET email = '<email en minúsculas>', updated_at = NOW(6) WHERE id = 1;` en el SQL Editor (único cambio a mano en `prod`, porque el panel aún no permite cambiar el email del administrador).
- **«Received "x-forwarded-proto" header but "trustProxyHeaders" was not set up»**: Angular 22 no se fía de las cabeceras del proxy si no se le dice; `server.ts` acepta `x-forwarded-proto` y `x-forwarded-for` (el host lo sigue validando `NG_ALLOWED_HOSTS`).
- **Subir una imagen daba 500 («Unknown API key» de Cloudinary en el log)**: `CLOUDINARY_URL` se pegó en Render con un tabulador y un salto de línea delante de la clave. Se volvió a escribir en una sola línea, y desde entonces la API no arranca si la variable tiene espacios o saltos de línea dentro (`CloudinaryCredentials`).
- **La API veía `10.24.x.x` como IP de todos los visitantes**: con `TRUST_PROXY=1`, Express se quedaba con la IP del proxy interno de Render; con `2`, con la de Cloudflare (`104.23.x.x`). Delante del SSR hay tres saltos (Cloudflare → proxy de Render → SSR), así que va `TRUST_PROXY=3`, comprobado con la prueba de la IP real. Render no limpia el `X-Forwarded-For` que manda el navegador, pero lo deja a la izquierda y Express cuenta desde la derecha: no se puede falsear.

## Arranque en frío

Los servicios gratuitos se duermen a los 15 minutos sin visitas; la primera visita tras dormir puede tardar hasta 2 minutos (el SSR despierta a la API al arrancar). Es lo esperado en el plan gratuito, no un fallo.
