# UT-CUX03-BE-02 — Endpoint de revisión en el core

| Campo | Valor |
|-------|-------|
| **Código** | `UT-CUX03-BE-02` |
| **Nombre** | `POST /api/v1/asistente/revisar-formulario` |
| **Caso de uso** | CU-EXTRA-03-BACKEND |
| **Depende de** | UT-CUX03-BE-01; feature `asistente` (ya existe, CU-EXTRA-02) |

## Antes de implementar

`backend/ENDPOINTS_BACKEND.md`, `SEGURIDAD_AUTH_BACKEND.md`, `LOGGING_BACKEND.md`, `TESTING_BACKEND.md`.

## Solicitud de negocio

El navegador no llega a la IA y el formulario lleva datos de terceros: el core autentica, anonimiza y degrada sin error.

## Objetivo

El postulante manda su formulario y recibe las observaciones, sin que se guarde nada.

## Alcance

- `asistente/dto/`: `SolicitudRevisionIa` (formulario anonimizado), `ResultadoRevisionIa`, `ObservacionRevisionResponse`, `RevisionPreviaResponse` (con `noDisponible()`).
- `IaAsistenteClient.revisar()`: misma configuración y manejo de fallos que `responder()`.
- `AsistenteService.revisar(GuardarBorradorRequest)`: `@PreAuthorize("hasRole('POSTULANTE')")`; `anonimizar()` (sin nombres del grupo familiar, barrio ni calle; listas vacías en vez de `null`); ante fallo, `WARN` y `noDisponible()`. No consulta ni modifica `postulacion`.
- `AsistenteController.revisarFormulario()`.
- Tests en `AsistenteServiceTest`, `IaAsistenteClientTest` y `AsistenteControllerTest`.

Archivos esperados (crear/tocar): `asistente/dto/*Revision*`, `IaAsistenteClient.java`, `AsistenteService.java`, `AsistenteController.java`, sus tests.

## Fuera de alcance (no tocar)

- `GuardarBorradorRequest` y `DatosComplementarios` (se reutilizan tal cual).
- Servicios de borrador y envío (CU-17, CU-02).

## Resultado esperado

`POST /api/v1/asistente/revisar-formulario` devuelve las observaciones o `disponible: false`; la postulación no cambia.

## Validación

1. `./mvnw -o test -Dtest='AsistenteServiceTest,IaAsistenteClientTest'` en verde (incluye que la solicitud a la IA no lleva nombres, barrio ni calle).
2. Con Docker: `AsistenteControllerTest.revisarFormulario_da200ConLasObservaciones` en verde.
3. `./mvnw -o checkstyle:check` sin violaciones.
