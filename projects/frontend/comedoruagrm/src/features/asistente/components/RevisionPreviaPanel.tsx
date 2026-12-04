import { useState } from 'react'
import { SparklesIcon } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import { ApiError } from '@/store'

import { useRevisarFormulario } from '../api'
import type { ObservacionRevision, RevisionPrevia } from '../types'

/** Cómo se llama en pantalla cada campo del formulario socioeconómico al que puede apuntar una observación. */
const ETIQUETAS_CAMPOS: Record<string, string> = {
  ingresosFamiliares: 'Ingresos familiares',
  dependientes: 'Dependientes',
  procedencia: 'Procedencia',
  patrimonio: 'Patrimonio',
  estadoVulnerabilidad: 'Estado de vulnerabilidad',
  promedioAcademico: 'Promedio académico',
  dependenciaEconomica: 'Dependencia económica',
  ocupacionSosten: 'Ocupación de quien te sostiene',
  rangoIngresos: 'Rango de ingresos',
  tieneHijos: 'Hijos',
  cantidadHijos: 'Cantidad de hijos',
  grupoFamiliar: 'Grupo familiar',
  tenenciaVivienda: 'Tenencia de la vivienda',
  infraestructura: 'Infraestructura de la vivienda',
  otroBeneficio: 'Otro beneficio',
  discapacidad: 'Discapacidad',
  comentario: 'Comentario',
  general: 'General',
}

export interface RevisionPreviaPanelProps {
  /**
   * El formulario tal como está, con la forma del cuerpo del borrador (CU-17); `null` si algún campo tiene un valor
   * que no se puede interpretar (entonces se pide corregirlo primero).
   */
  obtenerFormulario: () => object | null
  /** Vuelve al formulario para corregir. */
  onIrAlFormulario?: () => void
}

/**
 * «Revisión previa con IA» (CU-EXTRA-03): antes de enviar, revisa si hay respuestas incoherentes entre sí o datos
 * que la DUBSS probablemente observe. Solo avisa: no guarda nada, no cambia el puntaje y no impide enviar.
 */
export function RevisionPreviaPanel({ obtenerFormulario, onIrAlFormulario }: RevisionPreviaPanelProps) {
  const revisar = useRevisarFormulario()
  const [resultado, setResultado] = useState<RevisionPrevia | null>(null)
  const [error, setError] = useState<string | null>(null)

  const pedirRevision = () => {
    const formulario = obtenerFormulario()
    if (!formulario) {
      setResultado(null)
      setError('Hay un campo con un valor no válido. Corrígelo en el formulario y vuelve a revisar.')
      return
    }
    setError(null)
    revisar.mutate(formulario, {
      onSuccess: setResultado,
      onError: (e) => {
        setResultado(null)
        setError(e instanceof ApiError ? e.message : 'No se pudo hacer la revisión. Revisa tu conexión.')
      },
    })
  }

  return (
    <section aria-label="Revisión previa con IA" className="flex flex-col gap-3 rounded-2xl border border-border bg-card p-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="flex flex-col gap-1">
          <h2 className="flex items-center gap-2 text-base font-medium">
            <SparklesIcon className="size-4 text-primary" aria-hidden />
            Revisión previa con IA
          </h2>
          <p className="text-sm text-muted-foreground">
            Antes de enviar, revisa si alguna respuesta es incoherente o puede hacer que te devuelvan la postulación.
            Es solo una ayuda: no cambia tu puntaje ni impide enviar.
          </p>
        </div>
        <Button variant="outline" onClick={pedirRevision} disabled={revisar.isPending}>
          {revisar.isPending ? 'Revisando…' : resultado ? 'Revisar de nuevo' : 'Revisar mis respuestas'}
        </Button>
      </div>

      {error && (
        <p role="alert" className="rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">
          {error}
        </p>
      )}

      {resultado && <Resultado resultado={resultado} onIrAlFormulario={onIrAlFormulario} />}
    </section>
  )
}

function Resultado({ resultado, onIrAlFormulario }: { resultado: RevisionPrevia; onIrAlFormulario?: () => void }) {
  if (!resultado.disponible) {
    return (
      <p role="status" className="rounded-md border border-warning/30 bg-warning/10 p-3 text-sm">
        La revisión no está disponible en este momento. Puedes enviar tu postulación igual.
      </p>
    )
  }

  const advertencias = resultado.observaciones.filter((o) => o.nivel === 'advertencia').length

  return (
    <div role="status" className="flex flex-col gap-3">
      {resultado.observaciones.length === 0 ? (
        <p className="rounded-md border border-success/30 bg-success/10 p-3 text-sm text-success">
          ✓ No encontramos incoherencias en tus respuestas.
        </p>
      ) : (
        <p className="text-sm">
          Encontramos {resultado.observaciones.length}{' '}
          {resultado.observaciones.length === 1 ? 'punto para revisar' : 'puntos para revisar'}
          {advertencias > 0 && ` (${advertencias} ${advertencias === 1 ? 'parece un error' : 'parecen errores'})`}.
        </p>
      )}
      {resultado.resumen && <p className="text-sm text-muted-foreground">{resultado.resumen}</p>}

      {resultado.observaciones.length > 0 && (
        <ul className="flex flex-col gap-2">
          {resultado.observaciones.map((o, i) => (
            <Observacion key={i} observacion={o} />
          ))}
        </ul>
      )}

      {!resultado.iaDisponible && (
        <p className="text-xs text-muted-foreground">
          Solo se hicieron las comprobaciones automáticas: la IA no respondió esta vez.
        </p>
      )}

      {resultado.observaciones.length > 0 && onIrAlFormulario && (
        <div>
          <Button variant="outline" size="sm" onClick={onIrAlFormulario}>
            Corregir en el formulario
          </Button>
        </div>
      )}
    </div>
  )
}

function Observacion({ observacion }: { observacion: ObservacionRevision }) {
  const esAdvertencia = observacion.nivel === 'advertencia'
  return (
    <li
      className={cn(
        'flex flex-col gap-1 rounded-md border p-3 text-sm',
        esAdvertencia ? 'border-warning/30 bg-warning/10' : 'border-info/30 bg-info/10',
      )}
    >
      <div className="flex flex-wrap items-center gap-2 text-xs">
        <span className={cn('font-medium', esAdvertencia ? 'text-warning' : 'text-info')}>
          {esAdvertencia ? 'Advertencia' : 'Sugerencia'}
        </span>
        <span className="text-muted-foreground">·</span>
        <span className="font-medium">{ETIQUETAS_CAMPOS[observacion.campo] ?? observacion.campo}</span>
        <span className="text-muted-foreground">
          · {observacion.origen === 'ia' ? 'Sugerencia de la IA (puede equivocarse)' : 'Comprobación automática'}
        </span>
      </div>
      <p>{observacion.mensaje}</p>
    </li>
  )
}
