# UT-CUX03-FE-01 — Panel «Revisión previa con IA» en el paso 3

| Campo | Valor |
|-------|-------|
| **Código** | `UT-CUX03-FE-01` |
| **Nombre** | `RevisionPreviaPanel` y su montaje en `PostularScreen` |
| **Caso de uso** | CU-EXTRA-03-FRONTEND |
| **Depende de** | — (endpoint de UT-CUX03-BE-02; feature `asistente` ya creada en CU-EXTRA-02) |

## Antes de implementar

`frontend/TANSTACK_QUERY_FRONTEND.md`, `TAILWIND_STYLES_FRONTEND.md` (tokens `warning`, `info`, `success`), `TESTING_FRONTEND.md`.

## Solicitud de negocio

El postulante tiene que ver las observaciones justo antes de enviar, donde todavía puede corregir.

## Objetivo

En el paso 3 aparece el panel que revisa el formulario y lleva de vuelta a corregir.

## Alcance

- `features/asistente/types`: `ObservacionRevision`, `RevisionPrevia`.
- `api/asistenteApi.ts` (`revisarFormularioApi`) y `api/hooks.ts` (`useRevisarFormulario`).
- `components/RevisionPreviaPanel.tsx`: botón «Revisar mis respuestas» / «Revisando…» / «Revisar de nuevo»; estados «No encontramos incoherencias…», conteo de puntos y advertencias, resumen, lista con nivel, etiqueta del campo (`ETIQUETAS_CAMPOS`) y origen, aviso de solo comprobaciones automáticas, aviso de no disponible, error con `role="alert"`; botón «Corregir en el formulario».
- `PostularScreen.tsx`: monta el panel arriba de los documentos del paso 3 con `obtenerFormulario` basado en `aBorrador(valores)` y `onIrAlFormulario={() => setPaso(1)}`.
- Tests: `tests/RevisionPreviaPanel.test.tsx` y el bloque «ayudas con IA» de `PostularScreen.test.tsx`.

Archivos esperados (crear/tocar): `features/asistente/components/RevisionPreviaPanel.tsx`, `features/asistente/{api,types}`, `PostularScreen.tsx`, los tests.

## Fuera de alcance (no tocar)

- `DocumentosPostulacionPanel` y el botón de envío.
- El esquema de validación del formulario.

## Resultado esperado

En el paso 3 el postulante revisa sus respuestas, ve las observaciones y puede volver a corregir sin perder lo escrito.

## Validación

1. `pnpm vitest run src/features/asistente src/features/postulaciones/tests/PostularScreen.test.tsx` en verde.
2. `pnpm lint` y `pnpm build` sin errores.
3. Manual: ingresos Bs. 5000 con rango «Menor de Bs. 2500» → advertencia «Ingresos familiares · Comprobación automática»; «Corregir en el formulario» vuelve al paso 2 con lo escrito.
