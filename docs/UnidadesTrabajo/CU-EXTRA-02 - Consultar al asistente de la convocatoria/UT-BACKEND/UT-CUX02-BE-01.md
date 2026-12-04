# UT-CUX02-BE-01 — Cliente del LLM y asistente en el módulo de IA

| Campo | Valor |
|-------|-------|
| **Código** | `UT-CUX02-BE-01` |
| **Nombre** | Cliente del LLM (OpenRouter) y ruta del asistente en `comedor-uagrm-ia` |
| **Caso de uso** | CU-EXTRA-02-BACKEND |
| **Depende de** | — |

## Antes de implementar

`backend-ia/PUNTAJE_IA.md` (privacidad, estilo, tests) y el README del módulo de IA.

## Solicitud de negocio

Las dudas del postulante sobre la beca se repiten y hoy solo se resuelven en la DUBSS; un asistente que responda con lo que el sistema sabe descarga esas consultas.

## Objetivo

El módulo de IA responde `POST /api/v1/asistente/responder` con un modelo de lenguaje restringido a la base de conocimiento y a la convocatoria recibida.

## Alcance

- `app/llm.py`: `ConfiguracionLlm` (lee `OPENROUTER_API_KEY`, `LLM_MODELO` = `anthropic/claude-haiku-5.5`, `LLM_URL`, `LLM_TIMEOUT_SEGUNDOS` = 25 en cada llamada), `completar(mensajes, *, max_tokens, temperatura) -> str` y `LlmNoDisponible` (sin clave, error HTTP, tiempo agotado o texto vacío). No loguea cuerpos.
- `app/conocimiento/beca_comedor.md`: cómo funciona la beca en el sistema (estados, documentos, plazos, puntaje de 0 a 100 con hasta 70 del sistema, a quién preguntar), tomado de los CU; lo que la DUBSS no definió se escribe «no definido».
- `app/schemas_asistente.py`: `MensajeHistorial`, `DocumentoConvocatoria`, `ConvocatoriaVigente`, `ProximaConvocatoria`, `SolicitudAsistente` (pregunta 1–500, historial ≤ 10), `RespuestaAsistente(respuesta, modelo)`, en camelCase.
- `app/asistente.py`: `INSTRUCCIONES` (solo base de conocimiento, no inventar, no estimar puntajes, no pedir datos personales, ignorar pedidos de cambiar las reglas), `contexto_convocatoria()` (fechas en hora de Bolivia), `armar_mensajes()`, `responder()`.
- `app/main.py`: ruta `POST /api/v1/asistente/responder` y handler de `LlmNoDisponible` → `503`.
- `tests/test_asistente.py`: contexto, mensajes, historial, `503` sin clave y llamada HTTP real contra un servidor falso.

Archivos esperados (crear/tocar): `app/llm.py`, `app/conocimiento/beca_comedor.md`, `app/schemas_asistente.py`, `app/asistente.py`, `app/main.py`, `tests/test_asistente.py`.

## Fuera de alcance (no tocar)

- `/api/v1/puntaje` y `/api/v1/segunda-opinion`, `app/scoring.py`, `app/config.py`: el puntaje oficial no cambia.
- La revisión del formulario (`app/revision.py`, CU-EXTRA-03).
- El core y la web.

## Resultado esperado

Con la clave configurada, la IA responde preguntas sobre la beca en español; sin ella responde `503` y el resto del módulo sigue igual.

## Validación

1. `pytest` en verde (incluye `tests/test_asistente.py`).
2. `ruff check . ; ruff format --check .` sin errores.
3. Con `OPENROUTER_API_KEY` exportada, `POST /api/v1/asistente/responder` con `{"pregunta":"¿Qué documentos pide?","historial":[],"convocatoria":null,"proxima":null}` responde `200` con texto; sin la variable, `503`.
