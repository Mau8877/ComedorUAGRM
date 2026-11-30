# CU-25. Consultar bitácora de acciones

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` y API en `http://localhost:8080`, base recién sembrada y con las acciones registradas por las pruebas anteriores del capítulo (inicios de sesión, planillas y cotejos). Capturas en `capturas/CU25/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-25. Consultar bitácora de acciones (consulta de la bitácora) |
| Descripción | El administrador consulta el registro de acciones del sistema. |
| Precondición | Sesión del Administrador DUBSS. |
| Datos de entrada | Ninguno. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Iniciar sesión como Administrador DUBSS y abrir «Bitácora». |
| Resultado esperado | Se listan las acciones con fecha y hora, usuario, acción, entidad e IP, de la más reciente a la más antigua, en modo de solo lectura. |
| Resultado obtenido | Se mostró «Bitácora del sistema. Registro de acciones (solo lectura)» con 129 resultados ordenados del más reciente al más antiguo (p. ej. «30/11/2026, 07:31:09 Administrador DUBSS COTEJO_ASISTENCIA cotejo_asistencia 172.25.0.1»). |
| Captura de imagen final | ![A-final](capturas/CU25/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-25. Consultar bitácora de acciones (filtrar por acción) |
| Descripción | El administrador filtra la bitácora por un tipo de acción. |
| Precondición | Sesión del Administrador DUBSS; existen dos cotejos registrados (CU-11). |
| Datos de entrada | Acción: COTEJO_ASISTENCIA. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![B-inicial](capturas/CU25/B-inicial.png) |
| Pasos | 1. Iniciar sesión como Administrador DUBSS y abrir «Bitácora».<br>2. Abrir el filtro «Acción».<br>3. Elegir «COTEJO_ASISTENCIA». |
| Resultado esperado | La lista muestra solo las acciones del tipo elegido. |
| Resultado obtenido | La lista pasó a «2 resultados», ambos COTEJO_ASISTENCIA del Administrador DUBSS (07:31:09 y 07:30:45). |
| Captura de imagen final | ![B-final](capturas/CU25/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-25. Consultar bitácora de acciones (rango de fechas invertido) |
| Descripción | No se filtra con una fecha «desde» posterior a la fecha «hasta». |
| Precondición | Sesión del Administrador DUBSS. |
| Datos de entrada | Desde 30/11/2026; hasta 01/11/2026. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Iniciar sesión como Administrador DUBSS y abrir «Bitácora».<br>2. Escribir la fecha «Desde».<br>3. Escribir la fecha «Hasta». |
| Resultado esperado | El sistema rechaza el rango e informa el error (ERR_BIT_02). |
| Resultado obtenido | Se mostró «La fecha «desde» no puede ser posterior a «hasta»» y el filtro de fechas no se aplicó. |
| Captura de imagen final | ![C-final](capturas/CU25/C-final.png) |
| Resultado de prueba | **Correcto** |

### Caso D

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-25. Consultar bitácora de acciones (usuario sin rol de administrador) |
| Descripción | Solo el Administrador DUBSS puede consultar la bitácora. |
| Precondición | Cuenta personal.comedor@prueba.local (Personal del Comedor). |
| Datos de entrada | Ruta /bitacora. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Iniciar sesión como Personal del Comedor.<br>2. Ir directamente a /bitacora. |
| Resultado esperado | El sistema no muestra la bitácora. |
| Resultado obtenido | El sistema redirigió a /panel («Hola, Personal. Resumen de hoy») y el menú no ofrece la opción «Bitácora». |
| Captura de imagen final | ![D-final](capturas/CU25/D-final.png) |
| Resultado de prueba | **Correcto** |
