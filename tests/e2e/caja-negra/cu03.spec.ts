import { execSync } from 'node:child_process'
import { test } from '@playwright/test'
import { anotar, cap, login, USUARIOS } from './util'
import { CONV_POSTULACION } from './preparacion'
import { abrirNuevaPostulacion, postularCompleto, texto } from './postulacion'

const CU = 'CU03'
const ia = (accion: 'stop' | 'start') => execSync(`docker ${accion} comedor-uagrm-ia`, { stdio: 'ignore' })

async function misPostulaciones(page: import('@playwright/test').Page) {
  await page.goto('/mis-postulaciones')
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(3000)
}

test('CU03-A consultar la precalificación de una postulación calificada', async ({ page }) => {
  await login(page, USUARIOS.admin)
  await page.goto('/lista-priorizada')
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(4000)
  await page.locator('[aria-label="Convocatoria"]').first().click()
  await page.getByRole('option', { name: new RegExp(CONV_POSTULACION.replace(/[[\]]/g, '\\$&')) }).first().click()
  await page.waitForTimeout(3000)
  await cap(page, CU, 'A-inicial')
  anotar(CU, 'A: lista: ' + (await texto(page)).slice(0, 500))
  await page.locator('main table tbody tr').first().getByRole('button', { name: 'Ver' }).click()
  await page.waitForTimeout(2500)
  await cap(page, CU, 'A-detalle')
  await page.getByRole('button', { name: /precalificación/i }).first().click()
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(4000)
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: precalificación: ' + (await texto(page)).slice(0, 900))
})

test('CU03-B el módulo de IA no responde: la postulación queda pendiente', async ({ page, request }) => {
  test.setTimeout(600_000)
  ia('stop')
  try {
    await abrirNuevaPostulacion(page, request, 'cu03b')
    await postularCompleto(page)
    anotar(CU, 'B: comprobante: ' + (await texto(page)).match(/Postulación enviada[^]{0,90}/)?.[0])
    await page.waitForTimeout(8000)
    await misPostulaciones(page)
    await cap(page, CU, 'B-final')
    anotar(CU, 'B: con la IA detenida: ' + (await texto(page)).slice(0, 400))
  } finally {
    ia('start')
  }
  // C: con la IA de nuevo disponible, el reintento automático (cada 5 minutos) la califica sin intervención.
  let estado = ''
  for (let i = 0; i < 16; i++) {
    await page.waitForTimeout(30_000)
    await misPostulaciones(page)
    estado = await texto(page)
    if (/calificada/i.test(estado)) break
  }
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: tras reanudar la IA: ' + estado.slice(0, 400))
})
