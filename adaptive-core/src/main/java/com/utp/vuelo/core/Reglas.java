package com.utp.vuelo.core;

import com.utp.vuelo.api.Context;
import com.utp.vuelo.api.FaseVuelo;

import java.util.List;
import java.util.Objects;

/** Reglas por defecto del sistema. Los ids coinciden con los de los plugins. */
public final class Reglas {
    public static final String ECONOMY = "economy-p";
    public static final String STABILITY = "stability-pid";
    public static final String PRECISION = "precision-rk4";

    private Reglas() {
    }

    /**
     * Construye la lista ordenada de reglas por defecto validando los umbrales
     * configurados y protegiendo la evaluación frente a telemetría no finita.
     * <p>
     * Orden de prioridad: Aproximación &gt; Turbulencia &gt; Error de altitud &gt; Omisión.
     *
     * @param cfg configuración del sistema; no puede ser nula ni contener umbrales inválidos
     * @return lista inmutable de reglas en orden de prioridad
     */
    public static List<Regla> porDefecto(Config cfg) {
        Objects.requireNonNull(cfg, "La configuración no puede ser nula");
        double umbralTurbulencia = cfg.umbralTurbulencia();
        double umbralErrorPct = cfg.umbralErrorPct();
        if (!Double.isFinite(umbralTurbulencia) || umbralTurbulencia < 0) {
            throw new IllegalArgumentException("El umbral de turbulencia debe ser un valor finito no negativo");
        }
        if (!Double.isFinite(umbralErrorPct) || umbralErrorPct < 0) {
            throw new IllegalArgumentException("El umbral de error porcentual debe ser un valor finito no negativo");
        }

        return List.of(
                new Regla("aproximacion",
                        c -> validarContexto(c).fase() == FaseVuelo.APROXIMACION,
                        PRECISION, "Fase de aproximación: se exige la máxima precisión"),
                new Regla("turbulencia",
                        c -> validarContexto(c).turbulencia() >= umbralTurbulencia,
                        STABILITY, "Turbulencia sobre el umbral: se prioriza la estabilidad"),
                new Regla("error-altitud",
                        c -> validarContexto(c).errorAltitudPct() > umbralErrorPct,
                        STABILITY, "Error de altitud sobre el umbral: se corrige con control estable"));
    }

    public static Decision porOmision() {
        return new Decision(ECONOMY, "Condición normal: se prioriza el consumo");
    }

    /**
     * Valida que el contexto recibido no sea nulo y contenga métricas finitas y válidas.
     *
     * @param c contexto medido por el monitor
     * @return el mismo contexto si es válido
     * @throws NullPointerException     si el contexto o su fase son nulos
     * @throws IllegalArgumentException si alguna métrica es NaN, infinita o negativa
     */
    public static Context validarContexto(Context c) {
        Objects.requireNonNull(c, "El contexto no puede ser nulo");
        Objects.requireNonNull(c.fase(), "La fase de vuelo en el contexto no puede ser nula");
        if (!Double.isFinite(c.errorAltitudPct()) || c.errorAltitudPct() < 0) {
            throw new IllegalArgumentException("El error de altitud porcentual debe ser un valor finito no negativo");
        }
        if (!Double.isFinite(c.turbulencia()) || c.turbulencia() < 0) {
            throw new IllegalArgumentException("La turbulencia debe ser un valor finito no negativo");
        }
        if (!Double.isFinite(c.combustible()) || c.combustible() < 0) {
            throw new IllegalArgumentException("El combustible debe ser un valor finito no negativo");
        }
        return c;
    }
}
