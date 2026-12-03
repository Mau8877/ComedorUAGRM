import { useSyncExternalStore } from 'react'

// * La historia con pantalla fija necesita ancho y alto de laptop o proyector, y que la
// * persona no haya pedido reducir el movimiento. En cualquier otro caso va la versión simple.
const CONSULTA =
  '(min-width: 1024px) and (min-height: 560px) and (prefers-reduced-motion: no-preference)'

function suscribir(alCambiar: () => void) {
  const media = window.matchMedia?.(CONSULTA)
  media?.addEventListener('change', alCambiar)
  return () => media?.removeEventListener('change', alCambiar)
}

export function useHistoriaAnimada() {
  return useSyncExternalStore(
    suscribir,
    () => window.matchMedia?.(CONSULTA).matches ?? false,
    () => false
  )
}
