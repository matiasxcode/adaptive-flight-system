package com.utp.vuelo.core;

import com.utp.vuelo.api.Context;
import com.utp.vuelo.api.FlightController;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Elige el controlador aplicando las reglas en orden; la primera que cumple gana. */
public class Selector {
    private final List<Regla> reglas;
    private final Decision porOmision;

    public Selector(List<Regla> reglas, Decision porOmision) {
        Objects.requireNonNull(reglas, "La lista de reglas no puede ser nula");
        Objects.requireNonNull(porOmision, "La decisión por omisión no puede ser nula");
        this.reglas = List.copyOf(reglas);
        this.porOmision = porOmision;
    }

    public Decision seleccionar(Context ctx, Map<String, FlightController> disponibles) {
        Reglas.validarContexto(ctx);
        Objects.requireNonNull(disponibles, "El mapa de controladores disponibles no puede ser nulo");

        Decision deseada = reglas.stream()
                .filter(r -> r.aplica(ctx))
                .findFirst()
                .map(r -> new Decision(r.idControlador(), r.motivo()))
                .orElse(porOmision);

        FlightController elegido = disponibles.get(deseada.idControlador());
        if (elegido != null && elegido.supports(ctx)) {
            return deseada;
        }
        // Respaldo: el primer plugin que acepte la condición actual
        return disponibles.values().stream()
                .filter(Objects::nonNull)
                .filter(p -> p.supports(ctx))
                .findFirst()
                .map(p -> new Decision(p.id(), deseada.motivo() + " (respaldo: " + deseada.idControlador() + " no disponible)"))
                .orElseThrow(() -> new IllegalStateException("Ningún plugin soporta la condición actual"));
    }
}
