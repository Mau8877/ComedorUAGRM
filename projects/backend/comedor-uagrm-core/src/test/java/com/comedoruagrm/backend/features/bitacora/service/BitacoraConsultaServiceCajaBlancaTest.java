package com.comedoruagrm.backend.features.bitacora.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.comedoruagrm.backend.common.exception.ValidationException;
import com.comedoruagrm.backend.features.bitacora.model.Bitacora;
import com.comedoruagrm.backend.features.bitacora.repository.BitacoraRepository;

/**
 * Prueba de caja blanca (camino basico) de la ayuda privada `pagina` de {@link BitacoraConsultaService} (CU25),
 * ejercitada a traves de `listar` sin filtros de fecha. Un test por camino factible del grafo de flujo documentado
 * en el cap. 9: V(G) = 8, con un camino no factible (las dos decisiones `startsWith("-")` evaluan lo mismo).
 */
@ExtendWith(MockitoExtension.class)
class BitacoraConsultaServiceCajaBlancaTest {

    @Mock
    private BitacoraRepository bitacoraRepository;

    private BitacoraConsultaService service;

    @BeforeEach
    void preparar() {
        service = new BitacoraConsultaService(bitacoraRepository);
    }

    /** Lista con el orden indicado y devuelve el `Sort` que recibio el repositorio. */
    private Sort ordenCon(String sort) {
        Page<Bitacora> vacia = new PageImpl<>(List.of());
        when(bitacoraRepository.buscar(any(), any(), any(), any(), any(Pageable.class))).thenReturn(vacia);
        service.listar(1, 20, null, null, null, null, sort);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(bitacoraRepository).buscar(any(), any(), any(), any(), pageable.capture());
        return pageable.getValue().getSort();
    }

    private void error(int page, int size, String sort, String codigo) {
        assertThatThrownBy(() -> service.listar(page, size, null, null, null, null, sort))
                .isInstanceOf(ValidationException.class).extracting("errorCode").isEqualTo(codigo);
        verify(bitacoraRepository, never()).buscar(any(), any(), any(), any(), any());
    }

    @Test
    void camino1_paginaCero_lanzaErrSys01() {
        error(0, 20, null, "ERR_SYS_01");
    }

    @Test
    void camino2_tamanoDePaginaCero_lanzaErrSys01() {
        error(1, 0, null, "ERR_SYS_01");
    }

    @Test
    void camino3_sinOrden_usaFechaDescendente() {
        assertThat(ordenCon(null).getOrderFor("creadoEn").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void camino4_ordenEnBlanco_usaFechaDescendente() {
        assertThat(ordenCon("   ").getOrderFor("creadoEn").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void camino5_ordenPorAccion_esAscendente() {
        assertThat(ordenCon("accion").getOrderFor("accion").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void camino6_ordenDescendentePorCampoNoPermitido_lanzaErrBit01() {
        error(1, 20, "-hora", "ERR_BIT_01");
    }

    @Test
    void camino7_ordenAscendentePorCampoNoPermitido_lanzaErrBit01() {
        error(1, 20, "hora", "ERR_BIT_01");
    }
}
