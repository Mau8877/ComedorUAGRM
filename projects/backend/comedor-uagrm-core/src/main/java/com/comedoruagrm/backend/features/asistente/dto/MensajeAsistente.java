package com.comedoruagrm.backend.features.asistente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Un mensaje anterior de la conversacion con el asistente (CU-EXTRA-02): quien lo dijo y que. */
public record MensajeAsistente(
        @NotBlank @Pattern(regexp = "usuario|asistente") String rol,
        @NotBlank @Size(max = 2000) String texto) {
}
