# Infraestructura

Este documento describe **todo** lo que compone la infraestructura de
ComedorUAGRM: los 10 servicios de `docker-compose.yml`, la carpeta
`infrastructure/`, las redes, los volúmenes, las variables de entorno, y
los `Dockerfile` de producción. El objetivo es que después de leer esto
no quede ninguna duda sobre qué es cada pieza, para qué sirve, y por qué
está configurada como está.

## 1. Panorama general

```
                    ┌──────────────────────────────────────────────┐
                    │           docker-compose.yml (dev)             │
                    │                                                │
  Internet/host ───▶│  proxy (nginx :80)                             │
                    │    ├── /api/*          ──▶ core     (:8080)    │
                    │    ├── /landing-page/* ──▶ nexware-landing (:4321)│
                    │    └── /*               ──▶ comedoruagrm (:5173)│
                    │                                                │
                    │  core     ──▶ postgres (:5432)                 │
                    │           ──▶ redis    (:6379)                 │
                    │           ──▶ minio    (:9000)                 │
                    │           ──▶ Docker socket (Testcontainers)    │
                    │  ia (:8000)  (interno, sin pasar por el proxy) │
                    │                                                │
                    │  minio-init ──▶ minio (crea el bucket)         │
                    │  prometheus ──▶ scrapea core    (:8080)        │
                    │  grafana    ──▶ lee de prometheus              │
                    └──────────────────────────────────────────────┘
```

Todos los servicios viven en **una sola red Docker** (`comedor-uagrm-network`,
bridge) y se resuelven entre sí por **nombre de contenedor** (DNS interno de
Docker) — nunca por IP fija. Los puertos también están publicados al host
(`localhost`) para poder acceder a cada uno directo durante desarrollo, sin
pasar por el proxy.

| Puerto en tu máquina | Servicio | Para qué |
| --- | --- | --- |
| `80` | `proxy` (nginx) | Punto de entrada único, simula cómo se accedería en producción |
| `5173` | `comedoruagrm` (Vite) | Acceso directo al dev server de React, con HMR |
| `4321` | `nexware-landing` (Astro) | Acceso directo al dev server de la landing de Nexware |
| `8080` | `core` (Spring Boot) | Acceso directo a la API, Swagger, `/health`, `/prometheus` |
| `8000` | `ia` (FastAPI) | Acceso directo al módulo de IA y su `/health` (no pasa por el proxy) |
| `5432` | `postgres` | Conectar un cliente SQL (DBeaver, pgAdmin, etc.) directo |
| `6379` | `redis` | Conectar un cliente Redis directo |
| `9000` / `9001` | `minio` | API S3 (`9000`) y consola web de administración (`9001`) |
| `8025` / `1025` | `mailpit` | Bandeja web de los correos de desarrollo (`8025`) y SMTP (`1025`); no entrega nada a personas reales |
| `9090` | `prometheus` | UI de Prometheus (ver targets, correr queries PromQL) |
| `3000` | `grafana` | Dashboards (sin ninguno provisionado todavía, ver sección 7) |

## 2. Los servicios de `docker-compose.yml`

### 2.1 `proxy` — reverse proxy (nginx)

- **Imagen**: `nginx:alpine`.
- **Rol**: único punto de entrada del stack en el puerto `80`, simulando
  cómo se vería en producción (un solo dominio, no puertos sueltos por
  servicio).
