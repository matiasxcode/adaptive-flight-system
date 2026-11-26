package com.utp.vuelo.api;

/**
 * Orden que el controlador envía al avión. Los valores se limitan a su rango
 * físico: elevador en [-1, 1] y empuje en [0, 1].
 */
public record ControlOutput(double elevador, double empuje) {
    public ControlOutput {
        elevador = Math.max(-1.0, Math.min(1.0, elevador));
        empuje = Math.max(0.0, Math.min(1.0, empuje));
    }
}
