import { motion } from 'motion/react'
import type { ReactNode } from 'react'

interface AparecerProps {
  children: ReactNode
  retraso?: number
  className?: string
}

/** Bloque que entra desde abajo la primera vez que se ve al hacer scroll. */
export function Aparecer({ children, retraso = 0, className }: AparecerProps) {
  return (
    <motion.div
      className={className}
      initial={{ opacity: 0, y: 40 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, amount: 0.25 }}
      transition={{ duration: 0.6, delay: retraso, ease: 'easeOut' }}
    >
      {children}
    </motion.div>
  )
}
