# UT-CUX02-BE-02 — Contexto público de la convocatoria en el core

| Campo | Valor |
|-------|-------|
| **Código** | `UT-CUX02-BE-02` |
| **Nombre** | `ContextoConvocatoriaService`: convocatoria abierta (o próxima) con sus documentos |
| **Caso de uso** | CU-EXTRA-02-BACKEND |
| **Depende de** | — (usa repositorios de consulta ya existentes de `postulaciones`) |

## Antes de implementar

`ARQUITECTURA_BACKEND.md` (regla de dependencia entre features), `backend/TESTING_BACKEND.md`.

## Solicitud de negocio

El asistente solo sirve si conoce la convocatoria real: su cierre y los documentos que pide.

## Objetivo

Un service de `postulaciones` devuelve lo público de la convocatoria vigente, listo para mandar a la IA.

## Alcance

- `postulaciones/dto/ContextoConvocatoria.java`: `record ContextoConvocatoria(Vigente vigente, Proxima proxima)` con `Vigente(nombre, gestion, fechaCierre, documentos)`, `Documento(nombre, descripcion, obligatorio)` y `Proxima(nombre, fechaApertura)`.
- `postulaciones/service/ContextoConvocatoriaService.actual()`: usa `EnvioPostulacionConsultaRepository.convocatoriaAbierta` / `proximaConvocatoria` y `DocumentosPostulacionConsultaRepository.requeridos`, con el `Clock` del proyecto. Solo lectura, sin `@PreAuthorize` (lo pone quien lo usa).
- No expone cupos, puntaje mínimo ni cantidad de finalistas.
- `ContextoConvocatoriaServiceTest`: abierta con documentos, sin abierta con próxima, sin ninguna.

Archivos esperados (crear/tocar): `ContextoConvocatoria.java`, `ContextoConvocatoriaService.java`, `ContextoConvocatoriaServiceTest.java`.

## Fuera de alcance (no tocar)

- Los repositorios de consulta (se usan tal como están).
- Endpoints nuevos de `postulaciones`: este service no se expone por HTTP.

## Resultado esperado

`asistente` puede pedir el contexto de la convocatoria sin acceder a repositorios de otro módulo.

## Validación

1. `./mvnw -o test -Dtest=ContextoConvocatoriaServiceTest` en verde (3 tests).
2. `./mvnw -o checkstyle:check` sin violaciones.
