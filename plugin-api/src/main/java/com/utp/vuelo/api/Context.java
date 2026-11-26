package com.utp.vuelo.api;

/**
 * Condición medida por el Monitor. Sobre esto deciden las reglas y los
 * controladores (método {@code supports}).
 *
 * @param errorAltitudPct error de altitud en porcentaje (métrica 1)
 * @param turbulencia     nivel de turbulencia de 0 a 1 (métrica 2)
 */
public record Context(FaseVuelo fase, double errorAltitudPct, double turbulencia, double combustible) {
}
