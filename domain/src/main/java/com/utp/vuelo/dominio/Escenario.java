package com.utp.vuelo.dominio;

import com.utp.vuelo.api.FaseVuelo;

import java.util.List;
import java.util.function.DoubleFunction;

/**
 * Situación de vuelo que se simula. El objetivo, la fase y la turbulencia
 * dependen del tiempo (se definen con lambdas).
 */
public record Escenario(String nombre, double duracion, double altitudInicial, double combustible,
                        long semilla, DoubleFunction<Double> objetivo,
                        DoubleFunction<FaseVuelo> fase, DoubleFunction<Double> turbulencia) {

    /** Escenario 1: sube a 600 m y luego se mantiene en crucero tranquilo. */
    public static Escenario despegueCrucero() {
        return new Escenario("despegue-crucero", 180, 0, 5000, 11L,
                t -> 600.0,
                t -> t < 40 ? FaseVuelo.DESPEGUE : FaseVuelo.CRUCERO,
                t -> 0.1);
    }

    /** Escenario 2: crucero estable que entra en una tormenta entre los 30 y 130 s. */
    public static Escenario tormenta() {
        return new Escenario("turbulencia", 180, 590, 5000, 22L,
                t -> 600.0,
                t -> FaseVuelo.CRUCERO,
                t -> t < 30 ? 0.1 : (t < 130 ? 0.8 : 0.2));
    }

    /** Escenario 3: crucero a 400 m y descenso controlado hasta tocar pista. */
    public static Escenario aterrizaje() {
        return new Escenario("aterrizaje", 180, 400, 5000, 33L,
                t -> t < 20 ? 400.0 : Math.max(0.0, 400.0 * (1 - (t - 20) / 120.0)),
                t -> t < 20 ? FaseVuelo.CRUCERO : FaseVuelo.APROXIMACION,
                t -> 0.3);
    }

    public static List<Escenario> predefinidos() {
        return List.of(despegueCrucero(), tormenta(), aterrizaje());
    }
}
