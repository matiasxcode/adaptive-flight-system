package com.utp.vuelo.core;

import com.utp.vuelo.api.Context;
import com.utp.vuelo.api.FaseVuelo;
import com.utp.vuelo.api.FlightController;
import com.utp.vuelo.api.FlightState;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReglasTest {

    private static Map<String, FlightController> pluginsFalsos() {
        Map<String, FlightController> plugins = new LinkedHashMap<>();
        plugins.put(Reglas.ECONOMY, new PluginFalso(Reglas.ECONOMY, true));
        plugins.put(Reglas.STABILITY, new PluginFalso(Reglas.STABILITY, true));
        plugins.put(Reglas.PRECISION, new PluginFalso(Reglas.PRECISION, true));
        return plugins;
    }

    @Test
    void ordenDePrioridadPorDefectoEsAproximacionTurbulenciaYErrorAltitud() {
        List<Regla> reglas = Reglas.porDefecto(Config.porDefecto());
        assertEquals(3, reglas.size());
        assertEquals(List.of("aproximacion", "turbulencia", "error-altitud"),
                reglas.stream().map(Regla::nombre).toList());
        assertThrows(UnsupportedOperationException.class,
                () -> reglas.add(new Regla("extra", c -> true, Reglas.ECONOMY, "extra")));
    }

    @Test
    void jerarquiaPriorizaAproximacionSobreTurbulenciaYErrorAlto() {
        Selector selector = new Selector(Reglas.porDefecto(Config.porDefecto()), Reglas.porOmision());
        Context critico = new Context(FaseVuelo.APROXIMACION, 80.0, 0.95, 500.0);

        Decision decision = selector.seleccionar(critico, pluginsFalsos());

        assertEquals(Reglas.PRECISION, decision.idControlador());
        assertTrue(decision.motivo().toLowerCase().contains("aproximación"));
    }

    @Test
    void jerarquiaPriorizaTurbulenciaSobreErrorDeAltitud() {
        Selector selector = new Selector(Reglas.porDefecto(Config.porDefecto()), Reglas.porOmision());
        Context turbulentoYConError = new Context(FaseVuelo.CRUCERO, 35.0, 0.75, 800.0);

        Decision decision = selector.seleccionar(turbulentoYConError, pluginsFalsos());

        assertEquals(Reglas.STABILITY, decision.idControlador());
        assertTrue(decision.motivo().toLowerCase().contains("turbulencia"));
    }

    @Test
    void jerarquiaActivaErrorDeAltitudCuandoTurbulenciaEsBaja() {
        Selector selector = new Selector(Reglas.porDefecto(Config.porDefecto()), Reglas.porOmision());
        Context soloErrorAlto = new Context(FaseVuelo.DESPEGUE, 12.0, 0.1, 800.0);

        Decision decision = selector.seleccionar(soloErrorAlto, pluginsFalsos());

        assertEquals(Reglas.STABILITY, decision.idControlador());
        assertTrue(decision.motivo().toLowerCase().contains("error de altitud"));
    }

    @Test
    void condicionNormalUsaDecisionPorOmisionEconomy() {
        Selector selector = new Selector(Reglas.porDefecto(Config.porDefecto()), Reglas.porOmision());
        Context normal = new Context(FaseVuelo.CRUCERO, 2.0, 0.2, 800.0);

        Decision decision = selector.seleccionar(normal, pluginsFalsos());

        assertEquals(Reglas.porOmision(), decision);
        assertEquals(Reglas.ECONOMY, decision.idControlador());
    }

    @Test
    void respetaUmbralesPersonalizadosYValoresFrontera() {
        Config personalizada = new Config(0.3, 10.0, 5, List.of());
        Selector selector = new Selector(Reglas.porDefecto(personalizada), Reglas.porOmision());

        // Turbulencia exactamente igual al umbral (>=) activa estabilidad
        Decision enUmbralTurb = selector.seleccionar(
                new Context(FaseVuelo.CRUCERO, 0.0, 0.3, 500), pluginsFalsos());
        assertEquals(Reglas.STABILITY, enUmbralTurb.idControlador());

        // Error exactamente igual al umbral (>) NO activa estabilidad
        Decision enUmbralError = selector.seleccionar(
                new Context(FaseVuelo.CRUCERO, 10.0, 0.1, 500), pluginsFalsos());
        assertEquals(Reglas.ECONOMY, enUmbralError.idControlador());

        // Error apenas superior al umbral activa estabilidad
        Decision sobreUmbralError = selector.seleccionar(
                new Context(FaseVuelo.CRUCERO, 10.01, 0.1, 500), pluginsFalsos());
        assertEquals(Reglas.STABILITY, sobreUmbralError.idControlador());
    }

    @Test
    void rechazaConfiguracionNulaOUmbralesInvalidos() {
        assertThrows(NullPointerException.class, () -> Reglas.porDefecto(null));
        assertThrows(IllegalArgumentException.class,
                () -> Reglas.porDefecto(new Config(-0.1, 5.0, 10, List.of())));
        assertThrows(IllegalArgumentException.class,
                () -> Reglas.porDefecto(new Config(Double.NaN, 5.0, 10, List.of())));
        assertThrows(IllegalArgumentException.class,
                () -> Reglas.porDefecto(new Config(0.5, -1.0, 10, List.of())));
        assertThrows(IllegalArgumentException.class,
                () -> Reglas.porDefecto(new Config(0.5, Double.POSITIVE_INFINITY, 10, List.of())));
    }

    @Test
    void validaContextoYTelemetriaInvalidaEnReglasYMonitor() {
        assertThrows(NullPointerException.class, () -> Reglas.validarContexto(null));
        assertThrows(NullPointerException.class,
                () -> Reglas.validarContexto(new Context(null, 1.0, 0.1, 500)));
        assertThrows(IllegalArgumentException.class,
                () -> Reglas.validarContexto(new Context(FaseVuelo.CRUCERO, Double.NaN, 0.1, 500)));
        assertThrows(IllegalArgumentException.class,
                () -> Reglas.validarContexto(new Context(FaseVuelo.CRUCERO, 1.0, Double.POSITIVE_INFINITY, 500)));
        assertThrows(IllegalArgumentException.class,
                () -> Reglas.validarContexto(new Context(FaseVuelo.CRUCERO, 1.0, 0.1, -10)));

        Monitor monitor = new Monitor();
        assertThrows(NullPointerException.class, () -> monitor.medir(null));
        assertThrows(NullPointerException.class,
                () -> monitor.medir(new FlightState(0, 500, 0, 500, 1000, 0.1, 0.1, null)));
        assertThrows(IllegalArgumentException.class,
                () -> monitor.medir(new FlightState(0, Double.NaN, 0, 500, 1000, 0.1, 0.1, FaseVuelo.CRUCERO)));
        assertThrows(IllegalArgumentException.class,
                () -> monitor.medir(new FlightState(0, 500, Double.NEGATIVE_INFINITY, 500, 1000, 0.1, 0.1, FaseVuelo.CRUCERO)));
        assertThrows(IllegalArgumentException.class,
                () -> monitor.medir(new FlightState(0, 500, 0, 500, 1000, 0.1, 0.0, FaseVuelo.CRUCERO)));
    }

    @Test
    void reglaYDecisionRechazanDatosVaciosONulos() {
        assertThrows(IllegalArgumentException.class,
                () -> new Regla(" ", c -> true, Reglas.ECONOMY, "motivo"));
        assertThrows(NullPointerException.class,
                () -> new Regla("r", null, Reglas.ECONOMY, "motivo"));
        assertThrows(IllegalArgumentException.class,
                () -> new Regla("r", c -> true, "", "motivo"));
        assertThrows(IllegalArgumentException.class,
                () -> new Regla("r", c -> true, Reglas.ECONOMY, " "));

        Regla regla = new Regla("r", c -> true, Reglas.ECONOMY, "motivo");
        assertThrows(NullPointerException.class, () -> regla.aplica(null));

        assertThrows(IllegalArgumentException.class, () -> new Decision(null, "motivo"));
        assertThrows(IllegalArgumentException.class, () -> new Decision(Reglas.ECONOMY, " "));
    }
}
