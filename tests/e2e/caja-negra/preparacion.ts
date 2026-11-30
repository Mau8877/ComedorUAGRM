import type { APIRequestContext } from '@playwright/test'
import { PASS, USUARIOS } from './util'

// Preparación por API de las pruebas de caja negra de la persona B: deja el sistema en la precondición de
// cada caso (no forma parte de lo que se prueba, que se hace por la interfaz).
export const API = process.env.API_URL || 'http://localhost:8080/api/v1'
export const CONV_POSTULACION = '[CN] Convocatoria de postulación'
const GESTION_POSTULACION = '[CN] Gestión de pruebas de postulación'

type Sobre<T> = { status: string; data: T }

export async function token(request: APIRequestContext, correo: string, contrasena = PASS) {
  const r = await request.post(`${API}/auth/login`, { data: { correo, contrasena } })
  if (!r.ok()) throw new Error(`login ${correo}: ${r.status()} ${await r.text()}`)
  return ((await r.json()) as Sobre<{ accessToken: string }>).data.accessToken
}

async function api<T>(request: APIRequestContext, tk: string, metodo: 'get' | 'post', ruta: string, data?: unknown) {
  const r = await request[metodo](`${API}${ruta}`, { headers: { Authorization: `Bearer ${tk}` }, data })
  if (!r.ok()) throw new Error(`${metodo.toUpperCase()} ${ruta}: ${r.status()} ${await r.text()}`)
  return ((await r.json()) as Sobre<T>).data
}

type Fila = { codigo: string; nombre?: string; etiqueta?: string; estado?: string }

/**
 * Convocatoria abierta con documentos requeridos (Carnet de identidad y Certificado de ingresos, obligatorios),
 * que cierra antes que E01 para que «Nueva postulación» la elija. Idempotente.
 */
export async function asegurarConvocatoriaPostulacion(request: APIRequestContext) {
  const tk = await token(request, USUARIOS.admin)
  const convs = await api<Fila[]>(request, tk, 'get', `/convocatorias?page=1&pageSize=50&search=${encodeURIComponent('[CN] Convocatoria de postulación')}`)
  const existente = convs.find((c) => c.nombre === CONV_POSTULACION)
  if (existente) return existente
  const gestiones = await api<Fila[]>(request, tk, 'get', `/gestiones-academicas?page=1&pageSize=100`)
  const gestion = gestiones.find((g) => g.etiqueta === GESTION_POSTULACION)
    ?? await api<Fila>(request, tk, 'post', '/gestiones-academicas',
      { etiqueta: GESTION_POSTULACION, fechaInicio: '2026-11-01', fechaFin: '2027-06-30' })
  const tipos = await api<Fila[]>(request, tk, 'get', '/tipos-documento?page=1&pageSize=100')
  const tipo = (re: RegExp) => {
    const t = tipos.find((x) => re.test(x.nombre ?? ''))
    if (!t) throw new Error(`no hay tipo de documento ${re}`)
    return t.codigo
  }
  const conv = await api<Fila>(request, tk, 'post', '/convocatorias', {
    nombre: CONV_POSTULACION, gestionCodigo: gestion.codigo, fechaApertura: '2026-11-01', fechaCierre: '2026-12-15',
    cupos: 10, puntajeMinimo: 40, cantidadFinalistas: 12,
    documentos: [{ tipoDocumentoCodigo: tipo(/carnet/i), obligatorio: true },
      { tipoDocumentoCodigo: tipo(/ingreso/i), obligatorio: true }],
  })
  await api(request, tk, 'post', `/convocatorias/${conv.codigo}/abrir`)
  return conv
}

/** Registra un postulante nuevo (CI, correo y registro universitario únicos) y devuelve su correo. */
export async function nuevoPostulante(request: APIRequestContext, etiqueta: string) {
  const sufijo = `${Date.now()}`.slice(-7)
  const carreras = ((await (await request.get(`${API}/carreras`)).json()) as Sobre<Fila[]>).data
  const carrera = carreras.find((c) => /Inform/i.test(c.nombre ?? '')) ?? carreras[0]
  const correo = `cn.${etiqueta}.${sufijo}@prueba.local`
  const r = await request.post(`${API}/auth/registro`, {
    data: {
      nombres: 'Lucía', apellidos: `Prueba ${etiqueta.toUpperCase()}`, ci: `9${sufijo}`,
      registroUniversitario: `2${sufijo}${sufijo.slice(-1)}`, carreraCodigo: carrera.codigo, telefono: '70000000',
      correo, contrasena: PASS, confirmacionContrasena: PASS,
    },
  })
  if (!r.ok()) throw new Error(`registro: ${r.status()} ${await r.text()}`)
  return correo
}
