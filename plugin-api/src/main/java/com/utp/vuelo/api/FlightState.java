package com.utp.vuelo.api;

/**
 * Entrada del controlador: lo que el avión "siente" en un instante.
 *
 * @param tiempo            segundos desde el inicio del escenario
 * @param altitud           altitud actual (m)
 * @param velocidadVertical velocidad vertical (m/s, positiva = subiendo)
 * @param altitudObjetivo   altitud que se quiere alcanzar (m)
 * @param combustible       combustible restante (kg)
 * @param turbulencia       intensidad de la turbulencia, de 0 a 1
 * @param dt                paso de tiempo (s)
 * @param fase              fase del vuelo
 */
public record FlightState(double tiempo, double altitud, double velocidadVertical,
                          double altitudObjetivo, double combustible,
                          double turbulencia, double dt, FaseVuelo fase) {
}
