package com.utp.vuelo.dominio;

import com.utp.vuelo.api.ControlOutput;

/**
 * Clase abstracta base de cualquier aeronave simulada.
 * <p>
 * El estado de la aeronave (matrícula, altitud, velocidad vertical y
 * combustible) es privado. Solo las subclases pueden modificarlo, y únicamente
 * a través de {@link #actualizar(double, double, double)}, lo que protege la
 * coherencia de los datos (encapsulamiento).
 */
public abstract class Aeronave {

    /** Matrícula que identifica a la aeronave. No cambia después de crearla. */
    private final String matricula;

    /** Altitud actual. El valor 0 corresponde al suelo. */
    private double altitud;

    /** Velocidad vertical actual. Es positiva cuando la aeronave asciende. */
    private double velocidadVertical;

    /** Combustible disponible, en kg. */
    private double combustible;

    /**
     * Crea una aeronave en reposo (velocidad vertical igual a cero).
     *
     * @param matricula          identificador de la aeronave; no puede ser nulo ni vacío
     * @param altitudInicial     altitud de partida; no puede ser negativa
     * @param combustibleInicial combustible de partida en kg; no puede ser negativo
     * @throws IllegalArgumentException si algún parámetro no cumple las condiciones
     */
    protected Aeronave(String matricula, double altitudInicial, double combustibleInicial) {
        if (matricula == null || matricula.isBlank()) {
            throw new IllegalArgumentException("La matrícula no puede estar vacía");
        }
        if (!Double.isFinite(altitudInicial) || altitudInicial < 0) {
            throw new IllegalArgumentException("La altitud inicial debe ser un valor finito no negativo");
        }
        if (!Double.isFinite(combustibleInicial) || combustibleInicial < 0) {
            throw new IllegalArgumentException("El combustible inicial debe ser un valor finito no negativo");
        }
        this.matricula = matricula.trim();
        this.altitud = altitudInicial;
        this.combustible = combustibleInicial;
    }

    /**
     * Avanza la simulación un paso de tiempo aplicando la orden de control
     * y el efecto del viento.
     *
     * @param orden  salida del controlador (elevador y empuje)
     * @param viento perturbación vertical del viento
     * @param dt     duración del paso de simulación en segundos
     */
    public abstract void avanzar(ControlOutput orden, double viento, double dt);

    /**
     * Calcula el consumo de combustible para un nivel de empuje.
     *
     * @param empuje nivel de empuje aplicado
     * @return consumo en kg/s
     */
    public abstract double consumo(double empuje);

    /**
     * Actualiza el estado completo de la aeronave. Solo pueden llamarlo las
     * subclases, al final de cada paso de simulación.
     *
     * @param altitud           nueva altitud (finita y no negativa)
     * @param velocidadVertical nueva velocidad vertical (finita)
     * @param combustible       nuevo combustible restante en kg (finito y no negativo)
     * @throws IllegalArgumentException si algún valor incumple las invariantes físicas
     */
    protected void actualizar(double altitud, double velocidadVertical, double combustible) {
        if (!Double.isFinite(altitud) || altitud < 0) {
            throw new IllegalArgumentException("La altitud debe ser un valor finito no negativo");
        }
        if (!Double.isFinite(velocidadVertical)) {
            throw new IllegalArgumentException("La velocidad vertical debe ser un valor finito");
        }
        if (!Double.isFinite(combustible) || combustible < 0) {
            throw new IllegalArgumentException("El combustible debe ser un valor finito no negativo");
        }
        this.altitud = altitud;
        this.velocidadVertical = velocidadVertical;
        this.combustible = combustible;
    }

    /** @return {@code true} si la aeronave agotó completamente su combustible */
    public boolean sinCombustible() {
        return combustible <= 0.0;
    }

    /** @return la matrícula de la aeronave */
    public String getMatricula() { return matricula; }

    /** @return la altitud actual */
    public double getAltitud() { return altitud; }

    /** @return la velocidad vertical actual */
    public double getVelocidadVertical() { return velocidadVertical; }

    /** @return el combustible restante en kg */
    public double getCombustible() { return combustible; }
}
