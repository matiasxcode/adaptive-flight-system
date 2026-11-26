package com.utp.vuelo.core;

import com.utp.vuelo.api.*;

/** Cumple la interfaz pero no tiene constructor sin parámetros (debe rechazarse). */
public class SinConstructorVacio extends PluginFalso {
    public SinConstructorVacio(String x) {
        super(x, true);
    }
}
