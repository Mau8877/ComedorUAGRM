# Pruebas de caja negra: Persona A

Casos de prueba de los 13 casos de uso de la persona A (cuentas, auditoría y adjudicación, BI y estado de la postulación), con la estructura de la sección 9.2.1 del documento de taller. Cada caso se ejecutó sobre el sistema real levantado con `docker compose up -d` (web en `http://localhost` (proxy nginx) y API en `http://localhost:8080`, perfil `dev`, datos sembrados `[PRUEBA]`). Las capturas se tomaron con Playwright (`tests/e2e/caja-negra/`, `tests/e2e/playwright.cn.config.ts`).

Fecha de ejecución: 24/11/2026. El resultado obtenido y el veredicto reflejan lo que respondió el sistema en esa ejecución.

| CU | Casos | Resultado de cada caso |
| --- | --- | --- |
| [CU01](CU01%20-%20Registrarse%20y%20autenticarse.md) | 4 | Correcto, Correcto, Correcto, Correcto |
| [CU15](CU15%20-%20Recuperar%20contraseña%20y%20gestionar%20perfil.md) | 3 | Correcto, Correcto, Correcto |
| [CU14](CU14%20-%20Gestionar%20usuarios%20y%20roles.md) | 3 | Correcto, Correcto, Correcto |
| [CU06](CU06%20-%20Visualizar%20lista%20priorizada%20de%20postulantes.md) | 3 | Correcto, Correcto, Correcto |
| [CU21](CU21%20-%20Notificar%20finalistas%20y%20publicar%20comunicados.md) | 4 | Correcto, Correcto, Correcto, Correcto |
| [CU07](CU07%20-%20Auditar%20expediente%20finalista.md) | 3 | Correcto, Correcto, Correcto |
| [CU19](CU19%20-%20Devolver%20postulación%20para%20corrección.md) | 2 | Correcto, Correcto |
| [CU20](CU20%20-%20Archivar%20o%20rechazar%20postulación.md) | 2 | Correcto, Correcto |
| [CU05](CU05%20-%20Auditar%20y%20adjudicar%20becas.md) | 3 | Correcto, Correcto, Correcto |
| [CU22](CU22%20-%20Publicar%20resultados%20de%20adjudicación.md) | 3 | Correcto, Correcto, Correcto |
| [CU08](CU08%20-%20Generar%20acta%20de%20adjudicación.md) | 3 | Correcto (tras corregir el entorno de MinIO), Correcto, Correcto |
| [CU04](CU04%20-%20Consultar%20estado%20de%20postulación.md) | 2 | Correcto, Correcto |
| [CU12](CU12%20-%20Visualizar%20dashboard%20de%20indicadores%20BI.md) | 4 | Correcto, Correcto, Correcto, Correcto |

## Hallazgos de la ejecución

- **CU08, primer intento con error:** la generación del acta falló con «Ocurrió un error en el servidor» porque el backend no podía subir el PDF a MinIO. La causa es el entorno: el `.env` raíz de esta máquina fija `MINIO_ROOT_USER=admin` / `MINIO_ROOT_PASSWORD=admin12345` (distinto del `.env.example`, que usa `minio_admin` / `minio_local_pass_123`) y `docker-compose.yml` no pasa esas variables al contenedor `core`, que usa las predeterminadas de `application.properties`. Se creó en MinIO el usuario `minio_admin` con la contraseña predeterminada y se repitió el caso, que pasó. No se modificó ningún archivo del repositorio.
- **CU12:** la gestión que el dashboard selecciona por defecto («[PRUEBA] Escenarios») no tiene indicadores calculados porque se sembró después de la última actualización de los indicadores (15/11/2026); se ve el aviso «No hay datos para la selección elegida todavía.». Con la gestión «[PRUEBA] 2026-II» sí hay datos.
- **CU08, PDF:** el nombre largo de la convocatoria de prueba se corta en el encabezado del acta (es un dato de siembra).
- Ningún caso de esta persona quedó «Incorrecto».

