# CU-17. Guardar borrador de postulación

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` y API en `http://localhost:8080`, base recién sembrada. Precondición común (preparada por API en `tests/e2e/caja-negra/preparacion.ts`): convocatoria abierta «[CN] Convocatoria de postulación» (gestión «[CN] Gestión de pruebas de postulación», cierra el 15/12/2026) con Carnet de identidad y Certificado de ingresos obligatorios, y un postulante nuevo registrado para cada caso. Capturas en `capturas/CU17/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-17. Guardar borrador de postulación (guardar datos parciales) |
| Descripción | El postulante guarda el formulario incompleto como borrador. |
| Precondición | Postulante nuevo en el paso 2. |
| Datos de entrada | Ingresos 1800 y dependientes 4; el resto vacío. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![A-inicial](capturas/CU17/A-inicial.png) |
| Pasos | 1. Completar solo ingresos y dependientes.<br>2. Pulsar «Guardar borrador». |
| Resultado esperado | El borrador se guarda sin exigir los campos obligatorios y se muestra la hora del guardado. |
| Resultado obtenido | Se mostró «Borrador guardado · 06:34». |
| Captura de imagen final | ![A-final](capturas/CU17/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-17. Guardar borrador de postulación (valor fuera de rango) |
| Descripción | No se guarda un borrador con un valor inválido. |
| Precondición | Postulante nuevo en el paso 2. |
| Datos de entrada | Ingresos 1800 y promedio académico 105. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![B-inicial](capturas/CU17/B-inicial.png) |
| Pasos | 1. Escribir un promedio de 105.<br>2. Pulsar «Guardar borrador». |
| Resultado esperado | El sistema no guarda e indica el campo inválido (ERR_ENV_05). |
| Resultado obtenido | Se mostró «No se guardó el borrador. Corrige estos datos: promedio académico: El promedio debe estar entre 0 y 100, con hasta 2 decimales.». |
| Captura de imagen final | ![B-final](capturas/CU17/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-17. Guardar borrador de postulación (retomar desde Mis postulaciones) |
| Descripción | El borrador aparece en «Mis postulaciones» y se retoma con sus datos. |
| Precondición | Postulante nuevo con un borrador guardado (ingresos 2300, dependientes 3). |
| Datos de entrada | Sin datos adicionales. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![C-inicial](capturas/CU17/C-inicial.png) |
| Pasos | 1. Abrir «Mis postulaciones» y revisar la tarjeta del borrador.<br>2. Pulsar «Continuar» y avanzar al paso 2. |
| Resultado esperado | La tarjeta muestra la última modificación y lo que falta; al continuar, el formulario conserva los datos guardados. |
| Resultado obtenido | La tarjeta mostró «Última modificación: 30/11/2026, 06:35», «Faltan 11 campos y 2 documentos» y el aviso de conservación hasta el 15/12/2026; el paso 2 conservó ingresos 2300 y dependientes 3. |
| Captura de imagen final | ![C-final](capturas/CU17/C-final.png) |
| Resultado de prueba | **Correcto** |
