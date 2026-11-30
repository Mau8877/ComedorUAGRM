# CU-26. Parametrizar modelo de preselección y reprocesar puntajes

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` y API en `http://localhost:8080`, base recién sembrada (versión vigente del modelo «[PRUEBA] v2») y con las postulaciones calificadas de la convocatoria «[CN] Convocatoria de postulación» creadas en las pruebas del CU-02 y el CU-03. Sesión del Administrador DUBSS en «Parámetros del modelo». Capturas en `capturas/CU26/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-26. Parametrizar modelo de preselección y reprocesar puntajes (guardar una nueva versión) |
| Descripción | El administrador define nuevas ponderaciones y las guarda como una nueva versión vigente del modelo. |
| Precondición | Versión vigente «[PRUEBA] v2». |
| Datos de entrada | Ingresos 20; dependientes 15; procedencia 10; patrimonio 10; estado de vulnerabilidad 15; promedio 10; dependencia económica 5; ocupación de quien sostiene 5; discapacidad 5; hijos 5 (suma 100); descripción de la versión. |
| Condición de ejecución | Las ponderaciones deben sumar 100. |
| Captura de imagen inicial | ![A-inicial](capturas/CU26/A-inicial.png) |
| Pasos | 1. Abrir «Parámetros del modelo».<br>2. Escribir los nuevos pesos y la descripción.<br>3. Pulsar «Guardar versión». |
| Resultado esperado | Se crea una nueva versión vigente con esos pesos y la anterior pasa a «Archivada» en el historial. |
| Resultado obtenido | La suma mostró «100 (válido)». Tras guardar, la versión vigente pasó a «v1.1» con los pesos escritos y el historial listó «v1.1 Vigente» y «[PRUEBA] v2 Archivada». Observación: antes de guardar, el botón y la columna anunciaban «v1.0», pero se creó la v1.1 (la v1.0 ya existía archivada). |
| Captura de imagen final | ![A-final](capturas/CU26/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-26. Parametrizar modelo de preselección y reprocesar puntajes (ponderaciones que no suman 100) |
| Descripción | No se guarda una versión cuyas ponderaciones no suman 100. |
| Precondición | Versión vigente v1.1. |
| Datos de entrada | Los mismos pesos con dependencia económica 10 y ocupación 10 (suma 110). |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Abrir «Parámetros del modelo».<br>2. Escribir los pesos. |
| Resultado esperado | El sistema indica que deben sumar 100 y no permite guardar (ERR_MOD_01). |
| Resultado obtenido | La suma mostró «110» con «Deben sumar 100» y el botón «Guardar versión» quedó deshabilitado. |
| Captura de imagen final | ![B-final](capturas/CU26/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-26. Parametrizar modelo de preselección y reprocesar puntajes (reprocesar puntajes) |
| Descripción | El administrador recalcula con la versión vigente los puntajes de las postulaciones calificadas de una convocatoria. |
| Precondición | Versión vigente v1.1; «[CN] Convocatoria de postulación» con 3 calificadas. |
| Datos de entrada | Convocatoria «[CN] Convocatoria de postulación». |
| Condición de ejecución | La convocatoria no debe tener resultados publicados ni otro reprocesamiento en curso. |
| Captura de imagen inicial | ![C-inicial](capturas/CU26/C-inicial.png)<br>![C-dialogo](capturas/CU26/C-dialogo.png) |
| Pasos | 1. Abrir «Parámetros del modelo».<br>2. En «Reprocesar puntajes», elegir la convocatoria.<br>3. Pulsar «Reprocesar puntajes».<br>4. Pulsar «Confirmar reprocesamiento». |
| Resultado esperado | Se reprocesan las postulaciones calificadas con la versión vigente y se informa el avance hasta terminar. |
| Resultado obtenido | La pantalla mostró «Calificadas: 3 Por recalcular: 3». El diálogo indicó «Se recalcularán 3 postulaciones…». Al terminar se mostró «3 de 3 procesadas. Reprocesamiento terminado con la versión v1.1» y «Por recalcular: 0». |
| Captura de imagen final | ![C-final](capturas/CU26/C-final.png) |
| Resultado de prueba | **Correcto** |

### Caso D

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-26. Parametrizar modelo de preselección y reprocesar puntajes (convocatoria con resultados publicados) |
| Descripción | No se reprocesan los puntajes de una convocatoria cuyos resultados ya se publicaron. |
| Precondición | Convocatoria «[PRUEBA] E06» publicada. |
| Datos de entrada | Convocatoria «[PRUEBA] E06». |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Abrir «Parámetros del modelo».<br>2. En «Reprocesar puntajes», elegir la convocatoria E06. |
| Resultado esperado | El sistema informa que no se pueden reprocesar los puntajes (ERR_MOD_04) y no permite iniciar el reprocesamiento. |
| Resultado obtenido | Se mostró «Los resultados de esta convocatoria ya fueron publicados: no se pueden reprocesar los puntajes» y el botón «Reprocesar puntajes» quedó deshabilitado. |
| Captura de imagen final | ![D-final](capturas/CU26/D-final.png) |
| Resultado de prueba | **Correcto** |
