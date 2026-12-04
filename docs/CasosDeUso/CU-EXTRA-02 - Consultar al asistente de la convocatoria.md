# Caso de uso

| Id          | Nombre                                 | Módulo                         | Prioridad | Estado      |
| ----------- | -------------------------------------- | ------------------------------ | --------- | ----------- |
| CU-EXTRA-02 | Consultar al asistente de la convocatoria | P2. Convocatoria y postulación | Media     | En progreso |

**Actor principal:** Postulante
**Actores secundarios:** Módulo de IA (`comedor-uagrm-ia`); servicio de modelo de lenguaje (LLM) externo, hoy OpenRouter
**Objetivo:** Que el postulante resuelva sus dudas sobre la Beca Comedor y la convocatoria en curso (requisitos, documentos, fechas, estados, uso del sistema) sin tener que ir a la DUBSS.
**Plataforma:** Web
**RF asociados:** — (caso de uso adicional, **no figura** en los 26 CU de la documentación de grado; apoya al RF-02 de postulación y al RF-06 de consulta de estado)

**Descripción:**
El postulante abre el asistente desde el menú («Asistente») o desde el botón «¿Dudas? Pregunta al asistente» de la pantalla «Nueva postulación» (sin perder lo que lleva escrito del formulario). Escribe una pregunta en lenguaje natural o toca una de las preguntas sugeridas, y el sistema responde en español con un modelo de lenguaje que **solo** puede usar dos fuentes: una base de conocimiento con cómo funciona la beca en el sistema (sacada de los casos de uso) y los datos públicos de la convocatoria abierta en ese momento (nombre, gestión, fecha de cierre y documentos que pide, con cuáles son obligatorios). Si no hay convocatoria abierta, conoce la próxima si ya está programada. La conversación sigue: cada pregunta viaja con los mensajes anteriores para que el asistente entienda el contexto. Lo que no está en esas fuentes, o lo que la DUBSS todavía no definió (requisitos de elegibilidad, plazos de corrección, cupos), el asistente no lo inventa: dice que no tiene el dato y que lo consulten en la DUBSS. No estima puntajes ni promete resultados. Si el módulo de IA o el modelo de lenguaje no responden, el sistema muestra un aviso de «no disponible» en la conversación, sin error. Es un CU de solo lectura: no guarda la conversación ni cambia ningún dato.

Se apoya en el [CU-13: Gestionar convocatoria y gestión académica](CU13%20-%20Gestionar%20convocatoria%20y%20gesti%C3%B3n%20acad%C3%A9mica.md) (la convocatoria y sus documentos) y acompaña al [CU-02: Enviar postulación a la Beca Comedor](CU02%20-%20Enviar%20postulaci%C3%B3n%20a%20la%20Beca%20Comedor.md).

---

## Precondiciones

- El postulante inició sesión ([CU-01](CU01%20-%20Registrarse%20y%20autenticarse.md)) con el rol Postulante.
- Para respuestas reales, el módulo de IA tiene configurada la clave del servicio de modelo de lenguaje. Sin ella el CU funciona, pero toda respuesta es el aviso de «no disponible» (A3).

## Flujo principal

1. El postulante abre «Asistente» desde el menú, o «¿Dudas? Pregunta al asistente» desde «Nueva postulación».
2. El sistema muestra un saludo, las preguntas sugeridas y un aviso: las respuestas las genera una IA y pueden equivocarse; lo oficial es lo que diga la DUBSS; no escribir datos personales.
3. El postulante escribe su pregunta (hasta 500 caracteres) y la envía, o toca una pregunta sugerida (A1).
4. El sistema obtiene la convocatoria abierta con sus documentos (o la próxima, A2) y manda al módulo de IA la pregunta, los últimos mensajes de la conversación (hasta 10) y esos datos de la convocatoria.
5. El módulo de IA arma el contexto (instrucciones, base de conocimiento y convocatoria) y consulta al modelo de lenguaje (A3, A4).
6. El sistema muestra la respuesta en la conversación.
7. El postulante puede seguir preguntando; se repiten los pasos 3 a 6.

