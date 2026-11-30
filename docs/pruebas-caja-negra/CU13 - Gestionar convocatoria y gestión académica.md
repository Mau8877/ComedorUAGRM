# CU-13. Gestionar convocatoria y gestión académica

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` (servidor de Vite del contenedor `frontend`; el puerto 80 del proxy estaba ocupado en esta máquina) y API en `http://localhost:8080`. Capturas en `capturas/CU13/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-13. Gestionar convocatoria y gestión académica (crear convocatoria) |
| Descripción | El administrador crea una convocatoria con su gestión, fechas, cupos, puntaje mínimo, cantidad de finalistas y un documento obligatorio; nace en borrador. |
| Precondición | Sesión de Administrador DUBSS; existe la gestión académica «[PRUEBA] Escenarios» y el tipo de documento «Carnet de identidad». |
| Datos de entrada | Nombre «[CN] CU13 Convocatoria de prueba»; gestión «[PRUEBA] Escenarios»; apertura 01/11/2026; cierre 20/12/2026; cupos 10; puntaje mínimo 50; finalistas 12; documento «Carnet de identidad» obligatorio. |
| Condición de ejecución | La fecha de cierre debe ser posterior a la de apertura y debe haber al menos un documento obligatorio. |
| Captura de imagen inicial | ![A-inicial](capturas/CU13/A-inicial.png) |
| Pasos | 1. Abrir «Convocatorias» y pulsar «Nueva convocatoria».<br>2. Completar el formulario con los datos de entrada.<br>3. Pulsar «Crear convocatoria».<br>4. Revisar la lista. |
| Resultado esperado | La convocatoria se guarda en estado «Borrador» y aparece en la lista con sus datos. |
| Resultado obtenido | La lista mostró la fila «[CN] CU13 Convocatoria de prueba · [PRUEBA] Escenarios · 01/11/2026 · 20/12/2026 · 10 · 50 · 12 · Borrador». |
| Captura de imagen final | ![A-formulario](capturas/CU13/A-formulario.png)<br>![A-final](capturas/CU13/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-13. Gestionar convocatoria y gestión académica (abrir con otra abierta en la gestión) |
| Descripción | No se puede abrir una convocatoria si ya hay otra abierta en la misma gestión académica. |
| Precondición | La convocatoria del caso A está en borrador y «[PRUEBA] E01» está abierta en la misma gestión «[PRUEBA] Escenarios». |
| Datos de entrada | Convocatoria «[CN] CU13 Convocatoria de prueba». |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![B-inicial](capturas/CU13/B-inicial.png) |
| Pasos | 1. Pulsar «Abrir» en la fila de la convocatoria.<br>2. Pulsar «Abrir» en la ventana de confirmación.<br>3. Revisar el mensaje y el estado de la fila. |
| Resultado esperado | El sistema rechaza la apertura (409, ERR_CV_07) e informa que ya hay otra convocatoria abierta en la gestión; la convocatoria sigue en borrador. |
| Resultado obtenido | La ventana mostró «Ya hay otra convocatoria abierta en esa gestión académica» y la fila siguió en «Borrador». |
| Captura de imagen final | ![B-final](capturas/CU13/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-13. Gestionar convocatoria y gestión académica (fechas incoherentes) |
| Descripción | No se guarda una convocatoria cuya fecha de cierre no es posterior a la de apertura. |
| Precondición | Sesión de Administrador DUBSS. |
| Datos de entrada | Los del caso A, con apertura 20/12/2026 y cierre 01/11/2026. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![C-inicial](capturas/CU13/C-inicial.png) |
| Pasos | 1. Pulsar «Nueva convocatoria» y completar el formulario con las fechas invertidas.<br>2. Pulsar «Crear convocatoria». |
| Resultado esperado | No se crea la convocatoria y se indica junto al campo que la fecha de cierre debe ser posterior a la de apertura (ERR_CV_04). |
| Resultado obtenido | El formulario siguió abierto con el mensaje «La fecha de cierre debe ser posterior a la de apertura» bajo «Fecha de cierre»; no se creó ninguna convocatoria. |
| Captura de imagen final | ![C-final](capturas/CU13/C-final.png) |
| Resultado de prueba | **Correcto** |
