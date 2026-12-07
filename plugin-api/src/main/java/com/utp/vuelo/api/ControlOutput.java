package com.utp.vuelo.api;

/**
 * Orden que el controlador envía al avión. Los valores se limitan a su rango
 * físico: elevador en [-1, 1] y empuje en [0, 1].
 *
 * @param elevador orden de elevador, entre -1 (bajar al máximo) y 1 (subir al máximo)
 * @param empuje   nivel de empuje, entre 0 (ralentí) y 1 (máximo)
 */
public record ControlOutput(double elevador, double empuje) {

    /** Recorta cada valor a su rango físico al crear la orden. */
    public ControlOutput {
        elevador = Math.max(-1.0, Math.min(1.0, elevador));
        empuje = Math.max(0.0, Math.min(1.0, empuje));
    }
}
