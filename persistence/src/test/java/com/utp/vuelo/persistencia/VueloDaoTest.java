package com.utp.vuelo.persistencia;

import com.utp.vuelo.dominio.RegistroDecision;
import com.utp.vuelo.dominio.Vuelo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Prueba el CRUD contra una base H2 en memoria (no toca datos reales). */
class VueloDaoTest {
    private Connection conexion;
    private VueloDao dao;

    @BeforeEach
    void abrir() throws Exception {
        conexion = DriverManager.getConnection("jdbc:h2:mem:test_" + System.nanoTime(), "sa", "");
        Conexion.crearEsquema(conexion);
        dao = new VueloDao(conexion);
    }

    @AfterEach
    void cerrar() throws Exception {
        conexion.close();
    }

    private static Vuelo ejemplo() {
        return new Vuelo(null, "turbulencia", "economy-p", 1.5, 100.0, 2,
                List.of(new RegistroDecision(0, "economy-p", "normal", 1.0, 0.1),
                        new RegistroDecision(30, "stability-pid", "turbulencia", 0.2, 0.8)),
                List.of());
    }

    @Test
    void creaYLeeUnVueloConSusDecisiones() throws Exception {
        long id = dao.crear(ejemplo());
        Optional<Vuelo> leido = dao.buscar(id);
        assertTrue(leido.isPresent());
        assertEquals("turbulencia", leido.get().escenario());
        assertEquals(2, leido.get().decisiones().size());
        assertEquals("stability-pid", leido.get().decisiones().get(1).controlador());
    }

    @Test
    void listaLosVuelosGuardados() throws Exception {
        dao.crear(ejemplo());
        dao.crear(ejemplo());
        assertEquals(2, dao.listar().size());
    }

    @Test
    void actualizaUnVuelo() throws Exception {
        long id = dao.crear(ejemplo());
        assertTrue(dao.actualizar(id, "precision-rk4", 0.5, 90.0));
        assertEquals("precision-rk4", dao.buscar(id).orElseThrow().controladorFinal());
        assertFalse(dao.actualizar(9999, "x", 0, 0));
    }

    @Test
    void eliminaUnVueloYSusDecisiones() throws Exception {
        long id = dao.crear(ejemplo());
        assertTrue(dao.eliminar(id));
        assertTrue(dao.buscar(id).isEmpty());
        assertFalse(dao.eliminar(id));
    }

    @Test
    void elEntornoUsaElValorPorDefectoSiNoHayArchivoNiVariable() {
        Entorno env = new Entorno(java.nio.file.Path.of("no-existe.env"));
        assertEquals("por-defecto", env.get("VARIABLE_QUE_NO_EXISTE_XYZ", "por-defecto"));
    }
}
