# UT-CUX02-BE-03 — Endpoint del asistente en el core

| Campo | Valor |
|-------|-------|
| **Código** | `UT-CUX02-BE-03` |
| **Nombre** | `POST /api/v1/asistente/preguntar`: cliente de la IA, service y controller |
| **Caso de uso** | CU-EXTRA-02-BACKEND |
| **Depende de** | UT-CUX02-BE-01, UT-CUX02-BE-02 |

## Antes de implementar

`backend/ENDPOINTS_BACKEND.md`, `RESPONSES_BACKEND.md`, `SEGURIDAD_AUTH_BACKEND.md` (roles), `LOGGING_BACKEND.md`, `TESTING_BACKEND.md`.

## Solicitud de negocio

El navegador no habla con la IA (red interna); el core autentica al postulante, agrega el contexto y degrada sin error si la IA falla.

## Objetivo

El postulante pregunta por `POST /api/v1/asistente/preguntar` y recibe `{ disponible, respuesta }`.

## Alcance

- Feature nueva `features/asistente/`:
  - `dto/`: `MensajeAsistente` (`rol` `usuario|asistente`, `texto` ≤ 2000), `PreguntaAsistenteRequest` (`pregunta` 1–500, `historial` ≤ 10), `RespuestaAsistenteResponse(disponible, respuesta)`, y el contrato con la IA `SolicitudAsistenteIa` (fechas en ISO-8601, listas vacías, nunca `null`) y `RespuestaAsistenteIa`.
  - `exception/AsistenteNoDisponibleException`: interna, nunca llega al cliente.
  - `service/IaAsistenteClient.responder()`: `RestClient` contra `app.ia.base-url`, tiempo de espera `app.ia.asistente.timeout-segundos` (30); cualquier fallo → `AsistenteNoDisponibleException`.
  - `service/AsistenteService.responder()`: `@PreAuthorize("hasRole('POSTULANTE')")`, arma la solicitud con `ContextoConvocatoriaService.actual()`; ante fallo, `WARN` (`module=asistente`, sin el texto) y `disponible: false` con `AVISO_NO_DISPONIBLE`.
  - `controller/AsistenteController.preguntar()`: `@Valid`, un llamado al service, `ApiResponse.success`.
- `application.properties`: `app.ia.asistente.timeout-segundos=${IA_ASISTENTE_TIMEOUT_SEGUNDOS:30}`.
- Tests: `AsistenteServiceTest`, `IaAsistenteClientTest` (servidor HTTP falso), `AsistenteControllerTest` (`@SpringBootTest` con el service simulado: `200`, `400`, `401`).

Archivos esperados (crear/tocar): `features/asistente/**`, `application.properties`, sus tests.

## Fuera de alcance (no tocar)

- `RutasPublicas`: el endpoint **no** es público.
- Bitácora y `docs/errors/`: no hay acción auditada ni código de error nuevo.
- `revisar-formulario` (CU-EXTRA-03).

## Resultado esperado

Un postulante con sesión obtiene respuestas del asistente; otro rol recibe `403`; con la IA caída, `200` con `disponible: false`.

## Validación

1. `./mvnw -o test -Dtest='AsistenteServiceTest,IaAsistenteClientTest'` en verde.
2. Con Docker: `AsistenteControllerTest` en verde (pregunta vacía o rol de historial inválido `400` `ERR_SYS_01` sin llamar al service, sin sesión `401`, `200` con la respuesta).
3. Manual: con una cuenta de administrador, `POST /api/v1/asistente/preguntar` responde `403` `ERR_AUTH_07`.
4. `./mvnw -o checkstyle:check` sin violaciones.