## Datos que cambiaron durante las pruebas

Las pruebas modifican la base de desarrollo: E03 (Ana Zambrana auditada, Elena notificada), E04 (Elena adjudicada, Ana Zambrana devuelta, Ana Salvatierra archivada), E05 (publicada), E06 (acta 001/2026 generada) y varias cuentas nuevas. Para repetirlas hay que volver a sembrar la base (`docker compose down -v`).

# Pruebas de caja negra: Persona B

Casos de prueba de los 13 casos de uso de la persona B (convocatoria y postulación, preselección con IA, becados y asistencia, bitácora), con la misma estructura. Cada caso se ejecutó sobre el sistema real levantado con `docker compose up -d` sobre una base recién sembrada (`docker compose down -v`, datos `[PRUEBA]` E01 a E08). Las capturas se tomaron con Playwright (`tests/e2e/caja-negra/`, mismo `playwright.cn.config.ts`, con `WEB_URL=http://localhost:5173`).

Fecha de ejecución: 30/11/2026.

| CU | Casos | Resultado de cada caso |
| --- | --- | --- |
| [CU02](CU02%20-%20Enviar%20postulación%20a%20la%20Beca%20Comedor.md) | 3 | Correcto, Correcto, Correcto |
| [CU03](CU03%20-%20Precalificar%20con%20IA.md) | 3 | Correcto, Correcto, Correcto |
| [CU09](CU09%20-%20Generar%20planilla%20de%20asistencia.md) | 4 | Correcto, Correcto, Correcto, Correcto |
| [CU10](CU10%20-%20Registrar%20asistencia%20digital.md) | 4 | Correcto, Correcto, Correcto, Correcto |
| [CU11](CU11%20-%20Cotejar%20registro%20contra%20respaldo%20físico.md) | 4 | Correcto, Correcto, Correcto, Correcto |
| [CU13](CU13%20-%20Gestionar%20convocatoria%20y%20gestión%20académica.md) | 3 | Correcto, Correcto, Correcto |
| [CU16](CU16%20-%20Digitalizar%20y%20adjuntar%20documentos.md) | 3 | Correcto, Correcto, Correcto |
| [CU17](CU17%20-%20Guardar%20borrador%20de%20postulación.md) | 3 | Correcto, Correcto, Correcto |
| [CU18](CU18%20-%20Validar%20elegibilidad%20y%20duplicados.md) | 2 | Correcto, Correcto |
| [CU23](CU23%20-%20Gestionar%20padrón%20de%20becados.md) | 4 | Correcto, Correcto, Correcto, Correcto |
| [CU24](CU24%20-%20Consultar%20historial%20de%20asistencia%20y%20estado%20de%20beca.md) | 4 | Correcto, Correcto, Correcto, Correcto |
| [CU25](CU25%20-%20Consultar%20bitácora%20de%20acciones.md) | 4 | Correcto, Correcto, Correcto, Correcto |
| [CU26](CU26%20-%20Parametrizar%20modelo%20de%20preselección%20y%20reprocesar%20puntajes.md) | 4 | Correcto, Correcto, Correcto, Correcto |

## Hallazgos de la ejecución (persona B)

