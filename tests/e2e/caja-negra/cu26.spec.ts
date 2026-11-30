import { test, type Page } from '@playwright/test'
import { anotar, cap, login, USUARIOS } from './util'

const CU = 'CU26'
const texto = async (page: Page) => (await page.locator('main').innerText()).replace(/\s+/g, ' ')
const CLAVES = ['ingresos_familiares', 'dependientes', 'procedencia', 'patrimonio', 'estado_vulnerabilidad',
  'promedio_academico', 'dependencia_economica', 'ocupacion_sosten', 'discapacidad', 'hijos']

async function parametros(page: Page) {
  await login(page, USUARIOS.admin)
  await page.goto('/parametros-modelo')
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(4000)
}

async function pesos(page: Page, valores: number[]) {
  for (let i = 0; i < CLAVES.length; i++) await page.locator('#' + CLAVES[i]).fill(String(valores[i]))
  await page.waitForTimeout(600)
}

async function confirmar(page: Page, boton: RegExp, nombre: string) {
  await page.waitForTimeout(1200)
  const dlg = page.locator('[role=dialog]:visible,[role=alertdialog]:visible').filter({ hasNotText: 'Cerrar menú' })
  if (await dlg.count()) {
    anotar(CU, 'diálogo: ' + (await dlg.last().innerText()).replace(/\s+/g, ' ').slice(0, 400))
    await cap(page, CU, nombre)
    await dlg.last().getByRole('button', { name: boton }).last().click()
  }
  await page.waitForTimeout(3000)
}

async function convocatoria(page: Page, nombre: RegExp) {
  await page.getByText('Reprocesar puntajes').first().scrollIntoViewIfNeeded()
  await page.locator('main [role=combobox], main button[aria-haspopup]').first().click()
  await page.getByRole('option', { name: nombre }).first().click()
  await page.waitForTimeout(2500)
}
const reproceso = async (page: Page) => (await texto(page)).match(/Reprocesar puntajes Recalcula.*?Historial de versiones/)?.[0]

test('CU26-A guardar una nueva versión del modelo', async ({ page }) => {
  await parametros(page)
  await pesos(page, [20, 15, 10, 10, 15, 10, 5, 5, 5, 5])
  await page.locator('#descripcion').fill('Versión de prueba del cap. 9: más peso a ingresos y vulnerabilidad')
  await cap(page, CU, 'A-inicial')
  anotar(CU, 'A antes: ' + (await texto(page)).match(/Versión vigente.*?Restablecer/)?.[0])
  await page.getByRole('button', { name: /Guardar versión/ }).click()
  await confirmar(page, /Guardar/, 'A-dialogo')
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: ' + (await texto(page)).slice(0, 600) + ' ... ' + (await texto(page)).match(/Historial de versiones.*$/)?.[0].slice(0, 300))
})

test('CU26-B ponderaciones que no suman 100', async ({ page }) => {
  await parametros(page)
  await pesos(page, [20, 15, 10, 10, 15, 10, 10, 10, 5, 5])
  await cap(page, CU, 'B-final')
  const boton = page.getByRole('button', { name: /Guardar versión/ })
  anotar(CU, 'B: botón habilitado=' + (await boton.isEnabled()) + ' · ' + (await texto(page)).match(/Suma.*?Restablecer/)?.[0])
})

test('CU26-C reprocesar los puntajes de una convocatoria', async ({ page }) => {
  await parametros(page)
  await convocatoria(page, /^\[CN\] Convocatoria de postulación$/)
  await cap(page, CU, 'C-inicial')
  anotar(CU, 'C antes: ' + (await reproceso(page)))
  await page.getByRole('button', { name: 'Reprocesar puntajes' }).click()
  await confirmar(page, /Confirmar/, 'C-dialogo')
  await page.waitForTimeout(8000)
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: ' + (await reproceso(page)))
})

test('CU26-D reprocesar una convocatoria con resultados publicados', async ({ page }) => {
  await parametros(page)
  await convocatoria(page, /E06/)
  await cap(page, CU, 'D-final')
  const boton = page.getByRole('button', { name: 'Reprocesar puntajes' })
  anotar(CU, 'D: botón habilitado=' + (await boton.isEnabled()) + ' · ' + (await reproceso(page)))
})
