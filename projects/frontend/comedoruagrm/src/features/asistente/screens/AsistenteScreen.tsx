import { etiquetaRol, useCerrarSesion } from '@/features/auth'
import type { Usuario } from '@/features/auth'
import { useAccionesDeCuenta } from '@/features/perfil'
import { EstudianteLayout } from '@/layouts'

import { ChatAsistente } from '../components'

export interface AsistenteScreenProps {
  titulo: string
  /** Ítem del sidebar que se ve activo. */
  activeHref: string
  /** El usuario conectado (el Postulante). */
  usuarioActual: Usuario
}

/** «Asistente» (CU-EXTRA-02): el chat de dudas sobre la Beca Comedor y la convocatoria en curso. */
export function AsistenteScreen({ titulo, activeHref, usuarioActual }: AsistenteScreenProps) {
  const cerrarSesion = useCerrarSesion()
  const accionesDeCuenta = useAccionesDeCuenta()

  return (
    <EstudianteLayout
      title={titulo}
      activeHref={activeHref}
      user={{ nombre: `${usuarioActual.nombres} ${usuarioActual.apellidos}`, rol: etiquetaRol(usuarioActual.rol) }}
      onCerrarSesion={() => cerrarSesion.mutate()}
      {...accionesDeCuenta}
    >
      <div className="flex flex-col gap-3">
        <p className="text-sm text-muted-foreground">
          Pregunta lo que necesites sobre la Beca Comedor: requisitos de la convocatoria abierta, documentos, fechas,
          estados de tu postulación o cómo usar el sistema.
        </p>
        {/* * Alto relativo a la ventana (no hay token del tema para eso): así el chat ocupa la pantalla y solo se */}
        {/* * desplaza la conversación, con el cuadro de la pregunta siempre visible abajo. */}
        <div className="flex h-[70vh] flex-col rounded-2xl border border-border bg-card p-4">
          <ChatAsistente className="flex-1" />
        </div>
      </div>
    </EstudianteLayout>
  )
}
