package com.utp.vuelo.core;

import com.utp.vuelo.api.*;
import com.utp.vuelo.dominio.RegistroDecision;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Núcleo adaptativo: mide, decide, ejecuta el plugin elegido y registra cada
 * cambio. Solo conoce la interfaz {@link FlightController}.
 */
public class MotorAdaptativo {
    private final Monitor monitor;
    private final Selector selector;
    private final Map<String, FlightController> plugins;
    private final int permanenciaMinima;
    private final List<RegistroDecision> registro = new ArrayList<>();

    private FlightController actual;
    private FaseVuelo faseActual;
    private int pasosDesdeCambio = 0;

    public MotorAdaptativo(Monitor monitor, Selector selector,
                           Map<String, FlightController> plugins, int permanenciaMinima) {
        this.monitor = monitor;
        this.selector = selector;
        this.plugins = plugins;
        this.permanenciaMinima = permanenciaMinima;
    }

    public ControlOutput paso(FlightState estado) {
        Context ctx = monitor.medir(estado);
        boolean mantener = actual != null
                && estado.fase() == faseActual
                && pasosDesdeCambio < permanenciaMinima
                && actual.supports(ctx);

        if (!mantener) {
            Decision d = selector.seleccionar(ctx, plugins);
            if (actual == null || !d.idControlador().equals(actual.id())) {
                actual = plugins.get(d.idControlador());
                pasosDesdeCambio = 0;
                registro.add(new RegistroDecision(estado.tiempo(), d.idControlador(), d.motivo(),
                        ctx.errorAltitudPct(), ctx.turbulencia()));
            }
            faseActual = estado.fase();
        }
        pasosDesdeCambio++;
        return actual.execute(estado).valor();
    }

    public String controladorActual() {
        return actual == null ? null : actual.id();
    }

    public List<RegistroDecision> decisiones() {
        return List.copyOf(registro);
    }
}
