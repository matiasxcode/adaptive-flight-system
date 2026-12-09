package com.utp.vuelo.dominio;

import com.utp.vuelo.api.FaseVuelo;

import java.util.List;
import java.util.Objects;
import java.util.function.DoubleFunction;

/**
 * Situación de vuelo que se simula. El objetivo, la fase y la turbulencia
 * dependen del tiempo (se definen con lambdas).
 */
public record Escenario(String nombre, double duracion, double altitudInicial, double combustible,
                        long semilla, DoubleFunction<Double> objetivo,
                        DoubleFunction<FaseVuelo> fase, DoubleFunction<Double> turbulencia) {

    /**
     * Valida las invariantes de dominio del escenario al construirse.
     */
    public Escenario {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del escenario no puede ser nulo ni vacío");
        }
        if (!Double.isFinite(duracion) || duracion <= 0) {
            throw new IllegalArgumentException("La duración del escenario debe ser un valor finito positivo");
        }
        if (!Double.isFinite(altitudInicial) || altitudInicial < 0) {
            throw new IllegalArgumentException("La altitud inicial no puede ser negativa ni no finita");
        }
        if (!Double.isFinite(combustible) || combustible < 0) {
            throw new IllegalArgumentException("El combustible inicial no puede ser negativo ni no finito");
        }
        Objects.requireNonNull(objetivo, "La función de altitud objetivo no puede ser nula");
        Objects.requireNonNull(fase, "La función de fase de vuelo no puede ser nula");
        Objects.requireNonNull(turbulencia, "La función de turbulencia no puede ser nula");
        nombre = nombre.trim();
    }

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

    /**
     * Escenario adicional de estrés: crucero a 700 m sometido a dos bloques de ráfagas
     * severas intermitentes (turbulencia 0.9) seguido de aproximación controlada con
     * turbulencia moderada. Permite probar histéresis y transiciones entre los tres controladores.
     */
    public static Escenario rafagasSeveras() {
        return new Escenario("rafagas-severas", 180, 700, 5000, 44L,
                t -> t < 130 ? 700.0 : Math.max(200.0, 700.0 - 10.0 * (t - 130)),
                t -> t < 130 ? FaseVuelo.CRUCERO : FaseVuelo.APROXIMACION,
                t -> (t >= 20 && t < 55) || (t >= 85 && t < 120) ? 0.9 : (t >= 130 ? 0.4 : 0.15));
    }

    public static List<Escenario> predefinidos() {
        return List.of(despegueCrucero(), tormenta(), aterrizaje());
    }
}
