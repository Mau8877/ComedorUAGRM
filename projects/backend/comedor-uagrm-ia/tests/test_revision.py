"""Revisión previa del formulario (CU-EXTRA-03). El LLM se simula: nunca se llama a OpenRouter."""

import json

import pytest
from fastapi.testclient import TestClient

from app import llm
from app.main import app
from app.revision import interpretar_respuesta_llm, revisar_reglas
from app.schemas_asistente import SolicitudRevision

client = TestClient(app)
RUTA = "/api/v1/revision-formulario"

# Un formulario coherente: ninguna regla debería observarlo.
COHERENTE = {
    "ingresosFamiliares": 1800,
    "dependientes": 3,
    "procedencia": "Provincia",
    "patrimonio": "Vivienda alquilada",
    "estadoVulnerabilidad": "Hogar monoparental",
    "promedioAcademico": 70,
    "dependenciaEconomica": "Solo de padre o madre",
    "ocupacionSosten": "Comerciante minorista",
    "rangoIngresos": "Menor de Bs. 2500",
    "tieneHijos": False,
    "grupoFamiliar": [
        {"parentesco": "Madre", "edad": 45, "ocupacion": "Comerciante"},
        {"parentesco": "Hermano", "edad": 12, "ocupacion": "Estudiante"},
        {"parentesco": "Hermana", "edad": 9, "ocupacion": "Estudiante"},
    ],
    "tenenciaVivienda": "Alquiler",
    "otroBeneficio": False,
    "discapacidad": False,
}


def campos(formulario: dict) -> list[str]:
    return [o.campo for o in revisar_reglas(SolicitudRevision.model_validate(formulario))]


def test_un_formulario_coherente_no_tiene_observaciones():
    assert campos(COHERENTE) == []


@pytest.mark.parametrize(
    "cambio, campo",
    [
        ({"ingresosFamiliares": 5000}, "ingresosFamiliares"),
        ({"ingresosFamiliares": 0}, "comentario"),
        ({"grupoFamiliar": [{"parentesco": "Hijo", "edad": 3}] * 3}, "tieneHijos"),
        (
            {
                "tieneHijos": True,
                "cantidadHijos": "1",
                "grupoFamiliar": [{"parentesco": "hija"}, {"parentesco": "Hijo"}],
            },
            "cantidadHijos",
        ),
        ({"tenenciaVivienda": "Herencia"}, "tenenciaVivienda"),
        ({"patrimonio": "Vivienda propia"}, "tenenciaVivienda"),
        ({"otroBeneficio": True}, "otroBeneficio"),
        ({"discapacidad": True}, "discapacidad"),
        ({"dependenciaEconomica": "Ambos padres"}, "estadoVulnerabilidad"),
        ({"estadoVulnerabilidad": "Persona con discapacidad en el hogar"}, "estadoVulnerabilidad"),
        ({"grupoFamiliar": []}, "grupoFamiliar"),
        ({"dependientes": 8}, "dependientes"),
    ],
)
def test_cada_regla_detecta_su_incoherencia(cambio, campo):
    assert campo in campos({**COHERENTE, **cambio})


def test_el_rango_tolera_un_monto_redondeado():
    assert campos({**COHERENTE, "ingresosFamiliares": 2550}) == []


def test_un_formulario_vacio_solo_sugiere_el_grupo_familiar():
    assert campos({}) == ["grupoFamiliar"]


def test_sin_llm_devuelve_las_reglas_y_avisa(monkeypatch):
    monkeypatch.delenv("OPENROUTER_API_KEY", raising=False)

    respuesta = client.post(RUTA, json={**COHERENTE, "otroBeneficio": True})

    assert respuesta.status_code == 200
    cuerpo = respuesta.json()
    assert cuerpo["iaDisponible"] is False
    assert cuerpo["resumen"] is None
    assert [(o["campo"], o["origen"]) for o in cuerpo["observaciones"]] == [
        ("otroBeneficio", "reglas")
    ]


def test_con_llm_suma_sus_observaciones_despues_de_las_reglas(monkeypatch):
    enviado = {}

    def completar(mensajes, **_):
        enviado["contenido"] = json.loads(mensajes[1]["content"])
        return (
            '```json\n{"resumen": "Casi listo.", "observaciones": ['
            '{"campo": "grupoFamiliar", "nivel": "advertencia", "mensaje": "Revisa."}]}\n```'
        )

    monkeypatch.setattr(llm, "completar", completar)

    cuerpo = client.post(RUTA, json={**COHERENTE, "otroBeneficio": True}).json()

    assert cuerpo["iaDisponible"] is True
    assert cuerpo["resumen"] == "Casi listo."
    assert [(o["campo"], o["origen"]) for o in cuerpo["observaciones"]] == [
        ("otroBeneficio", "reglas"),
        ("grupoFamiliar", "ia"),
    ]
    # El LLM recibe el formulario y lo que ya dijeron las reglas, para no repetirlo.
    assert enviado["contenido"]["formulario"]["ingresosFamiliares"] == 1800
    assert len(enviado["contenido"]["observacionesDeLasReglas"]) == 1


def test_si_el_llm_no_devuelve_json_quedan_solo_las_reglas(monkeypatch):
    monkeypatch.setattr(llm, "completar", lambda *_, **__: "No encontré nada raro.")

    cuerpo = client.post(RUTA, json=COHERENTE).json()

    assert cuerpo == {"observaciones": [], "resumen": None, "iaDisponible": False}


def test_interpretar_descarta_y_corrige_lo_que_no_cumple_el_formato():
    texto = json.dumps(
        {
            "resumen": "Bien.",
            "observaciones": [
                {"campo": "inventado", "nivel": "grave", "mensaje": "Algo"},
                {"campo": "comentario", "nivel": "sugerencia", "mensaje": ""},
                "no es un objeto",
            ]
            + [{"campo": "comentario", "nivel": "sugerencia", "mensaje": "x"}] * 6,
        }
    )

    resumen, observaciones = interpretar_respuesta_llm(texto)

    assert resumen == "Bien."
    assert len(observaciones) == 4
    assert (observaciones[0].campo, observaciones[0].nivel) == ("general", "sugerencia")
    assert all(o.origen == "ia" for o in observaciones)


def test_rechaza_valores_fuera_de_rango_con_422():
    assert client.post(RUTA, json={"ingresosFamiliares": -1}).status_code == 422
    assert client.post(RUTA, json={"grupoFamiliar": [{}] * 11}).status_code == 422
