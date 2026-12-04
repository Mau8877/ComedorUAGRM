package com.comedoruagrm.backend.features.asistente.dto;

import java.util.List;

/**
 * El resultado de la revision previa del formulario (CU-EXTRA-03).
 *
 * * `disponible`: `false` si el modulo de IA no respondio (no hay ninguna observacion que mostrar).
 * * `iaDisponible`: `false` si solo hubo comprobaciones por reglas (el LLM no respondio o no esta configurado).
 * * Solo informa: no bloquea el envio ni cambia el puntaje.
 */
public record RevisionPreviaResponse(boolean disponible, boolean iaDisponible, String resumen,
        List<ObservacionRevisionResponse> observaciones) {

    public static RevisionPreviaResponse noDisponible() {
        return new RevisionPreviaResponse(false, false, null, List.of());
    }
}
