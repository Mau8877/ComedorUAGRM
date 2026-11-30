package com.comedoruagrm.backend.features.preseleccion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import com.comedoruagrm.backend.common.exception.ConflictException;
import com.comedoruagrm.backend.common.exception.NotFoundException;
import com.comedoruagrm.backend.features.preseleccion.repository.ModeloPreseleccionConsultaRepository;
import com.comedoruagrm.backend.features.preseleccion.repository.ModeloPreseleccionConsultaRepository.ModeloFila;
import com.comedoruagrm.backend.features.preseleccion.repository.ReprocesamientoConsultaRepository;
import com.comedoruagrm.backend.features.preseleccion.repository.ReprocesamientoConsultaRepository.ConvocatoriaDatos;
import com.comedoruagrm.backend.features.preseleccion.repository.ReprocesamientoConsultaRepository.LoteFila;
import com.comedoruagrm.backend.features.usuarios.model.Usuario;
import com.comedoruagrm.backend.features.usuarios.service.UsuarioService;

/**
 * Prueba de caja blanca (camino basico) de {@link ReprocesamientoService#reprocesar} (CU26), con la ayuda
 * `convocatoria` en linea. Un test por camino independiente del grafo de flujo documentado en el cap. 9: V(G) = 7.
 * Datos de la convocatoria «[CN] Convocatoria de postulación» (3 calificadas) y la version v1.1 del modelo.
 */
@ExtendWith(MockitoExtension.class)
class ReprocesamientoServiceCajaBlancaTest {

    private static final Instant AHORA = Instant.parse("2026-11-30T12:00:00Z");
    private static final UUID ACTOR = UUID.randomUUID();
    private static final UUID CONVOCATORIA = UUID.randomUUID();
    private static final long CONV_ID = 30L;
    private static final ModeloFila V11 = new ModeloFila(12L, UUID.randomUUID(), "v1.1", null, true, AHORA);

    @Mock
    private ReprocesamientoConsultaRepository consulta;
    @Mock
    private ModeloPreseleccionConsultaRepository modelos;
    @Mock
    private UsuarioService usuarios;
    @Mock
    private ApplicationEventPublisher eventos;

    private ReprocesamientoService service;

    @BeforeEach
    void preparar() {
        service = new ReprocesamientoService(consulta, modelos, usuarios, eventos);
        Usuario admin = new Usuario(null, "0000001", "admin@dubss.com", "hash", "Administrador", "DUBSS");
        ReflectionTestUtils.setField(admin, "id", 1L);
        ReflectionTestUtils.setField(admin, "codigo", ACTOR);
        lenient().when(usuarios.obtenerPorCodigo(ACTOR)).thenReturn(admin);
        lenient().when(consulta.convocatoria(CONVOCATORIA)).thenReturn(Optional.of(
                new ConvocatoriaDatos(CONV_ID, CONVOCATORIA, "[CN] Convocatoria de postulación", "[CN] Gestión")));
    }

    /** Llega hasta el conteo de postulaciones por reprocesar. */
    private void hastaElConteo(int porReprocesar) {
        when(consulta.resultadosPublicados(CONV_ID)).thenReturn(false);
        when(modelos.vigente()).thenReturn(Optional.of(V11));
        when(consulta.loteEnCurso(CONV_ID)).thenReturn(Optional.empty());
        when(consulta.porReprocesar(CONV_ID, 12L)).thenReturn(java.util.stream.LongStream
                .rangeClosed(1, porReprocesar).boxed().toList());
    }

    private static LoteFila lote(String estado) {
        return new LoteFila(40L, UUID.randomUUID(), CONV_ID, CONVOCATORIA, 12L, "v1.1", estado, 3, 0, 0, AHORA,
                null);
    }

    private void conflicto(String codigo) {
        assertThatThrownBy(() -> service.reprocesar(ACTOR, CONVOCATORIA)).isInstanceOf(ConflictException.class)
                .extracting("errorCode").isEqualTo(codigo);
        verify(eventos, never()).publishEvent(any());
    }

    @Test
    void camino1_convocatoriaInexistente_lanzaErrCv01() {
        when(consulta.convocatoria(CONVOCATORIA)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.reprocesar(ACTOR, CONVOCATORIA)).isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo("ERR_CV_01");
    }

    @Test
    void camino2_resultadosPublicados_lanzaErrMod04() {
        when(consulta.resultadosPublicados(CONV_ID)).thenReturn(true);
        conflicto("ERR_MOD_04");
        verify(modelos, never()).vigente();
    }

    @Test
    void camino3_sinVersionVigente_lanzaErrMod02() {
        when(consulta.resultadosPublicados(CONV_ID)).thenReturn(false);
        when(modelos.vigente()).thenReturn(Optional.empty());
        conflicto("ERR_MOD_02");
    }

    @Test
    void camino4_loteEnCurso_lanzaErrMod03() {
        when(consulta.resultadosPublicados(CONV_ID)).thenReturn(false);
        when(modelos.vigente()).thenReturn(Optional.of(V11));
        when(consulta.loteEnCurso(CONV_ID)).thenReturn(Optional.of(lote("EN_PROCESO")));
        conflicto("ERR_MOD_03");
        verify(consulta, never()).porReprocesar(anyLong(), anyLong());
    }

    @Test
    void camino5_nadaPorReprocesar_lanzaErrMod06() {
        hastaElConteo(0);
        conflicto("ERR_MOD_06");
        verify(consulta, never()).crearLote(anyLong(), anyLong(), anyLong(), anyInt());
    }

    @Test
    void camino6_loteSimultaneoAlCrear_lanzaErrMod03() {
        hastaElConteo(3);
        when(consulta.crearLote(CONV_ID, 12L, 1L, 3)).thenThrow(new DataIntegrityViolationException("indice unico"));
        conflicto("ERR_MOD_03");
    }

    @Test
    void camino7_tresCalificadas_creaElLoteYPublicaElEvento() {
        hastaElConteo(3);
        when(consulta.crearLote(CONV_ID, 12L, 1L, 3)).thenReturn(lote("PENDIENTE"));

        var resultado = service.reprocesar(ACTOR, CONVOCATORIA);

        assertThat(resultado.detalle()).containsEntry("total", 3).containsEntry("modelo", "v1.1");
        verify(eventos).publishEvent(new LoteReprocesamientoCreado(40L));
        assertThat(List.of(resultado.entidadId())).containsExactly(40L);
    }
}
