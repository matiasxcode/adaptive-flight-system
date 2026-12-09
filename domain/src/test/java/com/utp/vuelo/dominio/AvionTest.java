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
        assertEquals(0.0, a.getVelocidadVertical());
    }

    @Test
    void polimorfismoComoAeronave() {
        Aeronave a = nuevo(0);
        assertTrue(a.consumo(1.0) > a.consumo(0.0));
    }

    @Test
    void motorRechazaConsumoInvalido() {
        assertThrows(IllegalArgumentException.class, () -> new Motor(0));
        assertThrows(IllegalArgumentException.class, () -> new Motor(-0.5));
        assertThrows(IllegalArgumentException.class, () -> new Motor(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Motor(Double.POSITIVE_INFINITY));
    }

    @Test
    void motorCalculaConsumoEnRalentiYMaximoYValidaRangoDeEmpuje() {
        Motor motor = new Motor(1.0);
        assertEquals(1.0, motor.getConsumoBase(), 1e-9);
        assertEquals(0.3, motor.consumo(0.0), 1e-9);
        assertEquals(1.0, motor.consumo(1.0), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> motor.consumo(-0.1));
        assertThrows(IllegalArgumentException.class, () -> motor.consumo(1.1));
        assertThrows(IllegalArgumentException.class, () -> motor.consumo(Double.NaN));
    }

    @Test
    void salidaDeControlSeLimitaASuRango() {
        ControlOutput o = new ControlOutput(5, -3);
        assertEquals(1.0, o.elevador());
        assertEquals(0.0, o.empuje());
    }

    @Test
    void controlaConsumoCuandoElCombustibleLlegaACero() {
        Avion a = new Avion("OB-2", new Motor(2.0), 300, 1.0);
        assertFalse(a.sinCombustible());

        // Paso con empuje máximo (2.0 kg/s * 1.0 s = 2.0 kg > 1.0 kg disponible)
        a.avanzar(new ControlOutput(0.0, 1.0), 0.0, 1.0);
        assertEquals(0.0, a.getCombustible(), 1e-9);
        assertTrue(a.sinCombustible());
        assertEquals(0.0, a.consumo(1.0), 1e-9);

        // Pasos posteriores mantienen el combustible exactamente en 0 sin fallar
        a.avanzar(new ControlOutput(0.2, 1.0), 0.0, 0.5);
        assertEquals(0.0, a.getCombustible(), 1e-9);
        assertTrue(a.sinCombustible());
    }

    @Test
    void rechazaParametrosInvalidosAlConstruirAvion() {
        Motor motor = new Motor(0.8);
        assertThrows(IllegalArgumentException.class, () -> new Avion(null, motor, 100, 500));
        assertThrows(IllegalArgumentException.class, () -> new Avion("   ", motor, 100, 500));
        assertThrows(IllegalArgumentException.class, () -> new Avion("OB-1", null, 100, 500));
        assertThrows(IllegalArgumentException.class, () -> new Avion("OB-1", motor, -1, 500));
        assertThrows(IllegalArgumentException.class, () -> new Avion("OB-1", motor, Double.NaN, 500));
        assertThrows(IllegalArgumentException.class, () -> new Avion("OB-1", motor, Double.POSITIVE_INFINITY, 500));
        assertThrows(IllegalArgumentException.class, () -> new Avion("OB-1", motor, 100, -10));
        assertThrows(IllegalArgumentException.class, () -> new Avion("OB-1", motor, 100, Double.NaN));
    }

    @Test
    void normalizaMatriculaYExponeMotorInmutable() {
        Motor motor = new Motor(0.8);
        Avion a = new Avion("  OB-777  ", motor, 0, 0);
        assertEquals("OB-777", a.getMatricula());
        assertSame(motor, a.getMotor());
        assertTrue(a.sinCombustible());
    }

    @Test
    void avanzarRechazaOrdenNulaVientoNoFinitoODtInvalido() {
        Avion a = nuevo(200);
        ControlOutput orden = new ControlOutput(0.2, 0.5);

        assertThrows(NullPointerException.class, () -> a.avanzar(null, 0.0, 0.1));
        assertThrows(IllegalArgumentException.class, () -> a.avanzar(orden, Double.NaN, 0.1));
        assertThrows(IllegalArgumentException.class, () -> a.avanzar(orden, Double.POSITIVE_INFINITY, 0.1));
        assertThrows(IllegalArgumentException.class, () -> a.avanzar(orden, 0.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> a.avanzar(orden, 0.0, -0.1));
        assertThrows(IllegalArgumentException.class, () -> a.avanzar(orden, 0.0, Double.NaN));
    }
}
