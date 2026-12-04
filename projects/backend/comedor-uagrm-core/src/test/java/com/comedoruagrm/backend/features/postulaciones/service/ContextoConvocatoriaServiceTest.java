package com.comedoruagrm.backend.features.postulaciones.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.comedoruagrm.backend.features.postulaciones.dto.ContextoConvocatoria;
import com.comedoruagrm.backend.features.postulaciones.repository.DocumentosPostulacionConsultaRepository;
import com.comedoruagrm.backend.features.postulaciones.repository.DocumentosPostulacionConsultaRepository.Requerido;
import com.comedoruagrm.backend.features.postulaciones.repository.EnvioPostulacionConsultaRepository;
import com.comedoruagrm.backend.features.postulaciones.repository.EnvioPostulacionConsultaRepository.ConvocatoriaAbierta;
import com.comedoruagrm.backend.features.postulaciones.repository.EnvioPostulacionConsultaRepository.ProximaConvocatoria;

/** La convocatoria en curso para el asistente (CU-EXTRA-02): la abierta con sus documentos, o la proxima. */
@ExtendWith(MockitoExtension.class)
class ContextoConvocatoriaServiceTest {

    private static final Instant AHORA = Instant.parse("2027-03-01T12:00:00Z");
    private static final Instant CIERRE = Instant.parse("2027-03-15T03:59:59Z");

    @Mock
    private EnvioPostulacionConsultaRepository consulta;

    @Mock
    private DocumentosPostulacionConsultaRepository documentos;

    private ContextoConvocatoriaService service;

    @BeforeEach
    void crear() {
        service = new ContextoConvocatoriaService(consulta, documentos, Clock.fixed(AHORA, ZoneOffset.UTC));
    }

    @Test
    void actual_conUnaAbierta_devuelveSusDatosYDocumentos_sinBuscarLaProxima() {
        when(consulta.convocatoriaAbierta(AHORA))
                .thenReturn(Optional.of(new ConvocatoriaAbierta(7, UUID.randomUUID(), "Beca 2027-I", "2027-I", CIERRE)));
        when(documentos.requeridos(7)).thenReturn(List.of(
                new Requerido(1, UUID.randomUUID(), "Carnet de identidad", "Ambos lados", true),
                new Requerido(2, UUID.randomUUID(), "Certificado de ingresos", null, false)));

        ContextoConvocatoria contexto = service.actual();

        assertThat(contexto.vigente()).isEqualTo(new ContextoConvocatoria.Vigente("Beca 2027-I", "2027-I", CIERRE,
                List.of(new ContextoConvocatoria.Documento("Carnet de identidad", "Ambos lados", true),
                        new ContextoConvocatoria.Documento("Certificado de ingresos", null, false))));
        assertThat(contexto.proxima()).isNull();
        verify(consulta, never()).proximaConvocatoria(any());
    }

    @Test
    void actual_sinAbierta_devuelveLaProxima() {
        Instant apertura = Instant.parse("2027-08-01T12:00:00Z");
        when(consulta.convocatoriaAbierta(AHORA)).thenReturn(Optional.empty());
        when(consulta.proximaConvocatoria(AHORA)).thenReturn(Optional.of(new ProximaConvocatoria("Beca II", apertura)));

        assertThat(service.actual()).isEqualTo(
                new ContextoConvocatoria(null, new ContextoConvocatoria.Proxima("Beca II", apertura)));
    }

    @Test
    void actual_sinNinguna_devuelveAmbasNulas() {
        when(consulta.convocatoriaAbierta(AHORA)).thenReturn(Optional.empty());
        when(consulta.proximaConvocatoria(AHORA)).thenReturn(Optional.empty());

        assertThat(service.actual()).isEqualTo(new ContextoConvocatoria(null, null));
    }
}
