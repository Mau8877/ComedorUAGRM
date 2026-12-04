import { createFileRoute } from '@tanstack/react-router'

import { AsistenteScreen } from '@/features/asistente'
import { exigirRol } from '@/features/auth'

// * Asistente de la convocatoria (CU-EXTRA-02). Solo el Postulante; el backend niega con 403 (ERR_AUTH_07) a otro rol.
export const Route = createFileRoute('/_authenticated/asistente')({
  beforeLoad: exigirRol('POSTULANTE'),
  component: AsistentePage,
})

function AsistentePage() {
  const { usuario } = Route.useRouteContext()
  return <AsistenteScreen titulo="Asistente" activeHref="/asistente" usuarioActual={usuario} />
}
