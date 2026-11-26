package com.utp.vuelo.core;

import com.utp.vuelo.api.*;

/** Plugin de prueba: permite probar el núcleo sin depender de plugins reales. */
public class PluginFalso implements FlightController {
    private final String id;
    private final boolean soporta;

    public PluginFalso() {
        this("falso", true);
    }

    public PluginFalso(String id, boolean soporta) {
        this.id = id;
        this.soporta = soporta;
    }

    @Override public String id() { return id; }
    @Override public boolean supports(Context c) { return soporta; }
    @Override public Result<ControlOutput> execute(FlightState s) {
        return new Result<>(new ControlOutput(0, 0.5), id, 0);
    }
}
