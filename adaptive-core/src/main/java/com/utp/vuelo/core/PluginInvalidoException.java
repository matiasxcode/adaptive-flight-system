package com.utp.vuelo.core;

/** Se lanza cuando una clase configurada como plugin no se puede cargar o no cumple el contrato. */
public class PluginInvalidoException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public PluginInvalidoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }

    public PluginInvalidoException(String mensaje) {
        super(mensaje);
    }
}
