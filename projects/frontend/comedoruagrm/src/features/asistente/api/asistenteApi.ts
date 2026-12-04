import { apiClient } from '@/store'

import type { PreguntaAsistenteRequest, RespuestaAsistente, RevisionPrevia } from '../types'

export async function preguntarAsistenteApi(cuerpo: PreguntaAsistenteRequest): Promise<RespuestaAsistente> {
  const respuesta = await apiClient.post<RespuestaAsistente>('/asistente/preguntar', cuerpo)
  return respuesta.data
}

/**
 * Revisa el formulario tal como está en pantalla (el mismo cuerpo del borrador, CU-17). Recibe `object` para no
 * depender de los tipos de la feature de postulaciones (que es la que usa esta revisión).
 */
export async function revisarFormularioApi(formulario: object): Promise<RevisionPrevia> {
  const respuesta = await apiClient.post<RevisionPrevia>('/asistente/revisar-formulario', formulario)
  return respuesta.data
}
