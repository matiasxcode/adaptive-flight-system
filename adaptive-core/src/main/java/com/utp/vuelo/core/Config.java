package com.utp.vuelo.core;

import java.util.List;

/** Configuración del sistema (se lee de config/config.json). */
public record Config(double umbralTurbulencia, double umbralErrorPct,
                     int permanenciaMinimaPasos, List<String> plugins) {

    public static Config porDefecto() {
        return new Config(0.5, 5.0, 20, List.of(
                "com.utp.vuelo.plugins.EconomyController",
                "com.utp.vuelo.plugins.StabilityController",
                "com.utp.vuelo.plugins.scalaimpl.PrecisionController"));
    }
}
