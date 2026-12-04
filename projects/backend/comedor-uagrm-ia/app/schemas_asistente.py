"""Contrato HTTP del asistente y de la revisión previa con `comedor-uagrm-core`.

Mismo criterio que `schemas.py`: camelCase en el JSON, y nunca nombre, CI ni datos de contacto del
postulante (el core quita los nombres del grupo familiar, el barrio y la calle antes de mandar el
formulario). Son rutas aparte del puntaje: no lo cambian ni lo usan.
"""

from typing import Literal

from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel

PREGUNTA_MAXIMA = 500
HISTORIAL_MAXIMO = 10
TEXTO_HISTORIAL_MAXIMO = 2000


class _Camel(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


# ---- Asistente de la convocatoria (CU-EXTRA-02) ----


class MensajeHistorial(_Camel):
    rol: Literal["usuario", "asistente"]
    texto: str = Field(min_length=1, max_length=TEXTO_HISTORIAL_MAXIMO)


class DocumentoConvocatoria(_Camel):
    nombre: str
    descripcion: str | None = None
    obligatorio: bool


class ConvocatoriaVigente(_Camel):
    nombre: str
    gestion: str
    # Instante ISO-8601 (UTC), como lo manda el core.
    fecha_cierre: str
    documentos: list[DocumentoConvocatoria] = []


class ProximaConvocatoria(_Camel):
    nombre: str
    fecha_apertura: str


class SolicitudAsistente(_Camel):
    pregunta: str = Field(min_length=1, max_length=PREGUNTA_MAXIMA)
    historial: list[MensajeHistorial] = Field(default_factory=list, max_length=HISTORIAL_MAXIMO)
    convocatoria: ConvocatoriaVigente | None = None
    proxima_convocatoria: ProximaConvocatoria | None = None


class RespuestaAsistente(_Camel):
    respuesta: str
    modelo: str


# ---- Revisión previa del formulario (CU-EXTRA-03) ----


class MiembroFamiliar(_Camel):
    parentesco: str | None = None
    edad: int | None = Field(default=None, ge=0, le=120)
    ocupacion: str | None = None
    observacion: str | None = None


class Infraestructura(_Camel):
    dormitorios: int | None = None
    banos: int | None = None
    comedor: int | None = None
    sala: int | None = None
    patio: int | None = None


class SolicitudRevision(_Camel):
    """El formulario tal como está en pantalla: todo puede venir vacío (aún no se envió)."""

    ingresos_familiares: float | None = Field(default=None, ge=0)
    dependientes: int | None = Field(default=None, ge=0, le=50)
    procedencia: str | None = None
    patrimonio: str | None = None
    estado_vulnerabilidad: str | None = None
    promedio_academico: float | None = Field(default=None, ge=0, le=100)
    dependencia_economica: str | None = None
    ocupacion_sosten: str | None = None
    rango_ingresos: str | None = None
    tiene_hijos: bool | None = None
    cantidad_hijos: str | None = None
    grupo_familiar: list[MiembroFamiliar] = Field(default_factory=list, max_length=10)
    provincia: str | None = None
    zona_anillo: str | None = None
    tenencia_vivienda: str | None = None
    infraestructura: Infraestructura | None = None
    otro_beneficio: bool | None = None
    otro_beneficio_detalle: str | None = None
    discapacidad: bool | None = None
    discapacidad_detalle: str | None = None
    comentario: str | None = None


# Los campos del formulario a los que puede apuntar una observación (mismos nombres que la web).
CAMPOS_REVISION = (
    "ingresosFamiliares",
    "dependientes",
    "procedencia",
    "patrimonio",
    "estadoVulnerabilidad",
    "promedioAcademico",
    "dependenciaEconomica",
    "ocupacionSosten",
    "rangoIngresos",
    "tieneHijos",
    "cantidadHijos",
    "grupoFamiliar",
    "tenenciaVivienda",
    "infraestructura",
    "otroBeneficio",
    "discapacidad",
    "comentario",
    "general",
)


class Observacion(_Camel):
    campo: str
    # «advertencia»: probable error que la DUBSS va a observar; «sugerencia»: algo a completar.
    nivel: Literal["advertencia", "sugerencia"]
    mensaje: str
    # «reglas»: comprobación fija y verificable; «ia»: comentario del LLM (puede equivocarse).
    origen: Literal["reglas", "ia"]


class ResultadoRevision(_Camel):
    observaciones: list[Observacion]
    resumen: str | None = None
    ia_disponible: bool
