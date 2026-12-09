package com.utp.vuelo.dominio;

import java.util.List;

/**
 * Resultado de simular un escenario. {@code id} es null hasta que se guarda en la base de datos.
 */
public record Vuelo(Long id, String escenario, String controladorFinal, double errorMedioM,
                    double combustibleUsado, int cambios,
                    List<RegistroDecision> decisiones, List<Punto> trayectoria) {

    /** Valida las invariantes del resultado de vuelo y protege sus colecciones con copias inmutables. */
    public Vuelo {
        if (escenario == null || escenario.isBlank()) {
            throw new IllegalArgumentException("El nombre del escenario no puede ser nulo ni vacío");
        }
        if (controladorFinal == null || controladorFinal.isBlank()) {
            throw new IllegalArgumentException("El controlador final no puede ser nulo ni vacío");
        }
        if (!Double.isFinite(errorMedioM) || errorMedioM < 0) {
            throw new IllegalArgumentException("El error medio debe ser un valor finito no negativo");
        }
        if (!Double.isFinite(combustibleUsado) || combustibleUsado < 0) {
            throw new IllegalArgumentException("El combustible usado debe ser un valor finito no negativo");
        }
        if (cambios < 0) {
            throw new IllegalArgumentException("La cantidad de cambios no puede ser negativa");
        }
        escenario = escenario.trim();
        controladorFinal = controladorFinal.trim();
        decisiones = decisiones == null ? List.of() : List.copyOf(decisiones);
        trayectoria = trayectoria == null ? List.of() : List.copyOf(trayectoria);
    }

    public Vuelo conId(Long nuevoId) {
        return new Vuelo(nuevoId, escenario, controladorFinal, errorMedioM,
                combustibleUsado, cambios, decisiones, trayectoria);
    }

    /** @return error máximo absoluto en metros observado en la trayectoria, o 0 si está vacía */
    public double errorMaximoM() {
        return trayectoria.stream()
                .mapToDouble(Punto::errorAbsoluto)
                .max()
                .orElse(0.0);
    }
}
