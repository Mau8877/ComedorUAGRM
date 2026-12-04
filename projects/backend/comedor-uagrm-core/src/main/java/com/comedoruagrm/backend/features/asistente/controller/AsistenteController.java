package com.comedoruagrm.backend.features.asistente.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.comedoruagrm.backend.common.response.ApiResponse;
import com.comedoruagrm.backend.features.asistente.dto.PreguntaAsistenteRequest;
import com.comedoruagrm.backend.features.asistente.dto.RespuestaAsistenteResponse;
import com.comedoruagrm.backend.features.asistente.dto.RevisionPreviaResponse;
import com.comedoruagrm.backend.features.asistente.service.AsistenteService;
import com.comedoruagrm.backend.features.postulaciones.dto.GuardarBorradorRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Ayudas con un LLM para el postulante. Exigen el rol POSTULANTE (lo comprueba el `service`).
 *
 * * `POST /api/v1/asistente/preguntar`: responde una duda sobre la convocatoria (CU-EXTRA-02). `200`; si la IA no
 * * responde, `data.disponible` es `false`.
 * * `POST /api/v1/asistente/revisar-formulario`: revisa el formulario antes de enviarlo (CU-EXTRA-03). El cuerpo
 * * es el mismo del borrador (CU17), todo puede venir vacio. `200`; no guarda nada.
 */
@RestController
@RequestMapping("/api/v1/asistente")
@RequiredArgsConstructor
public class AsistenteController {

    private final AsistenteService asistenteService;

    @PostMapping("/preguntar")
    public ResponseEntity<ApiResponse<RespuestaAsistenteResponse>> preguntar(
            @Valid @RequestBody PreguntaAsistenteRequest request) {
        return ResponseEntity.ok(ApiResponse.success(asistenteService.responder(request),
                "Respuesta del asistente obtenida correctamente"));
    }

    @PostMapping("/revisar-formulario")
    public ResponseEntity<ApiResponse<RevisionPreviaResponse>> revisarFormulario(
            @RequestBody GuardarBorradorRequest formulario) {
        return ResponseEntity.ok(ApiResponse.success(asistenteService.revisar(formulario),
                "Revisión del formulario obtenida correctamente"));
    }
}
