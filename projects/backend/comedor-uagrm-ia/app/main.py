"""Módulo de IA de ComedorUAGRM (FastAPI).

Calcula el puntaje de vulnerabilidad que `comedor-uagrm-core` usa para la preselección de la Beca
Comedor (CU03) y para reprocesar con otra versión del modelo (CU26). No guarda estado: aplica las
ponderaciones que recibe en cada solicitud.

Además, con un LLM (OpenRouter), ayuda al postulante: responde sus dudas sobre la convocatoria
(CU-EXTRA-02) y revisa su formulario antes de enviarlo (CU-EXTRA-03). Esas rutas no usan ni cambian
el puntaje.
"""

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from app import asistente, llm, ml, revision
from app.schemas import PuntajeCalculado, SegundaOpinion, SolicitudPuntaje
from app.schemas_asistente import (
    RespuestaAsistente,
    ResultadoRevision,
    SolicitudAsistente,
    SolicitudRevision,
)
from app.scoring import ParametrosInvalidos, calcular

app = FastAPI(
    title="ComedorUAGRM IA",
    description="Módulo de IA de ComedorUAGRM: puntaje de vulnerabilidad para la preselección",
    version="0.1.0",
)


@app.exception_handler(ParametrosInvalidos)
def parametros_invalidos(_: Request, error: ParametrosInvalidos) -> JSONResponse:
    # 422: el core lo trata como «la IA rechazó los datos» (no como «no disponible»).
    return JSONResponse(status_code=422, content={"detail": str(error)})


@app.exception_handler(ml.ModeloNoDisponible)
def modelo_no_disponible(_: Request, error: ml.ModeloNoDisponible) -> JSONResponse:
    return JSONResponse(status_code=503, content={"detail": str(error)})


@app.exception_handler(llm.LlmNoDisponible)
def llm_no_disponible(_: Request, error: llm.LlmNoDisponible) -> JSONResponse:
    # 503: el core lo toma como «el asistente no está disponible» (no es error del usuario).
    return JSONResponse(status_code=503, content={"detail": "El asistente no está disponible"})


@app.get("/health", tags=["infraestructura"])
def health() -> dict[str, str]:
    return {"status": "UP"}


@app.post("/api/v1/puntaje", tags=["puntaje"])
def puntaje(solicitud: SolicitudPuntaje) -> PuntajeCalculado:
    return calcular(solicitud)


@app.post("/api/v1/segunda-opinion", tags=["puntaje"])
def segunda_opinion(solicitud: SolicitudPuntaje) -> SegundaOpinion:
    """Contrasta el puntaje oficial con el de un modelo aprendido; el core no lo usa."""
    ponderado = calcular(solicitud).puntaje
    aprendido = ml.predecir(solicitud)
    return SegundaOpinion(
        puntaje_ponderado=ponderado,
        puntaje_aprendido=aprendido,
        diferencia=round(aprendido - ponderado, 2),
        modelo_aprendido=ml.NOMBRE_MODELO,
        advertencia=ml.ADVERTENCIA,
    )


@app.get("/api/v1/segunda-opinion/metricas", tags=["puntaje"])
def metricas_segunda_opinion() -> dict[str, object]:
    return ml.metricas()


@app.post("/api/v1/asistente/responder", tags=["asistente"])
def responder_asistente(solicitud: SolicitudAsistente) -> RespuestaAsistente:
    """Responde una duda del postulante sobre la convocatoria (CU-EXTRA-02)."""
    return asistente.responder(solicitud)


@app.post("/api/v1/revision-formulario", tags=["asistente"])
def revisar_formulario(formulario: SolicitudRevision) -> ResultadoRevision:
    """Revisa el formulario antes de enviarlo (CU-EXTRA-03). Sin LLM devuelve solo las reglas."""
    return revision.revisar(formulario)
