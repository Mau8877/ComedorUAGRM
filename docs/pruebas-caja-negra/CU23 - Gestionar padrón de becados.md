# CU-23. Gestionar padrón de becados

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` y API en `http://localhost:8080`, base recién sembrada. Precondición común: escenarios de prueba sembrados por `DatosPruebaEscenarios` (convocatorias «[PRUEBA] E06» publicada con 3 adjudicados sin beca y «[PRUEBA] E07» con 3 becas vigentes, 1 suspendida, 1 baja y 1 candidato de reemplazo) y sesión del Administrador DUBSS. Los casos se ejecutan en orden sobre la misma base. Capturas en `capturas/CU23/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-23. Gestionar padrón de becados (dar de alta a los adjudicados) |
| Descripción | El administrador incorpora al padrón a los adjudicados de una convocatoria publicada que todavía no tienen beca. |
| Precondición | Convocatoria «[PRUEBA] E06» publicada con 3 postulaciones adjudicadas sin beca. |
| Datos de entrada | Convocatoria «[PRUEBA] E06». |
| Condición de ejecución | La convocatoria debe tener sus resultados publicados. |
| Captura de imagen inicial | ![A-inicial](capturas/CU23/A-inicial.png) |
| Pasos | 1. Abrir «Padrón de becados» y elegir la convocatoria «[PRUEBA] E06».<br>2. Pulsar «Dar de alta (3)».<br>3. Confirmar con «Dar de alta» en el diálogo. |
| Resultado esperado | Los adjudicados pasan a ser becados vigentes y el resumen del padrón se actualiza. |
| Resultado obtenido | El diálogo indicó «3 adjudicados todavía no figuran en el padrón. Al confirmar pasan a ser becados vigentes». Tras confirmar, el resumen mostró «Adjudicados: 3 Vigentes: 3 Suspendidas: 0 Bajas: 0» y las tres becas con inicio el 29/11/2026. |
| Captura de imagen final | ![A-final](capturas/CU23/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-23. Gestionar padrón de becados (suspender una beca con su motivo) |
| Descripción | El administrador suspende una beca vigente registrando el motivo. |
| Precondición | Convocatoria «[PRUEBA] E07»; beca de Ana Zambrana Heredia vigente. |
| Datos de entrada | Motivo: «Inasistencia reiterada sin justificación (prueba)». |
| Condición de ejecución | La beca debe estar vigente. |
| Captura de imagen inicial | ![B-inicial](capturas/CU23/B-inicial.png)<br>![B-dialogo](capturas/CU23/B-dialogo.png) |
| Pasos | 1. Elegir la convocatoria «[PRUEBA] E07».<br>2. Pulsar «Suspender» en la fila de Ana Zambrana Heredia.<br>3. Escribir el motivo y confirmar con «Suspender». |
| Resultado esperado | La beca pasa a «Suspendida», se registra el movimiento con el motivo y el resumen se actualiza. |
| Resultado obtenido | La fila de Ana Zambrana Heredia mostró el estado «Suspendida» y el resumen pasó a «Adjudicados: 5 Vigentes: 2 Suspendidas: 2 Bajas: 1». |
| Captura de imagen final | ![B-final](capturas/CU23/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-23. Gestionar padrón de becados (reemplazar el cupo de una baja) |
| Descripción | El administrador ocupa el cupo liberado por una baja con el siguiente postulante disponible de la lista priorizada. |
| Precondición | Convocatoria «[PRUEBA] E07»; beca de Becado De Baja Prueba en «Baja» sin reemplazo; un no adjudicado disponible. |
| Datos de entrada | Beca liberada: Becado De Baja Prueba (E-BECADO-03). |
| Condición de ejecución | La beca debe estar dada de baja y no haber sido reemplazada. |
| Captura de imagen inicial | ![C-inicial](capturas/CU23/C-inicial.png) |
| Pasos | 1. Pulsar «Reemplazar» en la fila de Becado De Baja Prueba.<br>2. Revisar el candidato propuesto.<br>3. Confirmar con «Reemplazar». |
| Resultado esperado | El sistema propone al siguiente postulante disponible; al confirmar se crea su beca vigente y el cupo queda reemplazado. |
| Resultado obtenido | El diálogo propuso a «Mario Cuéllar Soliz (CI P0000004, Ingeniería Electromecánica), puesto 6 de la lista priorizada, con 80 puntos». Tras confirmar, Mario Cuéllar Soliz figuró como «Vigente» desde el 30/11/2026 y el resumen pasó a «Vigentes: 3». |
| Captura de imagen final | ![C-final](capturas/CU23/C-final.png) |
| Resultado de prueba | **Correcto** |

### Caso D

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-23. Gestionar padrón de becados (dar de baja sin motivo) |
| Descripción | No se da de baja una beca si no se escribe el motivo. |
| Precondición | Convocatoria «[PRUEBA] E07»; beca de Elena Suárez Molina vigente. |
| Datos de entrada | Motivo vacío. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![D-inicial](capturas/CU23/D-inicial.png) |
| Pasos | 1. Pulsar «Dar de baja» en la fila de Elena Suárez Molina.<br>2. Dejar el motivo vacío y pulsar «Dar de baja». |
| Resultado esperado | El sistema no registra la baja y señala que el motivo es obligatorio. |
| Resultado obtenido | El diálogo siguió abierto con el aviso «El motivo es obligatorio» bajo el campo «Motivo»; la beca siguió vigente. |
| Captura de imagen final | ![D-final](capturas/CU23/D-final.png) |
| Resultado de prueba | **Correcto** |
