package com.utp.vuelo.launcher;

import com.utp.vuelo.dominio.Escenario;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {

    @Test
    void extraeFiltroDeEscenarioDesdeArgumentosCli() {
        assertEquals(Optional.of("turbulencia"), Main.extraerFiltroEscenario(List.of("--sin-bd", "--escenario=turbulencia")));
        assertEquals(Optional.empty(), Main.extraerFiltroEscenario(List.of("--sin-bd")));
        assertEquals(Optional.empty(), Main.extraerFiltroEscenario(List.of("--escenario=")));
    }

    @Test
    void filtraEscenariosYRechazaNombreInexistente() {
        List<Escenario> todos = Escenario.predefinidos();
        List<Escenario> filtrados = Main.seleccionarEscenarios(todos, Optional.of("turbulencia"));

        assertEquals(1, filtrados.size());
        assertEquals("turbulencia", filtrados.get(0).nombre());
        assertThrows(IllegalArgumentException.class,
                () -> Main.seleccionarEscenarios(todos, Optional.of("escenario_invalido")));
    }

    @Test
    void ejecutaSimulacionCompletaSinBaseDeDatosYGeneraCsv() throws Exception {
        Main.main(new String[]{"--sin-bd"});

        assertTrue(Files.exists(Path.of("output")));
        try (var archivos = Files.list(Path.of("output"))) {
            long cantidadCsv = archivos.filter(p -> p.toString().endsWith(".csv")).count();
            assertTrue(cantidadCsv >= 3, "Debe generar al menos 3 archivos CSV de trayectoria");
        }
    }
}