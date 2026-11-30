import { test, type Page } from '@playwright/test'
import { anotar, cap, login } from './util'
import { nuevoPostulante } from './preparacion'

const CU = 'CU24'
const texto = async (page: Page) => (await page.locator('main').innerText()).replace(/\s+/g, ' ')

async function miBeca(page: Page, cuenta: string) {
  await login(page, cuenta)
  await page.goto('/mi-beca')
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(4000)
}

test('CU24-A becado vigente consulta su estado e historial', async ({ page }) => {
  await miBeca(page, 'becado.vigente@prueba.local')
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: ' + (await texto(page)).slice(0, 900))
})

test('CU24-B filtrar el historial por un rango de fechas', async ({ page }) => {
  await miBeca(page, 'becado.vigente@prueba.local')
  await cap(page, CU, 'B-inicial')
  await page.getByLabel('Desde').fill('2026-10-10')
  await page.getByLabel('Hasta').fill('2026-10-20')
  await page.waitForTimeout(3000)
  await cap(page, CU, 'B-final')
  anotar(CU, 'B: ' + (await texto(page)).replace(/^.*Historial de asistencia/, 'Historial de asistencia').slice(0, 600))
})

test('CU24-C becado con la beca suspendida', async ({ page }) => {
  await miBeca(page, 'becado.suspendido@prueba.local')
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: ' + (await texto(page)).slice(0, 900))
})

test('CU24-D postulante sin beca', async ({ page, request }) => {
  await miBeca(page, await nuevoPostulante(request, 'cu24'))
  await cap(page, CU, 'D-final')
  anotar(CU, 'D: ' + (await texto(page)).slice(0, 600))
})
