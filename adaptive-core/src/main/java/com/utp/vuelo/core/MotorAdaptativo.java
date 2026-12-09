package com.utp.vuelo.core;

import com.utp.vuelo.api.*;
import com.utp.vuelo.dominio.RegistroDecision;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
    private final Map<String, Integer> pasosPorControlador = new LinkedHashMap<>();

    private FlightController actual;
    private FaseVuelo faseActual;
    private int pasosDesdeCambio = 0;
    private int totalPasos = 0;

    public MotorAdaptativo(Monitor monitor, Selector selector,
                           Map<String, FlightController> plugins, int permanenciaMinima) {
        this.monitor = Objects.requireNonNull(monitor, "El monitor no puede ser nulo");
        this.selector = Objects.requireNonNull(selector, "El selector no puede ser nulo");
        Objects.requireNonNull(plugins, "El mapa de plugins no puede ser nulo");
        if (plugins.isEmpty()) {
            throw new IllegalArgumentException("Debe registrarse al menos un controlador plugin");
        }
        if (permanenciaMinima < 0) {
            throw new IllegalArgumentException("La permanencia mínima no puede ser negativa");
        }
        Map<String, FlightController> copiaOrdenada = new LinkedHashMap<>();
        for (Map.Entry<String, FlightController> entry : plugins.entrySet()) {
            String key = Objects.requireNonNull(entry.getKey(), "El id de plugin no puede ser nulo");
            FlightController valor = Objects.requireNonNull(entry.getValue(), "El controlador para '" + key + "' no puede ser nulo");
            copiaOrdenada.put(key, valor);
        }
        this.plugins = Collections.unmodifiableMap(copiaOrdenada);
        this.permanenciaMinima = permanenciaMinima;
    }

    public ControlOutput paso(FlightState estado) {
        Objects.requireNonNull(estado, "El estado de vuelo no puede ser nulo");
        Context ctx = monitor.medir(estado);
        boolean mantener = actual != null
                && estado.fase() == faseActual
                && pasosDesdeCambio < permanenciaMinima
                && actual.supports(ctx);

        if (!mantener) {
            Decision d = selector.seleccionar(ctx, plugins);
            if (actual == null || !d.idControlador().equals(actual.id())) {
                FlightController seleccionado = plugins.get(d.idControlador());
                if (seleccionado == null) {
                    throw new IllegalStateException("El selector eligió un controlador inexistente: " + d.idControlador());
                }
                actual = seleccionado;
                pasosDesdeCambio = 0;
                registro.add(new RegistroDecision(estado.tiempo(), d.idControlador(), d.motivo(),
                        ctx.errorAltitudPct(), ctx.turbulencia()));
            }
            faseActual = estado.fase();
        }
        pasosDesdeCambio++;
        totalPasos++;
        pasosPorControlador.merge(actual.id(), 1, Integer::sum);

        Result<ControlOutput> resultado = Objects.requireNonNull(
                actual.execute(estado),
                "El controlador '" + actual.id() + "' devolvió un resultado nulo");
        ControlOutput salida = Objects.requireNonNull(
                resultado.valor(),
                "El controlador '" + actual.id() + "' devolvió una orden nula");
        if (!Double.isFinite(salida.elevador()) || !Double.isFinite(salida.empuje())) {
            throw new IllegalStateException("El controlador '" + actual.id() + "' generó una orden no finita");
        }
        return salida;
    }

    public String controladorActual() {
        return actual == null ? null : actual.id();
    }

    public List<RegistroDecision> decisiones() {
        return List.copyOf(registro);
    }

    /** @return número total de pasos ejecutados por el motor */
    public int totalPasos() {
        return totalPasos;
    }

    /** @return número de pasos acumulados desde el último cambio de controlador */
    public int pasosDesdeUltimoCambio() {
        return pasosDesdeCambio;
    }

    /** @return cantidad de transiciones entre controladores (excluyendo la activación inicial) */
    public int cambios() {
        return Math.max(0, registro.size() - 1);
    }

    /** @return copia inmutable de los pasos ejecutados por cada controlador en orden de aparición */
    public Map<String, Integer> pasosPorControlador() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(pasosPorControlador));
    }
}
