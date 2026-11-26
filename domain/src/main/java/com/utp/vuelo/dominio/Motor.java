package com.utp.vuelo.dominio;

/** Motor del avión. Parte de la composición de {@link Avion}. */
public class Motor {
    private final double consumoBase; // kg/s a empuje máximo

    public Motor(double consumoBase) {
        if (consumoBase <= 0) {
            throw new IllegalArgumentException("El consumo debe ser positivo");
        }
        this.consumoBase = consumoBase;
    }

    /** Consumo de combustible (kg/s) para un empuje de 0 a 1. */
    public double consumo(double empuje) {
        return consumoBase * (0.3 + 0.7 * empuje);
    }
}
