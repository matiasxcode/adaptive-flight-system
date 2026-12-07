package com.utp.vuelo.core;

import com.utp.vuelo.api.*;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MotorAdaptativoTest {

    private MotorAdaptativo motor(int permanencia) {
        Map<String, FlightController> m = new LinkedHashMap<>();
        m.put(Reglas.ECONOMY, new PluginFalso(Reglas.ECONOMY, true));
        m.put(Reglas.STABILITY, new PluginFalso(Reglas.STABILITY, true));
        m.put(Reglas.PRECISION, new PluginFalso(Reglas.PRECISION, true));
        Selector s = new Selector(Reglas.porDefecto(Config.porDefecto()), Reglas.porOmision());
        return new MotorAdaptativo(new Monitor(), s, m, permanencia);
    }

    private static FlightState estado(double t, double turb, FaseVuelo fase) {
        return new FlightState(t, 600, 0, 600, 1000, turb, 0.1, fase);
    }

    @Test
    void cambiaDeControladorCuandoSubeLaTurbulencia() {
        MotorAdaptativo m = motor(0);
        m.paso(estado(0, 0.1, FaseVuelo.CRUCERO));
        assertEquals(Reglas.ECONOMY, m.controladorActual());
        m.paso(estado(1, 0.9, FaseVuelo.CRUCERO));
        assertEquals(Reglas.STABILITY, m.controladorActual());
        assertEquals(2, m.decisiones().size());
        assertFalse(m.decisiones().get(1).motivo().isBlank());
    }

    @Test
    void laPermanenciaMinimaEvitaCambiosDemasiadoSeguidos() {
        MotorAdaptativo m = motor(10);
        m.paso(estado(0, 0.1, FaseVuelo.CRUCERO));
        m.paso(estado(0.1, 0.9, FaseVuelo.CRUCERO)); // aún no pasan 10 pasos
        assertEquals(Reglas.ECONOMY, m.controladorActual());
    }

    @Test
    void unCambioDeFaseSaltaLaPermanenciaMinima() {
        MotorAdaptativo m = motor(1000);
        m.paso(estado(0, 0.1, FaseVuelo.CRUCERO));
        m.paso(estado(0.1, 0.1, FaseVuelo.APROXIMACION));
        assertEquals(Reglas.PRECISION, m.controladorActual());
    }

    @Test
    void noRegistraDecisionesSiNoHayCambio() {
        MotorAdaptativo m = motor(0);
        for (int i = 0; i < 20; i++) {
            m.paso(estado(i, 0.1, FaseVuelo.CRUCERO));
        }
        assertEquals(1, m.decisiones().size());
    }

    @Test
    void respetaLaPermanenciaMinimaDeDosSegundos() {
        MotorAdaptativo m = motor(20);

        m.paso(estado(0, 0.1, FaseVuelo.CRUCERO));

        // Durante los siguientes 19 pasos debe mantener Economy.
        for (int i = 1; i <= 19; i++) {
            m.paso(estado(i * 0.1, 0.9, FaseVuelo.CRUCERO));
            assertEquals(Reglas.ECONOMY, m.controladorActual());
        }

        // Al cumplirse los 2 segundos puede cambiar a Stability.
        m.paso(estado(2.0, 0.9, FaseVuelo.CRUCERO));

        assertEquals(Reglas.STABILITY, m.controladorActual());
    }

}
