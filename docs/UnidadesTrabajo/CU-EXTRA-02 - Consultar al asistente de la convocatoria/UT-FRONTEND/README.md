# Unidades de trabajo — CU-EXTRA-02-FRONTEND

**Caso de uso:** chat del asistente para el postulante, como pantalla propia y como panel lateral dentro de «Nueva postulación».
**Fuente CU:** [`CU-EXTRA-02 - Consultar al asistente de la convocatoria.md`](../../../CasosDeUso/CU-EXTRA-02%20-%20Consultar%20al%20asistente%20de%20la%20convocatoria.md)
**Diagramas de grado:** ninguno (CU adicional).
**Recurso HTTP / contrato:** consume `POST /api/v1/asistente/preguntar`; pantallas `/asistente` y el panel de `/postular`.

## Antes de implementar cualquier UT

Leer [`.claude/rules/`](../../../../.claude/rules/): `ARQUITECTURA_FRONTEND.md` y `frontend/` (TanStack Query, rutas, Tailwind, testing). Si hay conflicto, ganan las rules.

## Decisiones de diseño

- Feature nueva `features/asistente/`. La conversación vive en el estado del componente (`useState`): no es dato de servidor ni se comparte entre pantallas.
- Preguntar es una **mutation** (no se cachea), por eso no hay `keys.ts`.
- `postulaciones` importa `ChatAsistente` desde el barrel de `asistente`; `asistente` no importa nada de `postulaciones`.
- En «Nueva postulación» el chat abre en un `Sheet` lateral para no perder lo escrito.

## Contrato de datos / recurso HTTP

Ver [UT-BACKEND/README.md](../UT-BACKEND/README.md#contrato-de-datos--recurso-http).

## Orden de ejecución

| Código | Nombre | Depende de |
|--------|--------|------------|
| [UT-CUX02-FE-01](./UT-CUX02-FE-01.md) | API y componente `ChatAsistente` | — |
| [UT-CUX02-FE-02](./UT-CUX02-FE-02.md) | Pantalla `/asistente`, menú y panel en «Nueva postulación» | 01 |

**Cadena:** `01 → 02`.

## Cobertura del caso de uso

| Paso / flujo del CU | Descripción | UTs |
|---------------------|-------------|-----|
| Flujo principal 1 / CA01 | Menú y botón en «Nueva postulación» | 02 |
| Flujo principal 2–3, 6–7 | Saludo, sugerencias, aviso, conversación | 01 |
| A1 | Límite de 500 caracteres | 01 |
| A3 / CA04–CA05 | Aviso de no disponible, fuera del historial | 01 |
| A6 | Error de red devuelve la pregunta | 01 |

## Follow-ups (no se implementan en estas UT)

- Versión móvil del asistente.

## Qué NO incluyen estas UT

- La revisión previa del formulario (CU-EXTRA-03).
- Guardar conversaciones.
