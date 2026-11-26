package com.utp.vuelo.api;

/**
 * Contrato que cumplen todos los controladores de vuelo (plugins).
 * El núcleo conoce solo esta interfaz, nunca una clase concreta.
 * Cada plugin debe tener un constructor público sin parámetros.
 */
public interface FlightController {

    /** Identificador único del controlador. */
    String id();

    /** Indica si este controlador puede trabajar en la condición dada. */
    boolean supports(Context c);

    /** Calcula la orden de control para el estado actual. */
    Result<ControlOutput> execute(FlightState input);
}
