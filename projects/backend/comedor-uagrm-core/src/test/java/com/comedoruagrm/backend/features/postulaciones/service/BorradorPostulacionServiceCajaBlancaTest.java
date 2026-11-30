package com.comedoruagrm.backend.features.postulaciones.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.comedoruagrm.backend.common.exception.BusinessException;
import com.comedoruagrm.backend.features.postulaciones.dto.BorradorGuardadoResponse;
import com.comedoruagrm.backend.features.postulaciones.dto.GuardarBorradorRequest;
import com.comedoruagrm.backend.features.postulaciones.exception.EnvioPostulacionErrorCodes;
import com.comedoruagrm.backend.features.postulaciones.repository.DocumentosPostulacionConsultaRepository;
import com.comedoruagrm.backend.features.postulaciones.repository.EnvioPostulacionConsultaRepository;
import com.comedoruagrm.backend.features.postulaciones.repository.EnvioPostulacionConsultaRepository.CabeceraEnvio;

/**
 * Pruebas de caja blanca de CU-17 (capitulo 9, 9.3.2): un test por camino basico de
 * `BorradorPostulacionService.guardar`. Decisiones: (2) no es borrador, (3) no es devuelta, (5) la peticion
 * viene vacia y (8) hay datos invalidos. V(G) = 5; los cinco caminos son factibles.
 */
class BorradorPostulacionServiceCajaBlancaTest {

    private static final Instant AHORA = Instant.parse("2026-11-30T15:00:00Z");

    private final EnvioPostulacionConsultaRepository consulta = mock(EnvioPostulacionConsultaRepository.class);
    private final DocumentosPostulacionConsultaRepository documentos =
            mock(DocumentosPostulacionConsultaRepository.class);
    private final ValidacionPostulacionService validacion = mock(ValidacionPostulacionService.class);
    private final BorradorPostulacionService service = new BorradorPostulacionService(consulta, documentos,
            validacion, Clock.fixed(AHORA, ZoneOffset.UTC));

    private final UUID usuario = UUID.randomUUID();
    private final UUID postulacionCodigo = UUID.randomUUID();
    private final UUID convocatoriaCodigo = UUID.randomUUID();

    private void estado(String estado) {
        when(consulta.cabecera(postulacionCodigo, usuario)).thenReturn(Optional.of(new CabeceraEnvio(40L,
                postulacionCodigo, estado, 0, null, 5L, convocatoriaCodigo, "Convocatoria 2026-II", "2026-II")));
        when(consulta.estadoActual(40L)).thenReturn(Optional.of(estado));
        when(consulta.guardadoEn(40L)).thenReturn(Optional.of(AHORA));
    }

    private static GuardarBorradorRequest parcial() {
        return new GuardarBorradorRequest(new BigDecimal("1800"), 4, null, null, null, null);
    }

    /** C1: 1, 2, 3, 4, F. Ya enviada (pendiente): no se puede editar. */
    @Test
    void c1_yaEnviada_rechazaConErrEnv03() {
        estado("pendiente");

        assertThatThrownBy(() -> service.guardar(usuario, postulacionCodigo, parcial()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(EnvioPostulacionErrorCodes.ERR_ENV_03));
        verify(consulta, never()).guardarRespuesta(anyLong(), any());
    }

    /** C2: 1, 2, 5, 6, 8, 10, F. Borrador con la peticion vacia: guarda todo en blanco. */
    @Test
    void c2_borradorConPeticionVacia_guardaEnBlanco() {
        estado("borrador");

        BorradorGuardadoResponse r = service.guardar(usuario, postulacionCodigo, null);

        assertThat(r.guardadoEn()).isEqualTo(AHORA);
        verify(consulta).guardarRespuesta(eq(40L), any());
    }

    /** C3: 1, 2, 5, 7, 8, 9, F. Borrador con un valor fuera de rango: no guarda nada. */
    @Test
    void c3_valorInvalido_rechazaConErrEnv05() {
        estado("borrador");

        assertThatThrownBy(() -> service.guardar(usuario, postulacionCodigo, new GuardarBorradorRequest(
                new BigDecimal("1800"), 4, null, null, null, new BigDecimal("105"))))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(EnvioPostulacionErrorCodes.ERR_ENV_05));
        verify(consulta, never()).guardarRespuesta(anyLong(), any());
    }

    /** C4: 1, 2, 5, 7, 8, 10, F. Borrador con datos parciales validos: guarda y devuelve la hora. */
    @Test
    void c4_borradorConDatosParciales_guarda() {
        estado("borrador");

        BorradorGuardadoResponse r = service.guardar(usuario, postulacionCodigo, parcial());

        assertThat(r.guardadoEn()).isEqualTo(AHORA);
        verify(consulta).guardarRespuesta(eq(40L), any());
    }

    /** C5: 1, 2, 3, 5, 7, 8, 10, F. Devuelta mientras se corrige: tambien se guarda. */
    @Test
    void c5_devuelta_tambienSeGuarda() {
        estado("devuelta");

        service.guardar(usuario, postulacionCodigo, parcial());

        verify(consulta).guardarRespuesta(eq(40L), any());
    }
}
