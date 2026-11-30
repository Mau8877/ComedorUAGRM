import { test } from '@playwright/test'
import { anotar, cap } from './util'
import { abrirNuevaPostulacion, continuar, irAPostular, postularCompleto, texto } from './postulacion'

const CU = 'CU18'

test('CU18-A postulación duplicada en la misma gestión', async ({ page, request }) => {
  await abrirNuevaPostulacion(page, request, 'cu18a')
  await postularCompleto(page)
  anotar(CU, 'A: primera postulación: ' + (await texto(page)).match(/Postulación enviada[^]{0,80}/)?.[0])
  await page.goto('/mis-postulaciones')
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(3000)
  await cap(page, CU, 'A-inicial')
  await irAPostular(page)
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: segunda «Nueva postulación»: ' + (await texto(page, 'body')).slice(0, 700))
})

test('CU18-B un borrador no cuenta como postulación duplicada', async ({ page, request }) => {
  await abrirNuevaPostulacion(page, request, 'cu18b')
  await continuar(page)
  await page.locator('#ingresosFamiliares').fill('1500')
  await page.getByRole('button', { name: 'Guardar borrador' }).click()
  await page.waitForTimeout(2500)
  await cap(page, CU, 'B-inicial')
  await page.goto('/mis-postulaciones')
  await page.waitForTimeout(2000)
  await irAPostular(page)
  await cap(page, CU, 'B-final')
  anotar(CU, 'B: al volver a «Nueva postulación»: ' + (await texto(page)).slice(0, 500))
})
