package com.utp.vuelo.core;

/** Controlador elegido y la razón. */
public record Decision(String idControlador, String motivo) {

    /** Valida que toda decisión identifique un controlador y explique su motivo. */
    public Decision {
        if (idControlador == null || idControlador.isBlank()) {
            throw new IllegalArgumentException("El id del controlador no puede ser nulo ni vacío");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("El motivo de la decisión no puede ser nulo ni vacío");
        }
        idControlador = idControlador.trim();
        motivo = motivo.trim();
    }
}
