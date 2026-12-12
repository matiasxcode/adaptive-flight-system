package com.utp.vuelo.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModeloVerticalTest {

    @Test
    void elevadorMaximoSinVelocidadNiVientoDaLaGananciaCompleta() {
        assertEquals(4.0, ModeloVertical.aceleracion(1.0, 0.0, 0.0), 1e-9);
    }

    @Test
    void elArrastreFrenaLaVelocidadVertical() {
        assertEquals(-5.0, ModeloVertical.aceleracion(0.0, 10.0, 0.0), 1e-9);
    }

    @Test
    void laRafagaDeVientoSeSumaALaAceleracion() {
        assertEquals(2.5, ModeloVertical.aceleracion(0.0, 0.0, 2.5), 1e-9);
    }

    @Test
    void lasConstantesDelModeloSonLasEsperadas() {
        assertEquals(4.0, ModeloVertical.GANANCIA);
        assertEquals(0.5, ModeloVertical.ARRASTRE);
        assertEquals(3.0, ModeloVertical.RAFAGA_MAX);
    }
}