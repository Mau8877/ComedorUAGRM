package com.comedoruagrm.backend.features.asistente.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;

import com.comedoruagrm.backend.features.asistente.dto.MensajeAsistente;
import com.comedoruagrm.backend.features.asistente.dto.ObservacionRevisionResponse;
import com.comedoruagrm.backend.features.asistente.dto.PreguntaAsistenteRequest;
import com.comedoruagrm.backend.features.asistente.dto.RespuestaAsistenteIa;
import com.comedoruagrm.backend.features.asistente.dto.RespuestaAsistenteResponse;
import com.comedoruagrm.backend.features.asistente.dto.ResultadoRevisionIa;
import com.comedoruagrm.backend.features.asistente.dto.RevisionPreviaResponse;
import com.comedoruagrm.backend.features.asistente.dto.SolicitudAsistenteIa;
import com.comedoruagrm.backend.features.asistente.dto.SolicitudRevisionIa;
import com.comedoruagrm.backend.features.asistente.exception.AsistenteNoDisponibleException;
import com.comedoruagrm.backend.features.postulaciones.dto.ContextoConvocatoria;
import com.comedoruagrm.backend.features.postulaciones.dto.DatosComplementarios;
import com.comedoruagrm.backend.features.postulaciones.dto.GuardarBorradorRequest;
import com.comedoruagrm.backend.features.postulaciones.service.ContextoConvocatoriaService;

/** Asistente de la convocatoria (CU-EXTRA-02) y revision previa (CU-EXTRA-03) con la IA simulada. */
@ExtendWith(MockitoExtension.class)
class AsistenteServiceTest {

    private static final Instant CIERRE = Instant.parse("2027-03-15T03:59:59Z");

    @Mock
    private IaAsistenteClient cliente;

    @Mock
    private ContextoConvocatoriaService contexto;

    @InjectMocks
    private AsistenteService service;

    // ---- Asistente ----

    @Test
    void responder_mandaLaPreguntaElHistorialYLaConvocatoriaAbierta_yDevuelveLaRespuesta() {
        when(contexto.actual()).thenReturn(new ContextoConvocatoria(new ContextoConvocatoria.Vigente("Beca 2027-I",
                "2027-I", CIERRE, List.of(new ContextoConvocatoria.Documento("Carnet", "Ambos lados", true))),
                null));
        when(cliente.responder(any())).thenReturn(new RespuestaAsistenteIa("Sube tu carnet.", "modelo/x"));
        List<MensajeAsistente> historial = List.of(new MensajeAsistente("usuario", "Hola"),
                new MensajeAsistente("asistente", "¿En qué te ayudo?"));

        RespuestaAsistenteResponse respuesta = service.responder(
                new PreguntaAsistenteRequest("  ¿Qué documentos necesito?  ", historial));

        assertThat(respuesta).isEqualTo(new RespuestaAsistenteResponse(true, "Sube tu carnet."));
        ArgumentCaptor<SolicitudAsistenteIa> enviada = ArgumentCaptor.forClass(SolicitudAsistenteIa.class);
        verify(cliente).responder(enviada.capture());
        assertThat(enviada.getValue().pregunta()).isEqualTo("¿Qué documentos necesito?");
        assertThat(enviada.getValue().historial()).isEqualTo(historial);
        assertThat(enviada.getValue().convocatoria()).isEqualTo(new SolicitudAsistenteIa.Convocatoria("Beca 2027-I",
                "2027-I", "2027-03-15T03:59:59Z",
                List.of(new SolicitudAsistenteIa.Documento("Carnet", "Ambos lados", true))));
        assertThat(enviada.getValue().proximaConvocatoria()).isNull();
    }

    @Test
    void responder_sinConvocatoriaAbierta_mandaLaProxima_yUnHistorialVacioSiNoVino() {
        when(contexto.actual()).thenReturn(new ContextoConvocatoria(null,
                new ContextoConvocatoria.Proxima("Beca 2027-II", Instant.parse("2027-08-01T12:00:00Z"))));
        when(cliente.responder(any())).thenReturn(new RespuestaAsistenteIa("Abre en agosto.", "modelo/x"));

        service.responder(new PreguntaAsistenteRequest("¿Puedo postular?", null));

        ArgumentCaptor<SolicitudAsistenteIa> enviada = ArgumentCaptor.forClass(SolicitudAsistenteIa.class);
        verify(cliente).responder(enviada.capture());
        assertThat(enviada.getValue().convocatoria()).isNull();
        assertThat(enviada.getValue().historial()).isEmpty();
        assertThat(enviada.getValue().proximaConvocatoria())
                .isEqualTo(new SolicitudAsistenteIa.Proxima("Beca 2027-II", "2027-08-01T12:00:00Z"));
    }

