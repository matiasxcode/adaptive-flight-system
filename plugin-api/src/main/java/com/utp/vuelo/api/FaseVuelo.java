package com.utp.vuelo.api;

/** Fase en la que se encuentra el avión durante la simulación. */
public enum FaseVuelo {
    /** Fase inicial, en la que el avión parte del suelo. */
    DESPEGUE,
    /** Fase de vuelo en altitud de trabajo. */
    CRUCERO,
    /** Fase final, en la que el avión se prepara para el aterrizaje. */
    APROXIMACION
}
