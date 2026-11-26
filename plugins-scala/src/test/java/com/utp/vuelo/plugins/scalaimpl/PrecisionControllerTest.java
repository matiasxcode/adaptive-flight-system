package com.utp.vuelo.plugins.scalaimpl;

import com.utp.vuelo.api.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Prueba desde Java el controlador escrito en Scala, usando solo el contrato. */
class PrecisionControllerTest {

    private final FlightController scala = new PrecisionController();

    private static FlightState estado(double altitud, double objetivo, double vz) {
        return new FlightState(0, altitud, vz, objetivo, 1000, 0.2, 0.1, FaseVuelo.APROXIMACION);
    }

    @Test
    void cumpleElContratoJava() {
        assertEquals("precision-rk4", scala.id());
        assertTrue(scala.supports(new Context(FaseVuelo.APROXIMACION, 0, 0.9, 10)));
    }

    @Test
    void ordenaSubirSiEstaMuyAbajo() {
        Result<ControlOutput> r = scala.execute(estado(100, 300, 0));
        assertTrue(r.valor().elevador() > 0);
        assertEquals("precision-rk4", r.controlador());
    }

    @Test
    void ordenaBajarSiEstaMuyArriba() {
        assertTrue(scala.execute(estado(400, 0, 0)).valor().elevador() < 0);
    }

    @Test
    void frenaCuandoLlegaAlObjetivoConVelocidad() {
        // En el objetivo pero subiendo rápido: debe ordenar bajar para frenar
        assertTrue(scala.execute(estado(300, 300, 6)).valor().elevador() < 0);
    }
}
