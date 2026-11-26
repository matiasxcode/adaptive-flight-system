package com.utp.vuelo.persistencia;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Lee la configuración sensible (URL, usuario y clave de la base de datos)
 * desde variables de entorno o desde un archivo {@code .env} local que NO se sube a GitHub.
 */
public final class Entorno {
    private final Map<String, String> valores = new HashMap<>();

    public Entorno(Path archivoEnv) {
        if (Files.exists(archivoEnv)) {
            try {
                for (String linea : Files.readAllLines(archivoEnv)) {
                    String l = linea.trim();
                    int i = l.indexOf('=');
                    if (l.isEmpty() || l.startsWith("#") || i < 0) {
                        continue;
                    }
                    valores.put(l.substring(0, i).trim(), l.substring(i + 1).trim());
                }
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer " + archivoEnv, e);
            }
        }
    }

    /** Las variables de entorno del sistema tienen prioridad sobre el .env. */
    public String get(String clave, String defecto) {
        String delSistema = System.getenv(clave);
        if (delSistema != null) {
            return delSistema;
        }
        return valores.getOrDefault(clave, defecto);
    }
}
