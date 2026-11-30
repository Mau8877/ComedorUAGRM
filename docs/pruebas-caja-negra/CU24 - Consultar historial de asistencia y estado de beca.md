# CU-24. Consultar historial de asistencia y estado de beca

Estructura de la tabla: sección 9.2.1 del documento de taller. Entorno: web en `http://localhost:5173` y API en `http://localhost:8080`, base recién sembrada. Precondición común: escenarios sembrados por `DatosPruebaEscenarios` («Becado Vigente Prueba» con beca vigente en «[PRUEBA] E08» y 11 asistencias en octubre de 2026; «Becado Suspendido Prueba» con beca suspendida en «[PRUEBA] E07»), clave de prueba 123123123. Capturas en `capturas/CU24/`.

### Caso A

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-24. Consultar historial de asistencia y estado de beca (becado vigente) |
| Descripción | El becado consulta el estado de su beca y su historial de asistencia. |
| Precondición | Sesión de becado.vigente@prueba.local. |
| Datos de entrada | Ninguno. |
| Condición de ejecución | El postulante debe figurar en el padrón de becados. |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Iniciar sesión como becado.<br>2. Abrir «Mi beca». |
| Resultado esperado | Se muestran el estado de la beca, su convocatoria y gestión, las fechas de adjudicación e inicio, el total de asistencias y el historial con fecha y hora, del más reciente al más antiguo. |
| Resultado obtenido | Se mostró la beca «Vigente» de «[PRUEBA] E08» (gestión «[PRUEBA] Escenarios»), adjudicada el 28/11/2026, con inicio el 01/09/2026 y «Asistencias registradas 11»; el historial listó 11 asistencias del 30/10/2026 al 02/10/2026, a las 12:30. |
| Captura de imagen final | ![A-final](capturas/CU24/A-final.png) |
| Resultado de prueba | **Correcto** |

### Caso B

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-24. Consultar historial de asistencia y estado de beca (filtrar por rango de fechas) |
| Descripción | El becado acota su historial a un rango de fechas. |
| Precondición | Sesión de becado.vigente@prueba.local en «Mi beca». |
| Datos de entrada | Desde 10/10/2026; hasta 20/10/2026. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | ![B-inicial](capturas/CU24/B-inicial.png) |
| Pasos | 1. Escribir la fecha «Desde».<br>2. Escribir la fecha «Hasta». |
| Resultado esperado | El historial muestra solo las asistencias del rango. |
| Resultado obtenido | El historial pasó a «6 resultados»: 20/10, 16/10, 15/10, 14/10, 13/10 y 12/10/2026. |
| Captura de imagen final | ![B-final](capturas/CU24/B-final.png) |
| Resultado de prueba | **Correcto** |

### Caso C

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-24. Consultar historial de asistencia y estado de beca (beca suspendida) |
| Descripción | El becado con la beca suspendida ve su estado y el motivo. |
| Precondición | Sesión de becado.suspendido@prueba.local. |
| Datos de entrada | Ninguno. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Iniciar sesión como becado suspendido.<br>2. Abrir «Mi beca». |
| Resultado esperado | Se muestra el estado «Suspendida» con el motivo registrado por la DUBSS. |
| Resultado obtenido | Se mostró la beca «Suspendida» de «[PRUEBA] E07» con «Motivo: Suspensión de prueba por inasistencias», «Asistencias registradas 0» y «Todavía no hay asistencias registradas». |
| Captura de imagen final | ![C-final](capturas/CU24/C-final.png) |
| Resultado de prueba | **Correcto** |

### Caso D

| Campo | Contenido |
| --- | --- |
| Nombre del caso de prueba | CU-24. Consultar historial de asistencia y estado de beca (postulante sin beca) |
| Descripción | Un postulante que no figura en el padrón no ve datos de beca. |
| Precondición | Postulante nuevo registrado por API (`nuevoPostulante`), sin beca. |
| Datos de entrada | Ninguno. |
| Condición de ejecución | No aplica |
| Captura de imagen inicial | No aplica |
| Pasos | 1. Iniciar sesión con el postulante nuevo.<br>2. Abrir «Mi beca». |
| Resultado esperado | El sistema informa que no cuenta con una beca (ERR_MBE_01) y ofrece ir a sus postulaciones. |
| Resultado obtenido | Se mostró «No cuentas con una beca. No figuras en el padrón de becados. Revisa el estado de tu postulación» con el botón «Ir a Mis postulaciones». |
| Captura de imagen final | ![D-final](capturas/CU24/D-final.png) |
| Resultado de prueba | **Correcto** |
