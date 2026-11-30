package com.comedoruagrm.backend.features.mibeca.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.comedoruagrm.backend.common.exception.NotFoundException;
import com.comedoruagrm.backend.common.exception.ValidationException;
import com.comedoruagrm.backend.features.mibeca.repository.MiBecaConsultaRepository;
import com.comedoruagrm.backend.features.mibeca.repository.MiBecaConsultaRepository.Beca;

/**
 * Prueba de caja blanca (camino basico) de {@link MiBecaService#asistencias} (CU24), con la ayuda `descendente` en
 * linea. Un test por camino independiente del grafo de flujo documentado en el cap. 9: V(G) = 11.
 */
@ExtendWith(MockitoExtension.class)
class MiBecaServiceCajaBlancaTest {

    private static final long BECA_ID = 21L;
    private static final UUID USUARIO = UUID.randomUUID();
    private static final LocalDate DESDE = LocalDate.of(2026, 10, 10);
    private static final LocalDate HASTA = LocalDate.of(2026, 10, 20);

    @Mock
    private MiBecaConsultaRepository consulta;

    private MiBecaService service;

    @BeforeEach
    void preparar() {
        service = new MiBecaService(consulta);
    }

    /** Becado Vigente Prueba (E08), con 11 asistencias en octubre de 2026. */
    private void becaVigente() {
        when(consulta.buscarBeca(USUARIO)).thenReturn(Optional.of(new Beca(BECA_ID, UUID.randomUUID(), "VIGENTE",
                "[PRUEBA] E08", "[PRUEBA] Escenarios", Instant.parse("2026-11-28T12:00:00Z"),
                LocalDate.of(2026, 9, 1), null, null, 11)));
    }

    private void historial(LocalDate desde, LocalDate hasta, boolean descendente, long total) {
        becaVigente();
        when(consulta.contarAsistencias(BECA_ID, desde, hasta)).thenReturn(total);
        when(consulta.listarAsistencias(BECA_ID, desde, hasta, descendente, 20, 0L)).thenReturn(List.of());
    }

    private void error(int page, int size, LocalDate desde, LocalDate hasta, String sort, String codigo) {
        assertThatThrownBy(() -> service.asistencias(USUARIO, page, size, desde, hasta, sort))
                .isInstanceOf(ValidationException.class).extracting("errorCode").isEqualTo(codigo);
        verify(consulta, never()).listarAsistencias(anyLong(), any(), any(), anyBoolean(), anyInt(), anyLong());
    }

    @Test
    void camino1_paginaCero_lanzaErrSys01() {
        error(0, 20, null, null, null, "ERR_SYS_01");
    }

    @Test
    void camino2_tamanoDePaginaCero_lanzaErrSys01() {
        error(1, 0, null, null, null, "ERR_SYS_01");
    }

    @Test
    void camino3_sinFiltrosNiOrden_devuelveElHistorialDescendente() {
        historial(null, null, true, 11);
        assertThat(service.asistencias(USUARIO, 1, 20, null, null, null).meta().totalItems()).isEqualTo(11);
    }

    @Test
    void camino4_soloFechaDesde_noValidaElRango() {
        historial(DESDE, null, true, 8);
        assertThat(service.asistencias(USUARIO, 1, 20, DESDE, null, null).meta().totalItems()).isEqualTo(8);
    }

    @Test
    void camino5_desdePosteriorAHasta_lanzaErrMbe02() {
        error(1, 20, HASTA, DESDE, null, "ERR_MBE_02");
        verify(consulta, never()).buscarBeca(any());
    }

    @Test
    void camino6_rangoValido_devuelveSoloLasAsistenciasDelRango() {
        historial(DESDE, HASTA, true, 6);
        assertThat(service.asistencias(USUARIO, 1, 20, DESDE, HASTA, null).meta().totalItems()).isEqualTo(6);
    }

    @Test
    void camino7_ordenEnBlanco_usaElOrdenDescendentePorDefecto() {
        historial(null, null, true, 11);
        service.asistencias(USUARIO, 1, 20, null, null, "   ");
        verify(consulta).listarAsistencias(eq(BECA_ID), any(), any(), eq(true), eq(20), eq(0L));
    }

    @Test
    void camino8_ordenMenosFecha_esDescendente() {
        historial(null, null, true, 11);
        service.asistencias(USUARIO, 1, 20, null, null, "-fecha");
        verify(consulta).listarAsistencias(eq(BECA_ID), any(), any(), eq(true), eq(20), eq(0L));
    }

    @Test
    void camino9_ordenFecha_esAscendente() {
        historial(null, null, false, 11);
        service.asistencias(USUARIO, 1, 20, null, null, "fecha");
        verify(consulta).listarAsistencias(eq(BECA_ID), any(), any(), eq(false), eq(20), eq(0L));
    }

    @Test
    void camino10_ordenPorCampoNoPermitido_lanzaErrMbe03() {
        error(1, 20, null, null, "hora", "ERR_MBE_03");
        verify(consulta, never()).buscarBeca(any());
    }

    @Test
    void camino11_postulanteSinBeca_lanzaErrMbe01() {
        when(consulta.buscarBeca(USUARIO)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.asistencias(USUARIO, 1, 20, null, null, null))
                .isInstanceOf(NotFoundException.class).extracting("errorCode").isEqualTo("ERR_MBE_01");
    }
}
