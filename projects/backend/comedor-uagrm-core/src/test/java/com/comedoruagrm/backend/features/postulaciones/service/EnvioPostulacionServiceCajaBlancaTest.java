package com.comedoruagrm.backend.features.postulaciones.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.comedoruagrm.backend.common.exception.BusinessException;
import com.comedoruagrm.backend.features.postulaciones.dto.ComprobantePostulacionResponse;
import com.comedoruagrm.backend.features.postulaciones.dto.DatosComplementarios;
import com.comedoruagrm.backend.features.postulaciones.dto.EnviarPostulacionRequest;
import com.comedoruagrm.backend.features.postulaciones.exception.EnvioPostulacionErrorCodes;
import com.comedoruagrm.backend.features.postulaciones.model.Postulacion;
import com.comedoruagrm.backend.features.postulaciones.model.PostulacionHistorial;
import com.comedoruagrm.backend.features.postulaciones.repository.DocumentosPostulacionConsultaRepository;
import com.comedoruagrm.backend.features.postulaciones.repository.EnvioPostulacionConsultaRepository;
import com.comedoruagrm.backend.features.postulaciones.repository.EnvioPostulacionConsultaRepository.CabeceraEnvio;
import com.comedoruagrm.backend.features.postulaciones.repository.PostulacionHistorialRepository;
import com.comedoruagrm.backend.features.postulaciones.repository.PostulacionRepository;
import com.comedoruagrm.backend.features.preseleccion.service.PrecalificacionService;

/**
 * Pruebas de caja blanca de CU-02 (capitulo 9, 9.3.2): un test por camino basico factible de
 * `EnvioPostulacionService.enviar`. Decisiones: (2) el estado es pendiente, (3) el estado es calificada,
 * (5) no es borrador, (6) no es devuelta y (9) es un reenvio (motivo del historial). V(G) = 6. El camino C6
 * (borrador que se trata como reenvio) no es factible: el nodo 9 es verdadero solo si el estado es devuelta.
 */
class EnvioPostulacionServiceCajaBlancaTest {

    private static final Instant AHORA = Instant.parse("2026-11-30T15:00:00Z");

    private final EnvioPostulacionConsultaRepository consulta = mock(EnvioPostulacionConsultaRepository.class);
    private final DocumentosPostulacionConsultaRepository documentos =
            mock(DocumentosPostulacionConsultaRepository.class);
    private final ValidacionPostulacionService validacion = mock(ValidacionPostulacionService.class);
    private final PostulacionRepository postulaciones = mock(PostulacionRepository.class);
    private final PostulacionHistorialRepository historial = mock(PostulacionHistorialRepository.class);
    private final PrecalificacionService precalificacion = mock(PrecalificacionService.class);
    private final EnvioPostulacionService service = new EnvioPostulacionService(consulta, documentos, validacion,
            postulaciones, historial, precalificacion, Clock.fixed(AHORA, ZoneOffset.UTC));

    private final UUID usuario = UUID.randomUUID();
    private final UUID postulacionCodigo = UUID.randomUUID();
    private final UUID convocatoriaCodigo = UUID.randomUUID();
    private final Postulacion postulacion = mock(Postulacion.class);

    @BeforeEach
    void preparar() {
        when(postulaciones.findById(40L)).thenReturn(Optional.of(postulacion));
        when(postulacion.getFechaEnvio()).thenReturn(AHORA);
        when(postulacion.getNumeroEnvios()).thenReturn((short) 1);
        when(documentos.requeridos(5L)).thenReturn(List.of());
        when(documentos.adjuntos(40L)).thenReturn(List.of());
    }

    private void estado(String estado) {
        when(consulta.cabecera(postulacionCodigo, usuario)).thenReturn(Optional.of(new CabeceraEnvio(40L,
                postulacionCodigo, estado, 0, null, 5L, convocatoriaCodigo, "Convocatoria 2026-II", "2026-II")));
        when(consulta.estadoActual(40L)).thenReturn(Optional.of(estado));
    }

    private static EnviarPostulacionRequest completo() {
        return new EnviarPostulacionRequest(new BigDecimal("1800.00"), 4, "Provincia", "Sin vivienda propia",
                "Hogar monoparental", new BigDecimal("72.50"), new DatosComplementarios("Solo de padre o madre",
                        "Comerciante minorista", "De Bs. 2501 a Bs. 4000", false, null, null, null, "Alquiler", null,
                        false, null, false, null, null));
    }

    private PostulacionHistorial filaDelHistorial() {
        ArgumentCaptor<PostulacionHistorial> fila = ArgumentCaptor.forClass(PostulacionHistorial.class);
        verify(historial).saveAndFlush(fila.capture());
        return fila.getValue();
    }

    /** C1: 1, 2, 4, F. Ya pendiente (envio repetido): devuelve el mismo comprobante sin procesar nada. */
    @Test
    void c1_yaPendiente_devuelveElComprobanteSinProcesar() {
        estado("pendiente");

        service.enviar(usuario, postulacionCodigo, completo());

        verify(consulta, never()).guardarRespuesta(anyLong(), any());
        verify(historial, never()).saveAndFlush(any());
    }

    /** C2: 1, 2, 3, 4, F. Ya calificada: tambien es idempotente. */
    @Test
    void c2_yaCalificada_devuelveElComprobanteSinProcesar() {
        estado("calificada");

        service.enviar(usuario, postulacionCodigo, completo());

        verify(consulta, never()).guardarRespuesta(anyLong(), any());
    }

    /** C3: 1, 2, 3, 5, 6, 7, F. Estado ya resuelto (adjudicada): no se puede enviar. */
    @Test
    void c3_estadoResuelto_rechazaConErrEnv03() {
        estado("adjudicada");

        assertThatThrownBy(() -> service.enviar(usuario, postulacionCodigo, completo()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(EnvioPostulacionErrorCodes.ERR_ENV_03));
    }

    /** C4: 1, 2, 3, 5, 8, 9, 11, 12, F. Borrador: pasa a pendiente sin motivo en el historial. */
    @Test
    void c4_borrador_seEnviaSinMotivo() {
        estado("borrador");

        ComprobantePostulacionResponse c = service.enviar(usuario, postulacionCodigo, completo());

        assertThat(c.reenvio()).isFalse();
        assertThat(filaDelHistorial().getMotivo()).isNull();
        verify(postulacion).enviar(AHORA);
    }

    /** C5: 1, 2, 3, 5, 6, 8, 9, 10, 12, F. Devuelta: es un reenvio con su motivo en el historial. */
    @Test
    void c5_devuelta_seReenviaConMotivo() {
        estado("devuelta");

        ComprobantePostulacionResponse c = service.enviar(usuario, postulacionCodigo, completo());

        assertThat(c.reenvio()).isTrue();
        assertThat(filaDelHistorial().getMotivo()).isEqualTo("Reenvío tras corregir");
    }
}
