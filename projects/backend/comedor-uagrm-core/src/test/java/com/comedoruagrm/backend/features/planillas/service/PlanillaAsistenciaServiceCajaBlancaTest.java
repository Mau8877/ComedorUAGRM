package com.comedoruagrm.backend.features.planillas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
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
import com.comedoruagrm.backend.common.exception.ValidationException;
import com.comedoruagrm.backend.common.storage.AlmacenamientoService;
import com.comedoruagrm.backend.features.planillas.model.PlanillaAsistencia;
import com.comedoruagrm.backend.features.planillas.repository.PlanillaAsistenciaRepository;
import com.comedoruagrm.backend.features.planillas.repository.PlanillasConsultaRepository;
import com.comedoruagrm.backend.features.planillas.repository.PlanillasConsultaRepository.Becado;
import com.comedoruagrm.backend.features.planillas.repository.PlanillasConsultaRepository.DatosConvocatoria;
import com.comedoruagrm.backend.features.planillas.service.PlanillaPdfService.DatosPlanilla;
import com.comedoruagrm.backend.features.usuarios.model.Usuario;
import com.comedoruagrm.backend.features.usuarios.service.UsuarioService;

/**
 * Prueba de caja blanca (camino basico) de {@link PlanillaAsistenciaService#generar} (CU09). Un test por camino
 * independiente del grafo de flujo documentado en el cap. 9: V(G) = 7. Gestion del escenario E08: del 01/07/2026
 * al 31/12/2026.
 */
@ExtendWith(MockitoExtension.class)
class PlanillaAsistenciaServiceCajaBlancaTest {

    private static final long CONVOCATORIA_ID = 8L;
    private static final UUID CONVOCATORIA = UUID.randomUUID();
    private static final UUID ACTOR = UUID.randomUUID();

    @Mock
    private PlanillasConsultaRepository consulta;
    @Mock
    private PlanillaAsistenciaRepository planillaRepository;
    @Mock
    private PlanillaPdfService pdfService;
    @Mock
    private AlmacenamientoService almacenamiento;
    @Mock
    private UsuarioService usuarioService;

    private PlanillaAsistenciaService service;

    @BeforeEach
    void preparar() {
        service = new PlanillaAsistenciaService(consulta, planillaRepository, pdfService, almacenamiento,
                usuarioService, Clock.fixed(Instant.parse("2026-11-30T11:00:00Z"), ZoneOffset.UTC));
        Usuario admin = new Usuario(null, "0000001", "admin@dubss.com", "hash", "Administrador", "DUBSS");
        ReflectionTestUtils.setField(admin, "id", 1L);
        ReflectionTestUtils.setField(admin, "codigo", ACTOR);
        lenient().when(usuarioService.obtenerPorCodigo(ACTOR)).thenReturn(admin);
    }

    private void convocatoriaE08() {
        when(consulta.convocatoria(CONVOCATORIA)).thenReturn(Optional.of(new DatosConvocatoria(CONVOCATORIA_ID,
                CONVOCATORIA, "[PRUEBA] E08", "[PRUEBA] Escenarios", LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 12, 31))));
    }

    private static LocalDate dia(int mes, int dia) {
        return LocalDate.of(2026, mes, dia);
    }

    private void errorDe(LocalDate desde, LocalDate hasta, Class<? extends RuntimeException> tipo, String codigo) {
        assertThatThrownBy(() -> service.generar(ACTOR, CONVOCATORIA, desde, hasta)).isInstanceOf(tipo)
                .extracting("errorCode").isEqualTo(codigo);
        verify(planillaRepository, never()).saveAndFlush(any());
    }

    @Test
    void camino1_convocatoriaInexistente_lanzaErrPri01() {
        when(consulta.convocatoria(CONVOCATORIA)).thenReturn(Optional.empty());
        errorDe(dia(11, 1), dia(11, 30), NotFoundException.class, "ERR_PRI_01");
    }

    @Test
    void camino2_fechaFinalAnterior_lanzaErrPla01() {
        convocatoriaE08();
        errorDe(dia(11, 20), dia(11, 10), ValidationException.class, "ERR_PLA_01");
    }

    @Test
    void camino3_inicioAntesDeLaGestion_lanzaErrPla02() {
        convocatoriaE08();
        errorDe(dia(6, 20), dia(7, 10), ValidationException.class, "ERR_PLA_02");
    }

    @Test
    void camino4_finDespuesDeLaGestion_lanzaErrPla02() {
        convocatoriaE08();
        errorDe(dia(12, 20), LocalDate.of(2027, 1, 10), ValidationException.class, "ERR_PLA_02");
    }

    @Test
    void camino5_periodoDeMasDe31Dias_lanzaErrPla03() {
        convocatoriaE08();
        errorDe(dia(10, 1), dia(11, 30), ValidationException.class, "ERR_PLA_03");
        verify(consulta, never()).becadosVigentes(anyLong());
    }

    @Test
    void camino6_sinBecasVigentes_lanzaErrPla04() {
        convocatoriaE08();
        when(consulta.becadosVigentes(CONVOCATORIA_ID)).thenReturn(List.of());
        errorDe(dia(11, 1), dia(11, 30), ConflictException.class, "ERR_PLA_04");
        verify(pdfService, never()).generar(any());
    }

    @Test
    void camino7_periodoValidoConBecados_generaLaPlanilla() {
        convocatoriaE08();
        when(consulta.becadosVigentes(CONVOCATORIA_ID)).thenReturn(List.of(
                new Becado("Elena", "Suárez Molina", "P0000001", "Ingeniería Electrónica"),
                new Becado("Ana", "Zambrana Heredia", "P0000002", "Economía"),
                new Becado("Becado", "Vigente Prueba", "E-BECADO-01", "Odontología"),
                new Becado("Mario", "Cuéllar Soliz", "P0000004", "Ingeniería Electromecánica")));
        when(pdfService.generar(any(DatosPlanilla.class))).thenReturn(new byte[] {'%', 'P', 'D', 'F'});
        when(planillaRepository.saveAndFlush(any(PlanillaAsistencia.class))).thenAnswer(i -> {
            PlanillaAsistencia p = i.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 60L);
            ReflectionTestUtils.setField(p, "codigo", UUID.randomUUID());
            return p;
        });

        var resultado = service.generar(ACTOR, CONVOCATORIA, dia(11, 1), dia(11, 30));

        assertThat(resultado.datos().totalBecados()).isEqualTo(4);
        verify(almacenamiento).subir(any(), any(), any());
    }
}
