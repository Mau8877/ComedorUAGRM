import { render, screen } from '@testing-library/react'
import type { ReactNode } from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('@tanstack/react-router', () => ({
  Link: ({ to, children, ...props }: { to: string; children?: ReactNode }) => (
    <a href={to} {...props}>
      {children}
    </a>
  ),
}))
vi.mock('@/components/layout', () => ({
  ComedoruLogo: () => <svg />,
  PublicHeader: () => <header />,
}))

import { LandingScreen } from '../screens/LandingScreen'

describe('LandingScreen', () => {
  beforeEach(() => {
    // * jsdom no trae IntersectionObserver y los efectos al hacer scroll lo usan.
    vi.stubGlobal(
      'IntersectionObserver',
      class {
        observe() {}
        unobserve() {}
        disconnect() {}
      }
    )
  })
  afterEach(() => vi.unstubAllGlobals())

  it('muestra el título y los accesos a iniciar sesión y registro', () => {
    render(<LandingScreen />)
    expect(screen.getByRole('heading', { level: 1 }).textContent).toContain('Comedor universitario')
    const login = screen.getAllByText('Iniciar sesión')
    expect(login[0].closest('a')?.getAttribute('href')).toBe('/login')
    expect(screen.getByText('Crear cuenta').closest('a')?.getAttribute('href')).toBe('/registro')
  })

  it('explica los pasos para postular', () => {
    render(<LandingScreen />)
    expect(screen.getByRole('heading', { name: '¿Cómo postular?' })).toBeTruthy()
    expect(screen.getByText('Paso 4')).toBeTruthy()
  })

  it('en pantallas chicas cuenta el problema en tarjetas, sin pantalla fija', () => {
    render(<LandingScreen />)
    expect(screen.getByRole('heading', { name: 'La mayoría nunca se abre' })).toBeTruthy()
    expect(screen.queryByRole('navigation', { name: 'Escenas de la historia' })).toBeNull()
  })

  it('en laptop o proyector muestra la historia con scroll', () => {
    vi.stubGlobal('matchMedia', () => ({
      matches: true,
      addEventListener() {},
      removeEventListener() {},
    }))
    render(<LandingScreen />)
    expect(screen.getByRole('navigation', { name: 'Escenas de la historia' })).toBeTruthy()
    expect(
      screen.getByRole('heading', { name: 'Cada gestión, una montaña de carpetas' })
    ).toBeTruthy()
  })
})
