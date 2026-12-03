import { Aparecer } from './Aparecer'
import { ESCENAS, formatearCifra } from './historia'

/** El mismo relato en tarjetas, para celular o cuando se pidió reducir el movimiento. */
export function HistoriaEstatica() {
  return (
    <section
      id="historia"
      aria-label="Del papel a la preselección con IA"
      className="mx-auto max-w-3xl px-4 py-14"
    >
      <ol className="flex flex-col gap-5">
        {ESCENAS.map((escena, i) => (
          <li key={escena.id}>
            <Aparecer className="flex flex-col gap-3 rounded-xl border border-border bg-card p-6 shadow-sm">
              <p className="w-fit rounded-full bg-accent/15 px-3 py-1 text-xs font-medium text-accent">
                {i + 1} · {escena.etiqueta}
              </p>
              <h2 className="font-heading text-2xl">{escena.titulo}</h2>
              <p className="text-muted-foreground">{escena.texto}</p>
              <p className="flex flex-col border-l-4 border-l-accent pl-3">
                <span className="font-heading text-4xl font-bold text-primary">
                  {formatearCifra(escena.cifra)}
                </span>
                <span className="text-sm text-muted-foreground">{escena.detalleCifra}</span>
              </p>
            </Aparecer>
          </li>
        ))}
      </ol>
    </section>
  )
}
