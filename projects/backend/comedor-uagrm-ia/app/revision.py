"""Revisión previa del formulario socioeconómico (CU-EXTRA-03), antes de enviar la postulación.

* Dos fuentes, que la pantalla distingue:
*   - «reglas»: comprobaciones fijas de coherencia entre respuestas (verificables y siempre
*     disponibles, aun sin LLM).
*   - «ia»: comentarios del LLM sobre lo que las reglas no cubren. Pueden equivocarse: son
*     sugerencias, no decisiones.
* Solo avisa: no bloquea el envío, no cambia datos y no toca el puntaje oficial (CU03).
! No se loguea el formulario.
"""

import json
import logging
import re

from app import llm
from app.schemas_asistente import (
    CAMPOS_REVISION,
    Observacion,
    ResultadoRevision,
    SolicitudRevision,
)

LOG = logging.getLogger(__name__)

MAXIMO_OBSERVACIONES_IA = 4
MENSAJE_MAXIMO = 300

# Rangos del formulario oficial (OpcionesSocioeconomicas.RANGOS_INGRESOS del core).
RANGOS_INGRESOS: dict[str, tuple[float, float]] = {
    "Menor de Bs. 2500": (0, 2500),
    "De Bs. 2501 a Bs. 4000": (2501, 4000),
    "De Bs. 4001 a Bs. 6000": (4001, 6000),
    "Más de Bs. 6000": (6000.01, float("inf")),
}

# Tolerancia (Bs.) al comparar el ingreso con el rango: un monto redondeado no es un error.
TOLERANCIA_RANGO = 100


def _vacio(texto: str | None) -> bool:
    return texto is None or not texto.strip()


def _es_hijo(parentesco: str | None) -> bool:
    return parentesco is not None and re.search(r"\bhij[oa]s?\b", parentesco.lower()) is not None


def _obs(campo: str, nivel: str, mensaje: str) -> Observacion:
    return Observacion(campo=campo, nivel=nivel, mensaje=mensaje, origen="reglas")


def revisar_reglas(f: SolicitudRevision) -> list[Observacion]:
    observaciones: list[Observacion] = []

    # Ingresos declarados frente al rango marcado.
    if f.ingresos_familiares is not None and f.rango_ingresos in RANGOS_INGRESOS:
        minimo, maximo = RANGOS_INGRESOS[f.rango_ingresos]
        monto = f.ingresos_familiares
        if monto < minimo - TOLERANCIA_RANGO or monto > maximo + TOLERANCIA_RANGO:
            observaciones.append(
                _obs(
                    "ingresosFamiliares",
                    "advertencia",
                    f"Declaraste ingresos familiares de Bs. {monto:,.2f}, pero marcaste el rango "
                    f"«{f.rango_ingresos}». Revisa cuál de los dos es el correcto.",
                )
            )

    if f.ingresos_familiares == 0 and _vacio(f.comentario):
        observaciones.append(
            _obs(
                "comentario",
                "sugerencia",
                "Declaraste Bs. 0 de ingresos familiares. Si es así, explica en el comentario cómo "
                "se sostiene tu hogar; sin esa explicación la DUBSS probablemente lo observe.",
            )
        )

    # Hijos frente al grupo familiar.
    hijos_en_grupo = sum(1 for m in f.grupo_familiar if _es_hijo(m.parentesco))
    if f.tiene_hijos is False and hijos_en_grupo > 0:
        observaciones.append(
            _obs(
                "tieneHijos",
                "advertencia",
                "Marcaste que no tienes hijos, pero en el grupo familiar hay personas con "
                "parentesco «hijo/hija». Revisa si son tus hijos o hermanos.",
            )
        )
    if f.tiene_hijos and f.cantidad_hijos == "1" and hijos_en_grupo >= 2:
        observaciones.append(
            _obs(
                "cantidadHijos",
                "advertencia",
                f"Marcaste 1 hijo, pero en el grupo familiar figuran {hijos_en_grupo} con "
                "parentesco «hijo/hija».",
            )
        )

    # Vivienda: patrimonio frente a tenencia.
    patrimonio, tenencia = f.patrimonio, f.tenencia_vivienda
    if patrimonio and tenencia:
        incoherente = (
            (patrimonio == "Vivienda alquilada" and tenencia != "Alquiler")
            or (patrimonio == "Vivienda en anticrético" and tenencia != "Anticrético")
            or (patrimonio == "Vivienda propia" and tenencia in ("Alquiler", "Anticrético"))
        )
        if incoherente:
            observaciones.append(
                _obs(
                    "tenenciaVivienda",
                    "advertencia",
                    f"En patrimonio marcaste «{patrimonio}», pero en tenencia de la vivienda "
                    f"«{tenencia}». Revisa que las dos respuestas describan la misma vivienda.",
                )
            )

    # Respuestas «sí» que piden un detalle.
    if f.otro_beneficio and _vacio(f.otro_beneficio_detalle):
        observaciones.append(
            _obs(
                "otroBeneficio",
                "advertencia",
                "Marcaste que recibes otro beneficio, pero no indicaste cuál. Agrega el detalle.",
            )
        )
    if f.discapacidad and _vacio(f.discapacidad_detalle):
        observaciones.append(
            _obs(
                "discapacidad",
                "advertencia",
                "Marcaste que tienes una discapacidad, pero no indicaste el tipo y grado. Agrega "
                "el detalle (y el respaldo, si la convocatoria lo pide).",
            )
        )

    # Situación de vulnerabilidad frente a otras respuestas.
    if (
        f.estado_vulnerabilidad == "Hogar monoparental"
        and f.dependencia_economica == "Ambos padres"
    ):
        observaciones.append(
            _obs(
                "estadoVulnerabilidad",
                "advertencia",
                "Marcaste «Hogar monoparental», pero también que dependes económicamente de ambos "
                "padres. Revisa cuál describe tu situación.",
            )
        )
    if (
        f.estado_vulnerabilidad == "Persona con discapacidad en el hogar"
        and not f.discapacidad
        and all(_vacio(m.observacion) for m in f.grupo_familiar)
        and _vacio(f.comentario)
    ):
        observaciones.append(
            _obs(
                "estadoVulnerabilidad",
                "sugerencia",
                "Marcaste que hay una persona con discapacidad en el hogar. Indica quién en la "
                "observación del grupo familiar o en el comentario.",
            )
        )

    # Grupo familiar.
    if not f.grupo_familiar:
        observaciones.append(
            _obs(
                "grupoFamiliar",
                "sugerencia",
                "No completaste el grupo familiar. Ayuda a la DUBSS a entender tu situación y a "
                "respaldar el número de dependientes.",
            )
        )
    elif f.dependientes is not None and f.dependientes > len(f.grupo_familiar):
        observaciones.append(
            _obs(
                "dependientes",
                "sugerencia",
                f"Declaraste {f.dependientes} dependientes, pero el grupo familiar tiene "
                f"{len(f.grupo_familiar)} personas. Revisa si falta alguien en la tabla.",
            )
        )

    return observaciones


