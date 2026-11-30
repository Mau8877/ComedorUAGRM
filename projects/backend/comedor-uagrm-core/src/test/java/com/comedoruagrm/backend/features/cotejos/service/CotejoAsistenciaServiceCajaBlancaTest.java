package com.comedoruagrm.backend.features.cotejos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

import com.comedoruagrm.backend.common.exception.NotFoundException;
import com.comedoruagrm.backend.common.exception.ValidationException;
import com.comedoruagrm.backend.features.cotejos.dto.CotejoResponse;
import com.comedoruagrm.backend.features.cotejos.dto.RegistrarCotejoRequest;
import com.comedoruagrm.backend.features.cotejos.enums.ResultadoCotejo;
import com.comedoruagrm.backend.features.cotejos.model.CotejoAsistencia;
import com.comedoruagrm.backend.features.cotejos.repository.CotejoAsistenciaRepository;
import com.comedoruagrm.backend.features.cotejos.repository.CotejosConsultaRepository;
import com.comedoruagrm.backend.features.cotejos.repository.CotejosConsultaRepository.DatosPlanilla;
import com.comedoruagrm.backend.features.usuarios.model.Usuario;
import com.comedoruagrm.backend.features.usuarios.service.UsuarioService;

/**
 * Prueba de caja blanca (camino basico) de {@link CotejoAsistenciaService#registrar} (CU11), con las ayudas
 * `limpiar` y `validar` en linea. Un test por camino independiente del grafo de flujo documentado en el cap. 9:
 * V(G) = 9. Planilla de octubre de 2026 del escenario E08, con 60 registros digitales.
 */
@ExtendWith(MockitoExtension.class)
class CotejoAsistenciaServiceCajaBlancaTest {

    private static final Instant AHORA = Instant.parse("2026-11-30T11:30:00Z");
    private static final UUID ACTOR = UUID.randomUUID();
    private static final UUID PLANILLA = UUID.randomUUID();
    private static final ResultadoCotejo CONFORME = ResultadoCotejo.CONFORME;
    private static final ResultadoCotejo CON_DISCREPANCIAS = ResultadoCotejo.CON_DISCREPANCIAS;

    @Mock
    private CotejosConsultaRepository consulta;
    @Mock
    private CotejoAsistenciaRepository cotejoRepository;
    @Mock
    private UsuarioService usuarioService;

    private CotejoAsistenciaService service;

    @BeforeEach
    void preparar() {
        service = new CotejoAsistenciaService(consulta, cotejoRepository, usuarioService,
                Clock.fixed(AHORA, ZoneOffset.UTC));
        Usuario admin = new Usuario(null, "0000001", "admin@dubss.com", "hash", "Administrador", "DUBSS");
        ReflectionTestUtils.setField(admin, "id", 1L);
        ReflectionTestUtils.setField(admin, "codigo", ACTOR);
        lenient().when(usuarioService.obtenerPorCodigo(ACTOR)).thenReturn(admin);
        lenient().when(consulta.planilla(PLANILLA)).thenReturn(Optional.of(new DatosPlanilla(9L, PLANILLA,
                UUID.randomUUID(), "[PRUEBA] E08", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), 4,
                AHORA)));
        lenient().when(cotejoRepository.saveAndFlush(any(CotejoAsistencia.class))).thenAnswer(i -> {
            CotejoAsistencia c = i.getArgument(0);
            ReflectionTestUtils.setField(c, "id", 70L);
            ReflectionTestUtils.setField(c, "codigo", UUID.randomUUID());
            ReflectionTestUtils.setField(c, "creadoEn", AHORA);
            return c;
        });
    }

    private static RegistrarCotejoRequest cotejo(int total, int coincidencias, int discrepancias,
            ResultadoCotejo resultado, String observaciones) {
        return new RegistrarCotejoRequest(total, coincidencias, discrepancias, resultado, observaciones);
    }

    private CotejoResponse registrar(RegistrarCotejoRequest r) {
        return service.registrar(ACTOR, PLANILLA, r).datos();
    }

    private void error(RegistrarCotejoRequest r, String codigo, String mensaje) {
        assertThatThrownBy(() -> registrar(r)).isInstanceOf(ValidationException.class)
                .hasMessageContaining(mensaje).extracting("errorCode").isEqualTo(codigo);
        verify(cotejoRepository, never()).saveAndFlush(any());
    }

    @Test
    void camino1_planillaInexistente_lanzaErrCot01() {
        when(consulta.planilla(PLANILLA)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> registrar(cotejo(60, 60, 0, CONFORME, null)))
                .isInstanceOf(NotFoundException.class).extracting("errorCode").isEqualTo("ERR_COT_01");
    }

    @Test
    void camino2_sinObservacionesYSumaDistintaDelTotal_lanzaErrCot02() {
        error(cotejo(60, 55, 3, CON_DISCREPANCIAS, null), "ERR_COT_02", "deben sumar el total");
    }

    @Test
    void camino3_observacionesEnBlancoYConforme_guardaSinObservaciones() {
        CotejoResponse r = registrar(cotejo(60, 60, 0, CONFORME, "   "));
        assertThat(r.observaciones()).isNull();
        assertThat(r.resultado()).isEqualTo(CONFORME);
    }

    @Test
    void camino4_observacionesConTextoYConforme_guardaLasObservacionesRecortadas() {
        assertThat(registrar(cotejo(60, 60, 0, CONFORME, "  Sin novedades  ")).observaciones())
                .isEqualTo("Sin novedades");
    }

    @Test
    void camino5_hayDiscrepanciasPeroResultadoConforme_lanzaErrCot03() {
        error(cotejo(60, 58, 2, CONFORME, "Faltan dos firmas"), "ERR_COT_03", "no puede ser «conforme»");
    }

    @Test
    void camino6_sinDiscrepanciasPeroResultadoConDiscrepancias_lanzaErrCot03() {
        error(cotejo(60, 60, 0, CON_DISCREPANCIAS, "Revisado"), "ERR_COT_03", "no puede ser «con discrepancias»");
    }

    @Test
    void camino7_conDiscrepanciasYObservacionesEnBlanco_lanzaErrCot04() {
        error(cotejo(60, 57, 3, CON_DISCREPANCIAS, "  "), "ERR_COT_04", "exige observaciones");
    }

    @Test
    void camino8_conDiscrepanciasYObservaciones_registraElCotejo() {
        CotejoResponse r = registrar(cotejo(60, 58, 2, CON_DISCREPANCIAS,
                "Dos firmas de la planilla física no coinciden con el registro digital"));
        assertThat(r.discrepancias()).isEqualTo(2);
        assertThat(r.resultado()).isEqualTo(CON_DISCREPANCIAS);
    }

    @Test
    void camino9_sinObservacionesYConforme_registraElCotejo() {
        CotejoResponse r = registrar(cotejo(60, 60, 0, CONFORME, null));
        assertThat(r.observaciones()).isNull();
        assertThat(r.totalRegistros()).isEqualTo(60);
    }
}
