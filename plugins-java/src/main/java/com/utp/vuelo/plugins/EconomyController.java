package com.utp.vuelo.plugins;

import com.utp.vuelo.api.*;

/**
 * Controlador proporcional simple (solo corrige según el error de altitud).
 * Es el más barato en cómputo y combustible, pero responde lento y no
 * aguanta bien la turbulencia fuerte.
 */
public class EconomyController implements FlightController {
    /** Identificador único de este controlador. */
    private static final String ID = "economy-p";

    /** Ganancia proporcional aplicada al error de altitud. */
    private static final double KP = 0.008;

    /** Nivel de empuje fijo que usa este controlador. */
    private static final double EMPUJE = 0.45;

    /**
     * Devuelve el identificador del controlador.
     *
     * @return {@code "economy-p"}
     */
    @Override
    public String id() {
        return ID;
    }

    /**
     * Este controlador solo es aplicable con turbulencia menor a 0.7.
     *
     * @param c condición medida por el Monitor
     * @return {@code true} si la turbulencia es menor a 0.7
     */
    @Override
    public boolean supports(Context c) {
        return c.turbulencia() < 0.7;
    }

    /**
     * Calcula el elevador como {@code KP * error}, con el empuje fijo.
     * El elevador final queda limitado a [-1, 1] por {@link ControlOutput}.
     *
     * @param s estado actual del avión
     * @return la orden de control, con el id del controlador y el tiempo de cómputo
     */
    @Override
    public Result<ControlOutput> execute(FlightState s) {
        long t0 = System.nanoTime();
        double error = s.altitudObjetivo() - s.altitud();
        ControlOutput salida = new ControlOutput(KP * error, EMPUJE);
        return new Result<>(salida, ID, System.nanoTime() - t0);
    }
}
