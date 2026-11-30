# Pruebas de vulnerabilidad con OWASP ZAP (cap. 9, 9.3.3)

Ejecutadas el 30/11/2026 con ZAP 2.17.1 (imagen `ghcr.io/zaproxy/zaproxy:stable`) sobre el sistema levantado con `docker compose up -d`. Cada escaneo corre dentro de la red del contenedor objetivo para llegar a `localhost` (Vite rechaza otros `Host`).

```bash
# Panel web: spider de 2 minutos y escaneo pasivo
docker run --rm --network container:comedor-uagrm-frontend \
  -v "$PWD/docs/pruebas-vulnerabilidad:/zap/wrk:rw" ghcr.io/zaproxy/zaproxy:stable \
  zap-baseline.py -t http://localhost:5173 -m 2 -r zap-web.html -J zap-web.json -I

# API: importa la especificación OpenAPI y ejecuta escaneo pasivo y activo, sin sesión.
# La pausa de 700 ms y un solo hilo mantienen el ataque bajo el límite de 100 peticiones/minuto por IP.
docker run --rm --network container:comedor-uagrm-core \
  -v "$PWD/docs/pruebas-vulnerabilidad:/zap/wrk:rw" ghcr.io/zaproxy/zaproxy:stable \
  zap-api-scan.py -t http://localhost:8080/v3/api-docs -f openapi -r zap-api.html -J zap-api.json -I \
  -z "-config scanner.delayInMs=700 -config scanner.threadPerHost=1 -config scanner.maxScanDurationInMins=30"
```

(En Git Bash anteponer `MSYS_NO_PATHCONV=1`.)

## Resultados

| Objetivo | Alto | Medio | Bajo | Informativo |
| --- | --- | --- | --- | --- |
| Panel web (`zap-web.html`) | 0 | 2 | 5 | 2 |
| API (`zap-api.html`, 198 URL, 120 reglas) | 0 | 0 | 1 | 3 |

- **Panel web:** faltan cabeceras de seguridad HTTP (CSP, `X-Frame-Options`, `X-Content-Type-Options`, `Permissions-Policy`, COEP/COOP/CORP). También faltan en producción: `infrastructure/aws/panel-nginx.conf` no las agrega. Recomendado: añadirlas en Nginx.
- **API:** ninguna regla activa (inyección SQL, XSS, CRLF, RCE, Log4Shell, Spring4Shell, Actuator) encontró vulnerabilidad. Baja: falta `Cross-Origin-Resource-Policy` en 2 respuestas. Informativa «Sensitive Information in URL»: falso positivo, el `userId` de notificaciones/dispositivos viene de `@CurrentUserId` (token), solo aparece en la especificación; recomendado ocultarlo con `@Parameter(hidden = true)`.

Las 12 pruebas dirigidas de los controles (V01–V12) están en `tests/e2e/caja-negra/vulnerabilidad.spec.ts` y en `docs/pruebas-caja-negra/README.md`.
