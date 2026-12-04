# CU-EXTRA-02 — Consultar al asistente de la convocatoria

- **Caso de uso:** [enlace](../CasosDeUso/CU-EXTRA-02%20-%20Consultar%20al%20asistente%20de%20la%20convocatoria.md) · **Mapa de código:** [DOCUMENTACION.md](../DOCUMENTACION.md#cuextra-02)
- **Diagramas de grado:** ninguno. Es un caso de uso adicional que no figura en el documento de taller.
- **Estado frente a los diagramas:** No está en el documento de taller (diagramas por crear)

## Flujo real implementado

1. `AsistenteScreen` (`/asistente`) o el `Sheet` «Asistente de la Beca Comedor» de `PostularScreen` monta `ChatAsistente`.
2. El postulante envía la pregunta → `usePreguntarAsistente` → `POST /api/v1/asistente/preguntar` con `{ pregunta, historial }` (los últimos 10 mensajes, sin los avisos de «no disponible»).
3. `AsistenteController.preguntar()` valida con `@Valid` (`400` `ERR_SYS_01` si falla) y llama a `AsistenteService.responder()`.
4. `AsistenteService.responder()` exige `POSTULANTE` (`403` `ERR_AUTH_07`), pide `ContextoConvocatoriaService.actual()` (convocatoria abierta con sus documentos requeridos, o la próxima programada) y arma `SolicitudAsistenteIa`.
5. `IaAsistenteClient.responder()` → IA `POST /api/v1/asistente/responder` (tiempo de espera 30 s).
6. En la IA, `asistente.responder()` arma los mensajes (`INSTRUCCIONES` + `beca_comedor.md` + convocatoria + historial + pregunta) y `llm.completar()` llama a OpenRouter (`LLM_MODELO`, 25 s).
7. La IA responde `200 { respuesta, modelo }`; el core devuelve `200`, `data: { disponible: true, respuesta }`, y el chat la muestra.

**Errores:**

- Sin clave del LLM, error HTTP de OpenRouter, tiempo agotado o texto vacío → la IA responde `503`. Para el core eso, igual que una IA caída o un `422`, es `AsistenteNoDisponibleException`: registra `WARN` (`module=asistente`, sin el texto) y responde `200` con `disponible: false` y el aviso fijo.
- Error de red en el navegador → el chat muestra el error y devuelve la pregunta al cuadro.

No hay tareas en segundo plano, ni escritura en la base o en la bitácora.

## Diferencias con los diagramas

| Diagrama | Lo que dibuja | Lo que hace la implementación | Por qué |
| --- | --- | --- | --- |
| Todos | — (el CU no existe en el documento de taller) | Chat del postulante con un modelo de lenguaje acotado a la base de conocimiento y a la convocatoria vigente | Se agregó para que el sistema tenga una IA que ayude al postulante, además del puntaje del CU-03 |
| Arquitectura (img 118–120) | El módulo de IA solo calcula el puntaje | El módulo de IA también llama a un servicio externo de modelo de lenguaje (OpenRouter) | Integración nueva |

## Para rehacer los diagramas

| Diagrama | Imagen | ¿Cambia? | Qué corregir | Hecho |
| --- | --- | --- | --- | --- |
| Secuencia | nueva | Sí | Crear la secuencia de abajo | [ ] |
| Análisis | nueva | Sí | Crear el diagrama de comunicación de abajo | [ ] |
| Mockup | nueva | Sí | Crear el mockup de la pantalla «Asistente» y del panel lateral | [ ] |
| Clases / dominio | 090 | No | — (no hay models nuevos; no se persiste nada) | — |
| Diseño lógico BD | 091 | No | — (sin migración) | — |
| Casos de uso | 019 (general) + nueva | Sí | Agregar el CU al diagrama general (paquete P2) y crear su diagrama | [ ] |
| Arquitectura | 118–120 | Sí | Agregar el servicio externo «LLM (OpenRouter)» conectado solo al módulo de IA | [ ] |

### Secuencia — nueva

**Líneas de vida (izquierda → derecha):** `Actor` Postulante · `Boundary` ChatAsistente · `Control` AsistenteController · `Control` AsistenteService · `Control` ContextoConvocatoriaService · `Object` IaAsistenteClient · `Object` Módulo de IA (`asistente.responder`) · `Object` LLM (OpenRouter)

| N.º | De → a | Mensaje | Estado |
| --- | --- | --- | --- |
| 1 | Postulante → ChatAsistente | escribe la pregunta y pulsa «Enviar pregunta» | [nuevo] |
| 2 | ChatAsistente → AsistenteController | `POST /api/v1/asistente/preguntar {pregunta, historial}` | [nuevo] |
| 3 | AsistenteController → AsistenteService | `responder(request)` | [nuevo] |
| 4 | AsistenteService → ContextoConvocatoriaService | `actual()` : `ContextoConvocatoria` | [nuevo] |
| 5 | AsistenteService → IaAsistenteClient | `responder(SolicitudAsistenteIa)` | [nuevo] |
| 6 | IaAsistenteClient → Módulo de IA | `POST /api/v1/asistente/responder` | [nuevo] |
| 7 | Módulo de IA → Módulo de IA | `armar_mensajes(solicitud)` | [nuevo] |
| 8 | Módulo de IA → LLM | `POST /chat/completions` (`completar(mensajes)`) | [nuevo] |
| 9 | LLM → Módulo de IA | texto de la respuesta | [nuevo] |
| 10 | Módulo de IA → IaAsistenteClient | `200 {respuesta, modelo}` | [nuevo] |
| 11 | AsistenteController → ChatAsistente | `200 {disponible: true, respuesta}` | [nuevo] |
| 12 | ChatAsistente → Postulante | muestra la respuesta | [nuevo] |

- **alt** datos inválidos (paso 3): `400` `ERR_SYS_01`, sin llamar al service.
- **alt** el usuario no es postulante (paso 3): `403` `ERR_AUTH_07`.
- **alt** el LLM o la IA no responden (pasos 6–10): la IA responde `503` o no responde; el core devuelve `200 {disponible: false}` y el chat muestra el aviso.

### Análisis (comunicación) — nueva

- `actor` Postulante · `boundary` ChatAsistente · `control` AsistenteController · `control` AsistenteService · `control` ContextoConvocatoriaService · `control` Módulo de IA · `entity` Convocatoria · `entity` ConvocatoriaDocumento.
- Enlaces y mensajes: Postulante–ChatAsistente `1: preguntar` · ChatAsistente–AsistenteController `1.1: preguntar(pregunta, historial)` · AsistenteController–AsistenteService `1.2: responder` · AsistenteService–ContextoConvocatoriaService `1.3: actual()` · ContextoConvocatoriaService–Convocatoria `1.4: convocatoriaAbierta/proxima` · ContextoConvocatoriaService–ConvocatoriaDocumento `1.5: requeridos` · AsistenteService–Módulo de IA `1.6: responder(solicitud)`.

### Casos de uso — nueva

- Actor `Postulante` (izquierda); actor de sistema `LLM (OpenRouter)` (derecha).
- CU «Consultar al asistente de la convocatoria», asociado a Postulante y al LLM. Sin `include`/`extend` (se puede abrir desde «Enviar postulación», pero no forma parte de su flujo).

### Mockup — nuevo

**Pantalla «Asistente» (`/asistente`, menú del postulante, grupo «Postulación»)** y **panel lateral «Asistente de la Beca Comedor»** (botón «¿Dudas? Pregunta al asistente» en «Nueva postulación»), con el mismo contenido:

- Mensaje de saludo del asistente.
- Preguntas sugeridas (botones, solo antes del primer mensaje): «¿Qué documentos necesito?», «¿Hasta cuándo puedo postular?», «¿Qué pasa si me devuelven la postulación?», «¿Cómo se calcula el puntaje?».
- Lista de mensajes (postulante a la derecha, asistente a la izquierda; «Escribiendo…» mientras espera).
- Campo de texto «Escribe tu pregunta…» (etiqueta accesible «Tu pregunta», máx. 500 caracteres); Enter envía, Shift+Enter salta de línea.
- Botón con ícono «Enviar pregunta» (deshabilitado con el campo vacío o mientras espera).
- Aviso al pie: «Las respuestas las genera una IA a partir de la convocatoria y puede equivocarse: lo oficial es lo que diga la DUBSS. No escribas tu CI ni otros datos personales.».
- Errores: «El asistente no está disponible en este momento…» como mensaje del asistente; error de red en rojo con la pregunta devuelta al campo.
