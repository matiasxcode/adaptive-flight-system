package com.utp.vuelo.plugins;

import com.utp.vuelo.api.*;

/**
 * Controlador proporcional simple (solo corrige según el error de altitud).
 * Es el más barato en cómputo y combustible, pero responde lento y no
 * aguanta bien la turbulencia fuerte.
 */
public class EconomyController implements FlightController {
    private static final String ID = "economy-p";
    private static final double KP = 0.008;
    private static final double EMPUJE = 0.45;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean supports(Context c) {
        return c.turbulencia() < 0.7;
    }

    @Override
    public Result<ControlOutput> execute(FlightState s) {
        long t0 = System.nanoTime();
        double error = s.altitudObjetivo() - s.altitud();
        ControlOutput salida = new ControlOutput(KP * error, EMPUJE);
        return new Result<>(salida, ID, System.nanoTime() - t0);
    }
}
