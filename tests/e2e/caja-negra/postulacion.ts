import path from 'node:path'
import type { APIRequestContext, Page } from '@playwright/test'
import { expect, login } from './util'
import { asegurarConvocatoriaPostulacion, nuevoPostulante } from './preparacion'

// Ayudas de interfaz compartidas por las pruebas de la postulación (CU02, CU16, CU17 y CU18).
export const ARCHIVOS = path.resolve(__dirname, 'archivos')
export const texto = async (page: Page, sel = 'main') =>
  (await page.locator(sel).last().innerText()).replace(/\s+/g, ' ')

/** Registra un postulante nuevo (precondición), inicia sesión y abre «Nueva postulación» en el paso 1. */
export async function abrirNuevaPostulacion(page: Page, request: APIRequestContext, etiqueta: string) {
  await asegurarConvocatoriaPostulacion(request)
  const correo = await nuevoPostulante(request, etiqueta)
  await login(page, correo)
  await irAPostular(page)
  return correo
}

export async function irAPostular(page: Page) {
  await page.goto('/postular')
  await page.waitForLoadState('networkidle').catch(() => {})
  await page.waitForTimeout(4000)
}

/** Paso 2: ingresos, dependientes y promedio (vacío = no se escribe) y la primera opción de cada lista. */
export async function llenarPaso2(page: Page, { promedio = '72', listas = true } = {}) {
  await page.locator('#ingresosFamiliares').fill('1800')
  await page.locator('#dependientes').fill('4')
  if (promedio) await page.locator('#promedioAcademico').fill(promedio)
  if (!listas) return
  for (let i = 0; i < 20; i++) {
    const vacio = page.locator('main button:has-text("Selecciona una opción")').first()
    if (!(await vacio.count())) break
    await vacio.click()
    await page.getByRole('option').first().click()
    await page.waitForTimeout(300)
  }
}

export async function continuar(page: Page) {
  await page.getByRole('button', { name: 'Continuar' }).last().click()
  await page.waitForTimeout(2500)
}

/** Paso 3: adjunta un archivo al documento N (0 = primero) desde el modal «Adjuntar». */
export async function adjuntar(page: Page, indice: number, archivo: string | { name: string; mimeType: string; buffer: Buffer }) {
  await page.getByRole('button', { name: 'Adjuntar', exact: true }).nth(indice).click()
  const d = page.locator('[role=dialog]').last()
  await expect(d.locator('#archivo')).toBeAttached()
  await d.locator('#archivo').setInputFiles(typeof archivo === 'string' ? path.join(ARCHIVOS, archivo) : archivo)
  await page.waitForTimeout(800)
  return d
}

/** Adjunta los dos documentos obligatorios de la convocatoria de prueba. */
export async function adjuntarObligatorios(page: Page) {
  let d = await adjuntar(page, 0, 'carnet.png')
  await d.getByRole('button', { name: 'Adjuntar documento' }).click()
  await page.waitForTimeout(2500)
  d = await adjuntar(page, 0, 'certificado.pdf')
  await d.getByRole('button', { name: 'Adjuntar documento' }).click()
  await page.waitForTimeout(2500)
}

/** Recorre el asistente completo y envía la postulación (deja el comprobante en pantalla). */
export async function postularCompleto(page: Page) {
  await continuar(page)
  await llenarPaso2(page)
  await continuar(page)
  await adjuntarObligatorios(page)
  await page.getByRole('button', { name: 'Enviar postulación' }).click()
  await page.waitForTimeout(1000)
  await page.locator('[role=dialog],[role=alertdialog]').last().getByRole('button', { name: /Confirmar|Enviar/ }).last().click()
  await page.waitForTimeout(4000)
}
