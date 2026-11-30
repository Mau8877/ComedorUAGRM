package com.comedoruagrm.backend.features.becas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.comedoruagrm.backend.common.exception.ConflictException;
import com.comedoruagrm.backend.common.exception.NotFoundException;
import com.comedoruagrm.backend.features.becas.exception.BecaErrorCodes;
import com.comedoruagrm.backend.features.becas.model.Beca;
import com.comedoruagrm.backend.features.becas.model.MovimientoBeca;
import com.comedoruagrm.backend.features.becas.repository.BecaRepository;
import com.comedoruagrm.backend.features.becas.repository.MovimientoBecaRepository;
import com.comedoruagrm.backend.features.becas.repository.PadronConsultaRepository;
import com.comedoruagrm.backend.features.becas.repository.PadronConsultaRepository.CabeceraBeca;
import com.comedoruagrm.backend.features.becas.repository.PadronConsultaRepository.Candidato;
import com.comedoruagrm.backend.features.becas.repository.PadronConsultaRepository.FilaBeca;
import com.comedoruagrm.backend.features.usuarios.model.Usuario;
import com.comedoruagrm.backend.features.usuarios.service.UsuarioService;

/**
 * Prueba de caja blanca (camino basico) de {@link BecaEstadoService#reemplazar} (CU23). Un test por camino
 * independiente del grafo de flujo documentado en el cap. 9: V(G) = 7.
 */
@ExtendWith(MockitoExtension.class)
class BecaEstadoServiceCajaBlancaTest {

    private static final UUID ACTOR = UUID.randomUUID();
    private static final UUID BECA = UUID.randomUUID();
    private static final UUID MARIO = UUID.randomUUID();

    @Mock
    private PadronConsultaRepository consulta;
    @Mock
    private BecaRepository becaRepository;
    @Mock
    private MovimientoBecaRepository movimientoRepository;
    @Mock
    private UsuarioService usuarioService;

    private BecaEstadoService service;

    @BeforeEach
    void preparar() {
        Clock reloj = Clock.fixed(Instant.parse("2026-11-30T15:00:00Z"), ZoneOffset.UTC);
        service = new BecaEstadoService(consulta, becaRepository, movimientoRepository, usuarioService, reloj);
        Usuario actor = mock(Usuario.class);
        lenient().when(actor.getId()).thenReturn(7L);
        lenient().when(actor.getCodigo()).thenReturn(ACTOR);
        lenient().when(usuarioService.obtenerPorCodigo(ACTOR)).thenReturn(actor);
    }

    private static CabeceraBeca cabecera(String estado) {
        return new CabeceraBeca(10L, BECA, 3L, estado);
    }

    private void previaYBloqueada(String estado) {
        when(consulta.cabeceraBeca(BECA)).thenReturn(Optional.of(cabecera(estado)));
        when(consulta.bloquearBeca(BECA)).thenReturn(Optional.of(cabecera(estado)));
    }

    private void candidatoMario() {
        when(consulta.siguienteDisponible(3L)).thenReturn(Optional.of(new Candidato(40L, MARIO, "Mario",
                "Cuéllar Soliz", "P0000004", "Ingeniería Electromecánica", 6, new BigDecimal("80.00"))));
    }

