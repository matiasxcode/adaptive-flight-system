package com.utp.vuelo.persistencia;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Abre la conexión JDBC y crea las tablas con db/schema.sql. */
public final class Conexion {
    private Conexion() {
    }

    public static Connection abrir(Entorno env) throws SQLException {
        String url = env.get("DB_URL", "jdbc:h2:file:./data/vuelos");
        String usuario = env.get("DB_USER", "sa");
        String clave = env.get("DB_PASSWORD", "");
        cargarDriver(env.get("DB_DRIVER", "org.h2.Driver"));
        Connection c = DriverManager.getConnection(url, usuario, clave);
        crearEsquema(c);
        return c;
    }

    /**
     * Registra el driver de forma explícita. Con {@code exec:java} las clases se cargan en un
     * classloader propio y {@code DriverManager} no siempre descubre el driver por sí solo.
     */
    private static void cargarDriver(String clase) {
        try {
            Class.forName(clase);
        } catch (ClassNotFoundException e) {
            // Puede haber otro driver ya registrado; si no, getConnection fallará con un mensaje claro
        }
    }

    public static void crearEsquema(Connection c) throws SQLException {
        String sql;
        try (InputStream in = Conexion.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new SQLException("No se encontró schema.sql en el classpath");
            }
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new SQLException("No se pudo leer schema.sql", e);
        }
        try (Statement st = c.createStatement()) {
            for (String sentencia : sql.replaceAll("(?m)^--.*$", "").split(";")) {
                if (!sentencia.isBlank()) {
                    st.execute(sentencia);
                }
            }
        }
    }
}
