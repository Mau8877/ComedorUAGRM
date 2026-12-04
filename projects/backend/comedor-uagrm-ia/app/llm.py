"""Cliente del modelo de lenguaje (LLM) vía OpenRouter, para el asistente y la revisión previa.

* OpenRouter expone la API de «chat completions» compatible con OpenAI; se usa `urllib` de la
* biblioteca estándar para no sumar dependencias.
* Sin `OPENROUTER_API_KEY` el LLM queda «no disponible»: el asistente lo avisa y la revisión previa
* devuelve solo las comprobaciones por reglas. Nada de esto toca el puntaje oficial (CU03).
! Nunca se loguea el contenido de los mensajes (pueden traer datos del formulario).
"""

import json
import logging
import os
import urllib.error
import urllib.request
from dataclasses import dataclass

LOG = logging.getLogger(__name__)

URL_POR_DEFECTO = "https://openrouter.ai/api/v1/chat/completions"
MODELO_POR_DEFECTO = "anthropic/claude-haiku-5.5"


class LlmNoDisponible(Exception):
    """No hay clave configurada, o el proveedor no respondió o respondió con error."""


@dataclass(frozen=True)
class ConfiguracionLlm:
    clave: str | None
    modelo: str
    url: str
    timeout_segundos: float

    @property
    def configurado(self) -> bool:
        return bool(self.clave)


def configuracion() -> ConfiguracionLlm:
    """Se lee en cada llamada: así los tests (y un cambio del `.env`) no dependen del arranque."""
    return ConfiguracionLlm(
        clave=os.environ.get("OPENROUTER_API_KEY") or None,
        modelo=os.environ.get("LLM_MODELO") or MODELO_POR_DEFECTO,
        url=os.environ.get("LLM_URL") or URL_POR_DEFECTO,
        timeout_segundos=float(os.environ.get("LLM_TIMEOUT_SEGUNDOS", "25")),
    )


def completar(
    mensajes: list[dict[str, str]], *, max_tokens: int = 600, temperatura: float = 0.2
) -> str:
    """Manda la conversación al LLM y devuelve el texto de la respuesta.

    Lanza `LlmNoDisponible` si no hay clave, si el proveedor falla o si la respuesta no trae texto.
    """
    config = configuracion()
    if not config.configurado:
        raise LlmNoDisponible("OPENROUTER_API_KEY no está configurada")
    cuerpo = json.dumps(
        {
            "model": config.modelo,
            "messages": mensajes,
            "max_tokens": max_tokens,
            "temperature": temperatura,
        }
    ).encode("utf-8")
    pedido = urllib.request.Request(
        config.url,
        data=cuerpo,
        method="POST",
        headers={
            "Authorization": f"Bearer {config.clave}",
            "Content-Type": "application/json",
            # Cabecera opcional de OpenRouter que identifica la aplicación (sin datos personales).
            "X-Title": "ComedorUAGRM",
        },
    )
    try:
        with urllib.request.urlopen(pedido, timeout=config.timeout_segundos) as respuesta:
            datos = json.loads(respuesta.read().decode("utf-8"))
    except urllib.error.HTTPError as error:
        LOG.warning("El LLM respondió con error", extra={"status": error.code})
        raise LlmNoDisponible(f"El LLM respondió HTTP {error.code}") from error
    except (urllib.error.URLError, TimeoutError, OSError, ValueError) as error:
        LOG.warning("El LLM no respondió", extra={"tipo": type(error).__name__})
        raise LlmNoDisponible("El LLM no respondió") from error

    try:
        texto = datos["choices"][0]["message"]["content"]
    except (KeyError, IndexError, TypeError) as error:
        raise LlmNoDisponible("La respuesta del LLM no trae texto") from error
    if not isinstance(texto, str) or not texto.strip():
        raise LlmNoDisponible("La respuesta del LLM está vacía")
    return texto.strip()
