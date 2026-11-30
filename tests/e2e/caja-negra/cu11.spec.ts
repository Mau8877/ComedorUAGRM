import { test, type Page } from '@playwright/test'
import { anotar, cap, login, USUARIOS } from './util'
import { API, token } from './preparacion'

const CU = 'CU11'
const E08 = '01a22bee-6e2f-7a0e-bff6-5ed9e80ac213'
const texto = async (page: Page) => (await page.locator('main').innerText()).replace(/\s+/g, ' ')

// Precondición: la planilla de octubre de 2026 de E08 (60 registros digitales). Se genera una sola vez.
test.beforeAll(async ({ request }) => {
  const auth = { Authorization: `Bearer ${await token(request, USUARIOS.admin)}` }
  const lista = await request.get(`${API}/convocatorias/${E08}/planillas`, { headers: auth })
  if (!JSON.stringify(await lista.json()).includes('2026-10-01')) {
    const r = await request.post(`${API}/convocatorias/${E08}/planillas`, {
      headers: auth, data: { fechaDesde: '2026-10-01', fechaHasta: '2026-10-31' },
    })
    if (!r.ok()) throw new Error('No se pudo generar la planilla de octubre: ' + (await r.text()))
  }
})

async function cotejo(page: Page) {
  await login(page, USUARIOS.admin)
  await page.goto('/cotejo-asistencia')
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(4000)
  const selects = page.locator('main [role=combobox], main button[aria-haspopup]')
  await selects.nth(0).click()
  await page.getByRole('option', { name: /E08/ }).first().click()
  await page.waitForTimeout(2500)
  await selects.nth(1).click()
  await page.getByRole('option', { name: /01\/10\/2026/ }).first().click()
  await page.waitForTimeout(3000)
}

async function llenar(page: Page, total: string, coincidencias: string, obs?: string) {
  await page.locator('#cotejo-total').fill(total)
  await page.locator('#cotejo-coincidencias').fill(coincidencias)
  if (obs !== undefined) await page.locator('#cotejo-observaciones').fill(obs)
  await page.waitForTimeout(800)
  await page.locator('#cotejo-observaciones').scrollIntoViewIfNeeded()
}

async function guardar(page: Page) {
  await page.getByRole('button', { name: 'Guardar cotejo' }).click()
  await page.waitForTimeout(1200)
  const dlg = page.locator('[role=dialog]:visible,[role=alertdialog]:visible').filter({ hasNotText: 'Cerrar menú' })
  if (await dlg.count()) {
    anotar(CU, 'diálogo: ' + (await dlg.last().innerText()).replace(/\s+/g, ' ').slice(0, 300))
    await dlg.last().getByRole('button', { name: /Guardar|Confirmar|Registrar/ }).last().click()
  }
  await page.waitForTimeout(3000)
}

const resto = (t: string) => t.replace(/^.*?(Planilla del periodo)/, '$1')

test('CU11-A cotejo conforme', async ({ page }) => {
  await cotejo(page)
  await cap(page, CU, 'A-inicial')
  anotar(CU, 'A antes: ' + resto(await texto(page)).slice(0, 500))
  await llenar(page, '60', '60')
  await cap(page, CU, 'A-datos')
  anotar(CU, 'A formulario: ' + (await texto(page)).match(/Registrar cotejo.*?Guardar cotejo/)?.[0])
  await guardar(page)
  await page.getByText('Cotejos registrados').scrollIntoViewIfNeeded()
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: ' + (await texto(page)).match(/Cotejos registrados.*$/)?.[0].slice(0, 500))
})

test('CU11-B cotejo con discrepancias y observaciones', async ({ page }) => {
  await cotejo(page)
  await llenar(page, '60', '58', 'Dos firmas de la planilla física no coinciden con el registro digital (prueba)')
  await cap(page, CU, 'B-inicial')
  anotar(CU, 'B formulario: ' + (await texto(page)).match(/Registrar cotejo.*?Guardar cotejo/)?.[0])
  await guardar(page)
  await page.getByText('Cotejos registrados').scrollIntoViewIfNeeded()
  await cap(page, CU, 'B-final')
  anotar(CU, 'B: ' + (await texto(page)).match(/Cotejos registrados.*$/)?.[0].slice(0, 600))
})

test('CU11-C discrepancias sin observaciones', async ({ page }) => {
  await cotejo(page)
  await llenar(page, '60', '57')
  await cap(page, CU, 'C-inicial')
  await guardar(page)
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: ' + (await texto(page)).match(/Registrar cotejo.*?Cotejos registrados/)?.[0])
})

test('CU11-D coincidencias mayores que el total', async ({ page }) => {
  await cotejo(page)
  await llenar(page, '60', '65')
  await cap(page, CU, 'D-inicial')
  await guardar(page)
  await cap(page, CU, 'D-final')
  anotar(CU, 'D: ' + (await texto(page)).match(/Registrar cotejo.*?Cotejos registrados/)?.[0])
})
