package com.utp.vuelo.core;

import com.utp.vuelo.api.ControlOutput;
import com.utp.vuelo.api.FaseVuelo;
import com.utp.vuelo.api.FlightState;
import com.utp.vuelo.api.ModeloVertical;
import com.utp.vuelo.dominio.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/** Ejecuta un escenario completo: avión + motor adaptativo, paso a paso. */
public class SimuladorVuelo {
    public static final double DT = 0.1;
    private static final int PASOS_POR_PUNTO = 10; // un punto de trayectoria por segundo

    /**
     * Resumen extendido de una simulación con métricas de trazabilidad adicionales
     * sin alterar el contrato público del record {@link Vuelo}.
     */
    public record ResumenSimulacion(Vuelo vuelo, double errorMaximoM,
                                    double altitudMinimaM, double altitudMaximaM,
                                    int pasosEjecutados, Map<String, Integer> pasosPorControlador) {
        public ResumenSimulacion {
            Objects.requireNonNull(vuelo, "El vuelo no puede ser nulo");
            pasosPorControlador = pasosPorControlador == null
                    ? Map.of()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(pasosPorControlador));
        }
    }

    public Vuelo ejecutar(Escenario esc, MotorAdaptativo motor) {
        return ejecutarConResumen(esc, motor).vuelo();
    }

    /**
     * Ejecuta el escenario completo validando estrictamente las precondiciones y la
     * telemetría generada en cada paso, devolviendo el {@link Vuelo} junto con
     * métricas de resumen y trazabilidad.
     *
     * @param esc   escenario de vuelo a simular; no puede ser nulo y debe tener duración positiva
     * @param motor motor adaptativo configurado; no puede ser nulo
     * @return resumen completo de la simulación
     * @throws NullPointerException     si el escenario, el motor o alguna función del escenario devuelven null
     * @throws IllegalArgumentException si la duración o alguna medición de telemetría es inválida o no finita
     */
    public ResumenSimulacion ejecutarConResumen(Escenario esc, MotorAdaptativo motor) {
        Objects.requireNonNull(esc, "El escenario no puede ser nulo");
        Objects.requireNonNull(motor, "El motor adaptativo no puede ser nulo");
        if (!Double.isFinite(esc.duracion()) || esc.duracion() <= 0) {
            throw new IllegalArgumentException("La duración del escenario debe ser un valor finito positivo");
        }

        int pasos = (int) Math.round(esc.duracion() / DT);
        if (pasos <= 0) {
            throw new IllegalArgumentException("La duración del escenario es demasiado pequeña para simular al menos un paso");
        }

        Avion avion = new Avion("OB-1234", new Motor(0.8), esc.altitudInicial(), esc.combustible());
        Random azar = new Random(esc.semilla());
        List<Punto> trayectoria = new ArrayList<>();

        double sumaError = 0.0;
        double errorMaximo = 0.0;
        double altitudMinima = avion.getAltitud();
        double altitudMaxima = avion.getAltitud();

        for (int i = 0; i < pasos; i++) {
            double t = i * DT;
            double objetivo = validarMedicion(esc.objetivo().apply(t), "objetivo", t);
            double turbulencia = validarMedicion(esc.turbulencia().apply(t), "turbulencia", t);
            FaseVuelo fase = Objects.requireNonNull(
                    esc.fase().apply(t),
                    "La fase de vuelo no puede ser nula en t=" + t);

            FlightState estado = new FlightState(t, avion.getAltitud(), avion.getVelocidadVertical(),
                    objetivo, avion.getCombustible(), turbulencia, DT, fase);
            ControlOutput orden = Objects.requireNonNull(
                    motor.paso(estado),
                    "El motor adaptativo devolvió una orden nula en t=" + t);

            double rafaga = turbulencia * ModeloVertical.RAFAGA_MAX * azar.nextGaussian();
            avion.avanzar(orden, rafaga, DT);

            double errorPaso = Math.abs(avion.getAltitud() - objetivo);
            sumaError += errorPaso;
            errorMaximo = Math.max(errorMaximo, errorPaso);
            altitudMinima = Math.min(altitudMinima, avion.getAltitud());
            altitudMaxima = Math.max(altitudMaxima, avion.getAltitud());

            if (i % PASOS_POR_PUNTO == 0) {
                trayectoria.add(new Punto(t, avion.getAltitud(), objetivo, motor.controladorActual()));
            }
        }

        List<RegistroDecision> decisiones = motor.decisiones();
        if (decisiones.isEmpty()) {
            throw new IllegalStateException("La simulación finalizó sin registrar decisiones de control");
        }
        String ultimo = decisiones.get(decisiones.size() - 1).controlador();
        double combustibleUsado = Math.max(0.0, esc.combustible() - avion.getCombustible());

        Vuelo vuelo = new Vuelo(null, esc.nombre(), ultimo, sumaError / pasos,
                combustibleUsado, decisiones.size() - 1,
                decisiones, trayectoria);

        return new ResumenSimulacion(vuelo, errorMaximo, altitudMinima, altitudMaxima,
                pasos, motor.pasosPorControlador());
    }

    private static double validarMedicion(Double valor, String nombre, double tiempo) {
        if (valor == null || !Double.isFinite(valor) || valor < 0) {
            throw new IllegalArgumentException(
                    "Telemetría inválida para '" + nombre + "' en t=" + tiempo + ": " + valor);
        }
        return valor;
    }
}
