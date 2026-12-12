package com.utp.vuelo.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ControlOutputTest {

    @Test
    void losValoresDentroDelRangoSeConservan() {
        ControlOutput o = new ControlOutput(0.3, 0.7);
        assertEquals(0.3, o.elevador());
        assertEquals(0.7, o.empuje());
    }

    @Test
    void elElevadorSeLimitaEntreMenosUnoYUno() {
        assertEquals(1.0, new ControlOutput(5, 0.5).elevador());
        assertEquals(-1.0, new ControlOutput(-2, 0.5).elevador());
    }

    @Test
    void elEmpujeSeLimitaEntreCeroYUno() {
        assertEquals(0.0, new ControlOutput(0, -3).empuje());
        assertEquals(1.0, new ControlOutput(0, 2).empuje());
    }
}