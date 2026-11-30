# CU-18. Validar elegibilidad y duplicados

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` y API en `http://localhost:8080`, base recién sembrada. Precondición común (preparada por API en `tests/e2e/caja-negra/preparacion.ts`): convocatoria abierta «[CN] Convocatoria de postulación» (gestión «[CN] Gestión de pruebas de postulación», cierra el 15/12/2026) con Carnet de identidad y Certificado de ingresos obligatorios, y un postulante nuevo registrado para cada caso. Capturas en `capturas/CU18/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-18. Validar elegibilidad y duplicados (postulación duplicada) |
| Descripción | Un postulante con una postulación enviada en la gestión no puede iniciar otra. |
| Precondición | Postulante nuevo que ya envió una postulación a «[CN] Convocatoria de postulación». |
| Datos de entrada | Sin datos adicionales. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![A-inicial](capturas/CU18/A-inicial.png) |
| Pasos | 1. Enviar una postulación completa.<br>2. Volver a abrir «Nueva postulación». |
| Resultado esperado | El sistema rechaza la nueva postulación (409, ERR_VAL_01) e informa la postulación vigente. |
| Resultado obtenido | Se mostró «Ya tienes una postulación vigente en la gestión [CN] Gestión de pruebas de postulación (calificada enviada el 30/11/2026). Solo se permite una por gestión» con el botón «Ir a mis postulaciones». |
| Captura de imagen final | ![A-final](capturas/CU18/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-18. Validar elegibilidad y duplicados (borrador no es duplicado) |
| Descripción | Un borrador guardado no cuenta como postulación vigente. |
| Precondición | Postulante nuevo con un borrador guardado. |
| Datos de entrada | Sin datos adicionales. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![B-inicial](capturas/CU18/B-inicial.png) |
| Pasos | 1. Guardar un borrador.<br>2. Ir a «Mis postulaciones» y volver a «Nueva postulación». |
| Resultado esperado | El sistema permite continuar con la misma postulación sin rechazarla. |
| Resultado obtenido | Se abrió el «Paso 1 de 3 · Datos del postulante» de la convocatoria, sin ningún rechazo. |
| Captura de imagen final | ![B-final](capturas/CU18/B-final.png) |
| Resultado de prueba | **Correcto** |
