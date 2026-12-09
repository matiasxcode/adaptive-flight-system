package com.utp.vuelo.persistencia;

import com.utp.vuelo.dominio.Punto;
import com.utp.vuelo.dominio.RegistroDecision;
import com.utp.vuelo.dominio.Vuelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Repositorio JDBC de resultados de vuelo.
 * Persiste el resumen, las decisiones del motor adaptativo y la trayectoria simulada.
 * Recibe una conexión creada por {@link Conexion}; no es propietario de ella.
 */
public class VueloDao {
    private final Connection conexion;

    public VueloDao(Connection conexion) {
        this.conexion = Objects.requireNonNull(conexion, "La conexión JDBC no puede ser null");
    }

    /** Inserta el vuelo y todos sus datos relacionados como una única operación atómica. */
    public long crear(Vuelo vuelo) throws SQLException {
        validarVuelo(vuelo);
        boolean administraTransaccion = conexion.getAutoCommit();
        if (administraTransaccion) conexion.setAutoCommit(false);
        try {
            long id = insertarVuelo(vuelo);
            guardarDecisiones(id, vuelo.decisiones());
            guardarTrayectoria(id, vuelo.trayectoria());
            if (administraTransaccion) conexion.commit();
            return id;
        } catch (SQLException | RuntimeException e) {
            // Si la conexión ya pertenecía a una transacción externa, el llamador decide el rollback.
            if (administraTransaccion) {
                try { conexion.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
            }
            throw e;
        } finally {
            if (administraTransaccion) conexion.setAutoCommit(true);
        }
    }

    private long insertarVuelo(Vuelo v) throws SQLException {
        String sql = "INSERT INTO vuelo (escenario, controlador_final, error_medio_m, combustible_usado, cambios) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, v.escenario());
            ps.setString(2, v.controladorFinal());
            ps.setDouble(3, v.errorMedioM());
            ps.setDouble(4, v.combustibleUsado());
            ps.setInt(5, v.cambios());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (!claves.next()) throw new SQLException("La base de datos no devolvió el ID del vuelo creado");
                return claves.getLong(1);
            }
        }
    }

    private void guardarDecisiones(long vueloId, List<RegistroDecision> decisiones) throws SQLException {
        String sql = "INSERT INTO decision (vuelo_id, tiempo, controlador, motivo, error_pct, turbulencia) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            for (RegistroDecision d : decisiones) {
                ps.setLong(1, vueloId); ps.setDouble(2, d.tiempo());
                ps.setString(3, d.controlador()); ps.setString(4, d.motivo());
                ps.setDouble(5, d.errorPct()); ps.setDouble(6, d.turbulencia());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void guardarTrayectoria(long vueloId, List<Punto> trayectoria) throws SQLException {
        String sql = "INSERT INTO trayectoria (vuelo_id, tiempo, altitud, objetivo, controlador) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            for (Punto p : trayectoria) {
                ps.setLong(1, vueloId); ps.setDouble(2, p.tiempo());
                ps.setDouble(3, p.altitud()); ps.setDouble(4, p.objetivo());
                ps.setString(5, p.controlador()); ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Recupera un vuelo completo, incluidas sus decisiones y puntos de trayectoria. */
    public Optional<Vuelo> buscar(long id) throws SQLException {
        String sql = "SELECT * FROM vuelo WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapearVuelo(rs)) : Optional.empty();
            }
        }
    }

    /** Devuelve todos los vuelos, del más reciente al más antiguo. */
    public List<Vuelo> listar() throws SQLException {
        List<Vuelo> vuelos = new ArrayList<>();
        try (PreparedStatement ps = conexion.prepareStatement("SELECT * FROM vuelo ORDER BY creado_en DESC, id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) vuelos.add(mapearVuelo(rs));
        }
        return List.copyOf(vuelos);
    }

    /** Actualiza los indicadores generales sin modificar el historial de decisiones. */
    public boolean actualizar(long id, String controladorFinal, double errorMedioM, double combustibleUsado)
            throws SQLException {
        if (id <= 0) throw new IllegalArgumentException("El ID debe ser positivo");
        exigirTexto(controladorFinal, "controladorFinal");
        exigirFinitoNoNegativo(errorMedioM, "errorMedioM");
        exigirFinitoNoNegativo(combustibleUsado, "combustibleUsado");
        String sql = "UPDATE vuelo SET controlador_final = ?, error_medio_m = ?, combustible_usado = ? WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, controladorFinal); ps.setDouble(2, errorMedioM);
            ps.setDouble(3, combustibleUsado); ps.setLong(4, id);
            return ps.executeUpdate() == 1;
        }
    }

    /** Elimina el vuelo; las decisiones y la trayectoria asociadas se eliminan en cascada. */
    public boolean eliminar(long id) throws SQLException {
        if (id <= 0) throw new IllegalArgumentException("El ID debe ser positivo");
        try (PreparedStatement ps = conexion.prepareStatement("DELETE FROM vuelo WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    public long contar() throws SQLException {
        try (Statement st = conexion.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM vuelo")) {
            rs.next(); return rs.getLong(1);
        }
    }

    private Vuelo mapearVuelo(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        return new Vuelo(id, rs.getString("escenario"), rs.getString("controlador_final"),
                rs.getDouble("error_medio_m"), rs.getDouble("combustible_usado"),
                rs.getInt("cambios"), cargarDecisiones(id), cargarTrayectoria(id));
    }

    private List<RegistroDecision> cargarDecisiones(long vueloId) throws SQLException {
        List<RegistroDecision> datos = new ArrayList<>();
        String sql = "SELECT tiempo, controlador, motivo, error_pct, turbulencia FROM decision WHERE vuelo_id = ? ORDER BY tiempo, id";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setLong(1, vueloId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) datos.add(new RegistroDecision(rs.getDouble("tiempo"), rs.getString("controlador"),
                        rs.getString("motivo"), rs.getDouble("error_pct"), rs.getDouble("turbulencia")));
            }
        }
        return List.copyOf(datos);
    }

    private List<Punto> cargarTrayectoria(long vueloId) throws SQLException {
        List<Punto> datos = new ArrayList<>();
        String sql = "SELECT tiempo, altitud, objetivo, controlador FROM trayectoria WHERE vuelo_id = ? ORDER BY tiempo, id";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setLong(1, vueloId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) datos.add(new Punto(rs.getDouble("tiempo"), rs.getDouble("altitud"),
                        rs.getDouble("objetivo"), rs.getString("controlador")));
            }
        }
        return List.copyOf(datos);
    }

    private static void validarVuelo(Vuelo v) {
        Objects.requireNonNull(v, "El vuelo no puede ser null");
        exigirTexto(v.escenario(), "escenario");
        exigirTexto(v.controladorFinal(), "controladorFinal");
        exigirFinitoNoNegativo(v.errorMedioM(), "errorMedioM");
        exigirFinitoNoNegativo(v.combustibleUsado(), "combustibleUsado");
        if (v.cambios() < 0) throw new IllegalArgumentException("La cantidad de cambios no puede ser negativa");
        Objects.requireNonNull(v.decisiones(), "La lista de decisiones no puede ser null");
        Objects.requireNonNull(v.trayectoria(), "La trayectoria no puede ser null");
        v.decisiones().forEach(d -> Objects.requireNonNull(d, "No puede existir una decisión null"));
        v.trayectoria().forEach(p -> Objects.requireNonNull(p, "No puede existir un punto null"));
    }

    private static void exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException(campo + " no puede estar vacío");
    }

    private static void exigirFinitoNoNegativo(double valor, String campo) {
        if (!Double.isFinite(valor) || valor < 0) throw new IllegalArgumentException(campo + " debe ser un número finito no negativo");
    }
}
