package com.utp.vuelo.api;

/**
 * Condición medida por el Monitor. Sobre esto deciden las reglas y los
 * controladores (método {@code supports}).
 *
 * @param fase             fase de vuelo en la que se encuentra el avión
 * @param errorAltitudPct  error de altitud en porcentaje (métrica 1)
 * @param turbulencia      nivel de turbulencia de 0 a 1 (métrica 2)
 * @param combustible      combustible restante
 */
public record Context(FaseVuelo fase, double errorAltitudPct, double turbulencia, double combustible) {
}