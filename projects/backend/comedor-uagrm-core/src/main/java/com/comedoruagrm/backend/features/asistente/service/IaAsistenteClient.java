package com.comedoruagrm.backend.features.asistente.service;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.comedoruagrm.backend.features.asistente.dto.RespuestaAsistenteIa;
import com.comedoruagrm.backend.features.asistente.dto.ResultadoRevisionIa;
import com.comedoruagrm.backend.features.asistente.dto.SolicitudAsistenteIa;
import com.comedoruagrm.backend.features.asistente.dto.SolicitudRevisionIa;
import com.comedoruagrm.backend.features.asistente.exception.AsistenteNoDisponibleException;

/**
 * Cliente HTTP de las rutas del LLM del modulo de IA (`comedor-uagrm-ia`): el asistente de la convocatoria
 * (CU-EXTRA-02) y la revision previa del formulario (CU-EXTRA-03).
 *
 * * Mismo modulo que el puntaje (`app.ia.base-url`), pero con su propio tiempo de espera
 * * (`app.ia.asistente.timeout-segundos`, 30 s por defecto): un LLM tarda bastante mas que el calculo del puntaje.
 * * Cualquier fallo (red, tiempo, 4xx/5xx, cuerpo vacio) es {@link AsistenteNoDisponibleException}.
 * ! No se loguea el cuerpo de la solicitud ni el de la respuesta.
 */
@Component
public class IaAsistenteClient {

    static final String RUTA_ASISTENTE = "/api/v1/asistente/responder";
    static final String RUTA_REVISION = "/api/v1/revision-formulario";

    private final RestClient cliente;

    public IaAsistenteClient(@Value("${app.ia.base-url:http://localhost:8000}") String baseUrl,
            @Value("${app.ia.asistente.timeout-segundos:30}") long timeoutSegundos) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(Math.min(2, timeoutSegundos)));
        fabrica.setReadTimeout(Duration.ofSeconds(timeoutSegundos));
        this.cliente = RestClient.builder().baseUrl(baseUrl).requestFactory(fabrica).build();
    }

    public RespuestaAsistenteIa responder(SolicitudAsistenteIa solicitud) {
        RespuestaAsistenteIa respuesta = post(RUTA_ASISTENTE, solicitud, RespuestaAsistenteIa.class);
        if (respuesta.respuesta() == null || respuesta.respuesta().isBlank()) {
            throw new AsistenteNoDisponibleException("El modulo de IA devolvio una respuesta vacia");
        }
        return respuesta;
    }

    public ResultadoRevisionIa revisar(SolicitudRevisionIa solicitud) {
        ResultadoRevisionIa resultado = post(RUTA_REVISION, solicitud, ResultadoRevisionIa.class);
        if (resultado.observaciones() == null) {
            throw new AsistenteNoDisponibleException("El modulo de IA devolvio una revision sin observaciones");
        }
        return resultado;
    }

    private <T> T post(String ruta, Object cuerpo, Class<T> tipo) {
        T respuesta;
        try {
            respuesta = cliente.post().uri(ruta).body(cuerpo).retrieve().body(tipo);
        } catch (RestClientResponseException e) {
            // 503: el LLM no esta configurado o no respondio; 404: la IA todavia no tiene la ruta; 422: datos que
            // la IA no acepta. Para el postulante es lo mismo: la ayuda no esta disponible ahora.
            throw new AsistenteNoDisponibleException("El modulo de IA respondio HTTP " + e.getStatusCode().value(),
                    e);
        } catch (RestClientException e) {
            throw new AsistenteNoDisponibleException("El modulo de IA no respondio", e);
        }
        if (respuesta == null) {
            throw new AsistenteNoDisponibleException("El modulo de IA respondio sin cuerpo");
        }
        return respuesta;
    }
}
