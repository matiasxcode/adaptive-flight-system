package com.utp.vuelo.dominio;

import com.utp.vuelo.api.ControlOutput;
import com.utp.vuelo.api.ModeloVertical;

/** Avión con un motor (composición) y dinámica vertical simplificada. */
public class Avion extends Aeronave {
    private final Motor motor;

    public Avion(String matricula, Motor motor, double altitudInicial, double combustibleInicial) {
        super(matricula, altitudInicial, combustibleInicial);
        this.motor = motor;
    }

    @Override
    public void avanzar(ControlOutput orden, double viento, double dt) {
        double a = ModeloVertical.aceleracion(orden.elevador(), getVelocidadVertical(), viento);
        double vz = getVelocidadVertical() + a * dt;
        double alt = getAltitud() + vz * dt;
        if (alt < 0) { // no se puede bajar del suelo
            alt = 0;
            vz = 0;
        }
        double fuel = Math.max(0, getCombustible() - consumo(orden.empuje()) * dt);
        actualizar(alt, vz, fuel);
    }

    @Override
    public double consumo(double empuje) {
        return motor.consumo(empuje);
    }
}
