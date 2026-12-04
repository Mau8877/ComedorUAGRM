# Unidades de trabajo — CU-EXTRA-03-BACKEND

**Caso de uso:** revisar el formulario socioeconómico antes de enviarlo con comprobaciones automáticas y comentarios de un modelo de lenguaje, sin guardar nada.
**Fuente CU:** [`CU-EXTRA-03 - Revisar la postulación antes de enviarla.md`](../../../CasosDeUso/CU-EXTRA-03%20-%20Revisar%20la%20postulaci%C3%B3n%20antes%20de%20enviarla.md)
**Diagramas de grado:** ninguno (CU adicional, no figura en el documento de taller).
**Recurso HTTP / contrato:** core `POST /api/v1/asistente/revisar-formulario`; IA `POST /api/v1/revision-formulario` (red interna).

## Antes de implementar cualquier UT

Leer [`.claude/rules/`](../../../../.claude/rules/): `ARQUITECTURA_BACKEND.md`, `backend/` y `backend-ia/PUNTAJE_IA.md`. Si hay conflicto, ganan las rules.

## Decisiones de diseño

- **Dos orígenes en una sola respuesta.** Las comprobaciones automáticas (`origen: "reglas"`) son deterministas y se calculan siempre; el LLM (`origen: "ia"`, hasta 4) se suma si responde con JSON válido. Si no, `iaDisponible: false` y quedan solo las reglas.
- **El cuerpo es el mismo del borrador** (`GuardarBorradorRequest`, CU-17): el cliente no arma otra forma y el core no guarda nada.
- **Anonimizado en el core** antes de salir: se quitan los nombres del grupo familiar, el barrio y la calle (`AsistenteService.anonimizar`). No hay nombre, CI ni contacto en ese cuerpo.
- **Reutiliza** el cliente del LLM, `IaAsistenteClient` y la feature `asistente` del [CU-EXTRA-02](../../CU-EXTRA-02%20-%20Consultar%20al%20asistente%20de%20la%20convocatoria/UT-BACKEND/README.md), que ya existen.
- Las reglas son un criterio adoptado, a validar con la DUBSS (ver el CU).

## Contrato de datos / recurso HTTP

| Método y ruta | Rol | Cuerpo | Respuesta |
| --- | --- | --- | --- |
| `POST /api/v1/asistente/revisar-formulario` | `POSTULANTE` | el de `PUT /postulaciones/{codigo}/borrador` | `200`, `data: { disponible, iaDisponible, resumen, observaciones: [{ campo, nivel: advertencia\|sugerencia, mensaje, origen: reglas\|ia }] }`; `403` `ERR_AUTH_07` |
| IA `POST /api/v1/revision-formulario` | interna | formulario anonimizado (todos los campos opcionales, `grupoFamiliar` ≤ 10) | `200 { observaciones, resumen, iaDisponible }`; `422` datos inválidos |

## Orden de ejecución

| Código | Nombre | Depende de |
|--------|--------|------------|
| [UT-CUX03-BE-01](./UT-CUX03-BE-01.md) | Reglas y revisión con LLM en el módulo de IA | — (usa `app/llm.py`) |
| [UT-CUX03-BE-02](./UT-CUX03-BE-02.md) | Endpoint de revisión en el core | 01 |

**Cadena:** `01 → 02`.

## Cobertura del caso de uso

| Paso / flujo del CU | Descripción | UTs |
|---------------------|-------------|-----|
| Flujo principal 3 / CA05 | Anonimizar y mandar a la IA | 02 |
| Flujo principal 4 / CA01 | Reglas + LLM | 01 |
| A2 / CA04 | IA caída → `disponible: false` | 02 |
| A3 / CA03 | LLM caído o JSON inválido → solo reglas | 01 |
| A4 / CA08 | Solo `POSTULANTE` | 02 |
| CA07 | No guarda ni cambia estado o puntaje | 02 |

## Follow-ups (no se implementan en estas UT)

- Validar las reglas y la tolerancia de ingresos con la DUBSS.
- Ejecutar `AsistenteControllerTest` contra una base real.

## Qué NO incluyen estas UT

- El panel en «Nueva postulación» (ver `UT-FRONTEND`).
- El envío de la postulación (CU-02) y el puntaje (CU-03): no cambian.
