package com.utp.vuelo.persistencia;

import com.utp.vuelo.dominio.RegistroDecision;
import com.utp.vuelo.dominio.Vuelo;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** CRUD de vuelos con JDBC (consultas preparadas, sin concatenar texto). */
public class VueloDao {
    private final Connection conexion;

    public VueloDao(Connection conexion) {
        this.conexion = conexion;
    }

    /** CREATE: guarda el vuelo y su registro de decisiones. Devuelve el id generado. */
    public long crear(Vuelo v) throws SQLException {
        String sql = "INSERT INTO vuelo (escenario, controlador_final, error_medio_m, combustible_usado, cambios) "
                + "VALUES (?, ?, ?, ?, ?)";
        long id;
        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, v.escenario());
            ps.setString(2, v.controladorFinal());
            ps.setDouble(3, v.errorMedioM());
            ps.setDouble(4, v.combustibleUsado());
            ps.setInt(5, v.cambios());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                id = keys.getLong(1);
            }
        }
        guardarDecisiones(id, v.decisiones());
        return id;
    }

    private void guardarDecisiones(long vueloId, List<RegistroDecision> decisiones) throws SQLException {
        String sql = "INSERT INTO decision (vuelo_id, tiempo, controlador, motivo, error_pct, turbulencia) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            for (RegistroDecision d : decisiones) {
                ps.setLong(1, vueloId);
                ps.setDouble(2, d.tiempo());
                ps.setString(3, d.controlador());
                ps.setString(4, d.motivo());
                ps.setDouble(5, d.errorPct());
                ps.setDouble(6, d.turbulencia());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** READ: busca un vuelo por id (con su registro de decisiones). */
    public Optional<Vuelo> buscar(long id) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement("SELECT * FROM vuelo WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    /** READ: todos los vuelos guardados, del más reciente al más antiguo. */
    public List<Vuelo> listar() throws SQLException {
        List<Vuelo> lista = new ArrayList<>();
        try (Statement st = conexion.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM vuelo ORDER BY id DESC")) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    /** UPDATE: cambia los resultados resumen de un vuelo. Devuelve true si existía. */
    public boolean actualizar(long id, String controladorFinal, double errorMedioM, double combustibleUsado)
            throws SQLException {
        String sql = "UPDATE vuelo SET controlador_final = ?, error_medio_m = ?, combustible_usado = ? WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, controladorFinal);
            ps.setDouble(2, errorMedioM);
            ps.setDouble(3, combustibleUsado);
            ps.setLong(4, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** DELETE: borra el vuelo (las decisiones se borran en cascada). */
    public boolean eliminar(long id) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement("DELETE FROM vuelo WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Vuelo mapear(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        return new Vuelo(id, rs.getString("escenario"), rs.getString("controlador_final"),
                rs.getDouble("error_medio_m"), rs.getDouble("combustible_usado"),
                rs.getInt("cambios"), cargarDecisiones(id), List.of());
    }

    private List<RegistroDecision> cargarDecisiones(long vueloId) throws SQLException {
        List<RegistroDecision> lista = new ArrayList<>();
        String sql = "SELECT * FROM decision WHERE vuelo_id = ? ORDER BY tiempo";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setLong(1, vueloId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new RegistroDecision(rs.getDouble("tiempo"), rs.getString("controlador"),
                            rs.getString("motivo"), rs.getDouble("error_pct"), rs.getDouble("turbulencia")));
                }
            }
        }
        return lista;
    }
}