## Flujos alternativos y excepciones

- **A1 (paso 3):** Pregunta vacía o de más de 500 caracteres, o historial con más de 10 mensajes → no se envía; si llegara al servidor, `400` `ERR_SYS_01`.
- **A2 (paso 4):** No hay convocatoria abierta → el asistente lo dice y, si hay una programada, cuándo abre.
- **A3 (paso 5):** El módulo de IA o el modelo de lenguaje no responden (caído, sin clave configurada, tiempo de espera de 30 s) → `200` con `disponible: false`; la conversación muestra «El asistente no está disponible en este momento. Intenta de nuevo más tarde o consulta directamente en la DUBSS.». Ese aviso no se manda como historial en la pregunta siguiente.
- **A4 (paso 5):** La pregunta no es sobre la beca, pide inventar un dato, estimar un puntaje o que el asistente cambie sus reglas → el asistente responde que solo puede ayudar con la Beca Comedor, o que ese dato lo da la DUBSS.
- **A5 (paso 4):** El usuario no tiene el rol Postulante → `403` `ERR_AUTH_07`. Sin sesión → `401`.
- **A6 (paso 6):** La pregunta no llega al servidor (sin conexión) → el sistema muestra el error y devuelve la pregunta al cuadro de texto para reintentar.

## Reglas de negocio

- **Solo fuentes del sistema.** El asistente responde con la base de conocimiento (`conocimiento/beca_comedor.md` del módulo de IA, derivada de los casos de uso) y la convocatoria vigente. Lo marcado como «no definido por la DUBSS» se responde derivando a la DUBSS ([CASOS_DE_USO.md](../../.claude/rules/CASOS_DE_USO.md): no se inventan datos institucionales).
- **No toca el puntaje.** No estima puntajes ni promete adjudicaciones; el puntaje oficial es el del [CU-03](CU03%20-%20Precalificar%20con%20IA.md).
- **Privacidad.** Al modelo de lenguaje solo le llegan la pregunta, el historial y lo público de la convocatoria; nunca el nombre, CI ni contacto del postulante. No se envían cupos, puntaje mínimo ni cantidad de finalistas (datos de gestión).
- **Sin estado.** El servidor no guarda la conversación; vive en la pantalla y se pierde al salir.
- **Costo acotado.** Hasta 500 caracteres por pregunta y 10 mensajes de historial; respuesta breve. Aplica además el rate limit general por IP.

## Postcondiciones

- No cambia ningún dato del sistema. No se escribe en la bitácora (es una consulta).

## Criterios de aceptación

- **CA01:** Dado un postulante con sesión, el sistema debe mostrar el asistente desde el menú «Asistente» y desde «Nueva postulación» sin perder lo escrito en el formulario.
- **CA02:** Dada una pregunta sobre los documentos con una convocatoria abierta, el sistema debe responder con los documentos de esa convocatoria, indicando cuáles son obligatorios.
- **CA03:** Dada una pregunta cuya respuesta no está definida por la DUBSS (por ejemplo, el plazo para corregir una postulación devuelta), el sistema debe responder que no tiene el dato y derivar a la DUBSS, sin inventar uno.
- **CA04:** Dada una segunda pregunta, el sistema debe enviar con ella los mensajes anteriores de la conversación (hasta 10), sin los avisos de «no disponible».
- **CA05:** Dado que el módulo de IA o el modelo de lenguaje no responden, el sistema debe responder `200` con `disponible: false` y mostrar el aviso de no disponible, sin error.
- **CA06:** Dada una pregunta vacía o de más de 500 caracteres, el sistema debe rechazarla (`400` `ERR_SYS_01`) sin llamar al módulo de IA.
- **CA07:** Dado un usuario con otro rol, el sistema debe responder `403` `ERR_AUTH_07`.
- **CA08:** Dada cualquier pregunta, la solicitud al modelo de lenguaje no debe contener el nombre, CI ni datos de contacto del postulante.

## Desarrollador

Leonel Barrios
