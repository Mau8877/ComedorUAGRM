import { test, type Page } from '@playwright/test'
import { anotar, cap, login, USUARIOS } from './util'

const CU = 'CU23'
const dlg = (page: Page) => page.locator('[role=dialog],[role=alertdialog]').last()
const texto = async (page: Page, sel = 'main') => (await page.locator(sel).last().innerText()).replace(/\s+/g, ' ')

async function padron(page: Page, conv: RegExp) {
  await page.goto('/padron-becados')
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(4000)
  await page.locator('main [role=combobox], main button[aria-haspopup]').first().click()
  await page.getByRole('option', { name: conv }).first().click()
  await page.waitForTimeout(3000)
}
const fila = (page: Page, nombre: string) => page.getByRole('row', { name: new RegExp(nombre) })

test('CU23-A dar de alta a los adjudicados de una convocatoria publicada', async ({ page }) => {
  await login(page, USUARIOS.admin)
  await padron(page, /E06/)
  await cap(page, CU, 'A-inicial')
  anotar(CU, 'A: antes: ' + (await texto(page)).match(/Adjudicados[^]*?Bajas: \d+|Dar de alta[^|]{0,20}/g)?.join(' · '))
  await page.getByRole('button', { name: /Dar de alta/ }).first().click()
  await page.waitForTimeout(1000)
  anotar(CU, 'A: diálogo: ' + (await texto(page, '[role=dialog],[role=alertdialog]')).slice(0, 300))
  await dlg(page).getByRole('button', { name: /Dar de alta|Confirmar/ }).last().click()
  await page.waitForTimeout(3000)
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: después: ' + (await texto(page)).slice(0, 500))
})

test('CU23-B suspender una beca vigente con su motivo', async ({ page }) => {
  await login(page, USUARIOS.admin)
  await padron(page, /E07/)
  await cap(page, CU, 'B-inicial')
  await fila(page, 'Ana Zambrana Heredia').getByRole('button', { name: 'Suspender' }).click()
  await page.waitForTimeout(1000)
  await dlg(page).locator('textarea,input[type=text]').first().fill('Inasistencia reiterada sin justificación (prueba)')
  await cap(page, CU, 'B-dialogo')
  await dlg(page).getByRole('button', { name: /Suspender|Confirmar/ }).last().click()
  await page.waitForTimeout(3000)
  await cap(page, CU, 'B-final')
  anotar(CU, 'B: fila: ' + (await fila(page, 'Ana Zambrana Heredia').innerText()).replace(/\s+/g, ' ')
    + ' · resumen: ' + (await texto(page)).match(/Adjudicados[^]*?Bajas: \d+/)?.[0])
})

test('CU23-C reemplazar el cupo de una beca dada de baja', async ({ page }) => {
  await login(page, USUARIOS.admin)
  await padron(page, /E07/)
  await fila(page, 'Becado De Baja Prueba').getByRole('button', { name: 'Reemplazar' }).click()
  await page.waitForTimeout(2500)
  await cap(page, CU, 'C-inicial')
  anotar(CU, 'C: candidato: ' + (await texto(page, '[role=dialog],[role=alertdialog]')).slice(0, 400))
  await dlg(page).getByRole('button', { name: /Reemplazar|Confirmar/ }).last().click()
  await page.waitForTimeout(3000)
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: después: ' + (await texto(page)).slice(0, 700))
})

test('CU23-D dar de baja sin escribir el motivo', async ({ page }) => {
  await login(page, USUARIOS.admin)
  await padron(page, /E07/)
  await fila(page, 'Elena Suárez Molina').getByRole('button', { name: 'Dar de baja' }).click()
  await page.waitForTimeout(1000)
  await cap(page, CU, 'D-inicial')
  await dlg(page).getByRole('button', { name: /Dar de baja|Confirmar/ }).last().click()
  await page.waitForTimeout(2000)
  await cap(page, CU, 'D-final')
  anotar(CU, 'D: diálogo tras confirmar: ' + (await texto(page, '[role=dialog],[role=alertdialog]')).slice(0, 400))
})
