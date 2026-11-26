package com.utp.vuelo.dominio;

import java.util.List;

/**
 * Resultado de simular un escenario. {@code id} es null hasta que se guarda en la base de datos.
 */
public record Vuelo(Long id, String escenario, String controladorFinal, double errorMedioM,
                    double combustibleUsado, int cambios,
                    List<RegistroDecision> decisiones, List<Punto> trayectoria) {

    public Vuelo conId(Long nuevoId) {
        return new Vuelo(nuevoId, escenario, controladorFinal, errorMedioM,
                combustibleUsado, cambios, decisiones, trayectoria);
    }
}
