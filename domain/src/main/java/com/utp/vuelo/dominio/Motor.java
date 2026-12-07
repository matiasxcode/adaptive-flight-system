package com.utp.vuelo.dominio;

/**
 * Motor del avión. Forma parte de la composición de {@link Avion}.
 * <p>
 * Su consumo depende de un valor base y del nivel de empuje: al ralentí
 * consume el 30 % del consumo base y a empuje máximo el 100 %.
 */
public class Motor {

    /** Consumo de combustible a empuje máximo, en kg/s. */
    private final double consumoBase;

    /**
     * Crea un motor.
     *
     * @param consumoBase consumo a empuje máximo en kg/s; debe ser positivo
     * @throws IllegalArgumentException si el consumo no es positivo
     */
    public Motor(double consumoBase) {
        if (consumoBase <= 0) {
            throw new IllegalArgumentException("El consumo debe ser positivo");
        }
        this.consumoBase = consumoBase;
    }

    /**
     * Calcula el consumo de combustible para un nivel de empuje.
     *
     * @param empuje nivel de empuje, de 0 (ralentí) a 1 (máximo)
     * @return consumo en kg/s
     */
    public double consumo(double empuje) {
        return consumoBase * (0.3 + 0.7 * empuje);
    }
}
