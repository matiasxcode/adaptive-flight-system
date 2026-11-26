package com.utp.vuelo.dominio;

import com.utp.vuelo.api.ControlOutput;

/**
 * Clase abstracta base de cualquier aeronave simulada. El estado es privado
 * (encapsulamiento) y solo las subclases pueden modificarlo.
 */
public abstract class Aeronave {
    private final String matricula;
    private double altitud;
    private double velocidadVertical;
    private double combustible;

    protected Aeronave(String matricula, double altitudInicial, double combustibleInicial) {
        this.matricula = matricula;
        this.altitud = altitudInicial;
        this.combustible = combustibleInicial;
    }

    /** Avanza la simulación un paso {@code dt} aplicando la orden y el viento. */
    public abstract void avanzar(ControlOutput orden, double viento, double dt);

    /** Consumo (kg/s) para un nivel de empuje. */
    public abstract double consumo(double empuje);

    protected void actualizar(double altitud, double velocidadVertical, double combustible) {
        this.altitud = altitud;
        this.velocidadVertical = velocidadVertical;
        this.combustible = combustible;
    }

    public String getMatricula() { return matricula; }
    public double getAltitud() { return altitud; }
    public double getVelocidadVertical() { return velocidadVertical; }
    public double getCombustible() { return combustible; }
}
