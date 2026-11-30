# CU-02. Enviar postulación a la Beca Comedor

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` y API en `http://localhost:8080`, base recién sembrada. Precondición común (preparada por API en `tests/e2e/caja-negra/preparacion.ts`): convocatoria abierta «[CN] Convocatoria de postulación» (gestión «[CN] Gestión de pruebas de postulación», cierra el 15/12/2026) con Carnet de identidad y Certificado de ingresos obligatorios, y un postulante nuevo registrado para cada caso. Capturas en `capturas/CU02/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-02. Enviar postulación a la Beca Comedor (envío completo) |
| Descripción | El postulante completa los tres pasos del asistente, adjunta los documentos obligatorios y envía la postulación. |
| Precondición | Sesión del postulante nuevo; convocatoria «[CN] Convocatoria de postulación» abierta. |
| Datos de entrada | Ingresos 1800; dependientes 4; promedio 72; primera opción de cada lista; carnet.png y certificado.pdf. |
| Condición de ejecución | La convocatoria debe estar abierta y el postulante no debe tener otra postulación vigente en la gestión. |
| Captura de imagen inicial | ![A-inicial](capturas/CU02/A-inicial.png) |
| Pasos | 1. Abrir «Nueva postulación» y pulsar «Continuar» en el paso 1.<br>2. Completar el formulario socioeconómico y pulsar «Continuar».<br>3. Adjuntar el carnet y el certificado de ingresos.<br>4. Pulsar «Enviar postulación» y confirmar. |
| Resultado esperado | La postulación queda «pendiente» y se muestra el comprobante con su código, convocatoria, gestión y fecha de envío. |
| Resultado obtenido | Se mostró «Postulación enviada. Recibimos tu postulación. Su estado es pendiente» con el código, la convocatoria «[CN] Convocatoria de postulación», la gestión y «Enviada el 30/11/2026, 06:32». |
| Captura de imagen final | ![A-final](capturas/CU02/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-02. Enviar postulación a la Beca Comedor (documentos obligatorios faltantes) |
| Descripción | No se envía una postulación sin los documentos obligatorios de la convocatoria. |
| Precondición | Sesión del postulante nuevo; formulario socioeconómico completo. |
| Datos de entrada | Ningún documento adjunto. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![B-inicial](capturas/CU02/B-inicial.png) |
| Pasos | 1. Completar los pasos 1 y 2.<br>2. En el paso 3, pulsar «Enviar postulación» sin adjuntar documentos y confirmar. |
| Resultado esperado | El sistema no envía la postulación e indica qué documentos faltan (ERR_ENV_04). |
| Resultado obtenido | Se mostró «Falta completar documentos: Carnet de identidad, Certificado de ingresos» y la postulación siguió en el paso 3 (Adjuntos 0 de 2). |
| Captura de imagen final | ![B-final](capturas/CU02/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-02. Enviar postulación a la Beca Comedor (dato obligatorio vacío) |
| Descripción | El formulario socioeconómico no avanza con un campo obligatorio vacío. |
| Precondición | Sesión del postulante nuevo. |
| Datos de entrada | Promedio académico vacío; el resto completo. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![C-inicial](capturas/CU02/C-inicial.png) |
| Pasos | 1. Pulsar «Continuar» en el paso 1.<br>2. Completar el paso 2 dejando vacío «Promedio académico» y pulsar «Continuar». |
| Resultado esperado | El sistema no avanza al paso 3 y marca el campo vacío como obligatorio. |
| Resultado obtenido | Se mostró «Revisa los campos marcados: faltan datos obligatorios o alguno no es válido» y «Este campo es obligatorio.» bajo «Promedio académico»; el asistente siguió en el paso 2. |
| Captura de imagen final | ![C-final](capturas/CU02/C-final.png) |
| Resultado de prueba | **Correcto** |
