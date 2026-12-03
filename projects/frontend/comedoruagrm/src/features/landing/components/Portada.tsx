import { Link } from '@tanstack/react-router'
import { ChevronDownIcon, FolderIcon } from 'lucide-react'
import { motion, useScroll, useTransform } from 'motion/react'

import { ComedoruLogo } from '@/components/layout'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'

// * Carpetas decorativas de fondo: posición en %, y cuánto se desplazan con el scroll (parallax).
const FLOTANTES = [
  { left: 8, top: 18, tamano: 'size-14', giro: -18, recorrido: -220 },
  { left: 18, top: 68, tamano: 'size-9', giro: 14, recorrido: -120 },
  { left: 30, top: 8, tamano: 'size-8', giro: 24, recorrido: -320 },
  { left: 70, top: 10, tamano: 'size-10', giro: -10, recorrido: -160 },
  { left: 84, top: 28, tamano: 'size-16', giro: 20, recorrido: -280 },
  { left: 78, top: 70, tamano: 'size-11', giro: -22, recorrido: -90 },
  { left: 5, top: 46, tamano: 'size-7', giro: 8, recorrido: -360 },
  { left: 92, top: 56, tamano: 'size-8', giro: -6, recorrido: -200 },
]

function CarpetaFlotante({
  left,
  top,
  tamano,
  giro,
  recorrido,
  indice,
}: (typeof FLOTANTES)[number] & { indice: number }) {
  const { scrollY } = useScroll()
  const y = useTransform(scrollY, [0, 800], [0, recorrido])

  return (
    <motion.span className="absolute" style={{ left: `${left}%`, top: `${top}%`, y, rotate: giro }}>
      <FolderIcon
        className={cn('landing-flotar fill-warning/30 text-warning/60', tamano)}
        style={{ animationDelay: `${indice * -0.9}s` }}
      />
    </motion.span>
  )
}

const entrada = (retraso: number) => ({
  initial: { opacity: 0, y: 24 },
  animate: { opacity: 1, y: 0 },
  transition: { duration: 0.7, delay: retraso, ease: 'easeOut' as const },
})

export function Portada() {
  return (
    <section
      aria-labelledby="titulo-landing"
      className="relative flex items-center justify-center overflow-hidden bg-linear-to-br from-primary/15 via-background to-accent/10 px-4"
      style={{ minHeight: 'calc(100svh - 4rem)' }}
    >
      <div aria-hidden className="pointer-events-none absolute inset-0 hidden md:block">
        {FLOTANTES.map((f, i) => (
          <CarpetaFlotante key={i} indice={i} {...f} />
        ))}
      </div>

      <div className="relative flex max-w-4xl flex-col items-center gap-6 py-20 text-center">
        <motion.div {...entrada(0)}>
          <ComedoruLogo className="size-20 text-primary md:size-28" />
        </motion.div>
        <motion.p
          {...entrada(0.1)}
          className="rounded-full bg-accent/15 px-4 py-1 text-sm font-medium text-accent"
        >
          Beca Comedor · DUBSS · UAGRM
        </motion.p>
        <motion.h1
          {...entrada(0.2)}
          id="titulo-landing"
          className="font-heading text-4xl font-bold text-balance text-primary md:text-7xl"
        >
          Comedor universitario UAGRM
        </motion.h1>
        <motion.p {...entrada(0.35)} className="max-w-2xl text-lg text-muted-foreground md:text-xl">
          Que ninguna postulación se quede sin ser vista. Postula a la Beca Comedor en línea y sigue
          tu resultado desde un solo lugar.
        </motion.p>
        <motion.div {...entrada(0.5)} className="flex flex-wrap justify-center gap-3">
          <Button size="lg" nativeButton={false} render={<Link to="/login" />}>
            Iniciar sesión
          </Button>
          <Button size="lg" variant="outline" nativeButton={false} render={<Link to="/registro" />}>
            Crear cuenta
          </Button>
        </motion.div>
        <motion.a
          {...entrada(0.8)}
          href="#historia"
          onClick={(evento) => {
            evento.preventDefault()
            document.getElementById('historia')?.scrollIntoView({ behavior: 'smooth' })
          }}
          className="mt-6 flex flex-col items-center gap-1 text-sm text-muted-foreground hover:text-foreground"
        >
          Descubre por qué importa
          <ChevronDownIcon className="size-6 animate-bounce" aria-hidden />
        </motion.a>
      </div>
    </section>
  )
}
