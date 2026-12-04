package com.comedoruagrm.backend.features.asistente.dto;

/**
 * La respuesta del asistente (CU-EXTRA-02). `disponible` es `false` cuando el modulo de IA o el LLM no respondieron:
 * entonces `respuesta` es un aviso fijo para el postulante, no un error.
 */
public record RespuestaAsistenteResponse(boolean disponible, String respuesta) {
}
