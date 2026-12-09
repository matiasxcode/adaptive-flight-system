package com.utp.vuelo.core;

import com.utp.vuelo.api.Context;

import java.util.Objects;
import java.util.function.Predicate;

/** Regla de adaptación: si la condición se cumple, se prefiere cierto controlador. */
public record Regla(String nombre, Predicate<Context> condicion, String idControlador, String motivo) {

    /** Valida que los metadatos y el predicado de la regla estén completos. */
    public Regla {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la regla no puede ser nulo ni vacío");
        }
        Objects.requireNonNull(condicion, "La condición de la regla no puede ser nula");
        if (idControlador == null || idControlador.isBlank()) {
            throw new IllegalArgumentException("El id del controlador objetivo no puede ser nulo ni vacío");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("El motivo de la regla no puede ser nulo ni vacío");
        }
        nombre = nombre.trim();
        idControlador = idControlador.trim();
        motivo = motivo.trim();
    }

    public boolean aplica(Context c) {
        Objects.requireNonNull(c, "El contexto a evaluar no puede ser nulo");
        return condicion.test(c);
    }
}
