import { useEffect, useRef, useState } from 'react'
import type { FormEvent, KeyboardEvent, ReactNode } from 'react'
import { BotIcon, SendIcon } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Textarea } from '@/components/ui/textarea'
import { cn } from '@/lib/utils'
import { ApiError } from '@/store'

import { usePreguntarAsistente } from '../api'
import type { MensajeAsistente } from '../types'

const PREGUNTA_MAXIMA = 500
/** Cuántos mensajes anteriores viajan con cada pregunta (el backend acepta hasta 10). */
const HISTORIAL_MAXIMO = 10

const PREGUNTAS_SUGERIDAS = [
  '¿Qué documentos necesito?',
  '¿Hasta cuándo puedo postular?',
  '¿Qué pasa si me devuelven la postulación?',
  '¿Cómo se calcula el puntaje?',
]

const SALUDO =
  'Hola, soy el asistente de la Beca Comedor. Puedo responder dudas sobre la convocatoria, los documentos, los ' +
  'estados de tu postulación y cómo usar el sistema. ¿En qué te ayudo?'

/** Un mensaje en pantalla: `noDisponible` marca el aviso de la IA caída, que no se manda como historial. */
interface MensajeVisible extends MensajeAsistente {
  noDisponible?: boolean
}

export interface ChatAsistenteProps {
  className?: string
}

/**
 * Chat del asistente de la convocatoria (CU-EXTRA-02). La conversación vive solo en esta pantalla: el backend no la
 * guarda y se pierde al salir. Con cada pregunta viajan los últimos mensajes para que el asistente entienda el
 * contexto.
 */
export function ChatAsistente({ className }: ChatAsistenteProps) {
  const preguntar = usePreguntarAsistente()
  const [mensajes, setMensajes] = useState<MensajeVisible[]>([])
  const [texto, setTexto] = useState('')
  const [error, setError] = useState<string | null>(null)
  const fin = useRef<HTMLDivElement>(null)

  useEffect(() => {
    // `scrollIntoView` no existe en jsdom (tests).
    fin.current?.scrollIntoView?.({ behavior: 'smooth', block: 'end' })
  }, [mensajes, preguntar.isPending])

  const enviar = (pregunta: string) => {
    const limpia = pregunta.trim()
    if (!limpia || preguntar.isPending) return
    const historial = mensajes
      .filter((m) => !m.noDisponible)
      .slice(-HISTORIAL_MAXIMO)
      .map(({ rol, texto: t }) => ({ rol, texto: t }))
    setError(null)
    setMensajes((actuales) => [...actuales, { rol: 'usuario', texto: limpia }])
    setTexto('')
    preguntar.mutate(
      { pregunta: limpia, historial },
      {
        onSuccess: (r) =>
          setMensajes((actuales) => [...actuales, { rol: 'asistente', texto: r.respuesta, noDisponible: !r.disponible }]),
        onError: (e) => {
          // La pregunta no llegó: se devuelve al cuadro de texto para reintentar.
          setMensajes((actuales) => actuales.slice(0, -1))
          setTexto(limpia)
          setError(e instanceof ApiError ? e.message : 'No se pudo enviar la pregunta. Revisa tu conexión.')
        },
      },
    )
  }

  const alEnviar = (e: FormEvent) => {
    e.preventDefault()
    enviar(texto)
  }

  const alTeclear = (e: KeyboardEvent<HTMLTextAreaElement>) => {
    // Enter envía; Shift+Enter hace un salto de línea.
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      enviar(texto)
    }
  }

  return (
    <div className={cn('flex min-h-0 flex-col gap-3', className)}>
      <div role="log" aria-label="Conversación con el asistente" aria-live="polite" className="flex min-h-0 flex-1 flex-col gap-3 overflow-y-auto pr-1">
        <Burbuja rol="asistente">{SALUDO}</Burbuja>
        {mensajes.length === 0 && (
          <div className="flex flex-wrap gap-2">
            {PREGUNTAS_SUGERIDAS.map((p) => (
              <Button key={p} type="button" variant="outline" size="sm" onClick={() => enviar(p)}>
                {p}
              </Button>
            ))}
          </div>
        )}
        {mensajes.map((m, i) => (
          <Burbuja key={i} rol={m.rol} noDisponible={m.noDisponible}>
            {m.texto}
          </Burbuja>
        ))}
        {preguntar.isPending && (
          <Burbuja rol="asistente">
            <span className="text-muted-foreground">Escribiendo…</span>
          </Burbuja>
        )}
        <div ref={fin} />
      </div>

      {error && (
        <p role="alert" className="rounded-md border border-destructive/30 bg-destructive/10 p-2 text-sm text-destructive">
          {error}
        </p>
      )}

      <form onSubmit={alEnviar} className="flex items-end gap-2">
        <label htmlFor="pregunta-asistente" className="sr-only">
          Tu pregunta
        </label>
        <Textarea
          id="pregunta-asistente"
          value={texto}
          maxLength={PREGUNTA_MAXIMA}
          rows={2}
          placeholder="Escribe tu pregunta…"
          onChange={(e) => setTexto(e.target.value)}
          onKeyDown={alTeclear}
          disabled={preguntar.isPending}
        />
        <Button type="submit" size="icon" aria-label="Enviar pregunta" disabled={!texto.trim() || preguntar.isPending}>
          <SendIcon />
        </Button>
      </form>
      <p className="text-xs text-muted-foreground">
        Las respuestas las genera una IA a partir de la convocatoria y puede equivocarse: lo oficial es lo que diga la
        DUBSS. No escribas tu CI ni otros datos personales.
      </p>
    </div>
  )
}

function Burbuja({
  rol,
  noDisponible,
  children,
}: {
  rol: MensajeAsistente['rol']
  noDisponible?: boolean
  children: ReactNode
}) {
  const esUsuario = rol === 'usuario'
  return (
    <div className={cn('flex gap-2', esUsuario ? 'justify-end' : 'justify-start')}>
      {!esUsuario && (
        <span aria-hidden className="mt-1 flex size-7 shrink-0 items-center justify-center rounded-full bg-primary text-primary-foreground">
          <BotIcon className="size-4" />
        </span>
      )}
      <p
        data-rol={rol}
        className={cn(
          'max-w-md rounded-2xl px-3 py-2 text-sm whitespace-pre-line',
          esUsuario ? 'bg-primary text-primary-foreground' : 'border border-border bg-card',
          noDisponible && 'border-warning/30 bg-warning/10',
        )}
      >
        {children}
      </p>
    </div>
  )
}
