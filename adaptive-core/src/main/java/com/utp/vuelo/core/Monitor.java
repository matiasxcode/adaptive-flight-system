package com.utp.vuelo.core;

import com.utp.vuelo.api.Context;
import com.utp.vuelo.api.FlightState;

import java.util.Objects;

/**
 * Monitor: convierte el estado del avión en la condición que usan las reglas.
 * Métrica 1: error de altitud (%). Métrica 2: nivel de turbulencia.
 */
public class Monitor {

    /**
     * Valida la telemetría del estado de vuelo y calcula las métricas de contexto.
     *
     * @param s estado instantáneo del avión; no puede ser nulo ni contener telemetría no finita
     * @return contexto calculado para el selector de reglas
     * @throws NullPointerException     si el estado o su fase son nulos
     * @throws IllegalArgumentException si alguna medición numérica es NaN, infinita o inválida
     */
    public Context medir(FlightState s) {
        Objects.requireNonNull(s, "El estado de vuelo no puede ser nulo");
        Objects.requireNonNull(s.fase(), "La fase de vuelo no puede ser nula");
        validarFinitoNoNegativo(s.tiempo(), "tiempo");
        validarFinitoNoNegativo(s.altitud(), "altitud");
        if (!Double.isFinite(s.velocidadVertical())) {
            throw new IllegalArgumentException("La velocidad vertical debe ser un valor finito");
        }
        validarFinitoNoNegativo(s.altitudObjetivo(), "altitud objetivo");
        validarFinitoNoNegativo(s.combustible(), "combustible");
        validarFinitoNoNegativo(s.turbulencia(), "turbulencia");
        if (!Double.isFinite(s.dt()) || s.dt() <= 0) {
            throw new IllegalArgumentException("El paso de tiempo dt debe ser un valor finito positivo");
        }

        double referencia = Math.max(s.altitudObjetivo(), 100.0); // evita dividir entre ~0
        double errorPct = Math.abs(s.altitud() - s.altitudObjetivo()) / referencia * 100.0;
        return new Context(s.fase(), errorPct, s.turbulencia(), s.combustible());
    }

    private static void validarFinitoNoNegativo(double valor, String nombre) {
        if (!Double.isFinite(valor) || valor < 0) {
            throw new IllegalArgumentException("El campo '" + nombre + "' debe ser un valor finito no negativo");
        }
    }
}