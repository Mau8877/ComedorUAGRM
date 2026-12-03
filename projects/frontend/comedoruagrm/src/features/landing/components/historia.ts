/**
 * Datos y geometría de la historia con scroll de la landing.
 *
 * * Las cifras salen del planteamiento del problema de la documentación de grado
 * * (gestión académica ordinaria, varían según el presupuesto). Cada carpeta
 * * dibujada representa 100, así 20.000 / 8.000 / 2.700 / 900 dan enteros.
 * * Las posiciones y puntajes son ilustrativos y deterministas: no son datos reales.
 */

export const CIFRAS = {
  recibidas: 20_000,
  revisadasManual: 8_000,
  sinRevisarManual: 12_000,
  finalistas: 2_700,
  cupos: 900,
} as const

export const CARPETAS_POR_ICONO = 100
const TOTAL = CIFRAS.recibidas / CARPETAS_POR_ICONO
const REVISADAS = CIFRAS.revisadasManual / CARPETAS_POR_ICONO
export const FINALISTAS = CIFRAS.finalistas / CARPETAS_POR_ICONO
const BECAS = CIFRAS.cupos / CARPETAS_POR_ICONO

export const COLUMNAS = 20
const FILAS = TOTAL / COLUMNAS
const MARGEN_SUPERIOR = 14
const ALTO_FILA = (100 - MARGEN_SUPERIOR) / FILAS

/** Puntaje de la postulación de ejemplo que se sigue durante toda la historia (escala 0 a 70). */
export const PUNTAJE_EJEMPLO = 68
/** Lugar que ocupa la postulación de ejemplo antes de ordenar: a media pila, entre las no abiertas. */
const INDICE_EJEMPLO = 112

export interface Posicion {
  /** Porcentaje del ancho del escenario. */
  x: number
  /** Porcentaje del alto del escenario. */
  y: number
  giro: number
}

export interface Carpeta {
  id: number
  ejemplo: boolean
  puntaje: number
  /** Puesto en la lista priorizada, desde 0. */
  puesto: number
  revisadaAMano: boolean
  finalista: boolean
  becada: boolean
  enPila: Posicion
  enOrdenDeLlegada: Posicion
  enListaPriorizada: Posicion
}

function generadorAleatorio(semilla: number) {
  let estado = semilla
  return () => {
    estado = (estado + 0x6d2b79f5) | 0
    let t = Math.imul(estado ^ (estado >>> 15), 1 | estado)
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296
  }
}

function celda(indice: number): Posicion {
  return {
    x: (indice % COLUMNAS) * (100 / COLUMNAS) + 0.5,
    y: MARGEN_SUPERIOR + Math.floor(indice / COLUMNAS) * ALTO_FILA,
    giro: 0,
  }
}

function posicionEnPila(azar: () => number): Posicion {
  const x = 48 + (azar() - azar()) * 46
  const altura = 62 * (1 - ((x - 48) / 50) ** 2) + 4
  return { x, y: 90 - azar() * altura, giro: (azar() - 0.5) * 80 }
}

function construirCarpetas(): Carpeta[] {
  const azar = generadorAleatorio(2026)
  const ids = Array.from({ length: TOTAL }, (_, id) => id)

  const puntajes = ids.map((id) =>
    id === INDICE_EJEMPLO ? PUNTAJE_EJEMPLO : 8 + Math.floor(azar() * 59)
  )
  const orden = [...ids].sort((a, b) => puntajes[b] - puntajes[a] || a - b)
  const puestos = new Map(orden.map((id, puesto) => [id, puesto]))

  const revisadas = new Set(
    ids
      .filter((id) => id !== INDICE_EJEMPLO)
      .map((id) => ({ id, clave: azar() }))
      .sort((a, b) => a.clave - b.clave)
      .slice(0, REVISADAS)
      .map((c) => c.id)
  )

  // * El séptimo puesto no recibe beca a propósito: la auditoría de la DUBSS decide, no el puntaje.
  const puestosBecados = new Set(
    Array.from({ length: BECAS + 1 }, (_, puesto) => puesto).filter((puesto) => puesto !== 6)
  )

  return ids.map((id) => {
    const puesto = puestos.get(id) ?? 0
    return {
      id,
      ejemplo: id === INDICE_EJEMPLO,
      puntaje: puntajes[id],
      puesto,
      revisadaAMano: revisadas.has(id),
      finalista: puesto < FINALISTAS,
      becada: puestosBecados.has(puesto),
      enPila: posicionEnPila(azar),
      enOrdenDeLlegada: celda(id),
      enListaPriorizada: celda(puesto),
    }
  })
}

export const CARPETAS = construirCarpetas()

export type EscenaId = 'llegada' | 'manual' | 'ia' | 'orden' | 'decision'

export interface Escena {
  id: EscenaId
  etiqueta: string
  titulo: string
  texto: string
  cifra: number
  detalleCifra: string
}

export const ESCENAS: Escena[] = [
  {
    id: 'llegada',
    etiqueta: 'El problema',
    titulo: 'Cada gestión, una montaña de carpetas',
    texto:
      'Miles de estudiantes entregan su documentación en físico para pedir la Beca Comedor. Cada carpeta es una persona esperando una respuesta.',
    cifra: CIFRAS.recibidas,
    detalleCifra: 'carpetas recibidas, aproximadamente',
  },
  {
    id: 'manual',
    etiqueta: 'La revisión manual',
    titulo: 'La mayoría nunca se abre',
    texto:
      'Revisando a mano solo se llega a unas 8.000, por orden de llegada o al azar. Alguien con mucha necesidad puede quedar fuera sin que nadie lea su caso.',
    cifra: CIFRAS.sinRevisarManual,
    detalleCifra: 'postulantes sin evaluación (60 %)',
  },
  {
    id: 'ia',
    etiqueta: 'Preselección con IA',
    titulo: 'La IA precalifica todas',
    texto:
      'La postulación es en línea y cada una recibe un puntaje de vulnerabilidad explicable, de 0 a 70. Ninguna se queda esperando en la pila.',
    cifra: CIFRAS.recibidas,
    detalleCifra: 'postulaciones evaluadas (100 %)',
  },
  {
    id: 'orden',
    etiqueta: 'Lista priorizada',
    titulo: 'Quien más lo necesita, primero',
    texto:
      'Las postulaciones se ordenan por puntaje. Solo las mejor ubicadas, unas tres por cada cupo, entregan la carpeta física.',
    cifra: CIFRAS.finalistas,
    detalleCifra: 'carpetas en físico en lugar de 20.000',
  },
  {
    id: 'decision',
    etiqueta: 'La decisión',
    titulo: 'La IA ordena. La DUBSS decide.',
    texto:
      'El personal de la DUBSS audita cada expediente finalista y adjudica las becas con respaldo y dejando registro de cada paso.',
    cifra: CIFRAS.cupos,
    detalleCifra: 'becas, aproximadamente, según el presupuesto',
  },
]

export function formatearCifra(valor: number) {
  return String(Math.round(valor)).replace(/\B(?=(\d{3})+(?!\d))/g, '.')
}
