# UT-CUX02-FE-01 — API y componente `ChatAsistente`

| Campo | Valor |
|-------|-------|
| **Código** | `UT-CUX02-FE-01` |
| **Nombre** | Hook `usePreguntarAsistente` y componente de chat |
| **Caso de uso** | CU-EXTRA-02-FRONTEND |
| **Depende de** | — (endpoint de UT-CUX02-BE-03) |

## Antes de implementar

`frontend/TANSTACK_QUERY_FRONTEND.md`, `TAILWIND_STYLES_FRONTEND.md`, `TESTING_FRONTEND.md`.

## Solicitud de negocio

Que el postulante converse con el asistente desde cualquier pantalla que lo monte.

## Objetivo

Un componente reutilizable `ChatAsistente` que maneja toda la conversación.

## Alcance

- `features/asistente/types/index.ts`: `MensajeAsistente`, `RespuestaAsistente`.
- `api/asistenteApi.ts` (`preguntarAsistenteApi` con `apiClient`) y `api/hooks.ts` (`usePreguntarAsistente`, mutation).
- `components/ChatAsistente.tsx`: saludo, 4 preguntas sugeridas, aviso de IA y de no escribir datos personales, `Textarea` con `maxLength` 500, Enter envía y Shift+Enter salta de línea, historial de hasta 10 mensajes sin los avisos de «no disponible», error de red con la pregunta devuelta al cuadro, desplazamiento al último mensaje.
- `index.ts` (barrel) y `tests/ChatAsistente.test.tsx` (con `tests/clienteSimulado.ts` y `tests/montar.tsx`).

Archivos esperados (crear/tocar): `features/asistente/{types,api,components}/**`, `features/asistente/index.ts`, `features/asistente/tests/**`.

## Fuera de alcance (no tocar)

- Rutas y menú (UT-CUX02-FE-02).
- `RevisionPreviaPanel` (CU-EXTRA-03).

## Resultado esperado

`<ChatAsistente />` montado en cualquier lugar permite conversar con el asistente.

## Validación

1. `pnpm vitest run src/features/asistente/tests/ChatAsistente.test.tsx` en verde (6 tests: saludo y sugerencias, envío, sugerencia con historial, «no disponible» fuera del historial, error de red, pregunta vacía).
2. `pnpm lint` sin errores.
