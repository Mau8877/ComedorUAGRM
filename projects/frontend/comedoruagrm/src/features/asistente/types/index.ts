// Contrato del backend de las ayudas con IA para el postulante: AsistenteController (CU-EXTRA-02 y CU-EXTRA-03).

/** Un mensaje de la conversación con el asistente. */
export interface MensajeAsistente {
  rol: 'usuario' | 'asistente'
  texto: string
}

/** El cuerpo de `POST /asistente/preguntar`: la pregunta y los mensajes anteriores (el servidor no los guarda). */
export interface PreguntaAsistenteRequest {
  pregunta: string
  historial: MensajeAsistente[]
}

/** `disponible: false` si la IA no respondió; entonces `respuesta` es un aviso fijo. */
export interface RespuestaAsistente {
  disponible: boolean
  respuesta: string
}

export type NivelObservacion = 'advertencia' | 'sugerencia'

/** Una observación de la revisión previa del formulario. */
export interface ObservacionRevision {
  /** El campo del formulario al que apunta (mismo nombre que en el cuerpo del borrador) o `general`. */
  campo: string
  nivel: NivelObservacion
  mensaje: string
  /** `reglas`: comprobación automática fija; `ia`: comentario del LLM, que puede equivocarse. */
  origen: 'reglas' | 'ia'
}

/** El resultado de `POST /asistente/revisar-formulario`. */
export interface RevisionPrevia {
  /** `false` si el módulo de IA no respondió: no hay observaciones que mostrar. */
  disponible: boolean
  /** `false` si solo se hicieron las comprobaciones automáticas (el LLM no respondió). */
  iaDisponible: boolean
  resumen: string | null
  observaciones: ObservacionRevision[]
}
