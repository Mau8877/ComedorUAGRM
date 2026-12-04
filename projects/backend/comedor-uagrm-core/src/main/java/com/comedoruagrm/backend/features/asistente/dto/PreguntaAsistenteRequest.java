package com.comedoruagrm.backend.features.asistente.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * La pregunta del postulante al asistente de la convocatoria (CU-EXTRA-02), con los mensajes anteriores para que
 * entienda el contexto («¿y si no lo tengo?»). El servidor no guarda la conversacion: la manda el cliente.
 *
 * * Topes: 500 caracteres por pregunta y 10 mensajes de historial (cada llamada cuesta tokens del LLM).
 */
public record PreguntaAsistenteRequest(
        @NotBlank @Size(max = 500) String pregunta,
        @Size(max = 10) List<@Valid MensajeAsistente> historial) {
}
