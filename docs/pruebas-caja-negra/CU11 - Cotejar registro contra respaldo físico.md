# CU-11. Cotejar registro contra respaldo físico

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` y API en `http://localhost:8080`, base recién sembrada. Precondición común: convocatoria «[PRUEBA] E08» con 4 becas vigentes y 60 asistencias digitales en octubre de 2026; la planilla del 01/10/2026 al 31/10/2026 se genera por API antes de los casos (`cu11.spec.ts`). Sesión del Administrador DUBSS en «Cotejo de asistencia» con esa convocatoria y planilla elegidas. Capturas en `capturas/CU11/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-11. Cotejar registro contra respaldo físico (cotejo conforme) |
| Descripción | El administrador registra que todos los registros digitales coinciden con la planilla firmada. |
| Precondición | Planilla de octubre sin cotejos. |
| Datos de entrada | Total de registros 60; coincidencias 60. |
| Condición de ejecución | La planilla debe existir. |
| Captura de imagen inicial | ![A-inicial](capturas/CU11/A-inicial.png)<br>![A-datos](capturas/CU11/A-datos.png) |
| Pasos | 1. Elegir la convocatoria «[PRUEBA] E08» y la planilla del 01/10/2026 al 31/10/2026.<br>2. Revisar los registros digitales del periodo.<br>3. Escribir el total y las coincidencias.<br>4. Pulsar «Guardar cotejo». |
| Resultado esperado | El sistema calcula 0 discrepancias y el resultado «Conforme», y registra el cotejo. |
| Resultado obtenido | La pantalla mostró «60 Registros digitales en el periodo» y, al escribir los datos, «Discrepancias 0» y «Resultado Conforme». Tras guardar, «Cotejos registrados» listó el cotejo «Conforme» con 60 registros, 60 coincidencias y 0 discrepancias, realizado por «Administrador DUBSS». |
| Captura de imagen final | ![A-final](capturas/CU11/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-11. Cotejar registro contra respaldo físico (cotejo con discrepancias) |
| Descripción | El administrador registra discrepancias con sus observaciones. |
| Precondición | Planilla de octubre. |
| Datos de entrada | Total 60; coincidencias 58; observaciones «Dos firmas de la planilla física no coinciden con el registro digital (prueba)». |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![B-inicial](capturas/CU11/B-inicial.png) |
| Pasos | 1. Elegir la convocatoria «[PRUEBA] E08» y la planilla del 01/10/2026 al 31/10/2026.<br>2. Escribir el total, las coincidencias y las observaciones.<br>3. Pulsar «Guardar cotejo». |
| Resultado esperado | El sistema calcula 2 discrepancias y el resultado «Con discrepancias», y registra el cotejo con las observaciones. |
| Resultado obtenido | El formulario mostró «Discrepancias 2», «Resultado Con discrepancias» y «Observaciones (obligatorias)». Tras guardar, la lista mostró el cotejo «Con discrepancias» con 60, 58 y 2, y las observaciones escritas. |
| Captura de imagen final | ![B-final](capturas/CU11/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-11. Cotejar registro contra respaldo físico (discrepancias sin observaciones) |
| Descripción | No se registra un cotejo con discrepancias sin observaciones. |
| Precondición | Planilla de octubre. |
| Datos de entrada | Total 60; coincidencias 57; observaciones vacías. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![C-inicial](capturas/CU11/C-inicial.png) |
| Pasos | 1. Elegir la convocatoria «[PRUEBA] E08» y la planilla del 01/10/2026 al 31/10/2026.<br>2. Escribir el total y las coincidencias, sin observaciones.<br>3. Pulsar «Guardar cotejo». |
| Resultado esperado | El sistema no registra el cotejo y exige las observaciones (ERR_COT_04). |
| Resultado obtenido | Se mostró «Con discrepancias, las observaciones son obligatorias» bajo el campo y la lista siguió con los mismos cotejos. |
| Captura de imagen final | ![C-final](capturas/CU11/C-final.png) |
| Resultado de prueba | **Correcto** |

### Caso D

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-11. Cotejar registro contra respaldo físico (coincidencias mayores que el total) |
| Descripción | No se registra un cotejo con más coincidencias que registros. |
| Precondición | Planilla de octubre. |
| Datos de entrada | Total 60; coincidencias 65. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![D-inicial](capturas/CU11/D-inicial.png) |
| Pasos | 1. Elegir la convocatoria «[PRUEBA] E08» y la planilla del 01/10/2026 al 31/10/2026.<br>2. Escribir el total y las coincidencias.<br>3. Pulsar «Guardar cotejo». |
| Resultado esperado | El sistema no registra el cotejo e indica que las coincidencias no pueden superar el total (ERR_COT_02). |
| Resultado obtenido | Se mostró «Las coincidencias no pueden superar el total de registros»; las discrepancias y el resultado quedaron en «—» y no se registró el cotejo. |
| Captura de imagen final | ![D-final](capturas/CU11/D-final.png) |
| Resultado de prueba | **Correcto** |
