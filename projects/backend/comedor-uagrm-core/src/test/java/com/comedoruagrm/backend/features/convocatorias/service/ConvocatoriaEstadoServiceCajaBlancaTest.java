package com.comedoruagrm.backend.features.convocatorias.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.comedoruagrm.backend.common.auditoria.ResultadoAuditado;
import com.comedoruagrm.backend.common.exception.BusinessException;
import com.comedoruagrm.backend.features.convocatorias.ConvocatoriaPruebas;
import com.comedoruagrm.backend.features.convocatorias.dto.ConvocatoriaResponse;
import com.comedoruagrm.backend.features.convocatorias.enums.EstadoConvocatoria;
import com.comedoruagrm.backend.features.convocatorias.exception.ConvocatoriaErrorCodes;
import com.comedoruagrm.backend.features.convocatorias.mapper.ConvocatoriaMapper;
import com.comedoruagrm.backend.features.convocatorias.model.Convocatoria;
import com.comedoruagrm.backend.features.convocatorias.model.GestionAcademica;
import com.comedoruagrm.backend.features.convocatorias.repository.ConvocatoriaRepository;
import com.comedoruagrm.backend.features.usuarios.model.Usuario;
import com.comedoruagrm.backend.features.usuarios.repository.UsuarioRepository;

/**
 * Pruebas de caja blanca de CU-13 (capitulo 9, 9.3.2): un test por camino basico de
 * `ConvocatoriaEstadoService.abrir`. Decisiones: (2) la convocatoria no esta en BORRADOR, (4) hay otra
 * ABIERTA en la gestion y (7) el guardado choca con el indice unico parcial. V(G) = 4; los cuatro caminos
 * son factibles.
 */
class ConvocatoriaEstadoServiceCajaBlancaTest {

    private final ConvocatoriaRepository convocatoriaRepository = mock(ConvocatoriaRepository.class);
    private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    private final ConvocatoriaMapper mapper = mock(ConvocatoriaMapper.class);
    private final ConvocatoriaEstadoService service =
            new ConvocatoriaEstadoService(convocatoriaRepository, usuarioRepository, mapper);

    private final UUID adminCodigo = UUID.randomUUID();
    private final Usuario admin = mock(Usuario.class);
    private final GestionAcademica gestion = ConvocatoriaPruebas.gestion(1L, "2026-II");

    @BeforeEach
    void preparar() {
        when(admin.getId()).thenReturn(7L);
        when(admin.getCodigo()).thenReturn(adminCodigo);
        when(usuarioRepository.findByCodigo(adminCodigo)).thenReturn(Optional.of(admin));
        when(mapper.detalle(any())).thenAnswer(inv -> ConvocatoriaPruebas.detalle(inv.getArgument(0)));
    }

    private Convocatoria existente(EstadoConvocatoria estado) {
        Convocatoria convocatoria = ConvocatoriaPruebas.convocatoria(5L, gestion, estado);
        when(convocatoriaRepository.findByCodigo(convocatoria.getCodigo())).thenReturn(Optional.of(convocatoria));
        return convocatoria;
    }

    private void otraAbierta(boolean hay) {
        when(convocatoriaRepository.existsByGestionIdAndEstadoAndIdNot(1L, EstadoConvocatoria.ABIERTA, 5L))
                .thenReturn(hay);
    }

    private void esperarError(Runnable accion, String codigo) {
        assertThatThrownBy(accion::run).isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(codigo));
    }

    /** C1: 1, 2, 3, F. La convocatoria ya esta ABIERTA (no en BORRADOR). */
    @Test
    void c1_noEstaEnBorrador_rechazaConErrCv08() {
        Convocatoria convocatoria = existente(EstadoConvocatoria.ABIERTA);

        esperarError(() -> service.abrir(adminCodigo, convocatoria.getCodigo()), ConvocatoriaErrorCodes.ERR_CV_08);
        verify(convocatoriaRepository, never()).saveAndFlush(any());
    }

    /** C2: 1, 2, 4, 5, F. Hay otra convocatoria ABIERTA en la misma gestion. */
    @Test
    void c2_otraAbiertaEnLaGestion_rechazaConErrCv07() {
        Convocatoria convocatoria = existente(EstadoConvocatoria.BORRADOR);
        otraAbierta(true);

        esperarError(() -> service.abrir(adminCodigo, convocatoria.getCodigo()), ConvocatoriaErrorCodes.ERR_CV_07);
        verify(convocatoriaRepository, never()).saveAndFlush(any());
    }

    /** C3: 1, 2, 4, 6, 7, 8, F. Dos aperturas simultaneas chocan con el indice unico parcial. */
    @Test
    void c3_choqueConElIndiceUnico_seTraduceAErrCv07() {
        Convocatoria convocatoria = existente(EstadoConvocatoria.BORRADOR);
        otraAbierta(false);
        when(convocatoriaRepository.saveAndFlush(any(Convocatoria.class))).thenThrow(
                new DataIntegrityViolationException("duplicada", new RuntimeException(
                        "duplicate key value violates unique constraint \"uq_convocatoria_abierta_por_gestion\"")));

        esperarError(() -> service.abrir(adminCodigo, convocatoria.getCodigo()), ConvocatoriaErrorCodes.ERR_CV_07);
    }

    /** C4: 1, 2, 4, 6, 7, 9, F. Borrador sin otra abierta: pasa a ABIERTA y se anota en la bitacora. */
    @Test
    void c4_borradorSinOtraAbierta_laAbre() {
        Convocatoria convocatoria = existente(EstadoConvocatoria.BORRADOR);
        otraAbierta(false);
        when(convocatoriaRepository.saveAndFlush(any(Convocatoria.class))).thenAnswer(inv -> inv.getArgument(0));

        ResultadoAuditado<ConvocatoriaResponse> resultado = service.abrir(adminCodigo, convocatoria.getCodigo());

        assertThat(convocatoria.getEstado()).isEqualTo(EstadoConvocatoria.ABIERTA);
        assertThat(resultado.detalle()).containsEntry("estadoAnterior", "BORRADOR")
                .containsEntry("estadoNuevo", "ABIERTA");
        assertThat(resultado.auditar()).isTrue();
    }
}
