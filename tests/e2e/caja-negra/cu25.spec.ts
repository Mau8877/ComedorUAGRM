import { test, type Page } from '@playwright/test'
import { anotar, cap, login, USUARIOS } from './util'

const CU = 'CU25'
const texto = async (page: Page) => (await page.locator('body').innerText()).replace(/\s+/g, ' ')

async function bitacora(page: Page, cuenta = USUARIOS.admin) {
  await login(page, cuenta)
  await page.goto('/bitacora')
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(4000)
}
const tabla = async (page: Page) => (await texto(page)).replace(/^.*?(Fecha y hora Usuario)/, '$1').slice(0, 700)

test('CU25-A consultar la bitácora', async ({ page }) => {
  await bitacora(page)
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: ' + (await tabla(page)) + ' ... ' + (await texto(page)).match(/· \d+ resultados/)?.[0])
})

test('CU25-B filtrar por acción', async ({ page }) => {
  await bitacora(page)
  await page.locator('main button:has-text("Todos")').first().click()
  await page.waitForTimeout(800)
  await cap(page, CU, 'B-inicial')
  await page.getByRole('option', { name: 'COTEJO_ASISTENCIA' }).click()
  await page.waitForTimeout(3000)
  await cap(page, CU, 'B-final')
  anotar(CU, 'B: ' + (await tabla(page)))
})

test('CU25-C rango de fechas invertido', async ({ page }) => {
  await bitacora(page)
  await page.getByLabel('Desde').fill('2026-11-30')
  await page.getByLabel('Hasta').fill('2026-11-01')
  await page.waitForTimeout(3000)
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: ' + (await texto(page)).replace(/^.*?(Bitácora del sistema)/, '$1').slice(0, 500))
})

test('CU25-D acceso de un usuario que no es administrador', async ({ page }) => {
  await bitacora(page, 'personal.comedor@prueba.local')
  await cap(page, CU, 'D-final')
  anotar(CU, 'D: url=' + page.url() + ' · ' + (await texto(page)).slice(0, 400))
})
