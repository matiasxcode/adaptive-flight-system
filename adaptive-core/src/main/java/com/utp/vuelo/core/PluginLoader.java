package com.utp.vuelo.core;

import com.utp.vuelo.api.FlightController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Descubre, valida y construye plugins con Java Reflection. */
public final class PluginLoader {
    private PluginLoader() {
    }

    /** Carga una clase por nombre, verifica el contrato y crea la instancia. */
    public static FlightController cargar(String nombreClase) {
        try {
            Class<?> clase = Class.forName(nombreClase);
            if (!FlightController.class.isAssignableFrom(clase)) {
                throw new PluginInvalidoException(nombreClase + " no implementa FlightController");
            }
            return (FlightController) clase.getDeclaredConstructor().newInstance();
        } catch (ClassNotFoundException e) {
            throw new PluginInvalidoException("No se encontró la clase " + nombreClase, e);
        } catch (NoSuchMethodException e) {
            throw new PluginInvalidoException(nombreClase + " necesita un constructor público sin parámetros", e);
        } catch (ReflectiveOperationException e) {
            throw new PluginInvalidoException("No se pudo crear " + nombreClase, e);
        }
    }

    /** Carga todos los plugins y los indexa por su id. */
    public static Map<String, FlightController> cargarTodos(List<String> clases) {
        Map<String, FlightController> registro = new LinkedHashMap<>();
        for (String nombre : clases) {
            FlightController p = cargar(nombre);
            if (registro.putIfAbsent(p.id(), p) != null) {
                throw new PluginInvalidoException("Id de plugin repetido: " + p.id());
            }
        }
        return registro;
    }
}
