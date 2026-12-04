# UT-CUX03-BE-01 — Reglas y revisión con LLM en el módulo de IA

| Campo | Valor |
|-------|-------|
| **Código** | `UT-CUX03-BE-01` |
| **Nombre** | `app/revision.py` y ruta `POST /api/v1/revision-formulario` |
| **Caso de uso** | CU-EXTRA-03-BACKEND |
| **Depende de** | `app/llm.py` (ya existe, UT-CUX02-BE-01) |

## Antes de implementar

`backend-ia/PUNTAJE_IA.md` (privacidad, tests, estilo).

## Solicitud de negocio

Muchas devoluciones (CU-19) se deben a respuestas contradictorias que el postulante podría corregir solo si alguien se las señalara antes de enviar.

## Objetivo

La IA devuelve observaciones de coherencia del formulario, con reglas fijas siempre y comentarios del LLM cuando está disponible.

## Alcance

- `app/schemas_asistente.py`: `MiembroFamiliar`, `Infraestructura`, `SolicitudRevision` (todo opcional), `CAMPOS_REVISION`, `Observacion(campo, nivel, mensaje, origen)`, `ResultadoRevision(observaciones, resumen, iaDisponible)`.
- `app/revision.py`:
  - `revisar_reglas()`: ingresos frente a rango (`RANGOS_INGRESOS`, tolerancia Bs. 100), ingresos en 0 sin comentario, hijos frente al grupo familiar, patrimonio frente a tenencia, otro beneficio y discapacidad sin detalle, monoparental con «Ambos padres», discapacidad en el hogar sin mención, grupo familiar vacío, más dependientes que personas.
  - `INSTRUCCIONES_REVISION`: JSON estricto, como mucho 4 observaciones, no repetir las reglas, nunca sugerir cambios para subir el puntaje.
  - `interpretar_respuesta_llm()`: extrae el JSON, descarta campos o niveles desconocidos y recorta a 4.
  - `revisar()`: reglas + LLM; si el LLM falla o su JSON no sirve, solo reglas con `iaDisponible: false`.
- `app/main.py`: ruta `POST /api/v1/revision-formulario`.
- `tests/test_revision.py`.

Archivos esperados (crear/tocar): `app/revision.py`, `app/schemas_asistente.py`, `app/main.py`, `tests/test_revision.py`.

## Fuera de alcance (no tocar)

- `app/scoring.py`, `app/config.py` y `/api/v1/puntaje`.
- `app/llm.py` (se usa como está).

## Resultado esperado

Para cualquier formulario la ruta responde `200` con las comprobaciones automáticas, aun sin clave del LLM.

## Validación

1. `pytest` en verde (incluye `tests/test_revision.py`: cada regla, tolerancia del rango, formulario coherente sin observaciones, LLM caído, JSON inválido, observaciones del LLM fuera de formato descartadas o corregidas, `422` por valores fuera de rango).
2. `ruff check . ; ruff format --check .` sin errores.
