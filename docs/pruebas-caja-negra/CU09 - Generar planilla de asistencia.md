# CU-09. Generar planilla de asistencia

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` y API en `http://localhost:8080`, base recién sembrada. Precondición común: convocatoria «[PRUEBA] E08» publicada con 4 becas vigentes (gestión «[PRUEBA] Escenarios», del 01/07/2026 al 31/12/2026) y sesión del Administrador DUBSS en «Planillas». Capturas en `capturas/CU09/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-09. Generar planilla de asistencia (planilla de un mes) |
| Descripción | El administrador genera la planilla imprimible de asistencia de un periodo válido. |
| Precondición | Convocatoria «[PRUEBA] E08» con 4 becas vigentes. |
| Datos de entrada | Desde 01/11/2026; hasta 30/11/2026. |
| Condición de ejecución | El periodo debe estar dentro de la gestión y no superar 31 días. |
| Captura de imagen inicial | ![A-inicial](capturas/CU09/A-inicial.png) |
| Pasos | 1. Abrir «Planillas» y elegir la convocatoria «[PRUEBA] E08».<br>2. Escribir el periodo del 01/11/2026 al 30/11/2026.<br>3. Pulsar «Generar planilla». |
| Resultado esperado | Se genera el PDF de la planilla con los becados vigentes y queda registrada en «Planillas generadas». |
| Resultado obtenido | Se mostró «Planilla generada para 01/11/2026 – 30/11/2026 con 4 becados» con el enlace «Descargar», y la lista «Planillas generadas» incluyó el periodo con 4 becados, la fecha de generación y «Administrador DUBSS». |
| Captura de imagen final | ![A-final](capturas/CU09/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-09. Generar planilla de asistencia (fecha final anterior a la inicial) |
| Descripción | No se genera una planilla con un periodo invertido. |
| Precondición | Convocatoria «[PRUEBA] E08». |
| Datos de entrada | Desde 20/11/2026; hasta 10/11/2026. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![B-inicial](capturas/CU09/B-inicial.png) |
| Pasos | 1. Abrir «Planillas» y elegir la convocatoria «[PRUEBA] E08».<br>2. Escribir el periodo del 20/11/2026 al 10/11/2026.<br>3. Pulsar «Generar planilla». |
| Resultado esperado | El sistema no genera la planilla e indica que la fecha final no puede ser anterior a la inicial (ERR_PLA_01). |
| Resultado obtenido | Se mostró «La fecha final no puede ser anterior a la inicial» y no se agregó ninguna planilla. |
| Captura de imagen final | ![B-final](capturas/CU09/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-09. Generar planilla de asistencia (periodo fuera de la gestión) |
| Descripción | No se genera una planilla que sale de la gestión académica. |
| Precondición | Convocatoria «[PRUEBA] E08». |
| Datos de entrada | Desde 20/12/2026; hasta 10/01/2027. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![C-inicial](capturas/CU09/C-inicial.png) |
| Pasos | 1. Abrir «Planillas» y elegir la convocatoria «[PRUEBA] E08».<br>2. Escribir el periodo del 20/12/2026 al 10/01/2027.<br>3. Pulsar «Generar planilla». |
| Resultado esperado | El sistema no genera la planilla e indica que el periodo debe estar dentro de la gestión (ERR_PLA_02). |
| Resultado obtenido | Se mostró «El periodo debe estar dentro de la gestión [PRUEBA] Escenarios» y no se agregó ninguna planilla. |
| Captura de imagen final | ![C-final](capturas/CU09/C-final.png) |
| Resultado de prueba | **Correcto** |

### Caso D

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-09. Generar planilla de asistencia (periodo de más de 31 días) |
| Descripción | No se genera una planilla con más días que columnas de firma. |
| Precondición | Convocatoria «[PRUEBA] E08». |
| Datos de entrada | Desde 01/10/2026; hasta 30/11/2026 (61 días). |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![D-inicial](capturas/CU09/D-inicial.png) |
| Pasos | 1. Abrir «Planillas» y elegir la convocatoria «[PRUEBA] E08».<br>2. Escribir el periodo del 01/10/2026 al 30/11/2026.<br>3. Pulsar «Generar planilla». |
| Resultado esperado | El sistema no genera la planilla e indica el máximo de 31 días (ERR_PLA_03). |
| Resultado obtenido | Se mostró «El periodo no puede superar los 31 días» y no se agregó ninguna planilla. |
| Captura de imagen final | ![D-final](capturas/CU09/D-final.png) |
| Resultado de prueba | **Correcto** |
