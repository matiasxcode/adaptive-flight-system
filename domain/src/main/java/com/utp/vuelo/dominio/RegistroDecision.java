package com.utp.vuelo.dominio;

/** Línea del registro: qué controlador se activó, cuándo y por qué. */
public record RegistroDecision(double tiempo, String controlador, String motivo,
                               double errorPct, double turbulencia) {

    /** Valida las precondiciones del registro de decisión adaptativa. */
    public RegistroDecision {
        if (!Double.isFinite(tiempo) || tiempo < 0) {
            throw new IllegalArgumentException("El tiempo de la decisión no puede ser negativo ni no finito");
        }
        if (controlador == null || controlador.isBlank()) {
            throw new IllegalArgumentException("El controlador de la decisión no puede ser nulo ni vacío");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("El motivo de la decisión no puede ser nulo ni vacío");
        }
        if (!Double.isFinite(errorPct) || errorPct < 0) {
            throw new IllegalArgumentException("El error porcentual debe ser un valor finito no negativo");
        }
        if (!Double.isFinite(turbulencia) || turbulencia < 0) {
            throw new IllegalArgumentException("La turbulencia debe ser un valor finito no negativo");
        }
        controlador = controlador.trim();
        motivo = motivo.trim();
    }
}
