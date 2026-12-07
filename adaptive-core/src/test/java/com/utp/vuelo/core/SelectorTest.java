package com.utp.vuelo.core;

import com.utp.vuelo.api.Context;
import com.utp.vuelo.api.FaseVuelo;
import com.utp.vuelo.api.FlightController;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SelectorTest {
    private final Config cfg = Config.porDefecto();
    private final Selector selector = new Selector(Reglas.porDefecto(cfg), Reglas.porOmision());

    private static Map<String, FlightController> todos() {
        Map<String, FlightController> m = new LinkedHashMap<>();
        m.put(Reglas.ECONOMY, new PluginFalso(Reglas.ECONOMY, true));
        m.put(Reglas.STABILITY, new PluginFalso(Reglas.STABILITY, true));
        m.put(Reglas.PRECISION, new PluginFalso(Reglas.PRECISION, true));
        return m;
    }

    @Test
    void condicionNormalUsaEconomy() {
        Context c = new Context(FaseVuelo.CRUCERO, 1.0, 0.1, 1000);
        assertEquals(Reglas.ECONOMY, selector.seleccionar(c, todos()).idControlador());
    }

    @Test
    void turbulenciaAltaUsaStability() {
        Context c = new Context(FaseVuelo.CRUCERO, 1.0, 0.8, 1000);
        assertEquals(Reglas.STABILITY, selector.seleccionar(c, todos()).idControlador());
    }

    @Test
    void errorGrandeUsaStability() {
        Context c = new Context(FaseVuelo.DESPEGUE, 40.0, 0.1, 1000);
        assertEquals(Reglas.STABILITY, selector.seleccionar(c, todos()).idControlador());
    }

    @Test
    void aproximacionTienePrioridadYUsaPrecision() {
        Context c = new Context(FaseVuelo.APROXIMACION, 40.0, 0.9, 1000);
        assertEquals(Reglas.PRECISION, selector.seleccionar(c, todos()).idControlador());
    }

    @Test
    void siElElegidoNoSoportaLaCondicionUsaUnRespaldo() {
        Map<String, FlightController> m = new LinkedHashMap<>();
        m.put(Reglas.ECONOMY, new PluginFalso(Reglas.ECONOMY, false));
        m.put(Reglas.STABILITY, new PluginFalso(Reglas.STABILITY, true));
        Context c = new Context(FaseVuelo.CRUCERO, 1.0, 0.1, 1000);
        Decision d = selector.seleccionar(c, m);
        assertEquals(Reglas.STABILITY, d.idControlador());
        assertTrue(d.motivo().contains("respaldo"));
    }

    @Test
    void sinPluginsQueSoporten_fallaConClaridad() {
        Map<String, FlightController> m = Map.of(Reglas.ECONOMY, new PluginFalso(Reglas.ECONOMY, false));
        Context c = new Context(FaseVuelo.CRUCERO, 1.0, 0.1, 1000);
        assertThrows(IllegalStateException.class, () -> selector.seleccionar(c, m));
    }

    @Test
    void elMonitorCalculaElErrorEnPorcentaje() {
        var s = new com.utp.vuelo.api.FlightState(0, 570, 0, 600, 1000, 0.3, 0.1, FaseVuelo.CRUCERO);
        Context c = new Monitor().medir(s);
        assertEquals(5.0, c.errorAltitudPct(), 1e-9);
        assertEquals(0.3, c.turbulencia());
    }

    @Test
    void errorExactamenteEnElUmbralNoActivaLaRegla() {
        Context c = new Context(
                FaseVuelo.CRUCERO,
                5.0,
                0.1,
                1000
        );

        Decision decision = selector.seleccionar(c, todos());

        assertEquals(Reglas.ECONOMY, decision.idControlador());
    }

    @Test
    void turbulenciaExactamenteEnElUmbralActivaLaRegla() {
        Context c = new Context(
                FaseVuelo.CRUCERO,
                1.0,
                0.5,
                1000
        );

        Decision decision = selector.seleccionar(c, todos());

        assertEquals(Reglas.STABILITY, decision.idControlador());
    }

}

