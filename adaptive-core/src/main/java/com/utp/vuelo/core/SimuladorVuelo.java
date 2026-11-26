package com.utp.vuelo.core;

import com.utp.vuelo.api.ControlOutput;
import com.utp.vuelo.api.FaseVuelo;
import com.utp.vuelo.api.FlightState;
import com.utp.vuelo.api.ModeloVertical;
import com.utp.vuelo.dominio.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Ejecuta un escenario completo: avión + motor adaptativo, paso a paso. */
public class SimuladorVuelo {
    public static final double DT = 0.1;
    private static final int PASOS_POR_PUNTO = 10; // un punto de trayectoria por segundo

    public Vuelo ejecutar(Escenario esc, MotorAdaptativo motor) {
        Avion avion = new Avion("OB-1234", new Motor(0.8), esc.altitudInicial(), esc.combustible());
        Random azar = new Random(esc.semilla());
        List<Punto> trayectoria = new ArrayList<>();

        int pasos = (int) Math.round(esc.duracion() / DT);
        double sumaError = 0;

        for (int i = 0; i < pasos; i++) {
            double t = i * DT;
            double objetivo = esc.objetivo().apply(t);
            double turbulencia = esc.turbulencia().apply(t);
            FaseVuelo fase = esc.fase().apply(t);

            FlightState estado = new FlightState(t, avion.getAltitud(), avion.getVelocidadVertical(),
                    objetivo, avion.getCombustible(), turbulencia, DT, fase);
            ControlOutput orden = motor.paso(estado);

            double rafaga = turbulencia * ModeloVertical.RAFAGA_MAX * azar.nextGaussian();
            avion.avanzar(orden, rafaga, DT);

            sumaError += Math.abs(avion.getAltitud() - objetivo);
            if (i % PASOS_POR_PUNTO == 0) {
                trayectoria.add(new Punto(t, avion.getAltitud(), objetivo, motor.controladorActual()));
            }
        }

        List<RegistroDecision> decisiones = motor.decisiones();
        String ultimo = decisiones.get(decisiones.size() - 1).controlador();
        return new Vuelo(null, esc.nombre(), ultimo, sumaError / pasos,
                esc.combustible() - avion.getCombustible(), decisiones.size() - 1,
                decisiones, trayectoria);
    }
}
