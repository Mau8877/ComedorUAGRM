package com.comedoruagrm.backend.features.asistente.service;

import static net.logstash.logback.argument.StructuredArguments.kv;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import com.comedoruagrm.backend.features.asistente.dto.PreguntaAsistenteRequest;
import com.comedoruagrm.backend.features.asistente.dto.RespuestaAsistenteResponse;
import com.comedoruagrm.backend.features.asistente.dto.ResultadoRevisionIa;
import com.comedoruagrm.backend.features.asistente.dto.RevisionPreviaResponse;
import com.comedoruagrm.backend.features.asistente.dto.SolicitudAsistenteIa;
import com.comedoruagrm.backend.features.asistente.dto.SolicitudRevisionIa;
import com.comedoruagrm.backend.features.asistente.exception.AsistenteNoDisponibleException;
import com.comedoruagrm.backend.features.postulaciones.dto.ContextoConvocatoria;
import com.comedoruagrm.backend.features.postulaciones.dto.DatosComplementarios;
import com.comedoruagrm.backend.features.postulaciones.dto.GuardarBorradorRequest;
import com.comedoruagrm.backend.features.postulaciones.service.ContextoConvocatoriaService;

import lombok.RequiredArgsConstructor;

/**
 * Ayudas con un LLM para el postulante, a traves del modulo de IA:
 *
 * * Asistente de la convocatoria (CU-EXTRA-02): responde dudas con la base de conocimiento del modulo de IA y lo
 * * publico de la convocatoria en curso ({@link ContextoConvocatoriaService}).
 * * Revision previa (CU-EXTRA-03): revisa el formulario tal como esta en pantalla, antes de enviarlo.
 * * Ninguna de las dos guarda nada, cambia estados ni toca el puntaje oficial (CU03), y no van a la bitacora (son
 * * lecturas). Si la IA no responde, devuelven `disponible: false` en vez de un error.
 * ! Al LLM no le llegan nombre, CI ni contacto: el formulario sale sin nombres del grupo familiar, barrio ni calle.
 */
@Service
@RequiredArgsConstructor
public class AsistenteService {

    private static final Logger LOG = LoggerFactory.getLogger(AsistenteService.class);

    static final String AVISO_NO_DISPONIBLE = "El asistente no está disponible en este momento. Intenta de nuevo "
            + "más tarde o consulta directamente en la DUBSS.";

    private final IaAsistenteClient cliente;
    private final ContextoConvocatoriaService contexto;

    @PreAuthorize("hasRole('POSTULANTE')")
    public RespuestaAsistenteResponse responder(PreguntaAsistenteRequest request) {
        ContextoConvocatoria convocatoria = contexto.actual();
        SolicitudAsistenteIa solicitud = new SolicitudAsistenteIa(request.pregunta().strip(),
                Optional.ofNullable(request.historial()).orElse(List.of()), aConvocatoria(convocatoria.vigente()),
                aProxima(convocatoria.proxima()));
        try {
            return new RespuestaAsistenteResponse(true, cliente.responder(solicitud).respuesta());
        } catch (AsistenteNoDisponibleException e) {
            LOG.warn("El asistente de la convocatoria no respondio", kv("module", "asistente"),
                    kv("motivo", e.getMessage()));
            return new RespuestaAsistenteResponse(false, AVISO_NO_DISPONIBLE);
        }
    }

    @PreAuthorize("hasRole('POSTULANTE')")
    public RevisionPreviaResponse revisar(GuardarBorradorRequest formulario) {
        try {
            ResultadoRevisionIa resultado = cliente.revisar(anonimizar(formulario));
            return new RevisionPreviaResponse(true, resultado.iaDisponible(), resultado.resumen(),
                    resultado.observaciones());
        } catch (AsistenteNoDisponibleException e) {
            LOG.warn("La revision previa no respondio", kv("module", "asistente"), kv("motivo", e.getMessage()));
            return RevisionPreviaResponse.noDisponible();
        }
    }

    private static SolicitudAsistenteIa.Convocatoria aConvocatoria(ContextoConvocatoria.Vigente vigente) {
        if (vigente == null) {
            return null;
        }
        return new SolicitudAsistenteIa.Convocatoria(vigente.nombre(), vigente.gestion(), iso(vigente.fechaCierre()),
                vigente.documentos().stream()
                        .map(d -> new SolicitudAsistenteIa.Documento(d.nombre(), d.descripcion(), d.obligatorio()))
                        .toList());
    }

    private static SolicitudAsistenteIa.Proxima aProxima(ContextoConvocatoria.Proxima proxima) {
        return proxima == null ? null
                : new SolicitudAsistenteIa.Proxima(proxima.nombre(), iso(proxima.fechaApertura()));
    }

    private static String iso(Instant instante) {
        return instante == null ? null : instante.toString();
    }

    /** El formulario sin lo que identifica a alguien: nombres del grupo familiar, barrio y calle. */
    static SolicitudRevisionIa anonimizar(GuardarBorradorRequest f) {
        DatosComplementarios c = f.complementarios();
        if (c == null) {
            return new SolicitudRevisionIa(f.ingresosFamiliares(), f.dependientes(), f.procedencia(), f.patrimonio(),
                    f.estadoVulnerabilidad(), f.promedioAcademico(), null, null, null, null, null, List.of(), null,
                    null, null, null, null, null, null, null, null);
        }
        List<SolicitudRevisionIa.Miembro> grupo = c.grupoFamiliar() == null ? List.of()
                : c.grupoFamiliar().stream()
                        .map(m -> new SolicitudRevisionIa.Miembro(m.parentesco(), m.edad(), m.ocupacion(),
                                m.observacion()))
                        .toList();
        DatosComplementarios.Infraestructura i = c.infraestructura();
        return new SolicitudRevisionIa(f.ingresosFamiliares(), f.dependientes(), f.procedencia(), f.patrimonio(),
                f.estadoVulnerabilidad(), f.promedioAcademico(), c.dependenciaEconomica(), c.ocupacionSosten(),
                c.rangoIngresos(), c.tieneHijos(), c.cantidadHijos(), grupo,
                c.residencia() == null ? null : c.residencia().provincia(),
                c.residencia() == null ? null : c.residencia().zonaAnillo(), c.tenenciaVivienda(),
                i == null ? null
                        : new SolicitudRevisionIa.Infraestructura(i.dormitorios(), i.banos(), i.comedor(), i.sala(),
                                i.patio()),
                c.otroBeneficio(), c.otroBeneficioDetalle(), c.discapacidad(), c.discapacidadDetalle(),
                c.comentario());
    }
}