    @Test
    void responder_conLaIaCaida_devuelveNoDisponibleConElAviso() {
        when(contexto.actual()).thenReturn(new ContextoConvocatoria(null, null));
        when(cliente.responder(any())).thenThrow(new AsistenteNoDisponibleException("HTTP 503"));

        RespuestaAsistenteResponse respuesta = service.responder(new PreguntaAsistenteRequest("Hola", List.of()));

        assertThat(respuesta.disponible()).isFalse();
        assertThat(respuesta.respuesta()).isEqualTo(AsistenteService.AVISO_NO_DISPONIBLE);
    }

    // ---- Revision previa ----

    private static GuardarBorradorRequest formularioCompleto() {
        DatosComplementarios complementarios = new DatosComplementarios("Solo de padre o madre",
                "Comerciante minorista", "Menor de Bs. 2500", false, null,
                List.of(new DatosComplementarios.MiembroGrupoFamiliar("Rosa Pérez", "Madre", 45, "Comerciante",
                        null)),
                new DatosComplementarios.Residencia("Andrés Ibáñez", "4to anillo", "Barrio Lindo", "Calle 1 #23"),
                "Alquiler", new DatosComplementarios.Infraestructura(2, 1, 1, 0, 1), true, null, false, null,
                "Sin comentarios");
        return new GuardarBorradorRequest(new BigDecimal("1800"), 3, "Provincia", "Vivienda alquilada",
                "Hogar monoparental", new BigDecimal("70"), complementarios);
    }

    @Test
    void revisar_noMandaNombresBarrioNiCalle_yDevuelveLoQueDiceLaIa() {
        ObservacionRevisionResponse obs = new ObservacionRevisionResponse("otroBeneficio", "advertencia",
                "Indica cuál.", "reglas");
        when(cliente.revisar(any())).thenReturn(new ResultadoRevisionIa(List.of(obs), "Casi listo.", true));

        RevisionPreviaResponse resultado = service.revisar(formularioCompleto());

        assertThat(resultado).isEqualTo(new RevisionPreviaResponse(true, true, "Casi listo.", List.of(obs)));
        ArgumentCaptor<SolicitudRevisionIa> enviada = ArgumentCaptor.forClass(SolicitudRevisionIa.class);
        verify(cliente).revisar(enviada.capture());
        SolicitudRevisionIa s = enviada.getValue();
        assertThat(s.grupoFamiliar())
                .containsExactly(new SolicitudRevisionIa.Miembro("Madre", 45, "Comerciante", null));
        assertThat(s.provincia()).isEqualTo("Andrés Ibáñez");
        assertThat(s.zonaAnillo()).isEqualTo("4to anillo");
        assertThat(s.toString()).doesNotContain("Rosa Pérez", "Barrio Lindo", "Calle 1");
        assertThat(s.ingresosFamiliares()).isEqualByComparingTo("1800");
        assertThat(s.otroBeneficio()).isTrue();
        assertThat(s.infraestructura()).isEqualTo(new SolicitudRevisionIa.Infraestructura(2, 1, 1, 0, 1));
    }

    @Test
    void revisar_sinDatosComplementarios_mandaUnGrupoFamiliarVacio() {
        when(cliente.revisar(any())).thenReturn(new ResultadoRevisionIa(List.of(), null, false));

        service.revisar(new GuardarBorradorRequest(null, null, null, null, null, null));

        ArgumentCaptor<SolicitudRevisionIa> enviada = ArgumentCaptor.forClass(SolicitudRevisionIa.class);
        verify(cliente).revisar(enviada.capture());
        assertThat(enviada.getValue().grupoFamiliar()).isEmpty();
        assertThat(enviada.getValue().ingresosFamiliares()).isNull();
    }

    @Test
    void revisar_conLaIaCaida_devuelveNoDisponibleSinObservaciones() {
        when(cliente.revisar(any())).thenThrow(new AsistenteNoDisponibleException("no respondio"));

        assertThat(service.revisar(formularioCompleto())).isEqualTo(RevisionPreviaResponse.noDisponible());
    }

    @Test
    void ambosMetodos_exigenElRolPostulante() throws NoSuchMethodException {
        assertThat(AsistenteService.class.getMethod("responder", PreguntaAsistenteRequest.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo("hasRole('POSTULANTE')");
        assertThat(AsistenteService.class.getMethod("revisar", GuardarBorradorRequest.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo("hasRole('POSTULANTE')");
    }
}
