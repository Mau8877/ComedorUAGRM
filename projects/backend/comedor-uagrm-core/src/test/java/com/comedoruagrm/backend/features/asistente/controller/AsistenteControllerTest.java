package com.comedoruagrm.backend.features.asistente.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.comedoruagrm.backend.features.asistente.dto.ObservacionRevisionResponse;
import com.comedoruagrm.backend.features.asistente.dto.PreguntaAsistenteRequest;
import com.comedoruagrm.backend.features.asistente.dto.RespuestaAsistenteResponse;
import com.comedoruagrm.backend.features.asistente.dto.RevisionPreviaResponse;
import com.comedoruagrm.backend.features.asistente.service.AsistenteService;
import com.comedoruagrm.backend.features.postulaciones.dto.GuardarBorradorRequest;
import com.comedoruagrm.backend.security.UsuarioAutenticableProvider;
import com.comedoruagrm.backend.security.UsuarioAutenticableProvider.DatosUsuario;

/**
 * Contrato HTTP del asistente (CU-EXTRA-02) y la revision previa (CU-EXTRA-03) con el service simulado: el sobre,
 * la validacion de la pregunta y que exija sesion. El `403` por rol lo da `@PreAuthorize` en el service.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AsistenteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AsistenteService service;

    @MockitoBean
    private UsuarioAutenticableProvider provider;

    private final UUID postulante = UUID.randomUUID();

    @BeforeEach
    void autenticar() {
        when(provider.buscarPorCodigo(postulante))
                .thenReturn(Optional.of(new DatosUsuario(postulante, "POSTULANTE", true)));
    }

    private RequestPostProcessor sesion() {
        return jwt().jwt(j -> j.subject(postulante.toString()));
    }

    @Test
    void preguntar_da200ConLaRespuesta() throws Exception {
        when(service.responder(any())).thenReturn(new RespuestaAsistenteResponse(true, "Sube tu carnet."));

        mockMvc.perform(post("/api/v1/asistente/preguntar").with(sesion()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pregunta\":\"¿Qué necesito?\",\"historial\":[{\"rol\":\"usuario\",\"texto\":\"Hola\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.disponible").value(true))
                .andExpect(jsonPath("$.data.respuesta").value("Sube tu carnet."))
                .andExpect(jsonPath("$.error").doesNotExist());

        ArgumentCaptor<PreguntaAsistenteRequest> cuerpo = ArgumentCaptor.forClass(PreguntaAsistenteRequest.class);
        verify(service).responder(cuerpo.capture());
        org.assertj.core.api.Assertions.assertThat(cuerpo.getValue().historial()).hasSize(1);
    }

    @Test
    void preguntar_conLaPreguntaVaciaOConUnRolInvalido_da400ErrSys01SinLlamarAlService() throws Exception {
        for (String cuerpo : List.of("{\"pregunta\":\"  \"}",
                "{\"pregunta\":\"" + "x".repeat(501) + "\"}",
                "{\"pregunta\":\"Hola\",\"historial\":[{\"rol\":\"sistema\",\"texto\":\"x\"}]}")) {
            mockMvc.perform(post("/api/v1/asistente/preguntar").with(sesion())
                            .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value("failed"))
                    .andExpect(jsonPath("$.error").value("ERR_SYS_01"));
        }
        verify(service, never()).responder(any());
    }

    @Test
    void preguntar_sinSesion_da401() throws Exception {
        mockMvc.perform(post("/api/v1/asistente/preguntar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pregunta\":\"Hola\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void revisarFormulario_da200ConLasObservaciones() throws Exception {
        when(service.revisar(any(GuardarBorradorRequest.class))).thenReturn(new RevisionPreviaResponse(true, false,
                null, List.of(new ObservacionRevisionResponse("otroBeneficio", "advertencia", "Indica cuál.",
                        "reglas"))));

        mockMvc.perform(post("/api/v1/asistente/revisar-formulario").with(sesion())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"dependientes\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.disponible").value(true))
                .andExpect(jsonPath("$.data.iaDisponible").value(false))
                .andExpect(jsonPath("$.data.observaciones[0].campo").value("otroBeneficio"))
                .andExpect(jsonPath("$.data.observaciones[0].origen").value("reglas"));
    }
}
