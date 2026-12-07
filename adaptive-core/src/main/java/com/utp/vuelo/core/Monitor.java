package com.utp.vuelo.core;

import com.utp.vuelo.api.Context;
import com.utp.vuelo.api.FlightState;

/**
 * Monitor: convierte el estado del avión en la condición que usan las reglas.
 * Métrica 1: error de altitud (%). Métrica 2: nivel de turbulencia.
 */
public class Monitor {

    public Context medir(FlightState s) {
        double referencia = Math.max(s.altitudObjetivo(), 100.0); // evita dividir entre ~0
        double errorPct = Math.abs(s.altitud() - s.altitudObjetivo()) / referencia * 100.0;
        return new Context(s.fase(), errorPct, s.turbulencia(), s.combustible());
    }
}
//skladnkdd