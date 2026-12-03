import { ArrowRightIcon } from 'lucide-react'

import { Aparecer } from './Aparecer'
import { CifraAnimada } from './CifraAnimada'
import { CIFRAS, formatearCifra } from './historia'

const INDICADORES = [
  { titulo: 'Postulantes evaluados', antes: CIFRAS.revisadasManual, despues: CIFRAS.recibidas },
  { titulo: 'Postulantes sin evaluación', antes: CIFRAS.sinRevisarManual, despues: 0 },
  { titulo: 'Carpetas pedidas en físico', antes: CIFRAS.recibidas, despues: CIFRAS.finalistas },
]

export function Comparativa() {
  return (
    <section aria-labelledby="titulo-comparativa" className="bg-header text-header-foreground">
      <div className="mx-auto max-w-5xl px-4 py-16">
        <Aparecer>
          <h2 id="titulo-comparativa" className="text-center font-heading text-3xl md:text-4xl">
            El cambio, en números
          </h2>
        </Aparecer>
        <ul className="mt-10 grid gap-4 md:grid-cols-3">
          {INDICADORES.map((indicador, i) => (
            <li key={indicador.titulo}>
              <Aparecer
                retraso={i * 0.15}
                className="flex h-full flex-col items-center gap-3 rounded-2xl bg-header-foreground/10 p-6 text-center"
              >
                <h3 className="text-sm text-header-foreground/80">{indicador.titulo}</h3>
                <p className="font-heading text-5xl font-bold">
                  <CifraAnimada desde={indicador.antes} valor={indicador.despues} />
                </p>
                <p className="flex items-center gap-2 text-sm text-header-foreground/70">
                  Antes: {formatearCifra(indicador.antes)}
                  <ArrowRightIcon className="size-4" aria-hidden />
                  con ComedorU
                </p>
              </Aparecer>
            </li>
          ))}
        </ul>
        <p className="mt-8 text-center text-xs text-header-foreground/70">
          Cifras aproximadas de una gestión académica ordinaria; los cupos (cerca de{' '}
          {formatearCifra(CIFRAS.cupos)}) varían según el presupuesto. La columna «con ComedorU» es
          la proyección del sistema propuesto.
        </p>
      </div>
    </section>
  )
}
