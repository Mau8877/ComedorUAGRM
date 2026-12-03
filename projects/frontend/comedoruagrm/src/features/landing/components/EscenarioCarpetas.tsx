import { CheckIcon } from 'lucide-react'

import { cn } from '@/lib/utils'

import { CARPETAS, COLUMNAS, PUNTAJE_EJEMPLO } from './historia'
import type { Carpeta, EscenaId, Posicion } from './historia'

function posicion(carpeta: Carpeta, escena: EscenaId, visible: boolean): Posicion {
  if (!visible) return { ...carpeta.enPila, y: -30 }
  if (escena === 'llegada') return carpeta.enPila
  if (escena === 'manual' || escena === 'ia') return carpeta.enOrdenDeLlegada
  return carpeta.enListaPriorizada
}

function colorPorPuntaje(puntaje: number) {
  if (puntaje >= 55) return 'bg-accent'
  if (puntaje >= 35) return 'bg-warning'
  return 'bg-info'
}

function apariencia(carpeta: Carpeta, escena: EscenaId) {
  switch (escena) {
    case 'llegada':
      // * El borde separa una carpeta de otra dentro de la pila.
      return cn(
        'border border-card/70 shadow-md',
        carpeta.id % 3 === 0 ? 'bg-warning' : 'bg-warning/75'
      )
    case 'manual':
      if (carpeta.ejemplo) return 'bg-warning'
      return carpeta.revisadaAMano ? 'bg-primary' : 'bg-muted-foreground/25'
    case 'ia':
      return colorPorPuntaje(carpeta.puntaje)
    case 'orden':
      return cn(colorPorPuntaje(carpeta.puntaje), !carpeta.finalista && 'opacity-35')
    case 'decision':
      if (carpeta.becada) return 'bg-success'
      return carpeta.finalista ? 'bg-primary/70' : 'bg-muted-foreground/20'
  }
}

function retraso(carpeta: Carpeta, escena: EscenaId) {
  if (escena === 'ia') return (carpeta.id % COLUMNAS) * 80
  if (escena === 'llegada') return carpeta.id * 5
  return (carpeta.id % 40) * 8
}

const ROTULOS: Record<EscenaId, string> = {
  llegada: 'Una de estas carpetas es la de alguien que necesita mucho la beca',
  manual: 'Esta carpeta nunca se abrió',
  ia: `Evaluada: ${PUNTAJE_EJEMPLO} / 70`,
  orden: `Puesto 1 de la lista · ${PUNTAJE_EJEMPLO} / 70`,
  decision: 'Expediente auditado: beca adjudicada',
}

const LEYENDAS: Record<EscenaId, { color: string; texto: string }[]> = {
  llegada: [{ color: 'bg-warning/80', texto: 'Carpeta en físico' }],
  manual: [
    { color: 'bg-primary', texto: 'Revisada' },
    { color: 'bg-muted-foreground/25', texto: 'Sin abrir' },
  ],
  ia: [
    { color: 'bg-accent', texto: 'Necesidad alta' },
    { color: 'bg-warning', texto: 'Media' },
    { color: 'bg-info', texto: 'Menor' },
  ],
  orden: [
    { color: 'bg-accent', texto: 'Finalistas' },
    { color: 'bg-info/35', texto: 'Evaluadas, en la lista' },
  ],
  decision: [
    { color: 'bg-success', texto: 'Becadas' },
    { color: 'bg-primary/70', texto: 'Finalistas auditados' },
  ],
}

const ejemplo = CARPETAS.find((c) => c.ejemplo) as Carpeta

/** Las 200 carpetas del relato; se reacomodan con transiciones CSS al cambiar de escena. */
export function EscenarioCarpetas({ escena, visible }: { escena: EscenaId; visible: boolean }) {
  const destino = posicion(ejemplo, escena, true)
  const alaDerecha = destino.x < 50

  return (
    <div className="flex h-full flex-col gap-3">
      {/* * container-type permite ubicar las carpetas en cqw/cqh y animar solo `transform`. */}
      <div aria-hidden className="relative flex-1" style={{ containerType: 'size' }}>
        {CARPETAS.map((carpeta) => {
          const { x, y, giro } = posicion(carpeta, escena, visible)
          const resaltada = carpeta.ejemplo && escena !== 'llegada'
          return (
            <span
              key={carpeta.id}
              className={cn(
                'absolute top-0 left-0 flex items-center justify-center rounded-sm shadow-sm transition-all duration-700 ease-in-out',
                apariencia(carpeta, escena),
                !visible && 'opacity-0',
                resaltada && 'z-10 opacity-100 ring-4 ring-foreground'
              )}
              style={{
                width: '4cqw',
                height: '6.2cqh',
                transform: `translate(${x}cqw, ${y}cqh) rotate(${giro}deg) scale(${resaltada ? 1.25 : 1})`,
                transitionDelay: `${retraso(carpeta, escena)}ms`,
              }}
            >
              {/* * Pestaña del folder */}
              <span className="absolute -top-1 left-0 h-1 w-1/2 rounded-t-sm bg-inherit" />
              {escena === 'decision' && carpeta.becada ? (
                <CheckIcon className="size-3 text-success-foreground" />
              ) : null}
            </span>
          )
        })}

        {escena !== 'llegada' && visible ? (
          <div
            key={escena}
            className="absolute z-20 animate-in rounded-full bg-foreground px-4 py-1.5 text-sm font-medium whitespace-nowrap text-background shadow-lg fade-in zoom-in-90 fill-mode-both delay-700 duration-500"
            style={{
              top: `calc(${destino.y}cqh - 2.75rem)`,
              ...(alaDerecha ? { left: `${destino.x}cqw` } : { right: `${96 - destino.x}cqw` }),
            }}
          >
            {ROTULOS[escena]}
          </div>
        ) : null}

        {escena === 'ia' ? (
          <span className="landing-escaneo absolute inset-y-0 left-0 z-10 w-1 rounded-full bg-info shadow-2xl" />
        ) : null}
      </div>

      <ul className="flex flex-wrap items-center justify-center gap-x-5 gap-y-1 text-sm text-muted-foreground">
        {LEYENDAS[escena].map((l) => (
          <li key={l.texto} className="flex items-center gap-2">
            <span className={cn('size-3 rounded-sm', l.color)} aria-hidden />
            {l.texto}
          </li>
        ))}
        <li className="italic">Cada carpeta dibujada representa 100 · ejemplo ilustrativo</li>
      </ul>
    </div>
  )
}