    @Test
    void camino1_becaInexistente_lanzaErrBec01() {
        when(consulta.cabeceraBeca(BECA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reemplazar(ACTOR, BECA, MARIO)).isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(BecaErrorCodes.ERR_BEC_01);
        verify(consulta, never()).bloquearConvocatoria(anyLong());
    }

    @Test
    void camino2_becaDesaparecidaAlBloquear_lanzaErrBec01() {
        when(consulta.cabeceraBeca(BECA)).thenReturn(Optional.of(cabecera("BAJA")));
        when(consulta.bloquearBeca(BECA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reemplazar(ACTOR, BECA, MARIO)).isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(BecaErrorCodes.ERR_BEC_01);
        verify(consulta).bloquearConvocatoria(3L);
    }

    @Test
    void camino3_becaNoDadaDeBaja_lanzaErrBec06() {
        previaYBloqueada("VIGENTE");

        assertThatThrownBy(() -> service.reemplazar(ACTOR, BECA, MARIO)).isInstanceOf(ConflictException.class)
                .extracting("errorCode").isEqualTo(BecaErrorCodes.ERR_BEC_06);
        verify(consulta, never()).siguienteDisponible(anyLong());
    }

    @Test
    void camino4_becaYaReemplazada_lanzaErrBec09() {
        previaYBloqueada("BAJA");
        when(consulta.yaReemplazada(10L)).thenReturn(true);

        assertThatThrownBy(() -> service.reemplazar(ACTOR, BECA, MARIO)).isInstanceOf(ConflictException.class)
                .extracting("errorCode").isEqualTo(BecaErrorCodes.ERR_BEC_09);
        verify(consulta, never()).siguienteDisponible(anyLong());
    }

    @Test
    void camino5_sinPostulanteDisponible_lanzaErrBec07() {
        previaYBloqueada("BAJA");
        when(consulta.yaReemplazada(10L)).thenReturn(false);
        when(consulta.siguienteDisponible(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reemplazar(ACTOR, BECA, MARIO)).isInstanceOf(ConflictException.class)
                .extracting("errorCode").isEqualTo(BecaErrorCodes.ERR_BEC_07);
        verify(becaRepository, never()).saveAndFlush(any());
    }

    @Test
    void camino6_candidatoDistintoAlConfirmado_lanzaErrBec08() {
        previaYBloqueada("BAJA");
        when(consulta.yaReemplazada(10L)).thenReturn(false);
        candidatoMario();

        assertThatThrownBy(() -> service.reemplazar(ACTOR, BECA, UUID.randomUUID()))
                .isInstanceOf(ConflictException.class).extracting("errorCode")
                .isEqualTo(BecaErrorCodes.ERR_BEC_08);
        verify(becaRepository, never()).saveAndFlush(any());
        verify(movimientoRepository, never()).saveAndFlush(any());
    }

    @Test
    void camino7_candidatoConfirmado_creaLaBecaVigenteYElMovimientoDeReemplazo() {
        previaYBloqueada("BAJA");
        when(consulta.yaReemplazada(10L)).thenReturn(false);
        candidatoMario();
        when(becaRepository.saveAndFlush(any(Beca.class))).thenAnswer(i -> {
            Beca b = i.getArgument(0);
            ReflectionTestUtils.setField(b, "id", 11L);
            ReflectionTestUtils.setField(b, "codigo", UUID.randomUUID());
            return b;
        });
        when(movimientoRepository.saveAndFlush(any(MovimientoBeca.class))).thenAnswer(i -> {
            MovimientoBeca m = i.getArgument(0);
            ReflectionTestUtils.setField(m, "codigo", UUID.randomUUID());
            return m;
        });
        when(consulta.fila(10L)).thenReturn(Optional.of(fila(BECA, "BAJA")));
        when(consulta.fila(11L)).thenReturn(Optional.of(fila(UUID.randomUUID(), "VIGENTE")));

        var resultado = service.reemplazar(ACTOR, BECA, MARIO);

        assertThat(resultado.datos().becaReemplazante().estado()).isEqualTo("VIGENTE");
        assertThat(resultado.datos().becaLiberada().estado()).isEqualTo("BAJA");
        verify(movimientoRepository).saveAndFlush(any(MovimientoBeca.class));
    }

    private static FilaBeca fila(UUID codigo, String estado) {
        return new FilaBeca(codigo, UUID.randomUUID(), "Mario", "Cuéllar Soliz", "P0000004",
                "Ingeniería Electromecánica", estado, LocalDate.of(2026, 11, 30), null);
    }
}
