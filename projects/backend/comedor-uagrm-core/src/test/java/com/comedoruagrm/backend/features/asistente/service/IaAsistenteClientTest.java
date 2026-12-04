package com.comedoruagrm.backend.features.asistente.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.comedoruagrm.backend.features.asistente.dto.MensajeAsistente;
import com.comedoruagrm.backend.features.asistente.dto.ObservacionRevisionResponse;
import com.comedoruagrm.backend.features.asistente.dto.ResultadoRevisionIa;
import com.comedoruagrm.backend.features.asistente.dto.SolicitudAsistenteIa;
import com.comedoruagrm.backend.features.asistente.dto.SolicitudRevisionIa;
import com.comedoruagrm.backend.features.asistente.exception.AsistenteNoDisponibleException;
import com.sun.net.httpserver.HttpServer;

/** El cliente de las rutas del LLM del modulo de IA contra un servidor falso (el de la JDK). */
class IaAsistenteClientTest {

    private HttpServer servidor;
    private volatile int estado;
    private volatile String cuerpo;
    private volatile String cuerpoRecibido;
    private IaAsistenteClient cliente;

    @BeforeEach
    void levantar() throws IOException {
        estado = 200;
        cuerpo = "";
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", exchange -> {
            cuerpoRecibido = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(estado, bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) {
                exchange.getResponseBody().write(bytes);
            }
            exchange.close();
        });
        servidor.start();
        cliente = new IaAsistenteClient("http://127.0.0.1:" + servidor.getAddress().getPort(), 5);
    }

    @AfterEach
    void apagar() {
        servidor.stop(0);
    }

    private static SolicitudAsistenteIa pregunta() {
        return new SolicitudAsistenteIa("¿Qué necesito?", List.of(new MensajeAsistente("usuario", "Hola")),
                new SolicitudAsistenteIa.Convocatoria("Beca 2027-I", "2027-I", "2027-03-15T03:59:59Z", List.of()),
                null);
    }

    @Test
    void responder_mandaElContratoEnCamelCase_yLeeLaRespuesta() {
        cuerpo = "{\"respuesta\":\"Sube tu carnet.\",\"modelo\":\"modelo/x\"}";

        assertThat(cliente.responder(pregunta()).respuesta()).isEqualTo("Sube tu carnet.");
        assertThat(cuerpoRecibido).contains("\"pregunta\":\"¿Qué necesito?\"", "\"rol\":\"usuario\"",
                "\"fechaCierre\":\"2027-03-15T03:59:59Z\"", "\"proximaConvocatoria\"");
    }

    @Test
    void revisar_mandaElFormulario_yLeeLasObservaciones() {
        cuerpo = "{\"observaciones\":[{\"campo\":\"otroBeneficio\",\"nivel\":\"advertencia\",\"mensaje\":\"x\","
                + "\"origen\":\"reglas\"}],\"resumen\":null,\"iaDisponible\":false}";

        ResultadoRevisionIa resultado = cliente.revisar(new SolicitudRevisionIa(null, 3, null, null, null, null,
                null, null, null, null, null, List.of(), null, null, null, null, true, null, null, null, null));

        assertThat(resultado.observaciones())
                .containsExactly(new ObservacionRevisionResponse("otroBeneficio", "advertencia", "x", "reglas"));
        assertThat(resultado.iaDisponible()).isFalse();
        assertThat(cuerpoRecibido).contains("\"dependientes\":3", "\"grupoFamiliar\":[]", "\"otroBeneficio\":true");
    }

    @ParameterizedTest
    @ValueSource(ints = {503, 404, 422, 500})
    void responder_conUnErrorHttp_lanzaNoDisponible(int codigo) {
        estado = codigo;
        cuerpo = "{\"detail\":\"x\"}";

        assertThatThrownBy(() -> cliente.responder(pregunta())).isInstanceOf(AsistenteNoDisponibleException.class);
    }

    @Test
    void responder_conUnaRespuestaVacia_lanzaNoDisponible() {
        cuerpo = "{\"respuesta\":\"  \",\"modelo\":\"modelo/x\"}";

        assertThatThrownBy(() -> cliente.responder(pregunta())).isInstanceOf(AsistenteNoDisponibleException.class);
    }

    @Test
    void responder_sinServidor_lanzaNoDisponible() {
        servidor.stop(0);

        assertThatThrownBy(() -> cliente.responder(pregunta())).isInstanceOf(AsistenteNoDisponibleException.class);
    }
}
