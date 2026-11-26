package com.utp.vuelo.core;

import com.utp.vuelo.api.Context;

import java.util.function.Predicate;

/** Regla de adaptación: si la condición se cumple, se prefiere cierto controlador. */
public record Regla(String nombre, Predicate<Context> condicion, String idControlador, String motivo) {
    public boolean aplica(Context c) {
        return condicion.test(c);
    }
}
