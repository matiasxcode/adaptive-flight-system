package com.utp.vuelo.core;

import com.utp.vuelo.api.FaseVuelo;

import java.util.List;

/** Reglas por defecto del sistema. Los ids coinciden con los de los plugins. */
public final class Reglas {
    public static final String ECONOMY = "economy-p";
    public static final String STABILITY = "stability-pid";
    public static final String PRECISION = "precision-rk4";

    private Reglas() {
    }

    public static List<Regla> porDefecto(Config cfg) {
        return List.of(
                new Regla("aproximacion",
                        c -> c.fase() == FaseVuelo.APROXIMACION,
                        PRECISION, "Fase de aproximación: se exige la máxima precisión"),
                new Regla("turbulencia",
                        c -> c.turbulencia() >= cfg.umbralTurbulencia(),
                        STABILITY, "Turbulencia sobre el umbral: se prioriza la estabilidad"),
                new Regla("error-altitud",
                        c -> c.errorAltitudPct() > cfg.umbralErrorPct(),
                        STABILITY, "Error de altitud sobre el umbral: se corrige con control estable"));
    }

    public static Decision porOmision() {
        return new Decision(ECONOMY, "Condición normal: se prioriza el consumo");
    }
}
