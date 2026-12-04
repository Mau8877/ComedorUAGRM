"""Asistente de la convocatoria (CU-EXTRA-02). El LLM se simula: nunca se llama a OpenRouter."""

import json
import threading
from http.server import BaseHTTPRequestHandler, HTTPServer

import pytest
from fastapi.testclient import TestClient

from app import asistente, llm
from app.main import app
from app.schemas_asistente import SolicitudAsistente

client = TestClient(app)
RUTA = "/api/v1/asistente/responder"

CONVOCATORIA = {
    "nombre": "Beca Comedor 2027-I",
    "gestion": "2027-I",
    "fechaCierre": "2027-03-15T03:59:59Z",
    "documentos": [
        {"nombre": "Carnet de identidad", "descripcion": "Ambos lados", "obligatorio": True},
        {"nombre": "Certificado de ingresos", "descripcion": None, "obligatorio": False},
    ],
}


@pytest.fixture
def llm_simulado(monkeypatch):
    llamadas: list[list[dict[str, str]]] = []

    def completar(mensajes, **_):
        llamadas.append(mensajes)
        return "Debes subir tu carnet de identidad."

    monkeypatch.setattr(llm, "completar", completar)
    return llamadas


def test_responde_con_el_texto_del_llm_y_el_modelo(llm_simulado, monkeypatch):
    monkeypatch.setenv("LLM_MODELO", "modelo/prueba")

    respuesta = client.post(
        RUTA, json={"pregunta": "¿Qué documentos necesito?", "convocatoria": CONVOCATORIA}
    )

    assert respuesta.status_code == 200
    assert respuesta.json() == {
        "respuesta": "Debes subir tu carnet de identidad.",
        "modelo": "modelo/prueba",
    }


def test_el_contexto_lleva_la_base_de_conocimiento_y_la_convocatoria(llm_simulado):
    client.post(
        RUTA, json={"pregunta": "¿Hasta cuándo puedo postular?", "convocatoria": CONVOCATORIA}
    )

    sistema = llm_simulado[0][0]
    assert sistema["role"] == "system"
    assert "Beca Comedor" in sistema["content"]
    assert "Nunca inventes requisitos" in sistema["content"]
    assert "«Beca Comedor 2027-I»" in sistema["content"]
    # 03:59 UTC del 15 es 23:59 del 14 en Bolivia (UTC-4).
    assert "14/03/2027 a las 23:59" in sistema["content"]
    assert "- Carnet de identidad (obligatorio): Ambos lados" in sistema["content"]
    assert "- Certificado de ingresos (opcional)" in sistema["content"]
    assert llm_simulado[0][-1] == {"role": "user", "content": "¿Hasta cuándo puedo postular?"}


def test_el_historial_se_manda_en_orden_con_los_roles_del_llm(llm_simulado):
    client.post(
        RUTA,
        json={
            "pregunta": "¿Y si no lo tengo?",
            "historial": [
                {"rol": "usuario", "texto": "¿Necesito el certificado de ingresos?"},
                {"rol": "asistente", "texto": "Es opcional."},
            ],
        },
    )

    mensajes = llm_simulado[0]
    assert [m["role"] for m in mensajes] == ["system", "user", "assistant", "user"]
    assert mensajes[2]["content"] == "Es opcional."


def test_sin_convocatoria_abierta_avisa_la_proxima():
    solicitud = SolicitudAsistente.model_validate(
        {
            "pregunta": "¿Puedo postular?",
            "proximaConvocatoria": {
                "nombre": "Beca 2027-II",
                "fechaApertura": "2027-08-01T12:00:00Z",
            },
        }
    )

    texto = asistente.contexto_convocatoria(solicitud)

    assert "no hay ninguna convocatoria abierta" in texto
    assert "«Beca 2027-II»" in texto and "01/08/2027 a las 08:00" in texto


def test_sin_clave_del_llm_responde_503(monkeypatch):
    monkeypatch.delenv("OPENROUTER_API_KEY", raising=False)

    respuesta = client.post(RUTA, json={"pregunta": "Hola"})

    assert respuesta.status_code == 503
    assert respuesta.json() == {"detail": "El asistente no está disponible"}


@pytest.mark.parametrize(
    "cuerpo",
    [
        {"pregunta": ""},
        {"pregunta": "x" * 501},
        {"pregunta": "Hola", "historial": [{"rol": "usuario", "texto": "a"}] * 11},
        {"pregunta": "Hola", "historial": [{"rol": "sistema", "texto": "a"}]},
    ],
)
def test_rechaza_una_pregunta_invalida_con_422(cuerpo, llm_simulado):
    assert client.post(RUTA, json=cuerpo).status_code == 422
    assert llm_simulado == []


# ---- Cliente del LLM contra un servidor falso ----


class _Falso(BaseHTTPRequestHandler):
    estado = 200
    cuerpo: dict = {}
    recibido: dict = {}
    autorizacion: str | None = None

    def do_POST(self):  # noqa: N802 (nombre que exige http.server)
        largo = int(self.headers["Content-Length"])
        type(self).recibido = json.loads(self.rfile.read(largo))
        type(self).autorizacion = self.headers.get("Authorization")
        datos = json.dumps(type(self).cuerpo).encode()
        self.send_response(type(self).estado)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(datos)))
        self.end_headers()
        self.wfile.write(datos)

    def log_message(self, *_):
        pass


@pytest.fixture
def servidor_llm(monkeypatch):
    servidor = HTTPServer(("127.0.0.1", 0), _Falso)
    hilo = threading.Thread(target=servidor.serve_forever, daemon=True)
    hilo.start()
    monkeypatch.setenv("OPENROUTER_API_KEY", "clave-de-prueba")
    monkeypatch.setenv("LLM_URL", f"http://127.0.0.1:{servidor.server_port}/chat")
    monkeypatch.setenv("LLM_MODELO", "modelo/prueba")
    _Falso.estado = 200
    yield _Falso
    servidor.shutdown()


def test_completar_manda_modelo_mensajes_y_clave(servidor_llm):
    servidor_llm.cuerpo = {"choices": [{"message": {"content": "  Hola  "}}]}

    texto = llm.completar([{"role": "user", "content": "hola"}], max_tokens=50)

    assert texto == "Hola"
    assert servidor_llm.autorizacion == "Bearer clave-de-prueba"
    assert servidor_llm.recibido["model"] == "modelo/prueba"
    assert servidor_llm.recibido["max_tokens"] == 50


@pytest.mark.parametrize(
    "estado, cuerpo",
    [
        (500, {"error": "caído"}),
        (401, {"error": "clave inválida"}),
        (200, {"choices": []}),
        (200, {"choices": [{"message": {"content": ""}}]}),
    ],
)
def test_completar_falla_como_no_disponible(servidor_llm, estado, cuerpo):
    servidor_llm.estado, servidor_llm.cuerpo = estado, cuerpo

    with pytest.raises(llm.LlmNoDisponible):
        llm.completar([{"role": "user", "content": "hola"}])


def test_completar_sin_clave_no_llama_a_nadie(monkeypatch):
    monkeypatch.delenv("OPENROUTER_API_KEY", raising=False)

    with pytest.raises(llm.LlmNoDisponible):
        llm.completar([{"role": "user", "content": "hola"}])
