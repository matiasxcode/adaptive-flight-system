package com.utp.vuelo.dominio;

import com.utp.vuelo.api.ControlOutput;
import com.utp.vuelo.api.ModeloVertical;

import java.util.Objects;

/**
 * Avión con un motor (composición) y una dinámica vertical simplificada.
 * <p>
 * En cada paso calcula la aceleración vertical a partir del elevador, la
 * velocidad actual y el viento, integra la velocidad y la altitud, y descuenta
 * el combustible consumido por el motor.
 */
public class Avion extends Aeronave {

    /** Motor del avión. Se asigna al crear el avión y no puede cambiar. */
    private final Motor motor;

    /**
     * Crea un avión.
     *
     * @param matricula          identificador del avión
     * @param motor              motor que lo propulsa; no puede ser nulo
     * @param altitudInicial     altitud de partida; no puede ser negativa
     * @param combustibleInicial combustible de partida en kg; no puede ser negativo
     * @throws IllegalArgumentException si el motor es nulo o algún dato es inválido
     */
    public Avion(String matricula, Motor motor, double altitudInicial, double combustibleInicial) {
        super(matricula, altitudInicial, combustibleInicial);
        if (motor == null) {
            throw new IllegalArgumentException("El motor no puede ser nulo");
        }
        this.motor = motor;
    }

    /**
     * Avanza un paso de simulación. La altitud nunca baja de 0: si el avión
     * toca el suelo, su altitud y su velocidad vertical se anulan. Cuando el
     * combustible llega a cero no se consume más combustible ni puede volverse negativo.
     *
     * @param orden  orden del controlador (elevador y empuje); no puede ser nula
     * @param viento perturbación vertical del viento (valor finito)
     * @param dt     duración del paso en segundos (valor finito positivo)
     * @throws NullPointerException     si la orden es nula
     * @throws IllegalArgumentException si el viento no es finito o {@code dt} no es finito positivo
     */
    @Override
    public void avanzar(ControlOutput orden, double viento, double dt) {
        Objects.requireNonNull(orden, "La orden de control no puede ser nula");
        if (!Double.isFinite(viento)) {
            throw new IllegalArgumentException("La perturbación del viento debe ser un valor finito");
        }
        if (!Double.isFinite(dt) || dt <= 0) {
            throw new IllegalArgumentException("El paso de tiempo dt debe ser un valor finito positivo");
        }

        double a = ModeloVertical.aceleracion(orden.elevador(), getVelocidadVertical(), viento);
        double vz = getVelocidadVertical() + a * dt;
        double alt = getAltitud() + vz * dt;
        if (alt < 0) { // no se puede bajar del suelo
            alt = 0;
            vz = 0;
        }
        double consumoPaso = sinCombustible() ? 0.0 : consumo(orden.empuje()) * dt;
        double fuel = Math.max(0.0, getCombustible() - consumoPaso);
        actualizar(alt, vz, fuel);
    }

    /**
     * Delega el cálculo del consumo en el motor. Si el avión no tiene combustible
     * restante, el consumo efectivo es cero.
     *
     * @param empuje nivel de empuje aplicado (de 0 a 1)
     * @return consumo en kg/s
     */
    @Override
    public double consumo(double empuje) {
        double tasa = motor.consumo(empuje);
        return sinCombustible() ? 0.0 : tasa;
    }

    /** @return el motor asignado al avión */
    public Motor getMotor() {
        return motor;
    }
}
