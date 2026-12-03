import { describe, expect, it } from 'vitest'

import {
  CARPETAS,
  CIFRAS,
  FINALISTAS,
  formatearCifra,
  PUNTAJE_EJEMPLO,
} from '../components/historia'

describe('historia de la landing', () => {
  it('dibuja las proporciones del problema, una carpeta por cada 100', () => {
    expect(CARPETAS).toHaveLength(CIFRAS.recibidas / 100)
    expect(CARPETAS.filter((c) => c.revisadaAMano)).toHaveLength(CIFRAS.revisadasManual / 100)
    expect(CARPETAS.filter((c) => c.finalista)).toHaveLength(FINALISTAS)
    expect(CARPETAS.filter((c) => c.becada)).toHaveLength(CIFRAS.cupos / 100)
  })

  it('sigue una postulación que nadie abrió y que queda primera al evaluar todas', () => {
    const ejemplo = CARPETAS.find((c) => c.ejemplo)
    expect(ejemplo).toMatchObject({ revisadaAMano: false, puesto: 0, becada: true })
    expect(ejemplo?.puntaje).toBe(PUNTAJE_EJEMPLO)
  })

  it('no puntúa por encima de la escala de la IA (70)', () => {
    expect(Math.max(...CARPETAS.map((c) => c.puntaje))).toBeLessThanOrEqual(70)
  })

  it('separa los miles con punto', () => {
    expect(formatearCifra(20000)).toBe('20.000')
    expect(formatearCifra(900)).toBe('900')
  })
})
