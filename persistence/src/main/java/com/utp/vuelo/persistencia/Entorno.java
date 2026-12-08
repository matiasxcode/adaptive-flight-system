package com.utp.vuelo.persistencia;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Centraliza la configuración de acceso a datos.
 *
 * <p>La prioridad es: variable del sistema, valor del archivo .env y, finalmente,
 * valor predeterminado. No almacena ni imprime contraseñas en los mensajes.</p>
 */
public final class Entorno {
    private final Map<String, String> valores;

    public Entorno(Path archivoEnv) {
        Objects.requireNonNull(archivoEnv, "La ruta del archivo .env no puede ser null");
        this.valores = cargarArchivo(archivoEnv);
    }

    private Map<String, String> cargarArchivo(Path archivo) {
        Map<String, String> resultado = new LinkedHashMap<>();
        if (!Files.exists(archivo)) {
            return resultado;
        }
        try {
            int numeroLinea = 0;
            for (String original : Files.readAllLines(archivo)) {
                numeroLinea++;
                String linea = original.trim();
                if (linea.isEmpty() || linea.startsWith("#")) continue;
                if (linea.startsWith("export ")) linea = linea.substring(7).trim();
                int separador = linea.indexOf('=');
                if (separador <= 0) {
                    throw new IllegalArgumentException("Formato inválido en .env, línea " + numeroLinea);
                }
                String clave = linea.substring(0, separador).trim();
                String valor = quitarComillas(linea.substring(separador + 1).trim());
                if (!clave.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                    throw new IllegalArgumentException("Nombre de variable inválido en .env, línea " + numeroLinea);
                }
                resultado.put(clave, valor);
            }
            return Map.copyOf(resultado);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el archivo de configuración: " + archivo, e);
        }
    }

    private static String quitarComillas(String valor) {
        if (valor.length() >= 2) {
            char primera = valor.charAt(0);
            char ultima = valor.charAt(valor.length() - 1);
            if ((primera == '"' && ultima == '"') || (primera == '\'' && ultima == '\'')) {
                return valor.substring(1, valor.length() - 1);
            }
        }
        return valor;
    }

    /** Obtiene un valor respetando la prioridad de configuración definida. */
    public String get(String clave, String defecto) {
        Objects.requireNonNull(clave, "La clave no puede ser null");
        String sistema = System.getenv(clave);
        if (sistema != null && !sistema.isBlank()) return sistema.trim();
        String archivo = valores.get(clave);
        return archivo == null || archivo.isBlank() ? defecto : archivo;
    }

    /** Indica si la clave está definida en el archivo .env o en el sistema. */
    public boolean contiene(String clave) {
        return valores.containsKey(clave) || System.getenv(clave) != null;
    }
}
