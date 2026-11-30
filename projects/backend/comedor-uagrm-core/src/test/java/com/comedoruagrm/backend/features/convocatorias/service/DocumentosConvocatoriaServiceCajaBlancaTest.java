package com.comedoruagrm.backend.features.convocatorias.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.comedoruagrm.backend.common.exception.BusinessException;
import com.comedoruagrm.backend.features.convocatorias.ConvocatoriaPruebas;
import com.comedoruagrm.backend.features.convocatorias.dto.DocumentoRequeridoRequest;
import com.comedoruagrm.backend.features.convocatorias.exception.ConvocatoriaErrorCodes;
import com.comedoruagrm.backend.features.convocatorias.model.TipoDocumento;
import com.comedoruagrm.backend.features.convocatorias.repository.ConvocatoriaDocumentoRepository;
import com.comedoruagrm.backend.features.convocatorias.repository.TipoDocumentoRepository;

/**
 * Pruebas de caja blanca de CU-13 (capitulo 9, 9.3.2): un test por camino basico factible de
 * `DocumentosConvocatoriaService.validar`. Decisiones: (2) ciclo de repetidos, (3) tipo repetido, (5) ningun
 * documento obligatorio, (8) ciclo de resolucion y (9) tipo inexistente. V(G) = 6. El camino C6
 * (1, 2, 5, 7, 8, 12, F: lista vacia que pasa la regla del obligatorio) no es factible: con la lista vacia el
 * nodo 5 siempre es verdadero.
 */
class DocumentosConvocatoriaServiceCajaBlancaTest {

    private final TipoDocumentoRepository tipoRepository = mock(TipoDocumentoRepository.class);
    private final ConvocatoriaDocumentoRepository documentoRepository = mock(ConvocatoriaDocumentoRepository.class);
    private final DocumentosConvocatoriaService service =
            new DocumentosConvocatoriaService(tipoRepository, documentoRepository);

    private final TipoDocumento carnet = ConvocatoriaPruebas.tipo(10L, "Carnet");
    private final TipoDocumento ingresos = ConvocatoriaPruebas.tipo(11L, "Certificado de ingresos");

    private static DocumentoRequeridoRequest req(UUID codigo, boolean obligatorio) {
        return new DocumentoRequeridoRequest(codigo, obligatorio);
    }

    private void esperarError(Runnable accion, String codigo) {
        assertThatThrownBy(accion::run).isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(codigo));
    }

    /** C1: 1, 2, 5, 6, F. Lista vacia: el ciclo no itera y no hay ningun obligatorio. */
    @Test
    void c1_listaVacia_rechazaConErrCv05() {
        esperarError(() -> service.validar(List.of()), ConvocatoriaErrorCodes.ERR_CV_05);
    }

    /** C2: 1, 2, 3, 2, 3, 4, F. El segundo documento repite el tipo del primero. */
    @Test
    void c2_tipoRepetido_rechazaConErrCv06() {
        esperarError(() -> service.validar(List.of(req(carnet.getCodigo(), true), req(carnet.getCodigo(), false))),
                ConvocatoriaErrorCodes.ERR_CV_06);
    }

    /** C3: 1, 2, 3, 2, 5, 6, F. Un solo documento y no es obligatorio. */
    @Test
    void c3_ningunObligatorio_rechazaConErrCv05() {
        esperarError(() -> service.validar(List.of(req(carnet.getCodigo(), false))), ConvocatoriaErrorCodes.ERR_CV_05);
    }

    /** C4: 1, 2, 3, 2, 5, 7, 8, 9, 10, F. El tipo de documento no existe en el catalogo. */
    @Test
    void c4_tipoInexistente_rechazaConErrCv03() {
        UUID inexistente = UUID.randomUUID();
        when(tipoRepository.findByCodigoIn(any())).thenReturn(List.of());

        esperarError(() -> service.validar(List.of(req(inexistente, true))), ConvocatoriaErrorCodes.ERR_CV_03);
    }

    /** C5: 1, 2, 3, 2, 3, 2, 5, 7, 8, 9, 11, 8, 9, 11, 8, 12, F. Lista valida: devuelve cada tipo con su obligatoriedad. */
    @Test
    void c5_listaValida_devuelveLosTiposConSuObligatoriedad() {
        when(tipoRepository.findByCodigoIn(any())).thenReturn(List.of(carnet, ingresos));

        Map<TipoDocumento, Boolean> resultado = service.validar(
                List.of(req(carnet.getCodigo(), true), req(ingresos.getCodigo(), false)));

        assertThat(resultado).containsEntry(carnet, true).containsEntry(ingresos, false).hasSize(2);
    }
}
