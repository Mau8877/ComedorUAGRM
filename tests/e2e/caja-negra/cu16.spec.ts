import { test } from '@playwright/test'
import { anotar, cap } from './util'
import { abrirNuevaPostulacion, adjuntar, continuar, llenarPaso2, texto } from './postulacion'

const CU = 'CU16'

async function alPaso3(page: import('@playwright/test').Page, request: import('@playwright/test').APIRequestContext, e: string) {
  await abrirNuevaPostulacion(page, request, e)
  await continuar(page)
  await llenarPaso2(page)
  await continuar(page)
}

test('CU16-A adjuntar un documento válido', async ({ page, request }) => {
  await alPaso3(page, request, 'cu16a')
  await cap(page, CU, 'A-inicial')
  const d = await adjuntar(page, 0, 'carnet.png')
  await cap(page, CU, 'A-vista-previa')
  await d.getByRole('button', { name: 'Adjuntar documento' }).click()
  await page.waitForTimeout(3000)
  await cap(page, CU, 'A-final')
  anotar(CU, 'A: tras adjuntar: ' + (await texto(page)).slice(0, 500))
})

test('CU16-B formato no permitido', async ({ page, request }) => {
  await alPaso3(page, request, 'cu16b')
  const d = await adjuntar(page, 0, 'notas.txt')
  await cap(page, CU, 'B-inicial')
  anotar(CU, 'B: modal con el archivo: ' + (await texto(page, '[role=dialog]')).slice(0, 400))
  const boton = d.getByRole('button', { name: 'Adjuntar documento' })
  anotar(CU, 'B: botón Adjuntar documento habilitado=' + (await boton.isEnabled()))
  if (await boton.isEnabled()) await boton.click()
  await page.waitForTimeout(2500)
  await cap(page, CU, 'B-final')
  anotar(CU, 'B: resultado: ' + (await texto(page, 'body')).slice(0, 700))
})

test('CU16-C archivo que supera el tamaño máximo', async ({ page, request }) => {
  await alPaso3(page, request, 'cu16c')
  // PNG válido en su cabecera con relleno hasta 6 MB (el máximo configurado es 5 MB).
  const cabecera = Buffer.from('89504E470D0A1A0A', 'hex')
  const grande = Buffer.concat([cabecera, Buffer.alloc(6 * 1024 * 1024, 1)])
  const d = await adjuntar(page, 1, { name: 'certificado-grande.png', mimeType: 'image/png', buffer: grande })
  await cap(page, CU, 'C-inicial')
  anotar(CU, 'C: modal con el archivo: ' + (await texto(page, '[role=dialog]')).slice(0, 400))
  const boton = d.getByRole('button', { name: 'Adjuntar documento' })
  anotar(CU, 'C: botón Adjuntar documento habilitado=' + (await boton.isEnabled()))
  if (await boton.isEnabled()) await boton.click()
  await page.waitForTimeout(3000)
  await cap(page, CU, 'C-final')
  anotar(CU, 'C: resultado: ' + (await texto(page, 'body')).slice(0, 700))
})
