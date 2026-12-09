package com.utp.vuelo.dominio;

/** Punto de la trayectoria (se guarda uno por segundo simulado). */
public record Punto(double tiempo, double altitud, double objetivo, String controlador) {

    /** Valida que el punto de trayectoria contenga mediciones finitas y coherentes. */
    public Punto {
        if (!Double.isFinite(tiempo) || tiempo < 0) {
            throw new IllegalArgumentException("El tiempo del punto no puede ser negativo ni no finito");
        }
        if (!Double.isFinite(altitud) || altitud < 0) {
            throw new IllegalArgumentException("La altitud del punto no puede ser negativa ni no finita");
        }
        if (!Double.isFinite(objetivo) || objetivo < 0) {
            throw new IllegalArgumentException("El objetivo del punto no puede ser negativo ni no finito");
        }
        if (controlador == null || controlador.isBlank()) {
            throw new IllegalArgumentException("El controlador del punto no puede ser nulo ni vacío");
        }
        controlador = controlador.trim();
    }

    /** @return error absoluto de altitud en metros para este punto */
    public double errorAbsoluto() {
        return Math.abs(altitud - objetivo);
    }
}
