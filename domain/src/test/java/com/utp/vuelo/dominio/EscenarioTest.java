package com.utp.vuelo.dominio;

import com.utp.vuelo.api.FaseVuelo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EscenarioTest {

    @Test
    void hayTresEscenariosPredefinidos() {
        assertEquals(3, Escenario.predefinidos().size());
    }

    @Test
    void laTormentaSubeLaTurbulenciaEnMedioDelVuelo() {
        Escenario e = Escenario.tormenta();
        assertTrue(e.turbulencia().apply(10.0) < 0.5);
        assertTrue(e.turbulencia().apply(60.0) >= 0.5);
    }

    @Test
    void elAterrizajeTerminaEnElSuelo() {
        Escenario e = Escenario.aterrizaje();
        assertEquals(0.0, e.objetivo().apply(e.duracion()));
        assertEquals(FaseVuelo.APROXIMACION, e.fase().apply(60.0));
    }
}