- **Config**: monta `infrastructure/nginx/nginx.conf` de solo lectura.
- **Reglas de enrutamiento** (ver [sección 3](#3-nginx-enrutamiento-y-el-fix-de-dns-dinámico)):
  `/api/*` → `core:8080`, `/landing-page/*` → `nexware-landing:4321`
  (sin recortar el prefijo), cualquier otra ruta → `comedoruagrm:5173`.
- **`restart: unless-stopped`**: si el contenedor muere (ver el bug de DNS
  explicado abajo), Docker lo reintenta solo en vez de quedar caído hasta
  que alguien lo note.
- **Depende de**: `comedoruagrm`, `nexware-landing` y `core` (orden de
  arranque, no espera a que estén realmente listos — ver sección 3 para
  por qué esto ya no es un problema).

### 2.2 `comedoruagrm` — React + Vite (modo desarrollo)

- **Imagen**: `node:22-alpine` (imagen genérica de Node, no una imagen
  propia — el código se monta desde el host).
- **`working_dir`**: `/app/projects/frontend/comedoruagrm`.
- **Comando**: `corepack enable pnpm && pnpm install && pnpm run dev --host 0.0.0.0`
  — instala dependencias y arranca Vite en modo dev **cada vez que el
  contenedor arranca** (no hay una imagen pre-buildeada, es intencional
  para desarrollo: el código cambia constantemente).
- **`CHOKIDAR_USEPOLLING=true`**: necesario para que Vite detecte cambios de
  archivos hechos desde Windows a través del bind mount (los eventos
  nativos de filesystem de Linux no siempre se propagan correctamente
  desde un volumen montado en Windows).
- **Volúmenes** (ver [sección 4](#4-volúmenes) para el detalle del porqué):
  - `.:/app` — todo el repo, bind mount desde el host.
  - `frontend_node_modules_root` y `comedoruagrm_node_modules_pkg` —
    **aislados** del bind mount de arriba, a propósito.
- **Container name**: `comedor-uagrm-frontend` (se mantiene así, sin
  renombrar, para no romper nada que ya dependiera de ese nombre — el
  nombre del *servicio* en `docker-compose.yml` sí es `comedoruagrm`).

### 2.2b `nexware-landing` — Astro (modo desarrollo)

- **Imagen**: `node:22-alpine`.
- **`working_dir`**: `/app/projects/frontend/nexware-landing`.
- **Comando**: `npm install && npm run dev` — este proyecto **no** es parte
  del workspace pnpm (ver `pnpm-workspace.yaml` y "Nexware guía de marca y
  guía técnica.md" en la raíz del repo), usa npm por su cuenta.
- **Puerto**: `4321` (default de Astro).
- **`astro.config.mjs`** declara `base: '/landing-page'` — tiene que
  coincidir exactamente con el prefijo que `nginx.conf` reenvía sin
  recortar (ver sección 3), si no los links/assets que genera Astro no
  van a coincidir con lo que el navegador realmente pide a través del
  proxy.
- **Volumen**: `nexware_landing_node_modules`, aislado del bind mount por
  el mismo motivo que `comedoruagrm_node_modules_pkg` (ver sección 4).

### 2.3 `core` — Spring Boot 4.1 / Java 21 (modo desarrollo)

El servicio corre `projects/backend/comedor-uagrm-core`. Su contenedor se
llama `comedor-uagrm-core` y es el que usan nginx y Prometheus.

- **Imagen**: `maven:3.9-eclipse-temurin-21-alpine` (Maven + JDK 21, imagen
  genérica).
- **`working_dir`**: `/app/projects/backend/comedor-uagrm-core`.
- **Comando**: `sh -c "apk add --no-cache fontconfig ttf-dejavu && mvn spring-boot:run -Dspring-boot.run.profiles=dev"`
  — corre con Spring Boot DevTools activo (recarga en caliente al cambiar
  código, ver `pom.xml`). Instala `fontconfig` y una fuente porque
  JasperReports las necesita para generar el PDF de la lista priorizada
  (CU06) y la imagen de Maven sobre alpine no las trae.
- **Datos de desarrollo (perfil `dev`)**: al arrancar crea, una sola vez,
  una cuenta de **Administrador DUBSS** de prueba (`admin@dubss.com` /
  `123123123`; `DatosInicialesAdmin`) y datos de prueba para la lista
  priorizada (3 convocatorias `[PRUEBA]`, 60 postulantes sin acceso con sus
  postulaciones y puntajes y 10 finalistas; `DatosPruebaListaPriorizada`) y,
  para el CU21, avisos de ejemplo, un comunicado `[PRUEBA]` y la cuenta de
  postulante finalista `postulante.finalista@prueba.local` / `123123123`
  (`DatosPruebaFinalistas`). Para el CU07 deja un expediente de ejemplo en cada
  uno de los 10 finalistas (`DatosPruebaExpedientes`): respuestas
  socioeconómicas, documentos (con un PDF pequeño subido a MinIO; si MinIO no
  está disponible solo avisa con un `WARN` y las filas quedan igual) y
  auditorías variadas: el 1 validado, el 2 observado (sin certificado de
  notas), el 3 con entrega y sin auditar, el 4 observado y luego validado, el
  5 no válido y del 6 al 10 con la entrega pendiente. Se ven en
  `GET /api/v1/finalistas/{codigo}/expediente`. Para el CU05 deja la convocatoria
  `[PRUEBA]` cerrada con cupos (5), puntaje mínimo (70) y cantidad de finalistas
  (15) de **ejemplo** (los reales los define la DUBSS), cuatro finalistas más (uno
  validado con puntaje bajo el mínimo, uno validado suficiente, uno ya adjudicado
  y uno ya no adjudicado por decisión final) y dos convocatorias de casos límite
  (un cupo libre con varios finalistas validados, y sin cupos ni mínimo definidos;
  `DatosPruebaAdjudicacion`). Para el CU12 crea la cuenta de **Directivo** de prueba
  `directivo@dubss.com` / `123123123` y dos convocatorias `[PRUEBA] Dashboard` (una con
  resultados publicados y otra sin publicar) con postulaciones en varios meses, y refresca
  la vista de indicadores (`DatosPruebaDashboard`). Para medir el sistema con
  volumen (B1), `DatosPruebaVolumen` reutiliza los postulantes de prueba y crea la
  convocatoria `[PRUEBA] Volumen - Becados y asistencias` con una postulación por
  postulante, sus **respuestas del formulario** (con los datos del formulario oficial
  de la DUBSS en `datos_extra`), un puntaje simulado de 0 a 70, las decisiones (los
  primeros `cupos` quedan adjudicados y la mitad de esa cantidad no adjudicados), una
  **beca** por adjudicado (algunas suspendidas o de baja, con su movimiento) y las
  **asistencias** de las becas vigentes en 35 días corridos (`SEED_VOLUMEN_DIAS`). Con
  `SEED_PRIORIZACION_POSTULACIONES=20000` genera 20.000 postulaciones, 1.000 becas y
  unas 17.000 asistencias en 12 s. El puntaje es una simulación, no el de la IA: para el
  real se reprocesa desde el CU26. Se apagan con
  `SEED_ADMIN_ENABLED=false`, `SEED_PRIORIZACION_ENABLED=false`,
  `SEED_FINALISTAS_ENABLED=false`, `SEED_EXPEDIENTES_ENABLED=false`,
  `SEED_ADJUDICACION_ENABLED=false`, `SEED_DASHBOARD_ENABLED=false` y
  `SEED_VOLUMEN_ENABLED=false`;
  `SEED_PRIORIZACION_POSTULACIONES=20000` sirve para medir el rendimiento.
  **Nunca corren fuera del perfil `dev`.**
- **Volúmenes**:
  - `.:/app` — todo el repo.
  - `~/.m2:/root/.m2` — el repositorio local de Maven del **host** (tu
    `C:\Users\<usuario>\.m2`), para no re-descargar todas las dependencias
    cada vez que se recrea el contenedor. Esto también significa que
    `./mvnw` corrido desde tu host y `mvn` corrido dentro del contenedor
    **comparten el mismo caché de dependencias**.
  - `/var/run/docker.sock:/var/run/docker.sock` — necesario para que
    **Testcontainers** (tests de integración, ver `TESTING_BACKEND.md`)
    pueda levantar contenedores (ej. un Postgres real) desde DENTRO de este
    contenedor. Sin esto, cualquier test que use Testcontainers falla con
    `Could not find a valid Docker environment`.
- **Variables de entorno propias del contenedor** (no vienen de `.env`,
  están fijas en `docker-compose.yml`):
  - `DOCKER_HOST=unix:///var/run/docker.sock` y
    `TESTCONTAINERS_RYUK_DISABLED=true` — necesarias para que Testcontainers
    se conecte de forma confiable al Docker Desktop de Windows a través del
    socket montado (ver nota de Docker Desktop en `TESTING_BACKEND.md`: en
    Windows, sin esto, la detección automática de Testcontainers falla).
- **`depends_on` con `condition: service_healthy`**: espera a que
  `postgres` y `redis` pasen su healthcheck antes de arrancar — a
  diferencia de `proxy`/`frontend`, acá sí importa que la DB esté
  realmente lista (Flyway corre migraciones al arrancar la app).

### 2.4 `postgres` — base de datos (PostgreSQL 18)

- **Imagen**: `postgres:18-alpine`.
- **Credenciales/DB**: vienen de `${POSTGRES_DB}`, `${POSTGRES_USER}`,
  `${POSTGRES_PASSWORD}` (del `.env` de la raíz — ver [sección 6](#6-variables-de-entorno)).
- **Volúmenes**:
  - `postgres_data:/var/lib/postgresql` — los datos reales, persistentes
    entre reinicios del contenedor.
  - `./infrastructure/postgres/init:/docker-entrypoint-initdb.d` — carpeta
    para scripts SQL/shell que Postgres ejecuta **una sola vez**, la
    primera vez que se inicializa un volumen vacío (convención propia de
    la imagen oficial de Postgres). **Hoy está vacía** (`.gitkeep`), no hay
    ningún script de inicialización custom todavía — el esquema real lo
    crea Flyway desde el backend (`V1__init_schema.sql`), no este mecanismo.
- **Healthcheck**: `pg_isready` cada 10s — es lo que usa `core` para
  saber cuándo arrancar.

### 2.5 `redis` — caché (Redis 8)

- **Imagen**: `redis:8-alpine`.
- **Config propia**: `infrastructure/redis/redis.conf`, montada de solo
  lectura, con:
  ```
  maxmemory 256mb
  maxmemory-policy allkeys-lru
  appendonly yes
  ```
  — límite de memoria de 256MB, política de desalojo LRU (descarta las
  claves menos usadas recientemente cuando se llena), y persistencia AOF
  habilitada (los datos sobreviven un restart del contenedor, no son
  puramente cache volátil).
- **Volumen**: `redis_data:/data` — para que la persistencia AOF de arriba
  tenga dónde escribir.
- **Estado de uso real**: el backend ya tiene `spring-boot-starter-data-redis`
  agregado y `spring.data.redis.host` apuntando acá, pero **todavía no hay
  ningún código de la aplicación que lo use de verdad** (el caso de uso
  planeado es el storage de refresh tokens, ver `SEGURIDAD_AUTH_BACKEND.md`
  — está documentado como pendiente, no implementado).

### 2.6 `minio` + `minio-init` — almacenamiento de archivos (S3-compatible)

- **`minio`**: imagen `minio/minio`, expone la API S3 en `9000` y la
  consola web de administración en `9001`. Credenciales de
  `${MINIO_ROOT_USER}`/`${MINIO_ROOT_PASSWORD}`. Volumen `minio_data:/data`
  para persistencia.
- **`minio-init`**: contenedor de **una sola corrida** (imagen `minio/mc`,
  el cliente de línea de comandos de MinIO). Corre
  `infrastructure/minio/create-buckets.sh` una vez, crea el bucket, y
  termina (`Exited (0)` es su estado normal y esperado — **no** es un
  servicio que deba quedar `Up`).
- **Qué hace `create-buckets.sh`** (ver el script completo en
  [sección 5](#5-el-script-de-minio-y-el-bug-que-tenía)):
  1. `mc alias set myminio http://minio:9000 "$MINIO_ROOT_USER" "$MINIO_ROOT_PASSWORD"`
     — registra las credenciales.
  2. `mc mb myminio/comedor-uagrm-storage --ignore-existing` — crea el
     bucket (el nombre **debe coincidir** con `app.minio.bucket-name` en
     `application.properties` del backend).
  3. `mc anonymous set download myminio/comedor-uagrm-storage` — hace el
     bucket de **lectura pública** (para servir imágenes/archivos sin
     necesitar autenticación en el `GET`, típico para avatares/fotos de un
     comedor universitario). La escritura sigue requiriendo credenciales.
- **Documentos del expediente (CU07)**: el backend los abre con una URL
  temporal de **5 minutos**, firmada (`AlmacenamientoService`). La firma usa
  el host `MINIO_PUBLIC_URL` (por defecto `http://localhost:9000`), no
  `MINIO_URL`: dentro de Docker `MINIO_URL` es
  `http://comedor-uagrm-minio:9000` y el navegador no lo ve. Si el portal se
  sirve desde otro dominio, `MINIO_PUBLIC_URL` es la dirección pública de
  MinIO. **Ojo:** mientras el bucket siga con lectura anónima
  (`mc anonymous set download`), quien conozca la ruta de un objeto lo puede
  abrir sin la firma; la URL temporal solo es una garantía real cuando el
  bucket deja de ser público (pendiente de decidir antes de producción).

### 2.7 `prometheus` — recolección de métricas

- **Imagen**: `prom/prometheus:latest`.
- **Config**: `infrastructure/prometheus/prometheus.yml`:
  ```yaml
  global:
    scrape_interval: 5s
  scrape_configs:
    - job_name: 'comedor-uagrm-core'
      metrics_path: '/prometheus'
      static_configs:
        - targets: ['comedor-uagrm-core:8080']
  ```
  Scrapea el backend cada 5 segundos en `/prometheus` (no `/actuator/prometheus`
  — el backend expone Actuator en la raíz, ver `LOGGING_BACKEND.md`/`SEGURIDAD_AUTH_BACKEND.md`).
  **Solo scrapea el backend** — no hay métricas de frontend, postgres,
  redis ni minio configuradas (ninguno expone un endpoint Prometheus hoy).

### 2.8 `grafana` — visualización de métricas

- **Imagen**: `grafana/grafana:latest`.
- **Provisioning automático**: monta
  `infrastructure/grafana/provisioning/datasources/`, que define un único
  datasource (Prometheus, marcado como default):
  ```yaml
  datasources:
    - name: Prometheus
      type: prometheus
      access: proxy
      url: http://comedor-uagrm-prometheus:9090
      isDefault: true
      editable: false
  ```
- **No hay ningún dashboard provisionado** — solo la conexión a Prometheus
  está lista. Si entrás a `http://localhost:3000` vas a poder armar
  queries/paneles a mano, pero no hay nada pre-armado todavía.
- **Login**: usuario/contraseña por defecto de la imagen de Grafana
  (`admin`/`admin`, pide cambiarla al primer login) — no está
  parametrizado por `.env`.

## 3. nginx: enrutamiento y el fix de DNS dinámico

`infrastructure/nginx/nginx.conf` tiene dos reglas:

| Ruta | Va a | Notas |
| --- | --- | --- |
| `/api/*` | `comedor-uagrm-core:8080` | Pasa `X-Real-IP`/`X-Forwarded-For`/`X-Forwarded-Proto` para que el backend sepa la IP real del cliente |
| `/*` (todo lo demás) | `comedor-uagrm-frontend:5173` | Incluye soporte de WebSockets (`Upgrade`/`Connection: upgrade`) — **obligatorio** para que el HMR de Vite funcione a través del proxy |

**Detalle importante, no obvio**: la resolución de esos nombres de
contenedor (`comedor-uagrm-core`, `comedor-uagrm-frontend`) es
**dinámica, en tiempo de request**, no fija al arrancar nginx:

```nginx
resolver 127.0.0.11 valid=10s;

location /api/ {
    set $backend_upstream http://comedor-uagrm-core:8080;
    proxy_pass $backend_upstream;
    ...
}
```

`127.0.0.11` es el DNS embebido de Docker dentro de la red del compose.
Usar `set $var ...` + `proxy_pass $var` (en vez de un bloque `upstream {}`
con el hostname fijo) hace que nginx resuelva el nombre **en cada
request**, no una sola vez al arrancar.

**Por qué importa**: con un `upstream {}` fijo (la config original de este
proyecto), si `core`/`frontend` no estaban levantados en el instante
exacto en que nginx arrancaba, nginx fallaba con
`host not found in upstream` y **el proceso moría por completo**, sin
reintentar — pasó de verdad en esta máquina tras un reinicio de Docker
Desktop a mitad de una sesión de trabajo, y `proxy` quedó `Exited (1)`
durante casi una hora sin que nadie lo notara. Con resolución dinámica,
nginx arranca igual aunque el destino no esté listo todavía, y devuelve
`502` hasta que el contenedor de destino aparezca — sin necesitar
reinicio manual. El `restart: unless-stopped` en `docker-compose.yml` es
la segunda capa de defensa para el mismo problema.

## 4. Volúmenes

| Volumen | Nombre real en Docker | Contenido | Se borra con |
| --- | --- | --- | --- |
| `postgres_data` | `comedor-uagrm-postgres_data` | Datos de la base de datos | `docker compose down -v` |
| `redis_data` | `comedor-uagrm-redis_data` | Persistencia AOF de Redis | `docker compose down -v` |
| `minio_data` | `comedor-uagrm-minio_data` | Objetos guardados en MinIO | `docker compose down -v` |
| `frontend_node_modules_root` | `comedor-uagrm-frontend-node_modules-root` | `node_modules` de la raíz del workspace pnpm, **dentro del contenedor** | `docker compose down -v` o `docker compose rm -f -s -v comedoruagrm` |
| `comedoruagrm_node_modules_pkg` | `comedor-uagrm-comedoruagrm-node_modules-pkg` | `node_modules` de `projects/frontend/comedoruagrm/`, **dentro del contenedor** | ídem |
| `nexware_landing_node_modules` | `comedor-uagrm-nexware-landing-node_modules` | `node_modules` de `projects/frontend/nexware-landing/` (npm, no pnpm), **dentro del contenedor** | `docker compose down -v` o `docker compose rm -f -s -v nexware-landing` |

Todos los nombres llevan el prefijo `comedor-uagrm-` **a propósito**: esta
plantilla se reutiliza para otros proyectos en la misma máquina, y sin ese
prefijo, dos proyectos distintos basados en la misma plantilla terminarían
compartiendo el mismo volumen físico de Postgres/Redis/MinIO (pasó de
verdad antes de este fix — ver el historial de `docs/README.md`).

**Por qué los `node_modules` de los frontends están en volúmenes separados
y no en el bind mount `.:/app`**: si no lo estuvieran, `pnpm install`/`npm
install` dentro del contenedor escribiría symlinks de Linux directo en tu
filesystem de Windows, apuntando a rutas que **solo existen dentro del
contenedor** (ej. `/app/node_modules/.pnpm/...`). Esos symlinks quedan
rotos para cualquier `pnpm`/`npm`/`tsc`/ESLint que corras en tu host, y un
`pnpm install`/`npm install` en el host los pisa de vuelta en sentido
contrario — rompiendo lo del contenedor. Con volúmenes nombrados, cada lado
(host y contenedor) tiene su propio `node_modules` real, completamente
independiente, y no chocan. Esto aplica igual a `nexware-landing` aunque
use npm en vez de pnpm — el problema de fondo (symlinks/binarios Linux
sobre un bind mount de Windows) no depende del gestor de paquetes.

El backend **no** tiene este problema porque Maven no genera nada parecido
a `node_modules` dentro del proyecto — todo lo que descarga vive en
`~/.m2`, que ya está mapeado explícitamente desde el host.

## 5. El script de MinIO y el bug que tenía

`infrastructure/minio/create-buckets.sh`:

```sh
#!/bin/sh
set -e

mc alias set myminio http://minio:9000 "$MINIO_ROOT_USER" "$MINIO_ROOT_PASSWORD"
mc mb myminio/comedor-uagrm-storage --ignore-existing
mc anonymous set download myminio/comedor-uagrm-storage

exit 0
```

**Historia real de un bug que hubo acá**: la versión original de este
script usaba `mc config host add` (un comando **deprecado**, ya no existe
en versiones actuales de `mc`) en vez de `mc alias set`, y no tenía
`set -e`. Resultado: `mc config host add` fallaba con
`command not found`, pero el script seguía igual, y los pasos siguientes
(`mc mb`, `mc anonymous set`) — al no tener un alias `myminio` realmente
registrado — cayeron a operar sobre una **ruta de archivo local dentro del
contenedor descartable**, en vez de MinIO real. El script imprimía
`Bucket created successfully` (mentira) y **el bucket nunca se creaba de
verdad** en el servidor real. Se detectó recién auditando el stack a fondo,
no porque algo fallara ruidosamente. Ahora, con `mc alias set` + `set -e`,
si algo falla de verdad, `minio-init` termina con código de error distinto
de 0 y es visible en `docker ps -a`.

## 6. Variables de entorno

Hay **tres** archivos `.env` (ninguno se commitea — `.gitignore` los
excluye, salvo los `.env.example` correspondientes que sí son parte del
repo y sirven de plantilla).

### 6.1 Raíz (`.env`, a partir de `.env.example`)

Usadas por `docker-compose.yml` para levantar `postgres`, `minio` e `ia`:

| Variable | Ejemplo | Para qué |
| --- | --- | --- |
| `POSTGRES_DB` | `comedor_uagrm_db` | Nombre de la base de datos que Postgres crea al inicializar el volumen |
| `POSTGRES_USER` | `comedor_uagrm_admin` | Usuario de Postgres |
| `POSTGRES_PASSWORD` | `comedor_uagrm_local_pass_123` | Password de Postgres |
| `MINIO_ROOT_USER` | `minio_admin` | Usuario admin de MinIO (mínimo 3 caracteres, si no MinIO no arranca) |
| `MINIO_ROOT_PASSWORD` | `minio_local_pass_123` | Password admin de MinIO (**mínimo 8 caracteres**, si no MinIO tira `FATAL` y no arranca — pasó de verdad en esta sesión) |
| `OPENROUTER_API_KEY` | (vacía, **nunca se versiona**) | Clave de OpenRouter para el asistente y la revisión previa (CU-EXTRA-02 y 03), la usa el servicio `ia`. Sin ella ambas ayudas quedan «no disponibles» y el resto funciona igual |
| `LLM_MODELO` | `anthropic/claude-haiku-5.5` | Opcional: modelo de OpenRouter que usa el servicio `ia` |

### 6.2 Backend core (`projects/backend/comedor-uagrm-core/.env`, a partir de `.env.example`)

Usadas directamente por Spring Boot (`application.properties` las lee vía
`${VARIABLE:default}`):

| Variable | Para qué | Default si no está |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | URL JDBC de Postgres | `jdbc:postgresql://localhost:5432/comedor_uagrm_db` |
| `SPRING_DATASOURCE_USERNAME` | Usuario de la DB | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Password de la DB | `postgres` |
| `SPRING_DATA_REDIS_HOST` | Host de Redis | `localhost` |
| `MINIO_URL` | URL de la API S3 de MinIO | `http://localhost:9000` |
| `MINIO_ROOT_USER` | Usuario de MinIO (reusa el mismo que el root de arriba) | `minio_admin` |
| `MINIO_ROOT_PASSWORD` | Password de MinIO | `minio_local_pass_123` |
| `CORS_ALLOWED_ORIGINS` | Orígenes permitidos para CORS (separados por coma) | `http://localhost:5173,http://localhost` |
| `RATE_LIMIT_CAPACITY` | Cupo del rate limit por IP (ver `SEGURIDAD_AUTH_BACKEND.md#rate-limit`) | `100` |
| `RATE_LIMIT_REFILL_PER_MINUTE` | Cuántos tokens se regeneran por minuto | `100` |
| `MAIL_HOST` / `MAIL_PORT` | Servidor SMTP (en desarrollo, Mailpit) | `localhost` / `1025` |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | Credenciales del SMTP real (vacías con Mailpit) | vacías |
| `MAIL_SMTP_AUTH` / `MAIL_SMTP_STARTTLS` | `true` con un proveedor real | `false` |
| `MAIL_FROM` | Remitente de los correos | `no-responder@comedoru.local` |
| `FRONTEND_URL` | URL del portal web, base del enlace del correo de recuperación | `http://localhost` |
| `RESET_TTL_MINUTES` | Vigencia del enlace de restablecimiento (minutos) | `60` |

| `FIREBASE_CREDENTIALS_PATH` | Ruta al JSON de la cuenta de servicio de Firebase (push). En Docker ya apunta a `/run/secrets/firebase-sa.json` | vacía (push en modo log) |
| `NOTIFICACIONES_REINTENTOS` / `NOTIFICACIONES_ESPERAS_MS` | Intentos de un envío de push o correo y esperas entre ellos | `3` / `2000,8000` |

> `CORS_ALLOWED_ORIGINS` y las dos de `RATE_LIMIT_*` tienen default
> razonable en `application.properties`, así que no es obligatorio
> definirlas en `.env` salvo que se necesite un valor distinto.

#### Notificaciones push (Firebase) — CU-EXTRA-01

El backend envía push con Firebase Cloud Messaging y la app Android los recibe.
Necesita **dos archivos del mismo proyecto de Firebase**, ninguno se versiona:

| Archivo | De dónde sale | Dónde se deja |
| --- | --- | --- |
| Cuenta de servicio (JSON) | Firebase Console → Configuración del proyecto → Cuentas de servicio → «Generar nueva clave privada» | `projects/backend/comedor-uagrm-core/secrets/firebase-sa.json` (**ese nombre exacto**) |
| `google-services.json` | Firebase Console → Tus apps → Android (paquete `com.comedoruagrm.mobile`) | `projects/mobile/android/app/google-services.json` (hay un `.example` como plantilla) |

- `docker-compose.yml` monta la carpeta `secrets/` en `core` como solo lectura en `/run/secrets`.
- **Sin esos archivos todo funciona igual**: el backend arranca con el push en modo log (solo escribe en el log cuántos teléfonos se habrían avisado) y los avisos se guardan y salen por correo (Mailpit). El CI tampoco necesita secretos.
- Para trabajar con push real, pídele los archivos a quien los tenga **por un canal privado** (nunca git ni un chat grupal: el JSON da permisos sobre el proyecto de Firebase), o crea tu propio proyecto de Firebase y genera ambos desde ahí.

### 6.3 Frontend — ComedorUAGRM (`projects/frontend/comedoruagrm/.env`, a partir de `.env.example`)

Usadas por Vite (`import.meta.env.VITE_*`, solo las que empiezan con
`VITE_` quedan expuestas al código del navegador):

| Variable | Para qué | Default |
| --- | --- | --- |
| `VITE_API_BASE_URL` | URL base de la API que usa `apiClient` (`src/store/apiClient.ts`) | `http://localhost:8080/api/v1` |
| `VITE_ENABLE_API_LOGS` | Prende/apaga el logging de requests HTTP en consola (`src/store/createBaseApi.ts`) | `false` |

> Nota: `VITE_API_BASE_URL` apunta **directo al backend** (`:8080`), no al
> proxy (`:80`) — el frontend en desarrollo bypasea nginx para las
> llamadas a la API.

## 7. Los dos `Dockerfile` de producción

`docker-compose.yml` es exclusivamente para **desarrollo** (imágenes
genéricas + bind mount del código, sin build). Para producción existen dos
`Dockerfile` independientes, probados manualmente esta sesión con
`docker build`/`docker run` reales (no solo revisados a ojo):

### 7.1 `projects/backend/comedor-uagrm-core/Dockerfile`

Build multi-stage self-contenido (contexto = `projects/backend/comedor-uagrm-core`,
no la raíz — el core no es un workspace, es un único módulo Maven):

1. **Etapa `builder`** (`maven:3.9.6-eclipse-temurin-21-alpine`): copia
   `pom.xml` primero (cache de capas de Docker), descarga dependencias
   offline, copia `src/`, compila y empaqueta el `.jar` (`-DskipTests`
   para agilizar el build — los tests ya corrieron en CI/pre-commit antes
   de llegar acá).
2. **Etapa runtime** (`eclipse-temurin:21-jre-alpine`, sin Maven ni
   compiladores — imagen final más liviana): instala `fontconfig` y una
   fuente (JasperReports las necesita para el PDF de la lista priorizada),
   crea un usuario sin privilegios (`springuser`) y corre el `.jar` como
   ese usuario, no como root.

```bash
docker build -f projects/backend/comedor-uagrm-core/Dockerfile -t comedor-uagrm-core projects/backend/comedor-uagrm-core
```

Probado real: build exitoso, y corriendo contra la red de
`docker-compose.yml` (Postgres/Redis/MinIO reales) arrancó y `/health`
respondió `200` a la primera, sin ajustes.

### 7.2 `projects/frontend/comedoruagrm/Dockerfile`

Build multi-stage, pero acá **el contexto de build es la raíz del repo**,
no `projects/frontend/comedoruagrm` — es un detalle crítico, documentado en
un comentario al principio del propio archivo:

```bash
docker build -f projects/frontend/comedoruagrm/Dockerfile -t comedor-uagrm-frontend .
```

> `nexware-landing` todavía no tiene un `Dockerfile` de producción propio —
> hoy es solo un placeholder servido en modo desarrollo (ver sección 2.2b).
> Al construir la landing real, se agrega acá un Dockerfile análogo al del
> backend (build con `npm`, contexto limitado a
> `projects/frontend/nexware-landing` porque no es parte del workspace
> pnpm) que sirva `dist/` (el output estático de `astro build`) con nginx.

**Por qué contexto raíz**: el proyecto es un workspace de pnpm
(`pnpm-workspace.yaml` en la raíz). Para que `pnpm install` use el
`pnpm-lock.yaml` real (build reproducible) en vez de resolver versiones
nuevas cada vez, hace falta copiar `package.json` + `pnpm-workspace.yaml` +
`pnpm-lock.yaml` de la raíz antes de instalar, algo que un contexto
limitado a `projects/frontend/comedoruagrm/` no puede ver.

1. **Etapa `builder`** (`node:22-alpine`): copia los manifiestos primero
   (cache de capas), instala con `pnpm install --frozen-lockfile --filter
   comedor-uagrm-frontend...` (falla si el lockfile no está sincronizado,
   en vez de regenerarlo silenciosamente), copia el código y buildea con
   `pnpm --filter comedor-uagrm-frontend build`.
2. **Etapa runtime** (`nginx:alpine`): sirve los archivos estáticos
   compilados (`dist/`) — este nginx es **distinto** al `proxy` de
   `docker-compose.yml`, es exclusivo de esta imagen de producción, sin
   ninguna config custom (usa el `nginx.conf` default de la imagen).

**Hay un `.dockerignore` en la raíz del repo** (no en
`projects/frontend/comedoruagrm/`, porque el contexto de build es la raíz
— Docker solo lee el `.dockerignore` que está en la raíz del contexto).
Sin él, `COPY projects/frontend/comedoruagrm ./projects/frontend/comedoruagrm`
arrastraba el `node_modules` real del host hacia adentro de la imagen, con
symlinks apuntando a rutas que no existen ahí — rompía el build con
`Cannot find module`. Excluye `node_modules`, `dist`, `.dart_tool`,
`build`, `target`, `.git` y los `.env` reales (dejando pasar los
`.env.example`) en cualquier subcarpeta del repo.

Probado real: build exitoso, contenedor corriendo, `200` +
`<title>ComedorUAGRM</title>` al pedir `/`.

## 8. Qué NO está implementado todavía (para que quede explícito, no ambiguo)

- **Sin dashboards de Grafana** — solo el datasource de Prometheus está
  provisionado.
- **Sin métricas de nada más que el backend** — frontend/postgres/redis/minio
  no exponen métricas a Prometheus.
- **Rate limit del backend no es distribuido** — vive en memoria del
  proceso (`ConcurrentHashMap`), correcto para una sola instancia; con más
  de una réplica cada una tendría su propio cupo independiente (ver
  `SEGURIDAD_AUTH_BACKEND.md#rate-limit`).
- **Redis está levantado y conectado, pero sin ningún uso real** todavía
  (el caso de uso planeado —refresh tokens— no está implementado).
- **Sin CI** — no hay `.github/workflows/` ni ningún pipeline que corra
  tests/lint automáticamente en un push o PR.
- **`infrastructure/postgres/init/` y `infrastructure/docker/` están
  vacías** (`.gitkeep`) — reservadas para scripts de inicialización de
  Postgres o configuración Docker adicional que todavía no hizo falta.
