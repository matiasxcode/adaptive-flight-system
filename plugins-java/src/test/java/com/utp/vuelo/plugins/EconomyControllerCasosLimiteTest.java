package com.utp.vuelo.plugins;

import com.utp.vuelo.api.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EconomyControllerCasosLimiteTest {
    private final EconomyController economy = new EconomyController();

    private static FlightState estado(double altitud, double objetivo) {
        return new FlightState(0, altitud, 0, objetivo, 1000, 0.1, 0.1, FaseVuelo.CRUCERO);
    }

    @Test
    void laOrdenEsProporcionalAlErrorDeAltitud() {
        ControlOutput o = economy.execute(estado(200, 300)).valor(); // error = 100 m
        assertEquals(0.8, o.elevador(), 1e-9);
    }

    @Test
    void siElErrorEsCeroNoOrdenaCorreccion() {
        assertEquals(0.0, economy.execute(estado(300, 300)).valor().elevador(), 1e-9);
    }

    @Test
    void elEmpujeEsBajoYConstante() {
        assertEquals(0.45, economy.execute(estado(0, 500)).valor().empuje(), 1e-9);
        assertEquals(0.45, economy.execute(estado(500, 0)).valor().empuje(), 1e-9);
    }

    @Test
    void laTurbulenciaLimiteEs0punto7() {
        assertTrue(economy.supports(new Context(FaseVuelo.CRUCERO, 0, 0.69, 1000)));
        assertFalse(economy.supports(new Context(FaseVuelo.CRUCERO, 0, 0.70, 1000)));
    }
}