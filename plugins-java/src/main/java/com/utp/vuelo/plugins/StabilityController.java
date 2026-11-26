package com.utp.vuelo.plugins;

import com.utp.vuelo.api.*;

/**
 * Controlador PID: suma un término derivativo (amortigua la velocidad
 * vertical) y uno integral con anti-windup. Es estable ante ráfagas, a
 * cambio de gastar más empuje.
 */
public class StabilityController implements FlightController {
    private static final String ID = "stability-pid";
    private static final double KP = 0.03;
    private static final double KI = 0.002;
    private static final double KD = 0.35;
    private static final double EMPUJE = 0.70;

    private double integral = 0;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean supports(Context c) {
        return true;
    }

    @Override
    public Result<ControlOutput> execute(FlightState s) {
        long t0 = System.nanoTime();
        double error = s.altitudObjetivo() - s.altitud();
        if (Math.abs(error) < 50) { // anti-windup: solo integra cerca del objetivo
            integral = Math.max(-200, Math.min(200, integral + error * s.dt()));
        }
        double elevador = KP * error + KI * integral - KD * s.velocidadVertical();
        return new Result<>(new ControlOutput(elevador, EMPUJE), ID, System.nanoTime() - t0);
    }
}
