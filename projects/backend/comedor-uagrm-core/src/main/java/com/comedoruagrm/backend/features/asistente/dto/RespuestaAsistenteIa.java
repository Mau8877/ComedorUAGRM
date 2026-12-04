package com.comedoruagrm.backend.features.asistente.dto;

/** Respuesta de `POST /api/v1/asistente/responder` del modulo de IA (`RespuestaAsistente`). */
public record RespuestaAsistenteIa(String respuesta, String modelo) {
}