- **CU03:** el caso B detiene el contenedor del módulo de IA (`docker stop comedor-uagrm-ia`) y el C lo reanuda; la postulación pendiente se calificó sola en unos dos minutos.
- **CU10 (app móvil):** el CU solo existe en la app Flutter; se probó su compilación web (`cd projects/mobile && flutter build web`, servida con `python -m http.server 5000` en `build/web`, origen que el backend ya admite por CORS) con Playwright en un viewport de teléfono (412 × 860), `MOVIL_URL=http://localhost:5000`. Para que Playwright vea los campos se activa la semántica de Flutter (`flt-semantics-placeholder`) y se escribe con el teclado. Observación: con la beca suspendida el aviso dice «La beca está beca suspendida…» (repite «beca»; `registrar_asistencia_screen.dart:137` reutiliza la etiqueta del estado).
- **CU11:** los registros digitales de E08 son de octubre, por eso `cu11.spec.ts` genera por API (una sola vez) la planilla del 01/10/2026 al 31/10/2026 antes de los casos.
- **CU23:** los casos A a D modifican el padrón (E06 queda con 3 becas; en E07 se suspende a Ana Zambrana Heredia y Mario Cuéllar Soliz reemplaza la baja), por eso se ejecutan una sola vez, en orden, sobre la base recién sembrada.
- **CU09:** un primer intento del caso A, que falló en el script por un selector de diálogo, ya había generado una planilla del mismo periodo; por eso la lista de la captura final muestra dos planillas del 01/11/2026 al 30/11/2026.
- **CU24:** la cuenta `postulante.finalista@prueba.local` sí tiene beca (escenario «[PRUEBA] Volumen»), por eso el caso «sin beca» usa un postulante nuevo registrado por API.
- **CU26 (observación):** antes de guardar, la pantalla anunciaba la versión «v1.0» («Nuevo (v1.0)», «Guardar versión v1.0»), pero el backend creó la «v1.1» porque la v1.0 ya existía archivada; la versión guardada es correcta, la que se anuncia no. Además, las convocatorias sembradas E02 a E04 muestran «Calificadas: 0» en el reprocesamiento porque la semilla no les crea respuestas socioeconómicas (la consulta las exige); por eso el caso C usa «[CN] Convocatoria de postulación». Los casos cambian la versión vigente y los puntajes: se ejecutan una sola vez sobre la base recién sembrada.
- **Precondición por API:** los postulantes sembrados no pueden iniciar sesión (`password_hash = '!'`) y E01 no tiene documentos requeridos; `tests/e2e/caja-negra/preparacion.ts` crea la convocatoria «[CN] Convocatoria de postulación» y registra un postulante nuevo para cada caso.

- **Puerto 80 ocupado:** en esta máquina el puerto 80 lo retenía otro proceso (Docker Desktop / `wslrelay`) y el contenedor `proxy` no pudo publicarlo. Como la web llama a la API directo en `http://localhost:8080` y el backend acepta el origen `http://localhost:5173` (CORS), las pruebas usaron el servidor de Vite del contenedor `frontend` (`http://localhost:5173`). No se modificó ningún archivo del repositorio.

# Pruebas de vulnerabilidad (cap. 9, 9.3.3)

Guion `tests/e2e/caja-negra/vulnerabilidad.spec.ts` (12 pruebas, en serie; la V12 agota el cupo de peticiones de la IP y va al final). Resultados en `capturas/VUL/observado.txt` y capturas `V07-final.png` y `V08-final.png`. Ejecutado el 30/11/2026: las 12 obtuvieron el resultado esperado.

| ID | Control | Resultado |
| --- | --- | --- |
| V01 | Sin token | 401 ERR_AUTH_01 |
| V02 | Token alterado (payload y firma) | 401 ERR_AUTH_01 |
| V03 | Rol sin permiso | 403 ERR_AUTH_07 |
| V04 | Refresh token tras cerrar sesión | 401 ERR_AUTH_06 |
| V05 | Inyección SQL en login | 401 ERR_AUTH_04, tabla usuario intacta |
| V06 | Inyección SQL en filtro de bitácora | 200 con 0 resultados |
| V07 | XSS almacenado en el nombre | Se muestra literal, no se ejecuta (observación: el registro acepta etiquetas HTML en nombres) |
| V08 | PNG disfrazado de PDF | «El contenido del archivo no corresponde a su formato» |
| V09 | Fuerza bruta | Bloqueo tras 5 fallos (403 ERR_AUTH_05, 5 min) |
| V10 | CORS origen ajeno | 403 sin Access-Control-Allow-Origin |
| V11 | Contraseñas en la base | BCrypt $2a$10$, ninguna en texto plano |
| V12 | Límite de peticiones | 429 ERR_SYS_02 al agotar el cupo |
