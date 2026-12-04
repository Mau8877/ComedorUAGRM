# Unidades de trabajo — CU-EXTRA-03-FRONTEND

**Caso de uso:** panel «Revisión previa con IA» en el paso 3 de «Nueva postulación».
**Fuente CU:** [`CU-EXTRA-03 - Revisar la postulación antes de enviarla.md`](../../../CasosDeUso/CU-EXTRA-03%20-%20Revisar%20la%20postulaci%C3%B3n%20antes%20de%20enviarla.md)
**Diagramas de grado:** ninguno (CU adicional).
**Recurso HTTP / contrato:** consume `POST /api/v1/asistente/revisar-formulario`; pantalla `/postular`, paso 3.

## Antes de implementar cualquier UT

Leer [`.claude/rules/`](../../../../.claude/rules/): `ARQUITECTURA_FRONTEND.md` y `frontend/`. Si hay conflicto, ganan las rules.

## Decisiones de diseño

- El panel vive en `features/asistente` y recibe el formulario por una función (`obtenerFormulario: () => object | null`), así `asistente` no importa `postulaciones`.
- `PostularScreen` le pasa el mismo cuerpo del borrador (`aBorrador`), o `null` si un valor no se puede interpretar.
- Revisar es una mutation (no se cachea).

## Contrato de datos / recurso HTTP

Ver [UT-BACKEND/README.md](../UT-BACKEND/README.md#contrato-de-datos--recurso-http).

## Orden de ejecución

| Código | Nombre | Depende de |
|--------|--------|------------|
| [UT-CUX03-FE-01](./UT-CUX03-FE-01.md) | Panel «Revisión previa con IA» en el paso 3 | — |

## Cobertura del caso de uso

| Paso / flujo del CU | Descripción | UTs |
|---------------------|-------------|-----|
| Flujo principal 1–7 | Revisar, ver observaciones, corregir | 01 |
| A1–A3, A5 | Valor inválido, IA caída, solo reglas, sin conexión | 01 |
| CA02, CA03, CA06 | Mensajes y «Corregir en el formulario» | 01 |

## Follow-ups (no se implementan en estas UT)

- Versión móvil.
- Resaltar en el formulario el campo de cada observación.

## Qué NO incluyen estas UT

- El chat del asistente (CU-EXTRA-02).
- Cambios a la validación o al envío del formulario.
