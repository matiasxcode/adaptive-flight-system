package com.utp.vuelo.api;

/**
 * Modelo simplificado de la dinámica vertical del avión:
 * {@code a = GANANCIA * elevador - ARRASTRE * vz + viento}.
 * Lo comparten el avión (simulación) y los controladores predictivos.
 */
public final class ModeloVertical {
    /** Aceleración vertical máxima por unidad de elevador (m/s²). */
    public static final double GANANCIA = 4.0;
    /** Amortiguamiento aerodinámico (1/s). */
    public static final double ARRASTRE = 0.5;
    /** Aceleración máxima que produce una turbulencia de nivel 1 (m/s²). */
    public static final double RAFAGA_MAX = 3.0;

    /** Clase de utilidad: no se puede instanciar. */
    private ModeloVertical() {
    }

    /**
     * Calcula la aceleración vertical del avión.
     *
     * @param elevador          orden de elevador, de -1 a 1
     * @param velocidadVertical velocidad vertical actual (m/s)
     * @param viento            aceleración vertical causada por el viento (m/s²)
     * @return la aceleración vertical resultante (m/s²)
     */
    public static double aceleracion(double elevador, double velocidadVertical, double viento) {
        return GANANCIA * elevador - ARRASTRE * velocidadVertical + viento;
    }
}