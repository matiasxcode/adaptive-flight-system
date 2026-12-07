package com.utp.vuelo.core;
import com.utp.vuelo.api.Context;
import com.utp.vuelo.api.FaseVuelo;
import com.utp.vuelo.api.FlightState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MonitorTest {

    private final Monitor monitor = new Monitor();

    @Test
    void calculaErrorPorDebajoDelObjetivo() {
        FlightState estado = new FlightState(
                0, 570, 0, 600, 1000, 0.2, 0.1,
                FaseVuelo.CRUCERO
        );

        Context contexto = monitor.medir(estado);

        assertEquals(5.0, contexto.errorAltitudPct(), 0.001);
    }

    @Test
    void calculaErrorPorEncimaDelObjetivo() {
        FlightState estado = new FlightState(
                0, 630, 0, 600, 1000, 0.2, 0.1,
                FaseVuelo.CRUCERO
        );

        Context contexto = monitor.medir(estado);

        assertEquals(5.0, contexto.errorAltitudPct(), 0.001);
    }

    @Test
    void errorCeroCuandoAlcanzaElObjetivo() {
        FlightState estado = new FlightState(
                0, 600, 0, 600, 1000, 0.2, 0.1,
                FaseVuelo.CRUCERO
        );

        Context contexto = monitor.medir(estado);

        assertEquals(0.0, contexto.errorAltitudPct(), 0.001);
    }

    @Test
    void utilizaReferenciaMinimaDeCien() {
        FlightState estado = new FlightState(
                0, 40, 0, 50, 1000, 0.2, 0.1,
                FaseVuelo.CRUCERO
        );

        Context contexto = monitor.medir(estado);

        assertEquals(10.0, contexto.errorAltitudPct(), 0.001);
    }

    @Test
    void conservaDatosDelVueloEnContext() {
        FlightState estado = new FlightState(
                0, 600, 0, 600, 850, 0.4, 0.1,
                FaseVuelo.APROXIMACION
        );

        Context contexto = monitor.medir(estado);

        assertEquals(FaseVuelo.APROXIMACION, contexto.fase());
        assertEquals(0.4, contexto.turbulencia(), 0.001);
        assertEquals(850, contexto.combustible(), 0.001);
    }
}

