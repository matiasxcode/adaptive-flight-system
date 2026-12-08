package com.utp.vuelo.launcher;

import com.utp.vuelo.core.Config;
import com.utp.vuelo.core.ConfigJson;
import com.utp.vuelo.dominio.Escenario;
import com.utp.vuelo.dominio.Punto;
import com.utp.vuelo.dominio.RegistroDecision;
import com.utp.vuelo.dominio.Vuelo;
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
import java.util.Optional;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws IOException {
        Locale.setDefault(Locale.US);
        List<String> argumentos = List.of(args);

        if (argumentos.contains("--ayuda") || argumentos.contains("-h")) {
            imprimirAyuda();
            return;
        }

        boolean usarBd = !argumentos.contains("--sin-bd");
        Optional<String> filtroEscenario = extraerFiltroEscenario(argumentos);

        Config cfg = ConfigJson.cargar(Path.of("config", "config.json"));
        Files.createDirectories(Path.of("output"));

        List<Escenario> escenarios = seleccionarEscenarios(Escenario.predefinidos(), filtroEscenario);

        System.out.println("=== Simulador adaptativo de vuelo ===");
        try (Conexion2 bd = usarBd ? Conexion2.abrir() : Conexion2.vacia()) {
            for (Escenario esc : escenarios) {
                Vuelo vuelo = Escenarios.correr(esc, cfg);
                imprimir(vuelo);
                escribirCsv(vuelo);
                bd.guardar(vuelo);
            }
        }
    }

    static Optional<String> extraerFiltroEscenario(List<String> args) {
        return args.stream()
                .filter(a -> a.startsWith("--escenario="))
                .map(a -> a.substring("--escenario=".length()).trim())
                .filter(s -> !s.isEmpty())
                .findFirst();
    }

    static List<Escenario> seleccionarEscenarios(List<Escenario> disponibles, Optional<String> filtro) {
        if (filtro.isEmpty()) {
            return disponibles;
        }
        String buscado = filtro.get().toLowerCase(Locale.ROOT);
        List<Escenario> filtrados = disponibles.stream()
                .filter(e -> e.nombre().toLowerCase(Locale.ROOT).contains(buscado))
                .toList();
        if (filtrados.isEmpty()) {
            throw new IllegalArgumentException("Escenario no encontrado: " + filtro.get());
        }
        return filtrados;
    }

    private static void imprimirAyuda() {
        System.out.println("Uso: ./mvnw -pl launcher exec:java -Dexec.args=\"[opciones]\"");
        System.out.println("  --sin-bd             Ejecuta la simulacion sin conectar a la base de datos");
        System.out.println("  --escenario=NOMBRE   Filtra un escenario especifico");
        System.out.println("  --ayuda              Muestra este mensaje");
    }

    private static void imprimir(Vuelo v) {
        System.out.printf("%n--- Escenario: %s ---%n", v.escenario());
        for (RegistroDecision d : v.decisiones()) {
            System.out.printf("  t=%6.1fs  %-14s  error=%6.2f%%  turb=%.2f  | %s%n",
                    d.tiempo(), d.controlador(), d.errorPct(), d.turbulencia(), d.motivo());
        }
        System.out.printf("  Resumen: cambios=%d, controlador final=%s, error medio=%.2f m, combustible usado=%.1f kg%n",
                v.cambios(), v.controladorFinal(), v.errorMedioM(), v.combustibleUsado());
    }

    private static void escribirCsv(Vuelo v) throws IOException {
        StringBuilder sb = new StringBuilder("tiempo,altitud,objetivo,controlador\n");
        for (Punto p : v.trayectoria()) {
            sb.append(String.format("%.1f,%.2f,%.2f,%s%n", p.tiempo(), p.altitud(), p.objetivo(), p.controlador()));
        }
        Files.writeString(Path.of("output", v.escenario() + ".csv"), sb.toString());
    }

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
                System.out.println("(Base de datos no disponible, se continua sin guardar: " + e.getMessage() + ")");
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
                }
            }
        }
    }
}