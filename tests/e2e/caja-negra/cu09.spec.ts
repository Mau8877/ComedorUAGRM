import { test, type Page } from '@playwright/test'
import { anotar, cap, login, USUARIOS } from './util'

const CU = 'CU09'
const texto = async (page: Page, sel = 'main') => (await page.locator(sel).last().innerText()).replace(/\s+/g, ' ')

async function planillas(page: Page) {
  await login(page, USUARIOS.admin)
  await page.goto('/planillas')
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(4000)
  await page.locator('main [role=combobox], main button[aria-haspopup]').first().click()
  await page.getByRole('option', { name: /E08/ }).first().click()
  await page.waitForTimeout(2500)
}

async function periodo(page: Page, desde: string, hasta: string) {
  await page.locator('#planilla-desde').fill(desde)
  await page.locator('#planilla-hasta').fill(hasta)
  await page.waitForTimeout(500)
}

async function generar(page: Page) {
  await page.getByRole('button', { name: 'Generar planilla' }).click()
  await page.waitForTimeout(1200)
  const dlg = page.locator('[role=dialog]:visible,[role=alertdialog]:visible').filter({ hasNotText: 'Cerrar menú' })
  if (await dlg.count()) {
    anotar(CU, 'diálogo: ' + (await dlg.last().innerText()).replace(/\s+/g, ' ').slice(0, 300))
    await dlg.last().getByRole('button', { name: /Generar|Confirmar/ }).last().click()
  }
  await page.waitForTimeout(3000)
}

test('CU09-A generar la planilla de un mes', async ({ page }) => {
  await planillas(page)
  await periodo(page, '2026-11-01', '2026-11-30')
  await cap(page, CU, 'A-inicial')
  await generar(page)
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: ' + (await texto(page)).slice(0, 900))
})

test('CU09-B fecha final anterior a la inicial', async ({ page }) => {
  await planillas(page)
  await periodo(page, '2026-11-20', '2026-11-10')
  await cap(page, CU, 'B-inicial')
  await generar(page)
  await cap(page, CU, 'B-final')
  anotar(CU, 'B: ' + (await texto(page)).slice(0, 700))
})

test('CU09-C periodo fuera de la gestión académica', async ({ page }) => {
  await planillas(page)
  await periodo(page, '2026-12-20', '2027-01-10')
  await cap(page, CU, 'C-inicial')
  await generar(page)
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: ' + (await texto(page)).slice(0, 700))
})

test('CU09-D periodo de más de 31 días', async ({ page }) => {
  await planillas(page)
  await periodo(page, '2026-10-01', '2026-11-30')
  await cap(page, CU, 'D-inicial')
  await generar(page)
  await cap(page, CU, 'D-final')
  anotar(CU, 'D: ' + (await texto(page)).slice(0, 700))
})
