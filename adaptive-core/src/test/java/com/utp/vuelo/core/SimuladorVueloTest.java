package com.utp.vuelo.core;

import com.utp.vuelo.api.FaseVuelo;
import com.utp.vuelo.api.FlightController;
import com.utp.vuelo.dominio.Escenario;
import com.utp.vuelo.dominio.RegistroDecision;
import com.utp.vuelo.dominio.Vuelo;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SimuladorVueloTest {

    private final SimuladorVuelo simulador = new SimuladorVuelo();

    private static Map<String, FlightController> pluginsFalsos() {
        Map<String, FlightController> plugins = new LinkedHashMap<>();
        plugins.put(Reglas.ECONOMY, new PluginFalso(Reglas.ECONOMY, true));
        plugins.put(Reglas.STABILITY, new PluginFalso(Reglas.STABILITY, true));
        plugins.put(Reglas.PRECISION, new PluginFalso(Reglas.PRECISION, true));
        return plugins;
    }

    private static MotorAdaptativo nuevoMotor(int permanenciaMinima) {
        Selector selector = new Selector(Reglas.porDefecto(Config.porDefecto()), Reglas.porOmision());
        return new MotorAdaptativo(new Monitor(), selector, pluginsFalsos(), permanenciaMinima);
    }

    @Test
    void ejecutaEscenarioDeterministaConResultadosReproducibles() {
        Escenario escenario = new Escenario(
                "crucero-determinista", 30.0, 500.0, 2000.0, 99L,
                t -> 500.0,
                t -> t < 20.0 ? FaseVuelo.CRUCERO : FaseVuelo.APROXIMACION,
                t -> t >= 10.0 && t < 20.0 ? 0.8 : 0.1);

        Vuelo vueloA = simulador.ejecutar(escenario, nuevoMotor(10));
        Vuelo vueloB = simulador.ejecutar(escenario, nuevoMotor(10));

        assertEquals(vueloA.escenario(), vueloB.escenario());
        assertEquals(vueloA.controladorFinal(), vueloB.controladorFinal());
        assertEquals(vueloA.errorMedioM(), vueloB.errorMedioM(), 1e-12);
        assertEquals(vueloA.combustibleUsado(), vueloB.combustibleUsado(), 1e-12);
        assertEquals(vueloA.cambios(), vueloB.cambios());
        assertEquals(vueloA.decisiones(), vueloB.decisiones());
        assertEquals(vueloA.trayectoria(), vueloB.trayectoria());
        assertEquals(30, vueloA.trayectoria().size());
        assertEquals(Reglas.PRECISION, vueloA.controladorFinal());
    }

    @Test
    void ejecutaRafagasSeverasConResumenYRecorreLosTresControladores() {
        MotorAdaptativo motor = nuevoMotor(20);
        SimuladorVuelo.ResumenSimulacion resumen = simulador.ejecutarConResumen(
                Escenario.rafagasSeveras(), motor);

        Vuelo vuelo = resumen.vuelo();
        List<String> controladoresUsados = vuelo.decisiones().stream()
                .map(RegistroDecision::controlador)
                .distinct()
                .toList();

        assertEquals("rafagas-severas", vuelo.escenario());
        assertEquals(1800, resumen.pasosEjecutados());
        assertEquals(1800, motor.totalPasos());
        assertEquals(180, vuelo.trayectoria().size());
        assertEquals(Reglas.PRECISION, vuelo.controladorFinal());
        assertTrue(controladoresUsados.contains(Reglas.ECONOMY));
        assertTrue(controladoresUsados.contains(Reglas.STABILITY));
        assertTrue(controladoresUsados.contains(Reglas.PRECISION));

        int sumaPasos = resumen.pasosPorControlador().values().stream()
                .mapToInt(Integer::intValue)
                .sum();
        assertEquals(resumen.pasosEjecutados(), sumaPasos);
        assertTrue(resumen.errorMaximoM() >= vuelo.errorMedioM());
        assertTrue(resumen.altitudMinimaM() <= resumen.altitudMaximaM());
        assertTrue(vuelo.combustibleUsado() > 0.0);
    }

    @Test
    void histeresisReduceCambiosAnteOscilacionesRapidasDeTurbulencia() {
        // Turbulencia alterna por encima y por debajo del umbral (0.5) cada 0.5 s
        Escenario oscilante = new Escenario(
                "oscilacion-umbral", 15.0, 600.0, 2000.0, 7L,
                t -> 600.0,
                t -> FaseVuelo.CRUCERO,
                t -> ((int) (t * 2)) % 2 == 0 ? 0.1 : 0.7);

        Vuelo sinHisteresis = simulador.ejecutar(oscilante, nuevoMotor(0));
        Vuelo conHisteresis = simulador.ejecutar(oscilante, nuevoMotor(20));

        assertTrue(conHisteresis.cambios() < sinHisteresis.cambios(),
                "La permanencia mínima debe reducir rebotes: con=" + conHisteresis.cambios()
                        + ", sin=" + sinHisteresis.cambios());
    }

    @Test
    void cambioDeFaseAAproximacionInterrumpeHisteresisInmediatamente() {
        Escenario cambioFase = new Escenario(
                "cambio-fase-rapido", 5.0, 500.0, 1000.0, 5L,
                t -> 500.0,
                t -> t < 1.0 ? FaseVuelo.CRUCERO : FaseVuelo.APROXIMACION,
                t -> 0.0);

        // Permanencia muy alta (1000 pasos) no debe retrasar el cambio al entrar en APROXIMACION
        Vuelo vuelo = simulador.ejecutar(cambioFase, nuevoMotor(1000));

        assertEquals(Reglas.PRECISION, vuelo.controladorFinal());
        assertTrue(vuelo.decisiones().stream()
                .anyMatch(d -> Reglas.PRECISION.equals(d.controlador()) && d.tiempo() <= 1.1));
    }

    @Test
    void rechazaPrecondicionesNulasODuracionInsuficiente() {
        MotorAdaptativo motor = nuevoMotor(10);
        assertThrows(NullPointerException.class, () -> simulador.ejecutar(null, motor));
        assertThrows(NullPointerException.class, () -> simulador.ejecutar(Escenario.tormenta(), null));

        Escenario demasiadoCorto = new Escenario(
                "muy-corto", 0.01, 100.0, 500.0, 1L,
                t -> 100.0, t -> FaseVuelo.CRUCERO, t -> 0.0);
        assertThrows(IllegalArgumentException.class, () -> simulador.ejecutar(demasiadoCorto, motor));
    }

    @Test
    void rechazaTelemetriaInvalidaONaNGeneradaPorElEscenario() {
        Escenario objetivoNaN = new Escenario(
                "objetivo-nan", 2.0, 100.0, 500.0, 1L,
                t -> t >= 0.5 ? Double.NaN : 100.0,
                t -> FaseVuelo.CRUCERO,
                t -> 0.1);
        assertThrows(IllegalArgumentException.class, () -> simulador.ejecutar(objetivoNaN, nuevoMotor(0)));

        Escenario turbulenciaInfinita = new Escenario(
                "turb-infinita", 2.0, 100.0, 500.0, 1L,
                t -> 100.0,
                t -> FaseVuelo.CRUCERO,
                t -> Double.POSITIVE_INFINITY);
        assertThrows(IllegalArgumentException.class, () -> simulador.ejecutar(turbulenciaInfinita, nuevoMotor(0)));

        Escenario faseNula = new Escenario(
                "fase-nula", 2.0, 100.0, 500.0, 1L,
                t -> 100.0,
                t -> null,
                t -> 0.1);
        assertThrows(NullPointerException.class, () -> simulador.ejecutar(faseNula, nuevoMotor(0)));
    }

    @Test
    void motorAdaptativoValidaDependenciasYProtegeMapaDePlugins() {
        Selector selector = new Selector(Reglas.porDefecto(Config.porDefecto()), Reglas.porOmision());
        Map<String, FlightController> plugins = pluginsFalsos();

        assertThrows(NullPointerException.class, () -> new MotorAdaptativo(null, selector, plugins, 5));
        assertThrows(NullPointerException.class, () -> new MotorAdaptativo(new Monitor(), null, plugins, 5));
        assertThrows(NullPointerException.class, () -> new MotorAdaptativo(new Monitor(), selector, null, 5));
        assertThrows(IllegalArgumentException.class, () -> new MotorAdaptativo(new Monitor(), selector, Map.of(), 5));
        assertThrows(IllegalArgumentException.class, () -> new MotorAdaptativo(new Monitor(), selector, plugins, -1));

        // Mutar el mapa original después de crear el motor no debe afectar al motor
        MotorAdaptativo motor = new MotorAdaptativo(new Monitor(), selector, plugins, 0);
        plugins.clear();
        assertThrows(NullPointerException.class, () -> motor.paso(null));

        Vuelo vuelo = simulador.ejecutar(new Escenario(
                "corto-seguro", 2.0, 500.0, 500.0, 3L,
                t -> 500.0, t -> FaseVuelo.CRUCERO, t -> 0.0), motor);
        assertEquals(Reglas.ECONOMY, vuelo.controladorFinal());
        assertEquals(20, motor.totalPasos());
        assertEquals(0, motor.cambios());
    }
}
