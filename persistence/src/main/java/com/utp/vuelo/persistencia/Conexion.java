package com.utp.vuelo.persistencia;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/** Gestiona la apertura JDBC y la instalación idempotente del esquema SQL. */
public final class Conexion {
    private Conexion() { }

    /** Abre la base de datos configurada y deja sus tablas preparadas para el DAO. */
    public static Connection abrir(Entorno entorno) throws SQLException {
        Objects.requireNonNull(entorno, "La configuración no puede ser null");
        String url = entorno.get("DB_URL", "jdbc:h2:file:./data/vuelos;AUTO_SERVER=TRUE");
        String usuario = entorno.get("DB_USER", "sa");
        String clave = entorno.get("DB_PASSWORD", "");
        String driver = entorno.get("DB_DRIVER", "org.h2.Driver");
        if (url == null || url.isBlank()) throw new SQLException("DB_URL no puede estar vacío");
        cargarDriver(driver);
        Connection conexion = DriverManager.getConnection(url, usuario, clave);
        try {
            crearEsquema(conexion);
            return conexion;
        } catch (SQLException e) {
            try { conexion.close(); } catch (SQLException cierre) { e.addSuppressed(cierre); }
            throw e;
        }
    }
    
private static void cargarDriver(String clase) throws SQLException {
    try {
        Class.forName(clase);
    } catch (ClassNotFoundException e) {
        throw new SQLException("No se encontró el driver JDBC configurado: " + clase, e);
    }
}
    
/** Ejecuta las sentencias de db/schema.sql; puede invocarse más de una vez. */
public static void crearEsquema(Connection conexion) throws SQLException {
    Objects.requireNonNull(conexion, "La conexión no puede ser null");

    String esquema;
    try (InputStream entrada = Conexion.class.getResourceAsStream("/schema.sql")) {
        if (entrada == null) {
            throw new SQLException("No se encontró schema.sql dentro del módulo persistence");
        }
        esquema = new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
        throw new SQLException("No se pudo leer el archivo schema.sql", e);
    }

    // Solo administramos la transacción si esta conexión no tenía una activa.
    boolean administraTransaccion = conexion.getAutoCommit();

    try {
        if (administraTransaccion) {
            conexion.setAutoCommit(false);
        }

        try (Statement sentencia = conexion.createStatement()) {
            for (String sql : esquema.split(";")) {
                String limpia = quitarComentarios(sql).trim();
                if (!limpia.isEmpty()) {
                    sentencia.execute(limpia);
                }
            }
        }

        if (administraTransaccion) {
            conexion.commit();
        }

    } catch (SQLException e) {
        if (administraTransaccion) {
            try {
                conexion.rollback();
            } catch (SQLException rollback) {
                e.addSuppressed(rollback);
            }
        }
        throw e;

    } finally {
        if (administraTransaccion) {
            conexion.setAutoCommit(true);
        }
    }
}

    private static String quitarComentarios(String sql) {
        return sql.lines().map(linea -> {
            int comentario = linea.indexOf("--");
            return comentario >= 0 ? linea.substring(0, comentario) : linea;
        }).reduce("", (a, b) -> a + b + "\n");
    }
}
