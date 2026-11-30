package com.comedoruagrm.backend.features.preseleccion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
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
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import com.comedoruagrm.backend.features.postulaciones.model.Postulacion;
import com.comedoruagrm.backend.features.postulaciones.service.CalificacionPostulacionService;
import com.comedoruagrm.backend.features.preseleccion.dto.PuntajeCalculado;
import com.comedoruagrm.backend.features.preseleccion.dto.SolicitudPuntaje;
import com.comedoruagrm.backend.features.preseleccion.exception.IaDatosInvalidosException;
import com.comedoruagrm.backend.features.preseleccion.exception.IaNoDisponibleException;
import com.comedoruagrm.backend.features.preseleccion.model.ModeloPreseleccion;
import com.comedoruagrm.backend.features.preseleccion.repository.ModeloPreseleccionConsultaRepository;
import com.comedoruagrm.backend.features.preseleccion.repository.ModeloPreseleccionConsultaRepository.ModeloFila;
import com.comedoruagrm.backend.features.preseleccion.repository.ModeloPreseleccionConsultaRepository.ParametroFila;
import com.comedoruagrm.backend.features.preseleccion.repository.ModeloPreseleccionRepository;
import com.comedoruagrm.backend.features.preseleccion.repository.PrecalificacionConsultaRepository;
import com.comedoruagrm.backend.features.preseleccion.repository.PrecalificacionConsultaRepository.DatosPuntaje;
import com.comedoruagrm.backend.features.preseleccion.repository.PuntajePostulacionRepository;
import com.comedoruagrm.backend.features.preseleccion.service.PrecalificacionService.Resultado;

import jakarta.persistence.EntityManager;

/**
 * Pruebas de caja blanca de CU-03 (capitulo 9, 9.3.2): un test por camino basico de
 * `PrecalificacionService.precalificar`. Decisiones: (2) no hay datos pendientes, (4) hay version vigente,
 * (5) la version vigente no tiene parametros, (8) la IA no esta disponible y (10) la IA rechaza los datos.
 * V(G) = 6; los seis caminos son factibles.
 */
class PrecalificacionServiceCajaBlancaTest {

    private static final Instant AHORA = Instant.parse("2026-11-30T15:00:00Z");

