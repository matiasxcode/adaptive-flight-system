package com.utp.vuelo.api;

/**
 * Resultado de ejecutar un controlador.
 *
 * @param valor       salida útil
 * @param controlador id del controlador que la produjo
 * @param nanos       tiempo de cómputo en nanosegundos
 */
public record Result<T>(T valor, String controlador, long nanos) {
}
