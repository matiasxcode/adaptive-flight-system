package com.utp.vuelo.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lector mínimo del JSON de configuración (sin librerías externas).
 * Lo que no aparece en el archivo toma el valor por defecto.
 */
public final class ConfigJson {
    private ConfigJson() {
    }

    public static Config cargar(Path archivo) {
        Config base = Config.porDefecto();
        if (!Files.exists(archivo)) {
            return base;
        }
        try {
            return interpretar(Files.readString(archivo), base);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer " + archivo, e);
        }
    }

    static Config interpretar(String json, Config base) {

        double turb = numero(json, "umbralTurbulencia", base.umbralTurbulencia());
        double err = numero(json, "umbralErrorPct", base.umbralErrorPct());
        double pasosJson = numero(json, "permanenciaMinimaPasos", base.permanenciaMinimaPasos());

        if (turb < 0 || err < 0) {
            throw new IllegalArgumentException(
                    "Los umbrales no pueden ser negativos");
        }

        if (pasosJson <= 0 || pasosJson != Math.floor(pasosJson)) {
            throw new IllegalArgumentException(
                    "La permanencia mínima debe ser un entero mayor que cero");
        }

        int pasos = (int) pasosJson;

        List<String> plugins = lista(json, "plugins", base.plugins());

        return new Config(turb, err, pasos, plugins);

    }


    private static double numero(String json, String clave, double defecto) {
        Pattern patron = Pattern.compile(
                "\"" + clave + "\"\\s*:\\s*(\"[^\"]*\"|[^,}\\s]+)"
        );

        Matcher matcher = patron.matcher(json);

        if (!matcher.find()) {
            return defecto;
        }

        String valor = matcher.group(1);

        try {
            return Double.parseDouble(valor);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "El campo '" + clave + "' debe contener un número válido"
            );
        }
    }


    private static List<String> lista(String json, String clave, List<String> defecto) {
        Matcher m = Pattern.compile("\"" + clave + "\"\\s*:\\s*\\[(.*?)]", Pattern.DOTALL).matcher(json);
        if (!m.find()) {
            return defecto;
        }
        List<String> items = new ArrayList<>();
        Matcher q = Pattern.compile("\"([^\"]+)\"").matcher(m.group(1));
        while (q.find()) {
            items.add(q.group(1));
        }
        return items.isEmpty() ? defecto : items;
    }
}
