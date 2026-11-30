# CU-03. Precalificar con IA

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` y API en `http://localhost:8080`, base recién sembrada. Precondición común (preparada por API en `tests/e2e/caja-negra/preparacion.ts`): convocatoria abierta «[CN] Convocatoria de postulación» (gestión «[CN] Gestión de pruebas de postulación», cierra el 15/12/2026) con Carnet de identidad y Certificado de ingresos obligatorios, y un postulante nuevo registrado para cada caso. Capturas en `capturas/CU03/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-03. Precalificar con IA (consulta del puntaje) |
| Descripción | El administrador consulta el puntaje calculado por el módulo de IA para una postulación enviada. |
| Precondición | Postulación del caso A del CU-02 enviada y calificada automáticamente; sesión del Administrador DUBSS. |
| Datos de entrada | Convocatoria «[CN] Convocatoria de postulación». |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![A-inicial](capturas/CU03/A-inicial.png) |
| Pasos | 1. Abrir «Lista priorizada» y elegir la convocatoria.<br>2. Pulsar «Ver» en la primera postulación.<br>3. Pulsar «Ver precalificación con IA». |
| Resultado esperado | Se muestra el puntaje de 0 a 70 con su fecha de cálculo, la versión del modelo, la posición en la lista, el aporte de cada variable y la traza. |
| Resultado obtenido | La lista mostró 2 postulaciones calificadas con 49.00. La precalificación mostró «49.0 de 70», calculado el 30/11/2026 06:32, modelo v1.0, posición 1, el aporte de las diez variables y la traza «Postulación enviada» y «Precalificación automática». |
| Captura de imagen final | ![A-detalle](capturas/CU03/A-detalle.png)<br>![A-final](capturas/CU03/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-03. Precalificar con IA (módulo de IA no disponible) |
| Descripción | Si el módulo de IA no responde, la postulación queda pendiente y el postulante no pierde su envío. |
| Precondición | Contenedor del módulo de IA detenido (`docker stop comedor-uagrm-ia`); postulante nuevo. |
| Datos de entrada | Postulación completa con los documentos obligatorios. |
| Condición de ejecución | El módulo de IA debe estar detenido. |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Enviar una postulación completa.<br>2. Abrir «Mis postulaciones». |
| Resultado esperado | El envío se confirma y la postulación queda «pendiente». |
| Resultado obtenido | Se mostró «Postulación enviada… Su estado es pendiente» y en «Mis postulaciones» la postulación figuró como «Pendiente». |
| Captura de imagen final | ![B-final](capturas/CU03/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-03. Precalificar con IA (reintento automático) |
| Descripción | Al volver a estar disponible el módulo de IA, la postulación pendiente se califica sola. |
| Precondición | Postulación del caso B en «pendiente»; se reanuda el contenedor (`docker start comedor-uagrm-ia`). |
| Datos de entrada | Sin datos adicionales. |
| Condición de ejecución | Esperar el reintento automático (cada 5 minutos). |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Reanudar el módulo de IA.<br>2. Refrescar «Mis postulaciones» cada 30 segundos. |
| Resultado esperado | Sin intervención manual, la postulación pasa a «calificada». |
| Resultado obtenido | En unos dos minutos la postulación pasó de «Pendiente» a «Calificada». |
| Captura de imagen final | ![C-final](capturas/CU03/C-final.png) |
| Resultado de prueba | **Correcto** |
