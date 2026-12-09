package com.utp.vuelo.persistencia;

import com.utp.vuelo.api.Context;
import com.utp.vuelo.api.ControlOutput;
import com.utp.vuelo.api.FlightController;
import com.utp.vuelo.api.FlightState;
import com.utp.vuelo.api.Result;
import com.utp.vuelo.core.Config;
import com.utp.vuelo.core.Monitor;
import com.utp.vuelo.core.MotorAdaptativo;
import com.utp.vuelo.core.Reglas;
import com.utp.vuelo.core.Selector;
import com.utp.vuelo.core.SimuladorVuelo;
import com.utp.vuelo.dominio.Escenario;
import com.utp.vuelo.dominio.Punto;
import com.utp.vuelo.dominio.RegistroDecision;
import com.utp.vuelo.dominio.Vuelo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba de integración extremo a extremo entre {@link SimuladorVuelo} (adaptive-core)
 * y {@link VueloDao} (persistence) sobre H2 en memoria.
 */
class IntegracionSimuladorPersistenciaTest {

    private Connection conexion;
    private VueloDao dao;

    @BeforeEach
    void abrir() throws Exception {
        conexion = DriverManager.getConnection("jdbc:h2:mem:integ_" + System.nanoTime(), "sa", "");
        Conexion.crearEsquema(conexion);
        dao = new VueloDao(conexion);
    }

    @AfterEach
    void cerrar() throws Exception {
        conexion.close();
    }

    private static MotorAdaptativo crearMotor(Config cfg) {
        Map<String, FlightController> plugins = new LinkedHashMap<>();
        plugins.put(Reglas.ECONOMY, new ControladorPrueba(Reglas.ECONOMY, 0.01, 0.45));
        plugins.put(Reglas.STABILITY, new ControladorPrueba(Reglas.STABILITY, 0.03, 0.70));
        plugins.put(Reglas.PRECISION, new ControladorPrueba(Reglas.PRECISION, 0.05, 0.60));

        Selector selector = new Selector(Reglas.porDefecto(cfg), Reglas.porOmision());
        return new MotorAdaptativo(new Monitor(), selector, plugins, cfg.permanenciaMinimaPasos());
    }

    @Test
    void ejecutaRafagasSeverasConResumenGuardaEnVueloDaoYRecuperaIntegridad() throws Exception {
        Config cfg = Config.porDefecto();
        MotorAdaptativo motor = crearMotor(cfg);
        SimuladorVuelo simulador = new SimuladorVuelo();

        SimuladorVuelo.ResumenSimulacion resumen = simulador.ejecutarConResumen(
                Escenario.rafagasSeveras(), motor);
        Vuelo simulado = resumen.vuelo();

        assertEquals("rafagas-severas", simulado.escenario());
        assertEquals(1800, resumen.pasosEjecutados());
        assertEquals(180, simulado.trayectoria().size());
        assertEquals(Reglas.PRECISION, simulado.controladorFinal());
        assertTrue(simulado.cambios() >= 2, "Debe registrar múltiples transiciones entre controladores");

        long idGenerado = dao.crear(simulado);
        assertTrue(idGenerado > 0);
        assertEquals(1, dao.contar());

        Optional<Vuelo> recuperadoOpt = dao.buscar(idGenerado);
        assertTrue(recuperadoOpt.isPresent(), "El vuelo guardado debe recuperarse por ID");

        Vuelo recuperado = recuperadoOpt.get();
        assertEquals(idGenerado, recuperado.id());
        assertEquals(simulado.escenario(), recuperado.escenario());
        assertEquals(simulado.controladorFinal(), recuperado.controladorFinal());
        assertEquals(simulado.errorMedioM(), recuperado.errorMedioM(), 1e-6);
        assertEquals(simulado.combustibleUsado(), recuperado.combustibleUsado(), 1e-6);
        assertEquals(simulado.cambios(), recuperado.cambios());

        assertEquals(simulado.decisiones().size(), recuperado.decisiones().size());
        for (int i = 0; i < simulado.decisiones().size(); i++) {
            RegistroDecision esperado = simulado.decisiones().get(i);
            RegistroDecision actual = recuperado.decisiones().get(i);
            assertEquals(esperado.tiempo(), actual.tiempo(), 1e-6);
            assertEquals(esperado.controlador(), actual.controlador());
            assertEquals(esperado.motivo(), actual.motivo());
            assertEquals(esperado.errorPct(), actual.errorPct(), 1e-6);
            assertEquals(esperado.turbulencia(), actual.turbulencia(), 1e-6);
        }

        assertEquals(simulado.trayectoria().size(), recuperado.trayectoria().size());
        for (int i = 0; i < simulado.trayectoria().size(); i++) {
            Punto esperado = simulado.trayectoria().get(i);
            Punto actual = recuperado.trayectoria().get(i);
            assertEquals(esperado.tiempo(), actual.tiempo(), 1e-6);
            assertEquals(esperado.altitud(), actual.altitud(), 1e-6);
            assertEquals(esperado.objetivo(), actual.objetivo(), 1e-6);
            assertEquals(esperado.controlador(), actual.controlador());
        }

        List<String> controladoresUsados = recuperado.decisiones().stream()
                .map(RegistroDecision::controlador)
                .distinct()
                .toList();
        assertTrue(controladoresUsados.contains(Reglas.ECONOMY));
        assertTrue(controladoresUsados.contains(Reglas.STABILITY));
        assertTrue(controladoresUsados.contains(Reglas.PRECISION));

        List<Vuelo> listado = dao.listar();
        assertEquals(1, listado.size());
        assertEquals(idGenerado, listado.get(0).id());
    }

    /** Implementación polimórfica de {@link FlightController} para pruebas de integración. */
    private static final class ControladorPrueba implements FlightController {
        private final String id;
        private final double kp;
        private final double empuje;

        private ControladorPrueba(String id, double kp, double empuje) {
            this.id = id;
            this.kp = kp;
            this.empuje = empuje;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public boolean supports(Context c) {
            return true;
        }

        @Override
        public Result<ControlOutput> execute(FlightState s) {
            double error = s.altitudObjetivo() - s.altitud();
            double elevador = kp * error - 0.25 * s.velocidadVertical();
            return new Result<>(new ControlOutput(elevador, empuje), id, 1L);
        }
    }
}