INSTRUCCIONES_REVISION = """Revisas el formulario socioeconómico de un estudiante que postula a la \
Beca Comedor de la DUBSS (UAGRM), ANTES de que lo envíe, para que no se lo devuelvan por errores.

Recibes el formulario en JSON y las observaciones que ya encontraron las reglas automáticas.
Busca SOLO otras incoherencias o datos que probablemente la DUBSS observe (por ejemplo: \
ocupaciones o edades poco creíbles en el grupo familiar, una vivienda sin dormitorios, un \
comentario que contradice las respuestas). No repitas lo que ya dicen las reglas.

Reglas:
- No sugieras cambiar datos para obtener más puntaje; los datos deben ser verdaderos.
- No opines sobre si obtendrá la beca ni estimes puntajes.
- Si no ves nada más, devuelve una lista vacía.
- Máximo 4 observaciones, cada una de una o dos oraciones, en español y hablando de «tú».
- «campo» debe ser uno de: {campos}.
- «nivel»: «advertencia» si parece un error, «sugerencia» si es algo para completar o aclarar.

Responde SOLO con un JSON, sin texto alrededor, con esta forma:
{{"resumen": "una oración sobre el estado general del formulario", \
"observaciones": [{{"campo": "...", "nivel": "advertencia", "mensaje": "..."}}]}}"""


def _extraer_json(texto: str) -> dict:
    """El primer objeto JSON del texto (el LLM a veces lo envuelve en ```json ... ```)."""
    inicio, fin = texto.find("{"), texto.rfind("}")
    if inicio < 0 or fin <= inicio:
        raise ValueError("sin JSON")
    datos = json.loads(texto[inicio : fin + 1])
    if not isinstance(datos, dict):
        raise ValueError("no es un objeto")
    return datos


def interpretar_respuesta_llm(texto: str) -> tuple[str | None, list[Observacion]]:
    """Convierte la respuesta del LLM en observaciones; descarta lo que no cumple el formato."""
    datos = _extraer_json(texto)
    resumen = datos.get("resumen")
    resumen = resumen.strip()[:MENSAJE_MAXIMO] if isinstance(resumen, str) and resumen else None
    observaciones: list[Observacion] = []
    crudas = datos.get("observaciones")
    for item in crudas if isinstance(crudas, list) else []:
        if not isinstance(item, dict):
            continue
        mensaje = item.get("mensaje")
        if not isinstance(mensaje, str) or not mensaje.strip():
            continue
        campo = item.get("campo") if item.get("campo") in CAMPOS_REVISION else "general"
        nivel = (
            item.get("nivel")
            if item.get("nivel") in ("advertencia", "sugerencia")
            else "sugerencia"
        )
        observaciones.append(
            Observacion(
                campo=campo, nivel=nivel, mensaje=mensaje.strip()[:MENSAJE_MAXIMO], origen="ia"
            )
        )
        if len(observaciones) == MAXIMO_OBSERVACIONES_IA:
            break
    return resumen, observaciones


def revisar(formulario: SolicitudRevision) -> ResultadoRevision:
    reglas = revisar_reglas(formulario)
    mensajes = [
        {
            "role": "system",
            "content": INSTRUCCIONES_REVISION.format(campos=", ".join(CAMPOS_REVISION)),
        },
        {
            "role": "user",
            "content": json.dumps(
                {
                    "formulario": formulario.model_dump(by_alias=True, exclude_none=True),
                    "observacionesDeLasReglas": [o.mensaje for o in reglas],
                },
                ensure_ascii=False,
            ),
        },
    ]
    try:
        resumen, de_ia = interpretar_respuesta_llm(
            llm.completar(mensajes, max_tokens=700, temperatura=0)
        )
    except llm.LlmNoDisponible:
        return ResultadoRevision(observaciones=reglas, resumen=None, ia_disponible=False)
    except (ValueError, json.JSONDecodeError):
        LOG.warning("La respuesta del LLM en la revisión previa no es un JSON válido")
        return ResultadoRevision(observaciones=reglas, resumen=None, ia_disponible=False)
    return ResultadoRevision(observaciones=reglas + de_ia, resumen=resumen, ia_disponible=True)
