# CU-EXTRA-03 — Revisar la postulación antes de enviarla

- **Caso de uso:** [enlace](../CasosDeUso/CU-EXTRA-03%20-%20Revisar%20la%20postulaci%C3%B3n%20antes%20de%20enviarla.md) · **Mapa de código:** [DOCUMENTACION.md](../DOCUMENTACION.md#cuextra-03)
- **Diagramas de grado:** ninguno. Es un caso de uso adicional; se monta en la pantalla del CU-02 (mockup img 135).
- **Estado frente a los diagramas:** No está en el documento de taller (diagramas por crear)

## Flujo real implementado

1. `PostularScreen`, paso 3 «Documentos y envío», muestra `RevisionPreviaPanel`; el postulante pulsa «Revisar mis respuestas».
2. El panel pide `obtenerFormulario()`: `aBorrador(valores)` con lo que está en pantalla. Si algún valor no se puede interpretar devuelve `null` y el panel pide corregirlo, sin llamar al backend.
3. `useRevisarFormulario` → `POST /api/v1/asistente/revisar-formulario` con el mismo cuerpo del borrador (CU-17). No se guarda.
4. `AsistenteController.revisarFormulario()` → `AsistenteService.revisar()`: exige `POSTULANTE` (`403` `ERR_AUTH_07`) y `anonimizar()` quita los nombres del grupo familiar, el barrio y la calle.
5. `IaAsistenteClient.revisar()` → IA `POST /api/v1/revision-formulario` (30 s).
6. En la IA, `revision.revisar()` ejecuta `revisar_reglas()` (`origen: "reglas"`). Después pide observaciones al LLM con `INSTRUCCIONES_REVISION` (`llm.completar()`), y `interpretar_respuesta_llm()` deja como mucho 4 (`origen: "ia"`) más el resumen.
7. La IA responde `200 { observaciones, resumen, iaDisponible }`. El core devuelve `200`, `data: { disponible: true, iaDisponible, resumen, observaciones }`, y el panel las muestra.
8. «Corregir en el formulario» → `setPaso(1)` (paso 2, lo escrito se conserva).

**Errores:**

- LLM sin clave, caído o con JSON inválido → solo las reglas, `iaDisponible: false`, y el panel lo aclara.
- IA caída o error → el core registra `WARN` y responde `200` con `disponible: false`. El panel dice que se puede enviar igual.

No se escribe en la base ni en la bitácora; el estado y el puntaje de la postulación no cambian.

## Diferencias con los diagramas

| Diagrama | Lo que dibuja | Lo que hace la implementación | Por qué |
| --- | --- | --- | --- |
| Todos | — (el CU no existe en el documento de taller) | Revisión de coherencia del formulario antes de enviar, con reglas y un modelo de lenguaje | Reducir las devoluciones (CU-19) señalando antes los errores |
| Mockup CU-02 (img 135) | El paso de envío sin revisión | Panel «Revisión previa con IA» arriba de los documentos del paso 3 | Ver arriba |
| Arquitectura (img 118–120) | El módulo de IA solo calcula el puntaje | El módulo de IA llama a un LLM externo (OpenRouter) | Misma integración que el [CU-EXTRA-02](CU-EXTRA-02%20-%20Consultar%20al%20asistente%20de%20la%20convocatoria.md) |

## Para rehacer los diagramas

| Diagrama | Imagen | ¿Cambia? | Qué corregir | Hecho |
| --- | --- | --- | --- | --- |
| Secuencia | nueva | Sí | Crear la secuencia de abajo | [ ] |
| Análisis | nueva | Sí | Crear el diagrama de comunicación de abajo | [ ] |
| Mockup | 135 (CU-02) | Sí | Agregar el panel «Revisión previa con IA» al paso 3 | [ ] |
| Clases / dominio | 090 | No | — (no hay models nuevos) | — |
| Diseño lógico BD | 091 | No | — (sin migración) | — |
| Casos de uso | 019 (general) + nueva | Sí | Agregar el CU al paquete P2 con `extend` hacia «Enviar postulación» | [ ] |
| Arquitectura | 118–120 | Sí | Igual que el CU-EXTRA-02 (servicio externo LLM) | [ ] |

### Secuencia — nueva

**Líneas de vida (izquierda → derecha):** `Actor` Postulante · `Boundary` RevisionPreviaPanel · `Control` AsistenteController · `Control` AsistenteService · `Object` IaAsistenteClient · `Object` Módulo de IA (`revision.revisar`) · `Object` LLM (OpenRouter)

| N.º | De → a | Mensaje | Estado |
| --- | --- | --- | --- |
| 1 | Postulante → RevisionPreviaPanel | pulsa «Revisar mis respuestas» | [nuevo] |
| 2 | RevisionPreviaPanel → RevisionPreviaPanel | `obtenerFormulario()` | [nuevo] |
| 3 | RevisionPreviaPanel → AsistenteController | `POST /api/v1/asistente/revisar-formulario {formulario}` | [nuevo] |
| 4 | AsistenteController → AsistenteService | `revisar(formulario)` | [nuevo] |
| 5 | AsistenteService → AsistenteService | `anonimizar(formulario)` | [nuevo] |
| 6 | AsistenteService → IaAsistenteClient | `revisar(SolicitudRevisionIa)` | [nuevo] |
| 7 | IaAsistenteClient → Módulo de IA | `POST /api/v1/revision-formulario` | [nuevo] |
| 8 | Módulo de IA → Módulo de IA | `revisar_reglas(formulario)` | [nuevo] |
| 9 | Módulo de IA → LLM | `completar(mensajes)` | [nuevo] |
| 10 | Módulo de IA → Módulo de IA | `interpretar_respuesta_llm(texto)` | [nuevo] |
| 11 | Módulo de IA → IaAsistenteClient | `200 {observaciones, resumen, iaDisponible}` | [nuevo] |
| 12 | AsistenteController → RevisionPreviaPanel | `200 {disponible, iaDisponible, resumen, observaciones}` | [nuevo] |
| 13 | RevisionPreviaPanel → Postulante | muestra las observaciones | [nuevo] |

- **alt** valor no interpretable (paso 2): el panel pide corregir; no hay mensajes 3–13.
- **alt** no es postulante (paso 4): `403` `ERR_AUTH_07`.
- **alt** el LLM falla (pasos 9–10): solo reglas, `iaDisponible: false`.
- **alt** la IA falla (pasos 7–11): `200 {disponible: false}`.
- **opt** «Corregir en el formulario»: el panel vuelve al paso 2.

### Análisis (comunicación) — nueva

- `actor` Postulante · `boundary` RevisionPreviaPanel · `boundary` PostularScreen · `control` AsistenteController · `control` AsistenteService · `control` Módulo de IA.
- Enlaces y mensajes: Postulante–RevisionPreviaPanel `1: revisar` · RevisionPreviaPanel–PostularScreen `1.1: obtenerFormulario()` · RevisionPreviaPanel–AsistenteController `1.2: revisarFormulario(formulario)` · AsistenteController–AsistenteService `1.3: revisar` · AsistenteService–Módulo de IA `1.4: revisar(formularioAnonimizado)` · RevisionPreviaPanel–PostularScreen `2: irAlFormulario()`.

### Casos de uso — nueva

- Actor `Postulante` (izquierda); actor de sistema `LLM (OpenRouter)` (derecha).
- CU «Revisar la postulación antes de enviarla», asociado a Postulante y al LLM; `Extend` desde este CU hacia «Enviar postulación a la Beca Comedor» (CU-02).

### Mockup — paso 3 de «Nueva postulación» (img 135)

Panel «Revisión previa con IA» (ícono de destellos), arriba de los documentos:

- Texto: «Antes de enviar, revisa si alguna respuesta es incoherente o puede hacer que te devuelvan la postulación. Es solo una ayuda: no cambia tu puntaje ni impide enviar.»
- Botón «Revisar mis respuestas» («Revisando…» mientras espera, «Revisar de nuevo» después).
- Sin observaciones: «✓ No encontramos incoherencias en tus respuestas.»
- Con observaciones: «Encontramos N puntos para revisar (M parecen errores).», el resumen y una tarjeta por observación: nivel («Advertencia» naranja / «Sugerencia» celeste) · nombre del campo · origen («Comprobación automática» / «Sugerencia de la IA (puede equivocarse)»), y el mensaje.
- Si la IA no respondió: «Solo se hicieron las comprobaciones automáticas: la IA no respondió esta vez.»
- Botón «Corregir en el formulario» (solo con observaciones).
- No disponible: «La revisión no está disponible en este momento. Puedes enviar tu postulación igual.»
- Error: «Hay un campo con un valor no válido. Corrígelo en el formulario y vuelve a revisar.» o el error de conexión, en rojo.