    private final PrecalificacionConsultaRepository consulta = mock(PrecalificacionConsultaRepository.class);
    private final PrecalificacionClient cliente = mock(PrecalificacionClient.class);
    private final ModeloPreseleccionRepository modelos = mock(ModeloPreseleccionRepository.class);
    private final ModeloPreseleccionConsultaRepository modelosConsulta =
            mock(ModeloPreseleccionConsultaRepository.class);
    private final PuntajePostulacionRepository puntajes = mock(PuntajePostulacionRepository.class);
    private final CalificacionPostulacionService calificacion = mock(CalificacionPostulacionService.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final PlatformTransactionManager tm = mock(PlatformTransactionManager.class);
    private final PrecalificacionService service;

    private final DatosPuntaje datos = new DatosPuntaje(UUID.randomUUID(), new BigDecimal("1800.00"), 4,
            "Provincia", "Ing. Informática", "Sin vivienda propia", "Hogar monoparental", new BigDecimal("72.50"));

    PrecalificacionServiceCajaBlancaTest() {
        when(tm.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        service = new PrecalificacionService(consulta, cliente, modelos, modelosConsulta, puntajes, calificacion,
                new TransactionTemplate(tm), entityManager, Clock.fixed(AHORA, ZoneOffset.UTC));
    }

    private void pendiente() {
        when(consulta.datosPendiente(40L)).thenReturn(Optional.of(datos));
    }

    private void vigente(List<ParametroFila> parametros) {
        when(modelosConsulta.vigente()).thenReturn(Optional.of(new ModeloFila(7L, UUID.randomUUID(), "v1.3", null,
                true, AHORA)));
        when(modelosConsulta.parametros(7L)).thenReturn(parametros);
    }

    private void iaResponde(String version) {
        when(cliente.calcular(any())).thenReturn(new PuntajeCalculado(new BigDecimal("49.00"), version, Map.of()));
        when(consulta.sigueEnPendiente(40L)).thenReturn(true);
        when(modelos.findByVersion(version)).thenReturn(Optional.of(mock(ModeloPreseleccion.class)));
        when(entityManager.getReference(Postulacion.class, 40L)).thenReturn(mock(Postulacion.class));
    }

    private SolicitudPuntaje solicitudEnviada() {
        ArgumentCaptor<SolicitudPuntaje> s = ArgumentCaptor.forClass(SolicitudPuntaje.class);
        verify(cliente).calcular(s.capture());
        return s.getValue();
    }

    /** C1: 1, 2, 3, F. No hay datos pendientes (ya calificada o sin respuestas): se omite sin llamar a la IA. */
    @Test
    void c1_sinDatosPendientes_seOmite() {
        when(consulta.datosPendiente(40L)).thenReturn(Optional.empty());

        assertThat(service.precalificar(40L)).isEqualTo(Resultado.OMITIDA);
        verify(cliente, never()).calcular(any());
    }

    /** C2: 1, 2, 4, 7, 8, 10, 12, F. Sin version vigente: la IA usa su modelo por defecto y se califica. */
    @Test
    void c2_sinVersionVigente_calificaConElModeloPorDefecto() {
        pendiente();
        iaResponde("v1.0");

        assertThat(service.precalificar(40L)).isEqualTo(Resultado.CALIFICADA);
        assertThat(solicitudEnviada().modelo()).isNull();
        verify(calificacion).marcarCalificada(40L);
    }

    /** C3: 1, 2, 4, 5, 6, 7, 8, 10, 12, F. Version vigente sin parametros: se pide sin version y se califica. */
    @Test
    void c3_versionVigenteSinParametros_seIgnoraYSeCalifica() {
        pendiente();
        vigente(List.of());
        iaResponde("v1.0");

        assertThat(service.precalificar(40L)).isEqualTo(Resultado.CALIFICADA);
        assertThat(solicitudEnviada().modelo()).isNull();
    }

    /** C4: 1, 2, 4, 5, 7, 8, 9, F. La IA no responde: la postulacion sigue pendiente. */
    @Test
    void c4_iaNoDisponible_siguePendiente() {
        pendiente();
        vigente(List.of(new ParametroFila("ingresos_familiares", new BigDecimal("28.00"))));
        when(cliente.calcular(any())).thenThrow(new IaNoDisponibleException("caida", new RuntimeException()));

        assertThat(service.precalificar(40L)).isEqualTo(Resultado.IA_NO_DISPONIBLE);
        verify(puntajes, never()).saveAndFlush(any());
        verify(consulta, never()).registrarFallo(anyLong(), anyInt());
    }

    /** C5: 1, 2, 4, 5, 7, 8, 10, 11, F. La IA rechaza los datos: se cuenta el fallo y no se califica. */
    @Test
    void c5_iaRechazaLosDatos_registraElFallo() {
        pendiente();
        vigente(List.of(new ParametroFila("ingresos_familiares", new BigDecimal("28.00"))));
        when(cliente.calcular(any())).thenThrow(new IaDatosInvalidosException("promedio fuera de rango"));

        assertThat(service.precalificar(40L)).isEqualTo(Resultado.NO_CALCULADA);
        verify(consulta).registrarFallo(anyLong(), anyInt());
        verify(calificacion, never()).marcarCalificada(anyLong());
    }

    /** C6: 1, 2, 4, 5, 7, 8, 10, 12, F. Version vigente con parametros: se envian y se califica. */
    @Test
    void c6_versionVigenteConParametros_calificaConEsaVersion() {
        pendiente();
        vigente(List.of(new ParametroFila("ingresos_familiares", new BigDecimal("28.00"))));
        iaResponde("v1.3");

        assertThat(service.precalificar(40L)).isEqualTo(Resultado.CALIFICADA);
        assertThat(solicitudEnviada().modelo()).isEqualTo("v1.3");
        verify(calificacion).marcarCalificada(40L);
    }
}
