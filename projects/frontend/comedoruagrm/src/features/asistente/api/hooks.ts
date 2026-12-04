import { useMutation } from '@tanstack/react-query'

import type { PreguntaAsistenteRequest } from '../types'
import { preguntarAsistenteApi, revisarFormularioApi } from './asistenteApi'

// * Son `useMutation` aunque no escriben nada: cada pregunta o revisión es una llamada nueva al LLM, que no tiene
// * sentido cachear ni reintentar sola. Por eso esta feature no tiene `keys.ts`.

/** Manda una pregunta al asistente de la convocatoria (CU-EXTRA-02). */
export function usePreguntarAsistente() {
  return useMutation({ mutationFn: (cuerpo: PreguntaAsistenteRequest) => preguntarAsistenteApi(cuerpo) })
}

/** Pide la revisión previa del formulario (CU-EXTRA-03). */
export function useRevisarFormulario() {
  return useMutation({ mutationFn: (formulario: object) => revisarFormularioApi(formulario) })
}
