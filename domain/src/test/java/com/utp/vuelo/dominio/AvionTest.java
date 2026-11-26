package com.utp.vuelo.dominio;

import com.utp.vuelo.api.ControlOutput;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AvionTest {

    private Avion nuevo(double altitud) {
        return new Avion("OB-1", new Motor(0.8), altitud, 1000);
    }

    @Test
    void elevadorPositivoHaceSubirAlAvion() {
        Avion a = nuevo(100);
        for (int i = 0; i < 50; i++) {
            a.avanzar(new ControlOutput(1.0, 0.5), 0, 0.1);
        }
        assertTrue(a.getAltitud() > 100);
        assertTrue(a.getVelocidadVertical() > 0);
    }

    @Test
    void elCombustibleSoloDisminuye() {
        Avion a = nuevo(100);
        a.avanzar(new ControlOutput(0, 1.0), 0, 1.0);
        assertTrue(a.getCombustible() < 1000);
    }

    @Test
    void nuncaBajaDelSuelo() {
        Avion a = nuevo(5);
        for (int i = 0; i < 200; i++) {
            a.avanzar(new ControlOutput(-1.0, 0.2), 0, 0.1);
        }
        assertEquals(0.0, a.getAltitud());
    }

    @Test
    void polimorfismoComoAeronave() {
        Aeronave a = nuevo(0);
        assertTrue(a.consumo(1.0) > a.consumo(0.0));
    }

    @Test
    void motorRechazaConsumoInvalido() {
        assertThrows(IllegalArgumentException.class, () -> new Motor(0));
    }

    @Test
    void salidaDeControlSeLimitaASuRango() {
        ControlOutput o = new ControlOutput(5, -3);
        assertEquals(1.0, o.elevador());
        assertEquals(0.0, o.empuje());
    }
}
