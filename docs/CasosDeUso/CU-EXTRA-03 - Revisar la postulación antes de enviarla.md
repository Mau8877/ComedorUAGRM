# Caso de uso

| Id          | Nombre                                   | Módulo                         | Prioridad | Estado      |
| ----------- | ---------------------------------------- | ------------------------------ | --------- | ----------- |
| CU-EXTRA-03 | Revisar la postulación antes de enviarla | P2. Convocatoria y postulación | Media     | En progreso |

**Actor principal:** Postulante
**Actores secundarios:** Módulo de IA (`comedor-uagrm-ia`); servicio de modelo de lenguaje (LLM) externo, hoy OpenRouter
**Objetivo:** Que el postulante detecte, antes de enviar, respuestas incoherentes o incompletas de su formulario socioeconómico que harían que la DUBSS le devuelva la postulación.
**Plataforma:** Web
**RF asociados:** — (caso de uso adicional, **no figura** en los 26 CU de la documentación de grado; apoya al RF-02 y busca reducir las devoluciones del RF del [CU-19](CU19%20-%20Devolver%20postulaci%C3%B3n%20para%20correcci%C3%B3n.md))

**Descripción:**
En el paso 3 de «Nueva postulación» («Documentos y envío»), el postulante pulsa «Revisar mis respuestas» en el panel «Revisión previa con IA». El sistema revisa el formulario tal como está en pantalla (sin guardarlo) de dos formas: **comprobaciones automáticas** fijas de coherencia entre respuestas (por ejemplo, el monto de ingresos frente al rango marcado, «no tengo hijos» con hijos en el grupo familiar, «vivienda alquilada» con tenencia «herencia», «recibo otro beneficio» sin decir cuál) y, si el modelo de lenguaje está disponible, **comentarios de la IA** sobre otras incoherencias que las reglas no cubren. Muestra cada observación con su nivel (advertencia o sugerencia), el campo al que apunta y de dónde salió, y ofrece «Corregir en el formulario», que vuelve al paso 2 con lo escrito. Es solo una ayuda: no guarda nada, no bloquea el envío, no cambia el estado ni el puntaje. Si el modelo de lenguaje no responde, se muestran solo las comprobaciones automáticas; si no responde el módulo de IA, se avisa que la revisión no está disponible y que se puede enviar igual.

Extiende el [CU-02: Enviar postulación a la Beca Comedor](CU02%20-%20Enviar%20postulaci%C3%B3n%20a%20la%20Beca%20Comedor.md) y usa el mismo formulario que el [CU-17: Guardar borrador de postulación](CU17%20-%20Guardar%20borrador%20de%20postulaci%C3%B3n.md).

---

## Precondiciones

- El postulante inició sesión con el rol Postulante y tiene una postulación en edición (`borrador` o `devuelta`), en el paso 3 de «Nueva postulación» ([CU-02](CU02%20-%20Enviar%20postulaci%C3%B3n%20a%20la%20Beca%20Comedor.md)).

## Flujo principal

1. El postulante, en el paso 3 «Documentos y envío», pulsa «Revisar mis respuestas».
2. El sistema toma el formulario tal como está en pantalla (A1) y lo manda al servidor, sin guardarlo.
3. El servidor quita los datos que identifican a alguien (nombres del grupo familiar, barrio y calle) y lo manda al módulo de IA (A2).
4. El módulo de IA aplica las comprobaciones automáticas y, con ese resultado, pide al modelo de lenguaje otras observaciones (A3).
5. El sistema muestra cuántos puntos hay para revisar, el resumen (si lo hay) y cada observación con su nivel, su campo y su origen («Comprobación automática» o «Sugerencia de la IA (puede equivocarse)»). Sin observaciones, muestra «No encontramos incoherencias en tus respuestas».
6. Opcional: el postulante pulsa «Corregir en el formulario», vuelve al paso 2 con lo escrito, corrige y puede volver a revisar («Revisar de nuevo»).
7. El postulante envía su postulación ([CU-02](CU02%20-%20Enviar%20postulaci%C3%B3n%20a%20la%20Beca%20Comedor.md)) haya o no observaciones.

## Flujos alternativos y excepciones

- **A1 (paso 2):** Un campo tiene un valor que no se puede interpretar → no se llama al servidor; el panel pide corregirlo en el formulario.
- **A2 (paso 3):** El módulo de IA no responde (caído, tiempo de espera de 30 s, error) → `200` con `disponible: false`; el panel dice «La revisión no está disponible en este momento. Puedes enviar tu postulación igual.».
- **A3 (paso 4):** El modelo de lenguaje no responde, no está configurado o su respuesta no tiene el formato esperado → se devuelven solo las comprobaciones automáticas, con `iaDisponible: false`, y el panel lo aclara.
- **A4 (paso 2):** El usuario no tiene el rol Postulante → `403` `ERR_AUTH_07`. Sin sesión → `401`.
- **A5 (paso 2):** Sin conexión → el panel muestra el error; se puede reintentar.

## Reglas de negocio

- **Solo avisa.** No guarda el formulario, no cambia el estado de la postulación (`borrador`/`devuelta`), no bloquea el envío y no toca el puntaje del [CU-03](CU03%20-%20Precalificar%20con%20IA.md). Lo obligatorio lo sigue exigiendo el envío del CU-02.
- **Dos orígenes.** Las comprobaciones automáticas son fijas y verificables; los comentarios de la IA pueden equivocarse y se muestran como sugerencias. El modelo tiene prohibido sugerir cambios para obtener más puntaje: los datos deben ser verdaderos.
- **Privacidad.** Al modelo de lenguaje no le llegan nombre, CI, contacto, nombres del grupo familiar, barrio ni calle. Los textos libres (observaciones, comentario, detalle) sí viajan tal como los escribió el postulante.
- **Comprobaciones automáticas actuales** (a validar con la DUBSS): ingresos frente al rango (tolerancia de Bs. 100); ingresos en 0 sin comentario; hijos frente al grupo familiar; patrimonio frente a tenencia de la vivienda; «otro beneficio» y «discapacidad» sin detalle; «hogar monoparental» con dependencia de ambos padres; «persona con discapacidad en el hogar» sin indicar quién; grupo familiar vacío; más dependientes que personas en el grupo familiar.
- Hasta 4 comentarios de la IA por revisión.

## Postcondiciones

- No cambia ningún dato del sistema. No se escribe en la bitácora.

## Criterios de aceptación

- **CA01:** Dado un formulario con ingresos de Bs. 5000 y el rango «Menor de Bs. 2500», el sistema debe mostrar una advertencia sobre los ingresos familiares, de origen «Comprobación automática».
- **CA02:** Dado un formulario coherente y el modelo de lenguaje sin observaciones, el sistema debe mostrar «No encontramos incoherencias en tus respuestas».
- **CA03:** Dado que el modelo de lenguaje no responde, el sistema debe mostrar igual las comprobaciones automáticas y aclarar que la IA no respondió.
- **CA04:** Dado que el módulo de IA no responde, el sistema debe responder `200` con `disponible: false` y permitir enviar la postulación.
- **CA05:** Dada una revisión, la solicitud al módulo de IA no debe contener los nombres del grupo familiar, el barrio ni la calle.
- **CA06:** Dada una observación, el sistema debe mostrar su nivel, el nombre del campo y su origen, y «Corregir en el formulario» debe volver al paso 2 con lo escrito.
- **CA07:** Dada cualquier revisión, el estado de la postulación y su puntaje no deben cambiar.
- **CA08:** Dado un usuario con otro rol, el sistema debe responder `403` `ERR_AUTH_07`.

## Desarrollador

Leonel Barrios
