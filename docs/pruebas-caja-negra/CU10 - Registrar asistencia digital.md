# CU-10. Registrar asistencia digital

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: el CU-10 solo existe en la aplicación móvil (Flutter); se probó su compilación web (`flutter build web`, servida en `http://localhost:5000`) en un navegador con el tamaño de pantalla de un teléfono Android (412 × 860), contra la API en `http://localhost:8080`. Precondición común: base sembrada con los escenarios E07 y E08 y sesión de personal.comedor@prueba.local (Personal del Comedor) en «Registrar asistencia». Los casos A y B se ejecutan en ese orden el mismo día. Capturas en `capturas/CU10/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-10. Registrar asistencia digital (becado vigente) |
| Descripción | El personal del comedor registra la asistencia del día de un becado con beca vigente. |
| Precondición | Carla Peña Suárez (CI P0000006) con beca vigente en «[PRUEBA] E08» y sin asistencia registrada hoy. |
| Datos de entrada | CI P0000006. |
| Condición de ejecución | La beca debe estar vigente. |
| Captura de imagen inicial | ![A-inicial](capturas/CU10/A-inicial.png)<br>![A-becado](capturas/CU10/A-becado.png) |
| Pasos | 1. Iniciar sesión en la aplicación móvil como Personal del Comedor.<br>2. Escribir el CI del becado y pulsar «Buscar».<br>3. Revisar los datos del becado.<br>4. Pulsar «Registrar asistencia». |
| Resultado esperado | Se muestran los datos del becado con su beca vigente y, al registrar, se confirma la asistencia con la hora del registro. |
| Resultado obtenido | Se mostró «Carla Peña Suárez, CI P0000006 · Economía», su convocatoria y «Beca vigente». Al registrar apareció «Asistencia registrada a las 15:34.» y el botón «Siguiente becado». |
| Captura de imagen final | ![A-final](capturas/CU10/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-10. Registrar asistencia digital (registro repetido el mismo día) |
| Descripción | No se duplica la asistencia de un becado que ya comió hoy. |
| Precondición | Asistencia de hoy de Carla Peña Suárez registrada en el caso A. |
| Datos de entrada | CI P0000006. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Iniciar sesión en la aplicación móvil como Personal del Comedor.<br>2. Escribir el mismo CI y pulsar «Buscar». |
| Resultado esperado | El sistema informa que la asistencia ya fue registrada hoy, con su hora, y no ofrece registrarla de nuevo. |
| Resultado obtenido | Se mostró «Asistencia ya registrada hoy a las 15:34.» sin el botón «Registrar asistencia»; la base conserva un solo registro del día. |
| Captura de imagen final | ![B-final](capturas/CU10/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-10. Registrar asistencia digital (beca suspendida) |
| Descripción | No se registra la asistencia de un becado con la beca suspendida. |
| Precondición | Becado Suspendido Prueba (CI E-BECADO-02) con beca suspendida en «[PRUEBA] E07». |
| Datos de entrada | CI E-BECADO-02. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Iniciar sesión en la aplicación móvil como Personal del Comedor.<br>2. Escribir el CI y pulsar «Buscar». |
| Resultado esperado | Se muestra el estado de la beca y el aviso de que no se puede registrar la asistencia (ERR_ASI_02), sin opción de registrar. |
| Resultado obtenido | Se mostró «Beca suspendida» y el aviso «La beca está beca suspendida: no se puede registrar la asistencia.», sin el botón «Registrar asistencia». Observación: el aviso repite la palabra «beca». |
| Captura de imagen final | ![C-final](capturas/CU10/C-final.png) |
| Resultado de prueba | **Correcto** |

### Caso D

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-10. Registrar asistencia digital (CI fuera del padrón) |
| Descripción | Un CI que no figura en el padrón no muestra datos de becado. |
| Precondición | Ninguna beca con el CI 99999999. |
| Datos de entrada | CI 99999999. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Iniciar sesión en la aplicación móvil como Personal del Comedor.<br>2. Escribir el CI y pulsar «Buscar». |
| Resultado esperado | El sistema informa que el estudiante no figura en el padrón (ERR_ASI_01). |
| Resultado obtenido | Se mostró «El estudiante no figura en el padrón de becados.» |
| Captura de imagen final | ![D-final](capturas/CU10/D-final.png) |
| Resultado de prueba | **Correcto** |
