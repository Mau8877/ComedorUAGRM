package com.comedoruagrm.backend.features.postulaciones.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.comedoruagrm.backend.common.exception.BusinessException;
import com.comedoruagrm.backend.features.postulaciones.exception.ValidacionPostulacionErrorCodes;
import com.comedoruagrm.backend.features.postulaciones.repository.ValidacionPostulacionConsultaRepository;
import com.comedoruagrm.backend.features.postulaciones.repository.ValidacionPostulacionConsultaRepository.DatosConvocatoria;
import com.comedoruagrm.backend.features.postulaciones.repository.ValidacionPostulacionConsultaRepository.DatosPostulante;
import com.comedoruagrm.backend.features.postulaciones.repository.ValidacionPostulacionConsultaRepository.PostulacionExistente;

/**
 * Pruebas de caja blanca de CU-18 (capitulo 9, 9.3.2): un test por camino basico de
 * `ValidacionPostulacionService.verificarSinDuplicados`, invocado por `validar` (postulante activo y
 * convocatoria abierta). Decisiones: (2) quedan postulaciones de la gestion por revisar, (3) es un borrador,
 * (4) esta devuelta y (5) es de la misma convocatoria. V(G) = 5; los cinco caminos son factibles.
 */
class ValidacionPostulacionServiceCajaBlancaTest {

    private static final Instant AHORA = Instant.parse("2026-11-30T15:00:00Z");

    private final ValidacionPostulacionConsultaRepository consulta = mock(ValidacionPostulacionConsultaRepository.class);
    private final ValidacionPostulacionService service = new ValidacionPostulacionService(consulta,
            Clock.fixed(AHORA, ZoneOffset.UTC));

    private final UUID usuario = UUID.randomUUID();
    private final UUID convocatoriaCodigo = UUID.randomUUID();
    private final DatosConvocatoria abierta = new DatosConvocatoria(5L, 2L, "2026-II", "ABIERTA",
            AHORA.minusSeconds(86400), AHORA.plusSeconds(86400));

    private void existentes(PostulacionExistente... postulaciones) {
        when(consulta.convocatoria(convocatoriaCodigo)).thenReturn(Optional.of(abierta));
        when(consulta.postulanteDe(usuario)).thenReturn(Optional.of(new DatosPostulante(8L, true)));
        when(consulta.postulacionesEnLaGestion(8L, 2L)).thenReturn(List.of(postulaciones));
    }

    private static PostulacionExistente p(long convocatoriaId, String estado, UUID codigo) {
        return new PostulacionExistente(1L, codigo, convocatoriaId, estado, Instant.parse("2026-11-20T14:00:00Z"));
    }

    private void esperarDuplicada() {
        assertThatThrownBy(() -> service.validar(usuario, convocatoriaCodigo)).isInstanceOfSatisfying(
                BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(ValidacionPostulacionErrorCodes.ERR_VAL_01));
    }

    /** C1: 1, 2, 8, F. Sin postulaciones en la gestion: envio nuevo (sin postulacion a reenviar). */
    @Test
    void c1_sinPostulacionesEnLaGestion_esEnvioNuevo() {
        existentes();

        assertThat(service.validar(usuario, convocatoriaCodigo).postulacionAReenviar()).isNull();
    }

    /** C2: 1, 2, 3, 2, 8, F. Solo un borrador: no es duplicado. */
    @Test
    void c2_soloUnBorrador_noEsDuplicado() {
        existentes(p(5L, "borrador", UUID.randomUUID()));

        assertThat(service.validar(usuario, convocatoriaCodigo).postulacionAReenviar()).isNull();
    }

    /** C3: 1, 2, 3, 4, 7, F. Una postulacion calificada en la gestion: duplicada. */
    @Test
    void c3_postulacionVigente_esDuplicada() {
        existentes(p(5L, "calificada", UUID.randomUUID()));

        esperarDuplicada();
    }

    /** C4: 1, 2, 3, 4, 5, 7, F. Devuelta pero de otra convocatoria de la gestion: duplicada. */
    @Test
    void c4_devueltaDeOtraConvocatoria_esDuplicada() {
        existentes(p(4L, "devuelta", UUID.randomUUID()));

        esperarDuplicada();
    }

    /** C5: 1, 2, 3, 4, 5, 6, 2, 8, F. Devuelta de la misma convocatoria: es el reenvio. */
    @Test
    void c5_devueltaDeLaMismaConvocatoria_esElReenvio() {
        UUID devuelta = UUID.randomUUID();
        existentes(p(5L, "devuelta", devuelta));

        assertThat(service.validar(usuario, convocatoriaCodigo).postulacionAReenviar()).isEqualTo(devuelta);
    }
}
