import { test } from '@playwright/test'
import { anotar, cap } from './util'
import { abrirNuevaPostulacion, adjuntarObligatorios, continuar, llenarPaso2, postularCompleto, texto } from './postulacion'

const CU = 'CU02'

test('CU02-A enviar una postulación completa', async ({ page, request }) => {
  await abrirNuevaPostulacion(page, request, 'cu02a')
  await cap(page, CU, 'A-inicial')
  anotar(CU, 'A: paso 1: ' + (await texto(page)).slice(0, 300))
  await postularCompleto(page)
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: comprobante: ' + (await texto(page)).slice(0, 600))
})

test('CU02-B enviar sin los documentos obligatorios', async ({ page, request }) => {
  await abrirNuevaPostulacion(page, request, 'cu02b')
  await continuar(page)
  await llenarPaso2(page)
  await continuar(page)
  await cap(page, CU, 'B-inicial')
  anotar(CU, 'B: paso 3: ' + (await texto(page)).slice(0, 300))
  await page.getByRole('button', { name: 'Enviar postulación' }).click()
  await page.waitForTimeout(1000)
  const dlg = page.locator('[role=dialog],[role=alertdialog]')
  if (await dlg.count()) await dlg.last().getByRole('button', { name: /Confirmar|Enviar/ }).last().click()
  await page.waitForTimeout(3000)
  await cap(page, CU, 'B-final')
  anotar(CU, 'B: tras enviar: ' + (await texto(page, 'body')).slice(0, 700))
})

test('CU02-C dato obligatorio vacío en el formulario socioeconómico', async ({ page, request }) => {
  await abrirNuevaPostulacion(page, request, 'cu02c')
  await continuar(page)
  await llenarPaso2(page, { promedio: '' })
  await page.locator('#promedioAcademico').scrollIntoViewIfNeeded()
  await cap(page, CU, 'C-inicial')
  await continuar(page)
  await page.getByText('Revisa los campos marcados').scrollIntoViewIfNeeded()
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: tras continuar: ' + (await texto(page)).slice(0, 500))
})

export { adjuntarObligatorios }
