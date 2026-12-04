package com.comedoruagrm.backend.features.asistente.exception;

/**
 * El modulo de IA (o el LLM detras de el) no respondio, respondio con error o devolvio algo inutilizable.
 *
 * * Es interna: nunca llega al cliente. `AsistenteService` la convierte en una respuesta `200` con
 * * `disponible: false` (el asistente es una ayuda; que no este no es un error del postulante).
 */
public class AsistenteNoDisponibleException extends RuntimeException {

    public AsistenteNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public AsistenteNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
