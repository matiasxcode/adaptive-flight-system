package com.utp.vuelo.dominio;

/** Línea del registro: qué controlador se activó, cuándo y por qué. */
public record RegistroDecision(double tiempo, String controlador, String motivo,
                               double errorPct, double turbulencia) {
}
