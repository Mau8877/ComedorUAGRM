package com.comedoruagrm.backend.features.postulaciones.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.comedoruagrm.backend.features.postulaciones.dto.ContextoConvocatoria;
import com.comedoruagrm.backend.features.postulaciones.repository.DocumentosPostulacionConsultaRepository;
import com.comedoruagrm.backend.features.postulaciones.repository.EnvioPostulacionConsultaRepository;
import com.comedoruagrm.backend.features.postulaciones.repository.EnvioPostulacionConsultaRepository.ConvocatoriaAbierta;

import lombok.RequiredArgsConstructor;

/**
 * La convocatoria en curso vista por un postulante, para el asistente de la convocatoria (CU-EXTRA-02). Usa las
 * mismas consultas que «Nueva postulacion» (CU02), asi el asistente habla de la misma convocatoria a la que se
 * postularia.
 *
 * * No tiene `@PreAuthorize`: lo llama `AsistenteService`, que ya exige el rol POSTULANTE.
 */
@Service
@RequiredArgsConstructor
public class ContextoConvocatoriaService {

    private final EnvioPostulacionConsultaRepository consulta;
    private final DocumentosPostulacionConsultaRepository documentos;
    private final Clock reloj;

    @Transactional(readOnly = true)
    public ContextoConvocatoria actual() {
        Instant ahora = reloj.instant();
        ConvocatoriaAbierta abierta = consulta.convocatoriaAbierta(ahora).orElse(null);
        if (abierta != null) {
            List<ContextoConvocatoria.Documento> requeridos = documentos.requeridos(abierta.id()).stream()
                    .map(d -> new ContextoConvocatoria.Documento(d.nombre(), d.descripcion(), d.obligatorio()))
                    .toList();
            return new ContextoConvocatoria(new ContextoConvocatoria.Vigente(abierta.nombre(), abierta.gestion(),
                    abierta.fechaCierre(), requeridos), null);
        }
        return new ContextoConvocatoria(null, consulta.proximaConvocatoria(ahora)
                .map(p -> new ContextoConvocatoria.Proxima(p.nombre(), p.fechaApertura()))
                .orElse(null));
    }
}
