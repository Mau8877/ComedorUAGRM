package com.comedoruagrm.backend.features.asistencias.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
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
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import com.comedoruagrm.backend.common.exception.ConflictException;
import com.comedoruagrm.backend.common.exception.NotFoundException;
import com.comedoruagrm.backend.features.asistencias.dto.AsistenciaResponse;
import com.comedoruagrm.backend.features.asistencias.model.Asistencia;
import com.comedoruagrm.backend.features.asistencias.repository.AsistenciaRepository;
import com.comedoruagrm.backend.features.asistencias.repository.AsistenciasConsultaRepository;
import com.comedoruagrm.backend.features.asistencias.repository.AsistenciasConsultaRepository.CabeceraBeca;
import com.comedoruagrm.backend.features.usuarios.model.Usuario;
import com.comedoruagrm.backend.features.usuarios.service.UsuarioService;

/**
 * Prueba de caja blanca (camino basico) de {@link AsistenciaService#registrar} (CU10). Un test por camino
 * independiente del grafo de flujo documentado en el cap. 9: V(G) = 4. Beca de Carla Peña Suárez (E08).
 */
@ExtendWith(MockitoExtension.class)
class AsistenciaServiceCajaBlancaTest {

    // 30/11/2026 19:34 UTC son las 15:34 en La Paz.
    private static final Instant AHORA = Instant.parse("2026-11-30T19:34:44Z");
    private static final LocalDate HOY = LocalDate.of(2026, 11, 30);
    private static final UUID ACTOR = UUID.randomUUID();
    private static final UUID BECA = UUID.randomUUID();
    private static final long BECA_ID = 50L;

    @Mock
    private AsistenciasConsultaRepository consulta;
    @Mock
    private AsistenciaRepository asistenciaRepository;
    @Mock
    private UsuarioService usuarioService;

    private AsistenciaService service;

    @BeforeEach
    void preparar() {
        service = new AsistenciaService(consulta, asistenciaRepository, usuarioService,
                Clock.fixed(AHORA, ZoneOffset.UTC));
        Usuario personal = new Usuario(null, "0000009", "personal.comedor@prueba.local", "hash", "Personal",
                "Comedor Prueba");
        ReflectionTestUtils.setField(personal, "id", 9L);
        ReflectionTestUtils.setField(personal, "codigo", ACTOR);
        lenient().when(usuarioService.obtenerPorCodigo(ACTOR)).thenReturn(personal);
    }

    private void beca(String estado) {
        when(consulta.cabeceraBeca(BECA)).thenReturn(Optional.of(new CabeceraBeca(BECA_ID, BECA, estado)));
    }

    private void asistenciaDeHoy(int insertadas) {
        when(asistenciaRepository.insertarSiNoExiste(BECA_ID, 9L, HOY, AHORA)).thenReturn(insertadas);
        Asistencia a = BeanUtils.instantiateClass(Asistencia.class);
        ReflectionTestUtils.setField(a, "codigo", UUID.randomUUID());
        ReflectionTestUtils.setField(a, "horaRegistro", AHORA);
        when(asistenciaRepository.findByBecaIdAndFecha(BECA_ID, HOY)).thenReturn(Optional.of(a));
    }

    @Test
    void camino1_becaInexistente_lanzaErrAsi03() {
        when(consulta.cabeceraBeca(BECA)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.registrar(ACTOR, BECA)).isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo("ERR_ASI_03");
    }

    @Test
    void camino2_becaSuspendida_lanzaErrAsi02SinRegistrar() {
        beca("SUSPENDIDA");
        assertThatThrownBy(() -> service.registrar(ACTOR, BECA)).isInstanceOf(ConflictException.class)
                .extracting("errorCode").isEqualTo("ERR_ASI_02");
        verify(asistenciaRepository, never()).insertarSiNoExiste(anyLong(), anyLong(), any(), any());
    }

    @Test
    void camino3_primerRegistroDelDia_creaLaAsistencia() {
        beca("VIGENTE");
        asistenciaDeHoy(1);

        AsistenciaResponse r = service.registrar(ACTOR, BECA);

        assertThat(r.yaRegistrada()).isFalse();
        assertThat(r.fecha()).isEqualTo(HOY);
        assertThat(r.horaRegistro()).isEqualTo(AHORA);
    }

    @Test
    void camino4_segundoRegistroDelDia_devuelveElExistenteSinDuplicar() {
        beca("VIGENTE");
        asistenciaDeHoy(0);

        AsistenciaResponse r = service.registrar(ACTOR, BECA);

        assertThat(r.yaRegistrada()).isTrue();
        assertThat(r.horaRegistro()).isEqualTo(AHORA);
    }
}
