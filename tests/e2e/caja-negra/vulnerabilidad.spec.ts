import { execFileSync } from 'node:child_process'
import fs from 'node:fs'
import path from 'node:path'
import { test, type APIRequestContext } from '@playwright/test'
import { anotar, cap, login, USUARIOS } from './util'
import { API, nuevoPostulante, token } from './preparacion'
import { ARCHIVOS, abrirNuevaPostulacion, adjuntar, continuar, llenarPaso2 } from './postulacion'

// Pruebas de vulnerabilidad (cap. 9, 9.3.3). Se ejecutan en orden; la V12 (límite de peticiones) va al final
// porque deja la IP sin cupo durante unos segundos. Resultados en docs/pruebas-caja-negra/capturas/VUL/.
const V = 'VUL'
test.describe.configure({ mode: 'serial' })

const resumen = async (r: import('@playwright/test').APIResponse) => {
  const cuerpo = await r.text()
  let error = ''
  try { const j = JSON.parse(cuerpo); error = `${j.error ?? ''} «${j.message ?? ''}»` } catch { error = cuerpo.slice(0, 120) }
  return `HTTP ${r.status()} ${error}`
}
const bearer = (tk: string) => ({ Authorization: `Bearer ${tk}` })
const psql = (sql: string) => execFileSync('docker', ['exec', 'comedor-uagrm-postgres', 'sh', '-c',
  `psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Atc "${sql}"`]).toString().trim()

test('V01 acceso a un recurso protegido sin token', async ({ request }) => {
  anotar(V, 'V01: GET /bitacora sin Authorization → ' + await resumen(await request.get(`${API}/bitacora`)))
})

test('V02 token de acceso alterado', async ({ request }) => {
  const tk = await token(request, USUARIOS.admin)
  const [h, p, s] = tk.split('.')
  // Se cambia el rol dentro del payload sin volver a firmar, y por separado se altera la firma.
  const payload = JSON.parse(Buffer.from(p, 'base64url').toString())
  const alterado = `${h}.${Buffer.from(JSON.stringify({ ...payload, sub: '00000000-0000-0000-0000-000000000000' })).toString('base64url')}.${s}`
  const firma = `${h}.${p}.${s.slice(0, -4)}AAAA`
  anotar(V, 'V02: payload alterado → ' + await resumen(await request.get(`${API}/bitacora`, { headers: bearer(alterado) }))
    + ' · firma alterada → ' + await resumen(await request.get(`${API}/bitacora`, { headers: bearer(firma) }))
    + ' · token válido → ' + (await request.get(`${API}/bitacora`, { headers: bearer(tk) })).status())
})

test('V03 rol sin permiso sobre funciones del Administrador', async ({ request }) => {
  const becado = await token(request, 'becado.vigente@prueba.local')
  const personal = await token(request, 'personal.comedor@prueba.local')
  anotar(V, 'V03: postulante GET /bitacora → ' + await resumen(await request.get(`${API}/bitacora`, { headers: bearer(becado) }))
    + ' · personal del comedor GET /bitacora → ' + await resumen(await request.get(`${API}/bitacora`, { headers: bearer(personal) }))
    + ' · postulante POST /asistencias/buscar-becado → ' + await resumen(await request.post(`${API}/asistencias/buscar-becado`,
      { headers: bearer(becado), data: { ci: 'P0000006' } })))
})

test('V04 refresh token reutilizado después de cerrar sesión', async ({ request }) => {
  const r = await request.post(`${API}/auth/login`, { data: { correo: 'becado.vigente@prueba.local', contrasena: '123123123' } })
  const { refreshToken, accessToken } = (await r.json()).data
  const salida = await request.post(`${API}/auth/logout`, { headers: bearer(accessToken), data: { refreshToken } })
  anotar(V, 'V04: logout → HTTP ' + salida.status() + ' · refresh con el token cerrado → '
    + await resumen(await request.post(`${API}/auth/refresh`, { data: { refreshToken } })))
})

test('V05 inyección SQL en el inicio de sesión', async ({ request }) => {
  const intentos = [`' OR '1'='1' --`, `admin@dubss.com' --`, `admin@dubss.com'; DROP TABLE usuario; --`]
  const salidas = []
  for (const correo of intentos) {
    salidas.push(`«${correo}» → ` + await resumen(await request.post(`${API}/auth/login`, { data: { correo, contrasena: `' OR '1'='1` } })))
  }
  anotar(V, 'V05: ' + salidas.join(' · ') + ' · tabla usuario intacta: ' + psql('select count(*) from usuario') + ' filas')
})

