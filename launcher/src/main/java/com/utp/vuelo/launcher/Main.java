package com.utp.vuelo.launcher;

import com.utp.vuelo.core.Config;
import com.utp.vuelo.core.ConfigJson;
import com.utp.vuelo.dominio.Escenario;
import com.utp.vuelo.dominio.Punto;
import com.utp.vuelo.dominio.RegistroDecision;
import com.utp.vuelo.dominio.Vuelo;
import com.utp.vuelo.launcher.Escenarios;
import com.utp.vuelo.launcher.InterfazVuelo;
import com.utp.vuelo.persistencia.Conexion;
import com.utp.vuelo.persistencia.Entorno;
import com.utp.vuelo.persistencia.VueloDao;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

/**
 * Punto de entrada. Corre los tres escenarios, muestra el registro de decisiones,
 * guarda la trayectoria en archivos CSV (carpeta output) y los resultados en la base de datos.
 * Uso: {@code exec:java -Dexec.args="--sin-bd"} para omitir la base de datos.
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws IOException {
        Locale.setDefault(Locale.US);
        if (List.of(args).contains("--gui")) {
            InterfazVuelo.mostrar();
            return;
        }
        boolean usarBd = !List.of(args).contains("--sin-bd");
        Config cfg = ConfigJson.cargar(Path.of("config", "config.json"));
        Files.createDirectories(Path.of("output"));

        System.out.println("=== Simulador adaptativo de vuelo ===");
        try (Conexion2 bd = usarBd ? Conexion2.abrir() : Conexion2.vacia()) {
            for (Escenario esc : Escenario.predefinidos()) {
                Vuelo vuelo = Escenarios.correr(esc, cfg);
                imprimir(vuelo);
                escribirCsv(vuelo);
                bd.guardar(vuelo);
            }
        }
    }

    private static void imprimir(Vuelo v) {
        System.out.printf("%n--- Escenario: %s ---%n", v.escenario());
        for (RegistroDecision d : v.decisiones()) {
            System.out.printf("  t=%6.1fs  %-14s  error=%6.2f%%  turb=%.2f  | %s%n",
                    d.tiempo(), d.controlador(), d.errorPct(), d.turbulencia(), d.motivo());
        }
        System.out.printf("  Resumen: cambios=%d, error medio=%.2f m, combustible usado=%.1f kg%n",
                v.cambios(), v.errorMedioM(), v.combustibleUsado());
    }

    private static void escribirCsv(Vuelo v) throws IOException {
        StringBuilder sb = new StringBuilder("tiempo,altitud,objetivo,controlador\n");
        for (Punto p : v.trayectoria()) {
            sb.append(String.format("%.1f,%.2f,%.2f,%s%n", p.tiempo(), p.altitud(), p.objetivo(), p.controlador()));
        }
        Files.writeString(Path.of("output", v.escenario() + ".csv"), sb.toString());
    }

    /** Envoltura que permite seguir sin base de datos si no está disponible. */
    private static final class Conexion2 implements AutoCloseable {
        private final Connection conexion;
        private final VueloDao dao;

        private Conexion2(Connection conexion) {
            this.conexion = conexion;
            this.dao = conexion == null ? null : new VueloDao(conexion);
        }

        static Conexion2 vacia() {
            return new Conexion2(null);
        }

        static Conexion2 abrir() {
            try {
                return new Conexion2(Conexion.abrir(new Entorno(Path.of(".env"))));
            } catch (SQLException e) {
                System.out.println("(Base de datos no disponible, se continúa sin guardar: " + e.getMessage() + ")");
                return vacia();
            }
        }

        void guardar(Vuelo v) {
            if (dao == null) {
                return;
            }
            try {
                long id = dao.crear(v);
                System.out.println("  Guardado en la base de datos con id " + id);
            } catch (SQLException e) {
                System.out.println("  No se pudo guardar el vuelo: " + e.getMessage());
            }
        }

        @Override
        public void close() {
            if (conexion != null) {
                try {
                    conexion.close();
                } catch (SQLException ignored) {
                    // nada que hacer al cerrar
                }
            }
        }
    }
}
