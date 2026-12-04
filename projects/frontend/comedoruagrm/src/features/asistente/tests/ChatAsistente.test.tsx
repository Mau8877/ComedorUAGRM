import { screen, waitFor } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('@/store', async (original) => ({
  ...(await original<object>()),
  apiClient: (await import('./clienteSimulado')).cliente,
}))

import { ApiError } from '@/store'

import { ChatAsistente } from '../components/ChatAsistente'
import { cliente } from './clienteSimulado'
import { montar } from './montar'

function responder(respuesta: string, disponible = true) {
  cliente.post.mockResolvedValueOnce({ data: { disponible, respuesta } })
}

describe('ChatAsistente', () => {
  beforeEach(() => cliente.post.mockReset())

  it('saluda y ofrece preguntas sugeridas', () => {
    montar(<ChatAsistente />)

    expect(screen.getByText(/soy el asistente de la Beca Comedor/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: '¿Qué documentos necesito?' })).toBeInTheDocument()
    expect(screen.getByText(/puede equivocarse/)).toBeInTheDocument()
  })

  it('envía la pregunta escrita y muestra la respuesta', async () => {
    responder('Necesitas tu carnet de identidad.')
    const { user } = montar(<ChatAsistente />)

    await user.type(screen.getByLabelText('Tu pregunta'), '  ¿Qué necesito?  ')
    await user.click(screen.getByRole('button', { name: 'Enviar pregunta' }))

    expect(await screen.findByText('Necesitas tu carnet de identidad.')).toBeInTheDocument()
    expect(screen.getByText('¿Qué necesito?')).toBeInTheDocument()
    expect(cliente.post).toHaveBeenCalledWith('/asistente/preguntar', { pregunta: '¿Qué necesito?', historial: [] })
    expect(screen.getByLabelText('Tu pregunta')).toHaveValue('')
    // Las sugerencias desaparecen una vez empezada la conversación.
    expect(screen.queryByRole('button', { name: '¿Qué documentos necesito?' })).not.toBeInTheDocument()
  })

  it('una sugerencia se envía al tocarla y la siguiente pregunta lleva el historial', async () => {
    responder('Hasta el 14/03.')
    responder('Sí, puedes guardar un borrador.')
    const { user } = montar(<ChatAsistente />)

    await user.click(screen.getByRole('button', { name: '¿Hasta cuándo puedo postular?' }))
    await screen.findByText('Hasta el 14/03.')
    await user.type(screen.getByLabelText('Tu pregunta'), '¿Puedo guardar y seguir después?{Enter}')

    await screen.findByText('Sí, puedes guardar un borrador.')
    expect(cliente.post).toHaveBeenLastCalledWith('/asistente/preguntar', {
      pregunta: '¿Puedo guardar y seguir después?',
      historial: [
        { rol: 'usuario', texto: '¿Hasta cuándo puedo postular?' },
        { rol: 'asistente', texto: 'Hasta el 14/03.' },
      ],
    })
  })

  it('el aviso de «no disponible» se muestra pero no viaja como historial', async () => {
    responder('El asistente no está disponible en este momento.', false)
    responder('Ahora sí.')
    const { user } = montar(<ChatAsistente />)

    await user.type(screen.getByLabelText('Tu pregunta'), 'Hola{Enter}')
    await screen.findByText('El asistente no está disponible en este momento.')
    await user.type(screen.getByLabelText('Tu pregunta'), 'Hola de nuevo{Enter}')

    await screen.findByText('Ahora sí.')
    expect(cliente.post).toHaveBeenLastCalledWith('/asistente/preguntar', {
      pregunta: 'Hola de nuevo',
      historial: [{ rol: 'usuario', texto: 'Hola' }],
    })
  })

  it('si la pregunta no llega, la devuelve al cuadro de texto y muestra el error', async () => {
    cliente.post.mockRejectedValueOnce(new ApiError('ERR_SYS_01', 'Los datos enviados no son válidos'))
    const { user } = montar(<ChatAsistente />)

    await user.type(screen.getByLabelText('Tu pregunta'), 'Hola{Enter}')

    expect(await screen.findByRole('alert')).toHaveTextContent('Los datos enviados no son válidos')
    await waitFor(() => expect(screen.getByLabelText('Tu pregunta')).toHaveValue('Hola'))
  })

  it('no envía una pregunta vacía', async () => {
    const { user } = montar(<ChatAsistente />)

    await user.type(screen.getByLabelText('Tu pregunta'), '   {Enter}')

    expect(screen.getByRole('button', { name: 'Enviar pregunta' })).toBeDisabled()
    expect(cliente.post).not.toHaveBeenCalled()
  })
})
