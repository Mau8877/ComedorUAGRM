import { test } from '@playwright/test'
import { anotar, cap } from './util'
import { abrirNuevaPostulacion, continuar, texto } from './postulacion'

const CU = 'CU17'

test('CU17-A guardar un borrador con datos parciales', async ({ page, request }) => {
  await abrirNuevaPostulacion(page, request, 'cu17a')
  await continuar(page)
  await page.locator('#ingresosFamiliares').fill('1800')
  await page.locator('#dependientes').fill('4')
  await cap(page, CU, 'A-inicial')
  await page.getByRole('button', { name: 'Guardar borrador' }).click()
  await page.waitForTimeout(2500)
  await page.locator('main').getByText(/Borrador guardado/).first().scrollIntoViewIfNeeded().catch(() => {})
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: tras guardar: ' + (await texto(page, 'body')).match(/Borrador guardado[^.]{0,40}/)?.[0])
})

test('CU17-B guardar con un valor fuera de rango', async ({ page, request }) => {
  await abrirNuevaPostulacion(page, request, 'cu17b')
  await continuar(page)
  await page.locator('#ingresosFamiliares').fill('1800')
  await page.locator('#promedioAcademico').fill('105')
  await page.locator('#promedioAcademico').scrollIntoViewIfNeeded()
  await cap(page, CU, 'B-inicial')
  await page.getByRole('button', { name: 'Guardar borrador' }).click()
  await page.waitForTimeout(2500)
  await page.locator('main').getByText(/No se guardó|Corrige|entre 0 y 100/).first().scrollIntoViewIfNeeded().catch(() => {})
  await cap(page, CU, 'B-final')
  anotar(CU, 'B: tras guardar: ' + (await texto(page)).slice(0, 700))
})

test('CU17-C retomar el borrador desde Mis postulaciones', async ({ page, request }) => {
  await abrirNuevaPostulacion(page, request, 'cu17c')
  await continuar(page)
  await page.locator('#ingresosFamiliares').fill('2300')
  await page.locator('#dependientes').fill('3')
  await page.getByRole('button', { name: 'Guardar borrador' }).click()
  await page.waitForTimeout(2500)
  await page.goto('/mis-postulaciones')
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(4000)
  await cap(page, CU, 'C-inicial')
  anotar(CU, 'C: tarjeta: ' + (await texto(page)).slice(0, 600))
  await page.getByRole('button', { name: /Continuar/ }).first().click()
  await page.waitForTimeout(4000)
  await continuar(page)
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: paso 2 retomado: ingresos=' + (await page.locator('#ingresosFamiliares').inputValue())
    + ' dependientes=' + (await page.locator('#dependientes').inputValue()))
})
