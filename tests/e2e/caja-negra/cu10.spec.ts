import { test, type Page } from '@playwright/test'
import { anotar, cap } from './util'

// CU-10 solo existe en la app móvil (Flutter). Se prueba su compilación web (`flutter build web`, servida en
// MOVIL_URL, por defecto http://localhost:5000) con el viewport de un teléfono Android.
const CU = 'CU10'
test.use({ viewport: { width: 412, height: 860 }, baseURL: process.env.MOVIL_URL || 'http://localhost:5000' })

/** Texto accesible de la pantalla (árbol de semántica de Flutter). */
const pantalla = async (page: Page) => (await page.locator('flt-semantics, input').evaluateAll((es) =>
  es.filter((e) => e.children.length === 0 || e.tagName === 'INPUT')
    .map((e) => (e.getAttribute('aria-label') || (e as HTMLInputElement).value || e.textContent || '').trim())
    .filter(Boolean).join(' | '))).replace(/\s+/g, ' ')

async function escribir(page: Page, campo: string, valor: string) {
  await page.getByRole('textbox', { name: campo }).click()
  await page.waitForTimeout(300)
  await page.keyboard.type(valor, { delay: 20 })
}

async function entrar(page: Page) {
  await page.goto('/')
  await page.waitForTimeout(8000)
  await page.evaluate(() => (document.querySelector('flt-semantics-placeholder') as HTMLElement | null)?.click())
  await page.waitForTimeout(1500)
  await escribir(page, 'Correo electrónico', 'personal.comedor@prueba.local')
  await escribir(page, 'Contraseña', '123123123')
  await page.getByRole('button', { name: 'Iniciar sesión' }).click()
  await page.waitForTimeout(6000)
}

async function buscar(page: Page, ci: string) {
  await escribir(page, 'CI del becado', ci)
  await page.getByRole('button', { name: 'Buscar' }).click()
  await page.waitForTimeout(3000)
}

async function registrar(page: Page) {
  await page.getByRole('button', { name: /Registrar asistencia/ }).click()
  await page.waitForTimeout(3000)
}

test.describe.configure({ mode: 'serial' })

test('CU10-A registrar la asistencia de un becado vigente', async ({ page }) => {
  await entrar(page)
  await cap(page, CU, 'A-inicial')
  await buscar(page, 'P0000006')
  await cap(page, CU, 'A-becado')
  anotar(CU, 'A becado: ' + (await pantalla(page)))
  await registrar(page)
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: ' + (await pantalla(page)))
})

test('CU10-B volver a registrar al mismo becado el mismo día', async ({ page }) => {
  await entrar(page)
  await buscar(page, 'P0000006')
  await cap(page, CU, 'B-inicial')
  anotar(CU, 'B becado: ' + (await pantalla(page)))
  if (await page.getByRole('button', { name: /Registrar asistencia/ }).count()) {
    await registrar(page)
  }
  await cap(page, CU, 'B-final')
  anotar(CU, 'B: ' + (await pantalla(page)))
})

test('CU10-C becado con la beca suspendida', async ({ page }) => {
  await entrar(page)
  await buscar(page, 'E-BECADO-02')
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: ' + (await pantalla(page)) + ' · botones «Registrar asistencia»: ' +
    (await page.getByRole('button', { name: /Registrar asistencia/ }).count()))
})

test('CU10-D CI que no figura en el padrón', async ({ page }) => {
  await entrar(page)
  await buscar(page, '99999999')
  await cap(page, CU, 'D-final')
  anotar(CU, 'D: ' + (await pantalla(page)))
})
