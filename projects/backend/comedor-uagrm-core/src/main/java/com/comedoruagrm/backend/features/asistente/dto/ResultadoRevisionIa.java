package com.comedoruagrm.backend.features.asistente.dto;

import java.util.List;

/** Respuesta de `POST /api/v1/revision-formulario` del modulo de IA (`ResultadoRevision`). */
public record ResultadoRevisionIa(List<ObservacionRevisionResponse> observaciones, String resumen,
        boolean iaDisponible) {
}
