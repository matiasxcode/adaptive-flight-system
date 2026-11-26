package com.utp.vuelo.plugins;

import com.utp.vuelo.api.*;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ControladoresTest {

    private static FlightState estado(double altitud, double objetivo, double vz, double turb) {
        return new FlightState(0, altitud, vz, objetivo, 1000, turb, 0.1, FaseVuelo.CRUCERO);
    }

    private final List<FlightController> plugins =
            List.of(new EconomyController(), new StabilityController());

    @Test
    void todosCumplenElMismoContratoYDevuelvenSalidasValidas() {
        for (FlightController p : plugins) {
            Result<ControlOutput> r = p.execute(estado(100, 200, 0, 0.1));
            assertEquals(p.id(), r.controlador());
            assertTrue(r.valor().elevador() >= -1 && r.valor().elevador() <= 1);
            assertTrue(r.valor().empuje() >= 0 && r.valor().empuje() <= 1);
            assertTrue(r.nanos() >= 0);
        }
    }

    @Test
    void losIdsSonUnicos() {
        Set<String> ids = new HashSet<>();
        plugins.forEach(p -> ids.add(p.id()));
        assertEquals(plugins.size(), ids.size());
    }

    @Test
    void siElAvionEstaPorDebajoDelObjetivoSeOrdenaSubir() {
        for (FlightController p : plugins) {
            assertTrue(p.execute(estado(100, 300, 0, 0)).valor().elevador() > 0, p.id());
        }
    }

    @Test
    void siElAvionEstaPorEncimaDelObjetivoSeOrdenaBajar() {
        for (FlightController p : plugins) {
            assertTrue(p.execute(estado(500, 300, 0, 0)).valor().elevador() < 0, p.id());
        }
    }

    @Test
    void economyNoAceptaTurbulenciaFuerteYStabilitySi() {
        Context fuerte = new Context(FaseVuelo.CRUCERO, 1, 0.9, 1000);
        assertFalse(new EconomyController().supports(fuerte));
        assertTrue(new StabilityController().supports(fuerte));
    }

    @Test
    void stabilityAmortiguaLaVelocidadVertical() {
        StabilityController pid = new StabilityController();
        double sinVelocidad = pid.execute(estado(290, 300, 0, 0)).valor().elevador();
        double conVelocidad = new StabilityController().execute(estado(290, 300, 6, 0)).valor().elevador();
        assertTrue(conVelocidad < sinVelocidad);
    }
}
