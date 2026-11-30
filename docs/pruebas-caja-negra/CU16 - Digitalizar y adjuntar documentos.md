# CU-16. Digitalizar y adjuntar documentos

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` y API en `http://localhost:8080`, base recién sembrada. Precondición común (preparada por API en `tests/e2e/caja-negra/preparacion.ts`): convocatoria abierta «[CN] Convocatoria de postulación» (gestión «[CN] Gestión de pruebas de postulación», cierra el 15/12/2026) con Carnet de identidad y Certificado de ingresos obligatorios, y un postulante nuevo registrado para cada caso. Capturas en `capturas/CU16/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-16. Digitalizar y adjuntar documentos (documento válido) |
| Descripción | El postulante adjunta un documento con formato y tamaño permitidos. |
| Precondición | Postulante nuevo en el paso 3 del asistente. |
| Datos de entrada | carnet.png (9 KB) para «Carnet de identidad». |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![A-inicial](capturas/CU16/A-inicial.png) |
| Pasos | 1. Pulsar «Adjuntar» en «Carnet de identidad».<br>2. Elegir el archivo y revisar la vista previa.<br>3. Pulsar «Adjuntar documento». |
| Resultado esperado | El documento queda adjuntado y el contador de adjuntos aumenta. |
| Resultado obtenido | La tarjeta pasó a «Adjuntado» con «carnet.png 9 KB · 30/11/2026» y el contador a «Adjuntos (1 de 2)». |
| Captura de imagen final | ![A-vista-previa](capturas/CU16/A-vista-previa.png)<br>![A-final](capturas/CU16/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-16. Digitalizar y adjuntar documentos (formato no permitido) |
| Descripción | No se adjunta un archivo de un formato distinto de PDF, JPG o PNG. |
| Precondición | Postulante nuevo en el paso 3. |
| Datos de entrada | notas.txt. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![B-inicial](capturas/CU16/B-inicial.png) |
| Pasos | 1. Pulsar «Adjuntar» en «Carnet de identidad».<br>2. Elegir notas.txt y pulsar «Adjuntar documento». |
| Resultado esperado | El sistema rechaza el archivo e informa los formatos permitidos (ERR_DOC_03); no se adjunta nada. |
| Resultado obtenido | Se mostró «Formato no permitido. Se aceptan: PDF, JPG o PNG» y el contador siguió en «Adjuntos (0 de 2)». |
| Captura de imagen final | ![B-final](capturas/CU16/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-16. Digitalizar y adjuntar documentos (tamaño excedido) |
| Descripción | No se adjunta un archivo que supera el tamaño máximo de 5 MB. |
| Precondición | Postulante nuevo en el paso 3. |
| Datos de entrada | certificado-grande.png de 6 MB. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![C-inicial](capturas/CU16/C-inicial.png) |
| Pasos | 1. Pulsar «Adjuntar» en «Certificado de ingresos».<br>2. Elegir el archivo de 6 MB y pulsar «Adjuntar documento». |
| Resultado esperado | El sistema rechaza el archivo por su tamaño (ERR_DOC_02); no se adjunta nada. |
| Resultado obtenido | Se mostró «El archivo supera el tamaño máximo de 5 MB» y el contador siguió en «Adjuntos (0 de 2)». |
| Captura de imagen final | ![C-final](capturas/CU16/C-final.png) |
| Resultado de prueba | **Correcto** |
