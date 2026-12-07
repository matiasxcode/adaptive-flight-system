/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.utp.vuelo.plugins;

/**
 *
 * @author matias
 */
import com.utp.vuelo.api.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class EconomyControllerTest {
    private static final double DELTA = 1e-9;

    private static FlightState estado(double altitud, double objetivo) {
        return new FlightState(0, altitud, 0, objetivo, 1000, 0, 0.1, FaseVuelo.CRUCERO);
    }

    private static Context contexto(double turbulencia) {
        return new Context(FaseVuelo.CRUCERO, 1, turbulencia, 1000);
    }

    @Test
    void elIdEsElEsperado() {
        assertEquals("economy-p", new EconomyController().id());
    }

    @Test
    void aceptaTurbulenciaBajaYModerada() {
        EconomyController c = new EconomyController();
        assertTrue(c.supports(contexto(0.0)));
        assertTrue(c.supports(contexto(0.69)));
    }

    @Test
    void rechazaTurbulenciaDeSietePorCientoOMas() {
        EconomyController c = new EconomyController();
        assertFalse(c.supports(contexto(0.7)));
        assertFalse(c.supports(contexto(0.9)));
    }

    @Test
    void elevadorEsProporcionalAlError() {
        EconomyController c = new EconomyController();
        // error = 100 -> 0.008 * 100 = 0.8
        assertEquals(0.8, c.execute(estado(100, 200)).valor().elevador(), DELTA);
        // error = -50 -> 0.008 * (-50) = -0.4
        assertEquals(-0.4, c.execute(estado(250, 200)).valor().elevador(), DELTA);
    }

    @Test
    void sinErrorElElevadorEsCero() {
        EconomyController c = new EconomyController();
        assertEquals(0.0, c.execute(estado(300, 300)).valor().elevador(), DELTA);
    }

    @Test
    void elElevadorSeLimitaAUnoYMenosUno() {
        EconomyController c = new EconomyController();
        assertEquals(1.0, c.execute(estado(0, 1_000_000)).valor().elevador(), DELTA);
        assertEquals(-1.0, c.execute(estado(1_000_000, 0)).valor().elevador(), DELTA);
    }

    @Test
    void elEmpujeEsSiempreElFijo() {
        EconomyController c = new EconomyController();
        assertEquals(0.45, c.execute(estado(0, 500)).valor().empuje(), DELTA);
        assertEquals(0.45, c.execute(estado(500, 0)).valor().empuje(), DELTA);
    }

    @Test
    void elResultadoIdentificaAlControladorYMideElTiempo() {
        Result<ControlOutput> r = new EconomyController().execute(estado(100, 200));
        assertEquals("economy-p", r.controlador());
        assertTrue(r.nanos() >= 0);
    }
}