test('V06 inyección SQL en un filtro de búsqueda', async ({ request }) => {
  const tk = await token(request, USUARIOS.admin)
  const total = async (search?: string) => {
    const r = await request.get(`${API}/bitacora`, { headers: bearer(tk), params: search ? { search } : {} })
    return r.ok() ? `HTTP ${r.status()} total=${(await r.json()).meta?.totalItems}` : await resumen(r)
  }
  anotar(V, `V06: sin filtro → ${await total()} · search «' OR 1=1 --» → ${await total(`' OR 1=1 --`)}`
    + ` · search «%' UNION SELECT password_hash FROM usuario --» → ${await total(`%' UNION SELECT password_hash FROM usuario --`)}`)
})

test('V07 script almacenado en el nombre (XSS)', async ({ page, request }) => {
  const sufijo = `${Date.now()}`.slice(-7)
  const carreras = (await (await request.get(`${API}/carreras`)).json()).data
  const correo = `cn.xss.${sufijo}@prueba.local`
  const r = await request.post(`${API}/auth/registro`, {
    data: {
      nombres: '<img src=x onerror=alert(1)>', apellidos: '<script>alert("xss")</script>', ci: `9${sufijo}`,
      registroUniversitario: `2${sufijo}${sufijo.slice(-1)}`, carreraCodigo: carreras[0].codigo, telefono: '70000000',
      correo, contrasena: '123123123', confirmacionContrasena: '123123123',
    },
  })
  anotar(V, 'V07: registro con etiquetas HTML en el nombre → HTTP ' + r.status())
  let alerta = false
  page.on('dialog', async (d) => { alerta = true; await d.dismiss() })
  if (r.ok()) {
    await login(page, correo)
    await page.goto('/perfil')
    await page.waitForTimeout(4000)
    await cap(page, V, 'V07-final')
    anotar(V, 'V07: se ejecutó algún script (alert) = ' + alerta + ' · cabecera: '
      + (await page.locator('body').innerText()).replace(/\s+/g, ' ').slice(0, 200))
  }
})

test('V08 archivo disfrazado con otra extensión', async ({ page, request }) => {
  await abrirNuevaPostulacion(page, request, 'vul08')
  await continuar(page)
  await llenarPaso2(page)
  await continuar(page)
  const disfrazado = { name: 'certificado-ingresos.pdf', mimeType: 'application/pdf',
    buffer: fs.readFileSync(path.join(ARCHIVOS, 'carnet.png')) }
  const d = await adjuntar(page, 0, disfrazado)
  await d.getByRole('button', { name: 'Adjuntar documento' }).click()
  await page.waitForTimeout(2500)
  await cap(page, V, 'V08-final')
  anotar(V, 'V08: PNG con nombre .pdf y tipo application/pdf → '
    + (await page.locator('body').innerText()).replace(/\s+/g, ' ').match(/[^.]*(formato|corresponde|permitido)[^.]*\./i)?.[0])
})

test('V09 fuerza bruta sobre una cuenta', async ({ request }) => {
  const correo = await nuevoPostulante(request, 'vul09')
  const salidas = []
  for (let i = 1; i <= 6; i++) {
    const r = await request.post(`${API}/auth/login`, { data: { correo, contrasena: `incorrecta${i}` } })
    salidas.push(`#${i} ${(await resumen(r)).replace(/«.*»/, '')}`)
  }
  const correcta = await request.post(`${API}/auth/login`, { data: { correo, contrasena: '123123123' } })
  anotar(V, 'V09: ' + salidas.join(' · ') + ' · con la contraseña correcta → ' + await resumen(correcta)
    + ' · bloqueado_hasta=' + psql(`select bloqueado_hasta from usuario where correo='${correo}'`))
})

test('V10 origen no autorizado (CORS)', async ({ request }) => {
  const pre = async (origen: string) => {
    const r = await request.fetch(`${API}/auth/login`, { method: 'OPTIONS', headers: {
      Origin: origen, 'Access-Control-Request-Method': 'POST', 'Access-Control-Request-Headers': 'content-type' } })
    return `HTTP ${r.status()} Access-Control-Allow-Origin=${r.headers()['access-control-allow-origin'] ?? '(ausente)'}`
  }
  anotar(V, `V10: origen http://sitio-malicioso.example → ${await pre('http://sitio-malicioso.example')}`
    + ` · origen http://localhost:5173 → ${await pre('http://localhost:5173')}`)
})

test('V11 contraseñas almacenadas', async () => {
  anotar(V, 'V11: ' + psql(`select correo || ' → ' || left(password_hash, 7) || '… (' || length(password_hash) || ' caracteres)' from usuario where correo in ('admin@dubss.com','becado.vigente@prueba.local')`).replace(/\n/g, ' · ')
    + ' · contraseñas en texto plano: ' + psql(`select count(*) from usuario where password_hash = '123123123'`))
})

test('V12 límite de peticiones por IP', async ({ request }) => {
  const codigos: Record<number, number> = {}
  let primera429 = ''
  for (let i = 1; i <= 130; i++) {
    const r = await request.get(`${API}/carreras`)
    codigos[r.status()] = (codigos[r.status()] ?? 0) + 1
    if (r.status() === 429 && !primera429) primera429 = `petición #${i}: ` + await resumen(r)
  }
  anotar(V, 'V12: 130 peticiones seguidas a GET /carreras → ' + JSON.stringify(codigos) + ' · ' + primera429)
})
