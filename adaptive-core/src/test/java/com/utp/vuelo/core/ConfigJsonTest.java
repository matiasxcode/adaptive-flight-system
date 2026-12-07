package com.utp.vuelo.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigJsonTest {

    @Test
    void leeLosValoresDelArchivo(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("config.json");
        Files.writeString(f, """
                { "umbralTurbulencia": 0.65, "umbralErrorPct": 8, "permanenciaMinimaPasos": 5,
                  "plugins": ["a.B", "c.D"] }
                """);
        Config c = ConfigJson.cargar(f);
        assertEquals(0.65, c.umbralTurbulencia());
        assertEquals(8.0, c.umbralErrorPct());
        assertEquals(5, c.permanenciaMinimaPasos());
        assertEquals(java.util.List.of("a.B", "c.D"), c.plugins());
    }

    @Test
    void siFaltaElArchivoUsaLosValoresPorDefecto(@TempDir Path dir) {
        assertEquals(Config.porDefecto(), ConfigJson.cargar(dir.resolve("no-existe.json")));
    }

    @Test
    void lasClavesAusentesTomanElValorPorDefecto() {
        Config c = ConfigJson.interpretar("{ \"umbralErrorPct\": 9 }", Config.porDefecto());
        assertEquals(9.0, c.umbralErrorPct());
        assertEquals(Config.porDefecto().umbralTurbulencia(), c.umbralTurbulencia());
    }

    @Test
    void rechazaUmbralDeTurbulenciaNegativo() {
        String json = """
            { "umbralTurbulencia": -0.5 }
            """;

        assertThrows(IllegalArgumentException.class,
                () -> ConfigJson.interpretar(json, Config.porDefecto()));
    }

    @Test
    void rechazaPermanenciaMinimaConDecimales() {
        String json = """
            { "permanenciaMinimaPasos": 2.5 }
            """;

        assertThrows(IllegalArgumentException.class,
                () -> ConfigJson.interpretar(json, Config.porDefecto()));
    }

    @Test
    void rechazaPermanenciaMinimaIgualACero() {
        String json = """
            { "permanenciaMinimaPasos": 0 }
            """;

        assertThrows(IllegalArgumentException.class,
                () -> ConfigJson.interpretar(json, Config.porDefecto()));
    }

    @Test
    void rechazaUmbralConTextoEnLugarDeNumero() {
        String json = """
            { "umbralTurbulencia": "alto" }
            """;

        assertThrows(IllegalArgumentException.class,
                () -> ConfigJson.interpretar(json, Config.porDefecto()));
    }

}
