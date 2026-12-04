// Monta un componente del asistente con un QueryClient limpio (las llamadas van al apiClient simulado).
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import type { ReactElement } from 'react'

export function montar(componente: ReactElement) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } })
  const vista = render(<QueryClientProvider client={queryClient}>{componente}</QueryClientProvider>)
  return { ...vista, user: userEvent.setup() }
}
