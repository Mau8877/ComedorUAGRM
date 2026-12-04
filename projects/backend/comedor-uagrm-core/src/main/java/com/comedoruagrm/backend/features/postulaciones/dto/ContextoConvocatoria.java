package com.comedoruagrm.backend.features.postulaciones.dto;

import java.time.Instant;
import java.util.List;

/**
 * Lo que un postulante puede saber de la convocatoria en curso: la abierta (con sus documentos) o, si no hay, la
 * proxima. Lo usa el asistente de la convocatoria (CU-EXTRA-02) como contexto para responder.
 *
 * ! No lleva cupos, puntaje minimo ni cantidad de finalistas: son datos de gestion del Administrador.
 */
public record ContextoConvocatoria(Vigente vigente, Proxima proxima) {

    /** La convocatoria abierta y vigente (entre su apertura y su cierre). */
    public record Vigente(String nombre, String gestion, Instant fechaCierre, List<Documento> documentos) {
    }

    /** Un documento que pide la convocatoria. */
    public record Documento(String nombre, String descripcion, boolean obligatorio) {
    }

    /** La proxima convocatoria ya abierta que todavia no llego a su fecha de apertura. */
    public record Proxima(String nombre, Instant fechaApertura) {
    }
}
