import { animate, useInView, useReducedMotion } from 'motion/react'
import { useEffect, useRef } from 'react'

import { formatearCifra } from './historia'

/** Número que cuenta desde el valor anterior hasta el nuevo cuando está a la vista. */
export function CifraAnimada({ valor, desde = 0 }: { valor: number; desde?: number }) {
  const ref = useRef<HTMLSpanElement>(null)
  const anterior = useRef(desde)
  const visible = useInView(ref, { once: true })
  const sinMovimiento = useReducedMotion()

  useEffect(() => {
    const nodo = ref.current
    if (!nodo || !visible) return
    if (sinMovimiento) {
      nodo.textContent = formatearCifra(valor)
      anterior.current = valor
      return
    }
    const control = animate(anterior.current, valor, {
      duration: 1.2,
      ease: 'easeOut',
      onUpdate: (actual) => {
        anterior.current = actual
        nodo.textContent = formatearCifra(actual)
      },
    })
    return () => control.stop()
  }, [valor, visible, sinMovimiento])

  // * El lector de pantalla recibe siempre el valor final, no los intermedios del conteo.
  return (
    <>
      <span ref={ref} aria-hidden className="tabular-nums">
        {formatearCifra(desde)}
      </span>
      <span className="sr-only">{formatearCifra(valor)}</span>
    </>
  )
}
