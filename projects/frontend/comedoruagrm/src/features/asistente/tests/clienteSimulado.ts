// apiClient simulado de los tests del asistente. Vive en su propio archivo (sin imports de la feature) para que las
// fábricas de `vi.mock` puedan importarlo sin ciclos.
import { vi } from 'vitest'

export const cliente = { post: vi.fn() }
