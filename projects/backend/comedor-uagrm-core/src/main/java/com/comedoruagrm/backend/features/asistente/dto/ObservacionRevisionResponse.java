package com.comedoruagrm.backend.features.asistente.dto;

/**
 * Una observacion de la revision previa (CU-EXTRA-03).
 *
 * * `campo`: el campo del formulario al que apunta (mismos nombres que el cuerpo del borrador, o `general`).
 * * `nivel`: `advertencia` (parece un error) o `sugerencia` (algo para completar o aclarar).
 * * `origen`: `reglas` (comprobacion fija) o `ia` (comentario del LLM, que puede equivocarse).
 */
public record ObservacionRevisionResponse(String campo, String nivel, String mensaje, String origen) {
}
