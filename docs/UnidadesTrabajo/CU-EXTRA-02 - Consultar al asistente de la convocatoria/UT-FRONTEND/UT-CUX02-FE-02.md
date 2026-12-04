# UT-CUX02-FE-02 — Pantalla, menú y panel en «Nueva postulación»

| Campo | Valor |
|-------|-------|
| **Código** | `UT-CUX02-FE-02` |
| **Nombre** | `/asistente`, ítem «Asistente» del menú y botón «¿Dudas? Pregunta al asistente» |
| **Caso de uso** | CU-EXTRA-02-FRONTEND |
| **Depende de** | UT-CUX02-FE-01 |

## Antes de implementar

`frontend/RUTAS_NAVEGACION_FRONTEND.md` (layouts por rol, encabezado de página), `TESTING_FRONTEND.md`.

## Solicitud de negocio

Las dudas aparecen sobre todo al llenar el formulario: el asistente debe estar a mano ahí, sin perder lo escrito.

## Objetivo

El postulante llega al asistente desde el menú y desde «Nueva postulación».

## Alcance

- `screens/AsistenteScreen.tsx`: `EstudianteLayout` con el chat a `h-[70vh]` (valor arbitrario comentado).
- `routes/_authenticated/asistente.tsx`: `exigirRol('POSTULANTE')`, título «Asistente».
- `layouts/estudiante/estudianteNavItems.ts`: ítem `Asistente` (`/asistente`, `MessageCircleQuestionIcon`, grupo «Postulación») después de «Resultados»; su test actualizado.
- `features/postulaciones/screens/PostularScreen.tsx`: botón «¿Dudas? Pregunta al asistente» junto a «Paso X de 3» que abre un `Sheet` «Asistente de la Beca Comedor» con `ChatAsistente`; test en `PostularScreen.test.tsx`.

Archivos esperados (crear/tocar): `AsistenteScreen.tsx`, `routes/_authenticated/asistente.tsx`, `estudianteNavItems.ts` (+ test), `PostularScreen.tsx` (+ test).

## Fuera de alcance (no tocar)

- Layouts de otros roles.
- El panel de revisión previa del paso 3 (CU-EXTRA-03).

## Resultado esperado

«Asistente» aparece en el menú del postulante y el botón abre el chat en «Nueva postulación» conservando el formulario.

## Validación

1. `pnpm vitest run src/layouts/estudiante src/features/postulaciones/tests/PostularScreen.test.tsx` en verde.
2. `pnpm lint` y `pnpm build` sin errores.
3. Manual: entrar como postulante, abrir «Asistente»; en «Nueva postulación», escribir un campo, abrir y cerrar el panel: el valor sigue.
