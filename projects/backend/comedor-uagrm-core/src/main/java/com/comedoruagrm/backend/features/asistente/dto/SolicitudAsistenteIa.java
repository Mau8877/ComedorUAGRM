package com.comedoruagrm.backend.features.asistente.dto;

import java.util.List;

/**
 * Cuerpo de `POST /api/v1/asistente/responder` del modulo de IA (`SolicitudAsistente` de `app/schemas_asistente.py`).
 * Si uno cambia, cambia el otro en el mismo cambio.
 *
 * * Las fechas viajan como texto ISO-8601 (UTC). `historial` nunca es nulo (la IA lo espera como lista).
 * ! No lleva datos del postulante: solo su pregunta y lo publico de la convocatoria.
 */
public record SolicitudAsistenteIa(String pregunta, List<MensajeAsistente> historial, Convocatoria convocatoria,
        Proxima proximaConvocatoria) {

    public record Convocatoria(String nombre, String gestion, String fechaCierre, List<Documento> documentos) {
    }

    public record Documento(String nombre, String descripcion, boolean obligatorio) {
    }

    public record Proxima(String nombre, String fechaApertura) {
    }
}
