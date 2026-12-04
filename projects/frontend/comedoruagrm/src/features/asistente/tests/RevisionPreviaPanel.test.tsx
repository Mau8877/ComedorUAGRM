import { screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('@/store', async (original) => ({
  ...(await original<object>()),
  apiClient: (await import('./clienteSimulado')).cliente,
}))

import { RevisionPreviaPanel } from '../components/RevisionPreviaPanel'
import type { RevisionPrevia } from '../types'
import { cliente } from './clienteSimulado'
import { montar } from './montar'

const FORMULARIO = { dependientes: 3, complementarios: { otroBeneficio: true } }

function responder(resultado: Partial<RevisionPrevia>) {
  cliente.post.mockResolvedValueOnce({
    data: { disponible: true, iaDisponible: true, resumen: null, observaciones: [], ...resultado },
  })
}

describe('RevisionPreviaPanel', () => {
  beforeEach(() => cliente.post.mockReset())

  it('manda el formulario y muestra cada observación con su nivel, su campo y su origen', async () => {
    responder({
      resumen: 'Casi listo.',
      observaciones: [
        { campo: 'otroBeneficio', nivel: 'advertencia', mensaje: 'Indica cuál beneficio.', origen: 'reglas' },
        { campo: 'grupoFamiliar', nivel: 'sugerencia', mensaje: 'Revisa la edad.', origen: 'ia' },
      ],
    })
    const irAlFormulario = vi.fn()
    const { user } = montar(<RevisionPreviaPanel obtenerFormulario={() => FORMULARIO} onIrAlFormulario={irAlFormulario} />)

    await user.click(screen.getByRole('button', { name: 'Revisar mis respuestas' }))

    expect(await screen.findByText('Indica cuál beneficio.')).toBeInTheDocument()
    expect(cliente.post).toHaveBeenCalledWith('/asistente/revisar-formulario', FORMULARIO)
    expect(screen.getByText(/Encontramos 2 puntos para revisar \(1 parece un error\)/)).toBeInTheDocument()
    expect(screen.getByText('Casi listo.')).toBeInTheDocument()
    expect(screen.getByText('Otro beneficio')).toBeInTheDocument()
    expect(screen.getByText('Grupo familiar')).toBeInTheDocument()
    expect(screen.getByText('Advertencia')).toBeInTheDocument()
    expect(screen.getByText(/Comprobación automática/)).toBeInTheDocument()
    expect(screen.getByText(/Sugerencia de la IA \(puede equivocarse\)/)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Corregir en el formulario' }))
    expect(irAlFormulario).toHaveBeenCalled()
    expect(screen.getByRole('button', { name: 'Revisar de nuevo' })).toBeInTheDocument()
  })

  it('sin observaciones lo dice, sin botón para corregir', async () => {
    responder({})
    const { user } = montar(<RevisionPreviaPanel obtenerFormulario={() => FORMULARIO} onIrAlFormulario={vi.fn()} />)

    await user.click(screen.getByRole('button', { name: 'Revisar mis respuestas' }))

    expect(await screen.findByText(/No encontramos incoherencias/)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Corregir en el formulario' })).not.toBeInTheDocument()
  })

  it('avisa cuando solo se hicieron las comprobaciones automáticas', async () => {
    responder({ iaDisponible: false })
    const { user } = montar(<RevisionPreviaPanel obtenerFormulario={() => FORMULARIO} />)

    await user.click(screen.getByRole('button', { name: 'Revisar mis respuestas' }))

    expect(await screen.findByText(/Solo se hicieron las comprobaciones automáticas/)).toBeInTheDocument()
  })

  it('si la revisión no está disponible, dice que se puede enviar igual', async () => {
    responder({ disponible: false, iaDisponible: false })
    const { user } = montar(<RevisionPreviaPanel obtenerFormulario={() => FORMULARIO} />)

    await user.click(screen.getByRole('button', { name: 'Revisar mis respuestas' }))

    expect(await screen.findByText(/no está disponible en este momento. Puedes enviar tu postulación igual/)).toBeInTheDocument()
  })

  it('con un valor no válido en el formulario no llama al backend y pide corregirlo', async () => {
    const { user } = montar(<RevisionPreviaPanel obtenerFormulario={() => null} />)

    await user.click(screen.getByRole('button', { name: 'Revisar mis respuestas' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Hay un campo con un valor no válido')
    expect(cliente.post).not.toHaveBeenCalled()
  })
})
