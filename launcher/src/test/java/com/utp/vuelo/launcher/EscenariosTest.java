package com.utp.vuelo.launcher;

import com.utp.vuelo.core.Config;
import com.utp.vuelo.dominio.Escenario;
import com.utp.vuelo.dominio.Vuelo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de integración: núcleo + plugins Java + plugin Scala cargados por Reflection. */
class EscenariosTest {
    private final Config cfg = Config.porDefecto();

    private static List<String> usados(Vuelo v) {
        return v.decisiones().stream().map(d -> d.controlador()).distinct().toList();
    }

    @Test
    void despegueCambiaDeStabilityAEconomyAlEstabilizarse() {
        Vuelo v = Escenarios.correr(Escenario.despegueCrucero(), cfg);
        assertEquals("stability-pid", v.decisiones().get(0).controlador());
        assertEquals("economy-p", v.controladorFinal());
        assertTrue(v.cambios() >= 1);
    }

    @Test
    void laTormentaActivaStabilityYAlTerminarVuelveAEconomy() {
        Vuelo v = Escenarios.correr(Escenario.tormenta(), cfg);
        assertTrue(usados(v).contains("stability-pid"));
        assertEquals("economy-p", v.controladorFinal());
        assertTrue(v.errorMedioM() < 10, "El error medio debe ser pequeño: " + v.errorMedioM());
    }

    @Test
    void elAterrizajeUsaElControladorScalaYLlegaCercaDelSuelo() {
        Vuelo v = Escenarios.correr(Escenario.aterrizaje(), cfg);
        assertTrue(usados(v).contains("precision-rk4"), "Debe invocar el plugin Scala");
        assertEquals("precision-rk4", v.controladorFinal());
        double altitudFinal = v.trayectoria().get(v.trayectoria().size() - 1).altitud();
        assertTrue(altitudFinal < 10, "Altitud final: " + altitudFinal);
    }

    @Test
    void cadaEscenarioGuardaTrayectoriaYMotivos() {
        for (Escenario e : Escenario.predefinidos()) {
            Vuelo v = Escenarios.correr(e, cfg);
            assertFalse(v.trayectoria().isEmpty());
            assertTrue(v.decisiones().stream().noneMatch(d -> d.motivo().isBlank()));
        }
    }

    @Test
    void laSimulacionEsReproducible() {
        Vuelo a = Escenarios.correr(Escenario.tormenta(), cfg);
        Vuelo b = Escenarios.correr(Escenario.tormenta(), cfg);
        assertEquals(a.errorMedioM(), b.errorMedioM());
    }
}
