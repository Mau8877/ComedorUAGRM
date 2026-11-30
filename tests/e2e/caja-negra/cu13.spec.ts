import { test, type Page } from '@playwright/test'
import { anotar, cap, expect, login, USUARIOS } from './util'

const CU = 'CU13'
const NOMBRE = '[CN] CU13 Convocatoria de prueba'
const dlg = (page: Page) => page.locator('[role=dialog],[role=alertdialog]').last()
const texto = async (page: Page, sel = 'main') => (await page.locator(sel).last().innerText()).replace(/\s+/g, ' ')

async function abrirLista(page: Page) {
  await page.goto('/convocatorias')
  await page.waitForLoadState('networkidle').catch(() => {})
  await expect(page.getByRole('button', { name: 'Nueva convocatoria' })).toBeVisible({ timeout: 30_000 })
  await page.waitForTimeout(1500)
}

async function elegirOpcion(page: Page, disparador: ReturnType<Page['getByRole']>, opcion: RegExp | string) {
  await disparador.click()
  await page.getByRole('option', { name: opcion }).first().click()
}

async function llenarFormulario(page: Page, apertura: string, cierre: string) {
  const d = dlg(page)
  await d.locator('#nombre').fill(NOMBRE)
  await elegirOpcion(page, d.locator('button:has-text("Selecciona una gestión")'), /\[PRUEBA\] Escenarios/)
  await d.locator('#fechaApertura').fill(apertura)
  await d.locator('#fechaCierre').fill(cierre)
  await d.locator('#cupos').fill('10')
  await d.locator('#puntajeMinimo').fill('50')
  await d.locator('#cantidadFinalistas').fill('12')
  await elegirOpcion(page, d.locator('button:has-text("Selecciona un tipo")'), /.+/)
  const obligatorio = d.getByRole('checkbox', { name: 'Obligatorio, documento 1' })
  if ((await obligatorio.getAttribute('aria-checked')) !== 'true') await obligatorio.click()
}

test('CU13-A crear una convocatoria en borrador', async ({ page }) => {
  await login(page, USUARIOS.admin)
  await abrirLista(page)
  await cap(page, CU, 'A-inicial')
  await page.getByRole('button', { name: 'Nueva convocatoria' }).click()
  await llenarFormulario(page, '2026-11-01', '2026-12-20')
  await cap(page, CU, 'A-formulario')
  await dlg(page).getByRole('button', { name: 'Crear convocatoria' }).click()
  await page.waitForTimeout(3000)
  await abrirLista(page)
  const fila = page.getByRole('row', { name: new RegExp(NOMBRE.replace(/[[\]]/g, '\\$&')) })
  await expect(fila).toBeVisible()
  await fila.scrollIntoViewIfNeeded()
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: fila creada: ' + (await fila.innerText()).replace(/\s+/g, ' '))
})

test('CU13-B abrir la convocatoria con otra abierta en la misma gestión', async ({ page }) => {
  await login(page, USUARIOS.admin)
  await abrirLista(page)
  const fila = page.getByRole('row', { name: new RegExp(NOMBRE.replace(/[[\]]/g, '\\$&')) })
  await fila.scrollIntoViewIfNeeded()
  await cap(page, CU, 'B-inicial')
  await fila.getByRole('button', { name: 'Abrir' }).click()
  await page.waitForTimeout(1000)
  anotar(CU, 'B: confirmación: ' + (await texto(page, '[role=dialog],[role=alertdialog]')).slice(0, 300))
  await dlg(page).getByRole('button', { name: /Abrir/ }).last().click()
  await page.waitForTimeout(2500)
  await cap(page, CU, 'B-final')
  anotar(CU, 'B: tras confirmar: ' + (await page.locator('body').innerText()).replace(/\s+/g, ' ').match(/Ya hay otra[^.]*\.?|[^.]*abierta[^.]*gesti[^.]*\./i)?.[0])
  await abrirLista(page)
  anotar(CU, 'B: estado de la fila: ' + (await fila.innerText()).replace(/\s+/g, ' '))
})

test('CU13-C fecha de cierre anterior a la apertura', async ({ page }) => {
  await login(page, USUARIOS.admin)
  await abrirLista(page)
  await page.getByRole('button', { name: 'Nueva convocatoria' }).click()
  await llenarFormulario(page, '2026-12-20', '2026-11-01')
  await cap(page, CU, 'C-inicial')
  await dlg(page).getByRole('button', { name: 'Crear convocatoria' }).click()
  await page.waitForTimeout(2000)
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: modal tras enviar: ' + (await texto(page, '[role=dialog],[role=alertdialog]')).slice(0, 500))
})
