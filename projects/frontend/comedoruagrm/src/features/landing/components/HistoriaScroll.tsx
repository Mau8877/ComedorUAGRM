import { motion, useInView, useMotionValueEvent, useScroll } from 'motion/react'
import { useRef, useState } from 'react'

import { cn } from '@/lib/utils'

import { CifraAnimada } from './CifraAnimada'
import { EscenarioCarpetas } from './EscenarioCarpetas'
import { ESCENAS } from './historia'

/** Alto de scroll que consume cada escena, en alturas de ventana. */
const VENTANAS_POR_ESCENA = 0.9

/** Relato con la pantalla fija: el avance del scroll decide la escena. */
export function HistoriaScroll() {
  const seccion = useRef<HTMLElement>(null)
  const visible = useInView(seccion, { amount: 'some', margin: '0px 0px -40% 0px' })
  const { scrollYProgress } = useScroll({ target: seccion, offset: ['start start', 'end end'] })
  const [indice, setIndice] = useState(0)

  useMotionValueEvent(scrollYProgress, 'change', (avance) => {
    setIndice(Math.min(ESCENAS.length - 1, Math.floor(avance * ESCENAS.length)))
  })

  function irA(destino: number) {
    const nodo = seccion.current
    if (!nodo) return
    const inicio = nodo.getBoundingClientRect().top + window.scrollY
    const recorrido = nodo.offsetHeight - window.innerHeight
    window.scrollTo({
      top: inicio + (recorrido * (destino + 0.5)) / ESCENAS.length,
      behavior: 'smooth',
    })
  }

  const escena = ESCENAS[indice]

  return (
    <section
      id="historia"
      ref={seccion}
      aria-label="Del papel a la preselección con IA"
      className="relative"
      style={{ height: `${(ESCENAS.length * VENTANAS_POR_ESCENA + 1) * 100}vh` }}
    >
      <div className="sticky top-0 flex h-screen flex-col justify-center gap-6 px-8 py-6">
        <div className="mx-auto grid w-full max-w-7xl flex-1 grid-cols-5 items-center gap-10">
          <motion.div
            key={escena.id}
            initial={{ opacity: 0, y: 30 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5, ease: 'easeOut' }}
            className="col-span-2 flex flex-col gap-4"
          >
            <p className="w-fit rounded-full bg-accent/15 px-4 py-1 text-sm font-medium text-accent">
              {indice + 1} · {escena.etiqueta}
            </p>
            <h2 className="font-heading text-3xl font-bold text-balance xl:text-5xl">
              {escena.titulo}
            </h2>
            <p className="text-base text-muted-foreground xl:text-lg">{escena.texto}</p>
            <p className="flex flex-col border-l-4 border-l-accent pl-4">
              <span className="font-heading text-5xl font-bold text-primary xl:text-7xl">
                <CifraAnimada valor={escena.cifra} />
              </span>
              <span className="text-sm text-muted-foreground">{escena.detalleCifra}</span>
            </p>
          </motion.div>

          <div
            className="col-span-3 rounded-2xl border border-border bg-card/60 p-5 shadow-lg"
            style={{ height: '74vh' }}
          >
            <EscenarioCarpetas escena={escena.id} visible={visible} />
          </div>
        </div>

        <nav aria-label="Escenas de la historia" className="mx-auto flex w-full max-w-7xl gap-3">
          {ESCENAS.map((e, i) => (
            <button
              key={e.id}
              type="button"
              onClick={() => irA(i)}
              aria-current={i === indice ? 'step' : undefined}
              className="group flex flex-1 cursor-pointer flex-col gap-1.5 text-left"
            >
              <span
                className={cn(
                  'h-1.5 rounded-full transition-colors duration-500',
                  i <= indice ? 'bg-accent' : 'bg-muted-foreground/25'
                )}
              />
              <span
                className={cn(
                  'text-xs group-hover:text-foreground',
                  i === indice ? 'font-semibold text-foreground' : 'text-muted-foreground'
                )}
              >
                {e.etiqueta}
              </span>
            </button>
          ))}
        </nav>
      </div>
    </section>
  )
}
