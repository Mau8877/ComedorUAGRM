package com.comedoruagrm.backend.features.postulaciones.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.comedoruagrm.backend.common.exception.BusinessException;
import com.comedoruagrm.backend.features.postulaciones.exception.DocumentoPostulacionErrorCodes;

/**
 * Pruebas de caja blanca de CU-16 (capitulo 9, 9.3.2): un test por camino basico de
 * `ReglasArchivoDocumento.validar`. Decisiones: (1) no llego el archivo, (4) sin contenido, (6) contenido vacio,
 * (7) supera el tamano maximo, (9) formato no reconocido, (10) formato no permitido, (12) el tipo declarado es
 * conocido y (13) no coincide con el contenido. V(G) = 9; los nueve caminos son factibles.
 */
class ReglasArchivoDocumentoCajaBlancaTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
    private final ReglasArchivoDocumento reglas =
            new ReglasArchivoDocumento(5 * 1024 * 1024, Set.of("application/pdf", "image/jpeg", "image/png"), 5);

    private static void esperar(Runnable accion, String codigo) {
        assertThatThrownBy(accion::run).isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(codigo));
    }

    /** C1: 1, 2, 4, 5, F. No llego ningun archivo. */
    @Test
    void c1_sinArchivo_errDoc01() {
        esperar(() -> reglas.validar(null), DocumentoPostulacionErrorCodes.ERR_DOC_01);
    }

    /** C2: 1, 3, 4, 5, F. El archivo llego sin contenido (nulo). */
    @Test
    void c2_contenidoNulo_errDoc01() {
        esperar(() -> reglas.validar(new ArchivoSubido("a.png", "image/png", null)),
                DocumentoPostulacionErrorCodes.ERR_DOC_01);
    }

    /** C3: 1, 3, 4, 6, 5, F. El archivo esta vacio (0 bytes). */
    @Test
    void c3_contenidoVacio_errDoc01() {
        esperar(() -> reglas.validar(new ArchivoSubido("a.png", "image/png", new byte[0])),
                DocumentoPostulacionErrorCodes.ERR_DOC_01);
    }

    /** C4: 1, 3, 4, 6, 7, 8, F. Supera el tamano maximo (5 MB). */
    @Test
    void c4_demasiadoGrande_errDoc02() {
        byte[] grande = Arrays.copyOf(PNG, 6 * 1024 * 1024);
        esperar(() -> reglas.validar(new ArchivoSubido("a.png", "image/png", grande)),
                DocumentoPostulacionErrorCodes.ERR_DOC_02);
    }

    /** C5: 1, 3, 4, 6, 7, 9, 11, F. El contenido no es PDF, JPEG ni PNG (texto). */
    @Test
    void c5_formatoNoReconocido_errDoc03() {
        esperar(() -> reglas.validar(new ArchivoSubido("notas.txt", "text/plain", "hola".getBytes())),
                DocumentoPostulacionErrorCodes.ERR_DOC_03);
    }

    /** C6: 1, 3, 4, 6, 7, 9, 10, 11, F. Formato reconocido pero no permitido por la configuracion. */
    @Test
    void c6_formatoNoPermitido_errDoc03() {
        ReglasArchivoDocumento soloPdf = new ReglasArchivoDocumento(5 * 1024 * 1024, Set.of("application/pdf"), 5);
        esperar(() -> soloPdf.validar(new ArchivoSubido("a.png", "image/png", PNG)),
                DocumentoPostulacionErrorCodes.ERR_DOC_03);
    }

    /** C7: 1, 3, 4, 6, 7, 9, 10, 12, 13, 14, F. PNG declarado como PDF: el contenido no corresponde. */
    @Test
    void c7_tipoDeclaradoDistinto_errDoc03() {
        esperar(() -> reglas.validar(new ArchivoSubido("a.pdf", "application/pdf", PNG)),
                DocumentoPostulacionErrorCodes.ERR_DOC_03);
    }

    /** C8: 1, 3, 4, 6, 7, 9, 10, 12, 13, 15, F. PNG declarado como PNG: valido. */
    @Test
    void c8_tipoDeclaradoCoincide_esValido() {
        assertThat(reglas.validar(new ArchivoSubido("a.png", "image/png", PNG)).mime()).isEqualTo("image/png");
    }

    /** C9: 1, 3, 4, 6, 7, 9, 10, 12, 15, F. Tipo declarado generico (no conocido): se decide por el contenido. */
    @Test
    void c9_tipoDeclaradoGenerico_esValido() {
        assertThat(reglas.validar(new ArchivoSubido("a.png", "application/octet-stream", PNG)).mime())
                .isEqualTo("image/png");
    }
}
