package com.utp.vuelo.dominio;

/** Punto de la trayectoria (se guarda uno por segundo simulado). */
public record Punto(double tiempo, double altitud, double objetivo, String controlador) {
}
