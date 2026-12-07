package com.utp.vuelo.api;

/**
 * Contrato que cumplen todos los controladores de vuelo (plugins).
 * El núcleo conoce solo esta interfaz, nunca una clase concreta.
 * Cada plugin debe tener un constructor público sin parámetros.
 */
public interface FlightController {

    /**
     * Identificador único del controlador.
     *
     * @return el id del controlador
     */
    String id();

    /**
     * Indica si este controlador puede trabajar en la condición dada.
     *
     * @param c condición medida por el Monitor
     * @return {@code true} si el controlador es aplicable en esa condición
     */
    boolean supports(Context c);

    /**
     * Calcula la orden de control para el estado actual.
     *
     * @param input estado actual del avión
     * @return la orden calculada, junto con el id del controlador y el tiempo de cómputo
     */
    Result<ControlOutput> execute(FlightState input);
}
