package com.utp.vuelo.launcher;

import com.utp.vuelo.api.FlightController;
import com.utp.vuelo.core.*;
import com.utp.vuelo.dominio.Escenario;
import com.utp.vuelo.dominio.Vuelo;

import java.util.Map;

/** Arma el sistema adaptativo completo y corre escenarios. */
public final class Escenarios {
    private Escenarios() {
    }

    /** Cada ejecución carga plugins nuevos por Reflection (así el PID parte sin memoria). */
    public static Vuelo correr(Escenario escenario, Config cfg) {
        Map<String, FlightController> plugins = PluginLoader.cargarTodos(cfg.plugins());
        Selector selector = new Selector(Reglas.porDefecto(cfg), Reglas.porOmision());
        MotorAdaptativo motor = new MotorAdaptativo(new Monitor(), selector, plugins, cfg.permanenciaMinimaPasos());
        return new SimuladorVuelo().ejecutar(escenario, motor);
    }
}
