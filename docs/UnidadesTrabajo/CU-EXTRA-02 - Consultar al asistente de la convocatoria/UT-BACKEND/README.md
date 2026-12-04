# Unidades de trabajo — CU-EXTRA-02-BACKEND

**Caso de uso:** el postulante pregunta en lenguaje natural sobre la beca y la convocatoria vigente; el core arma el contexto público de la convocatoria y el módulo de IA responde con un modelo de lenguaje (OpenRouter) limitado a la base de conocimiento.
**Fuente CU:** [`CU-EXTRA-02 - Consultar al asistente de la convocatoria.md`](../../../CasosDeUso/CU-EXTRA-02%20-%20Consultar%20al%20asistente%20de%20la%20convocatoria.md)
**Diagramas de grado:** ninguno (CU adicional, no figura en el documento de taller).
**Recurso HTTP / contrato:** core `POST /api/v1/asistente/preguntar`; IA `POST /api/v1/asistente/responder` (red interna).

## Antes de implementar cualquier UT

Leer [`.claude/rules/`](../../../../.claude/rules/): `ARQUITECTURA_BACKEND.md`, `backend/` (endpoints, respuestas, excepciones, logging, seguridad, testing) y `backend-ia/PUNTAJE_IA.md`. Estas fichas **no** sustituyen esas reglas: si hay conflicto, ganan las rules del proyecto.

## Decisiones de diseño

- **El LLM vive en el módulo de IA, no en el core.** El core ya habla con la IA por la red interna; así la clave de OpenRouter solo existe en un contenedor y el core no suma otra integración externa.
- **OpenRouter con la API compatible con OpenAI**, llamada con `urllib` (sin SDK nuevo). Modelo por defecto `anthropic/claude-haiku-5.5` (barato y rápido), cambiable con `LLM_MODELO` sin tocar código.
- **Contexto acotado (RAG mínimo):** una base de conocimiento en Markdown versionada (`app/conocimiento/beca_comedor.md`) más los datos públicos de la convocatoria que manda el core. Sin base vectorial: el texto entra completo en el prompt.
- **Degradación sin error:** si la IA o el LLM fallan, el core responde `200` con `disponible: false`. No hay códigos de error nuevos (es una ayuda opcional, no un fallo de negocio). La IA responde `503` cuando el LLM no está; el core lo trata igual que una caída.
- **Sin estado ni bitácora:** el historial (hasta 10 mensajes) lo manda el cliente en cada pregunta.
- `ContextoConvocatoriaService` vive en `postulaciones` (dueño de la convocatoria abierta y sus documentos) y `asistente` lo usa a través de su service.

## Contrato de datos / recurso HTTP

| Método y ruta | Rol | Cuerpo | Respuesta |
| --- | --- | --- | --- |
| `POST /api/v1/asistente/preguntar` | `POSTULANTE` | `{ pregunta (1-500), historial: [{ rol: usuario\|asistente, texto (≤2000) }] (≤10) }` | `200`, `data: { disponible, respuesta }`; `400` `ERR_SYS_01`; `403` `ERR_AUTH_07` |
| IA `POST /api/v1/asistente/responder` | interna | `{ pregunta, historial, convocatoria: { nombre, gestion, fechaCierre, documentos[] } \| null, proxima: { nombre, fechaApertura } \| null }` | `200 { respuesta, modelo }`; `503` sin LLM; `422` datos inválidos |

## Orden de ejecución

| Código | Nombre | Depende de |
|--------|--------|------------|
| [UT-CUX02-BE-01](./UT-CUX02-BE-01.md) | Cliente del LLM y asistente en el módulo de IA | — |
| [UT-CUX02-BE-02](./UT-CUX02-BE-02.md) | Contexto público de la convocatoria en el core | — |
| [UT-CUX02-BE-03](./UT-CUX02-BE-03.md) | Endpoint del asistente en el core | 01, 02 |

**Cadena:** `01, 02 → 03`.

## Cobertura del caso de uso

| Paso / flujo del CU | Descripción | UTs |
|---------------------|-------------|-----|
| Flujo principal 4 | Convocatoria y documentos al módulo de IA | 02, 03 |
| Flujo principal 5 | Contexto + LLM | 01 |
| A1 / CA06 | Validación de la pregunta y el historial | 03 |
| A2 | Sin convocatoria abierta, próxima | 01, 02 |
| A3 / CA05 | IA o LLM caídos → `disponible: false` | 01, 03 |
| A4 / CA03 | No inventar datos; derivar a la DUBSS | 01 |
| A5 / CA07 | Solo `POSTULANTE` | 03 |
| CA02 | Documentos con su obligatoriedad | 01, 02 |
| CA08 | Sin datos personales | 02, 03 |

## Follow-ups (no se implementan en estas UT)

- Prueba de integración del controller contra una base real (`AsistenteControllerTest` está escrito, necesita Docker/Postgres).
- Medir costo y latencia reales con la clave de producción; ajustar `LLM_MODELO` si hace falta.
- Validar la base de conocimiento con la DUBSS y completarla cuando defina los datos hoy «no definidos».

## Qué NO incluyen estas UT

- La pantalla y el chat (ver `UT-FRONTEND`). Móvil no está incluido.
- La revisión previa del formulario ([CU-EXTRA-03](../../CU-EXTRA-03%20-%20Revisar%20la%20postulaci%C3%B3n%20antes%20de%20enviarla)).
- Cualquier cambio al puntaje oficial (CU03/CU26).
