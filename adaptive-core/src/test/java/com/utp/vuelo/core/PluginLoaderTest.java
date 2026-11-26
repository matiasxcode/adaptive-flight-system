package com.utp.vuelo.core;

import com.utp.vuelo.api.FlightController;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PluginLoaderTest {

    @Test
    void cargaUnaClaseValidaPorReflection() {
        FlightController p = PluginLoader.cargar("com.utp.vuelo.core.PluginFalso");
        assertEquals("falso", p.id());
    }

    @Test
    void rechazaUnaClaseQueNoCumpleElContrato() {
        assertThrows(PluginInvalidoException.class, () -> PluginLoader.cargar("java.lang.String"));
    }

    @Test
    void rechazaUnaClaseInexistente() {
        assertThrows(PluginInvalidoException.class, () -> PluginLoader.cargar("no.existe.Plugin"));
    }

    @Test
    void rechazaUnPluginSinConstructorVacio() {
        assertThrows(PluginInvalidoException.class,
                () -> PluginLoader.cargar("com.utp.vuelo.core.SinConstructorVacio"));
    }

    @Test
    void indexaLosPluginsPorId() {
        Map<String, FlightController> m = PluginLoader.cargarTodos(List.of("com.utp.vuelo.core.PluginFalso"));
        assertTrue(m.containsKey("falso"));
    }

    @Test
    void rechazaIdsRepetidos() {
        assertThrows(PluginInvalidoException.class, () -> PluginLoader.cargarTodos(
                List.of("com.utp.vuelo.core.PluginFalso", "com.utp.vuelo.core.PluginFalso")));
    }
}
