package com.comedoruagrm.backend.features.asistente.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cuerpo de `POST /api/v1/revision-formulario` del modulo de IA (`SolicitudRevision` de
 * `app/schemas_asistente.py`). Si uno cambia, cambia el otro en el mismo cambio.
 *
 * ! Es el formulario SIN datos que identifiquen a nadie: el service quita el nombre de cada miembro del grupo
 * ! familiar, el barrio y la calle. Solo quedan la provincia y la zona de la residencia.
 * * `grupoFamiliar` nunca es nulo (la IA lo espera como lista).
 */
public record SolicitudRevisionIa(
        BigDecimal ingresosFamiliares,
        Integer dependientes,
        String procedencia,
        String patrimonio,
        String estadoVulnerabilidad,
        BigDecimal promedioAcademico,
        String dependenciaEconomica,
        String ocupacionSosten,
        String rangoIngresos,
        Boolean tieneHijos,
        String cantidadHijos,
        List<Miembro> grupoFamiliar,
        String provincia,
        String zonaAnillo,
        String tenenciaVivienda,
        Infraestructura infraestructura,
        Boolean otroBeneficio,
        String otroBeneficioDetalle,
        Boolean discapacidad,
        String discapacidadDetalle,
        String comentario) {

    /** Una persona del grupo familiar, sin su nombre. */
    public record Miembro(String parentesco, Integer edad, String ocupacion, String observacion) {
    }

    public record Infraestructura(Integer dormitorios, Integer banos, Integer comedor, Integer sala,
            Integer patio) {
    }
}
