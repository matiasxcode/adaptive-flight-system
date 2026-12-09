package com.utp.vuelo.dominio;

import com.utp.vuelo.api.FaseVuelo;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EscenarioTest {

    @Test
    void hayTresEscenariosPredefinidos() {
        assertEquals(3, Escenario.predefinidos().size());
    }

    @Test
    void laTormentaSubeLaTurbulenciaEnMedioDelVuelo() {
        Escenario e = Escenario.tormenta();
        assertTrue(e.turbulencia().apply(10.0) < 0.5);
        assertTrue(e.turbulencia().apply(60.0) >= 0.5);
    }

    @Test
    void elAterrizajeTerminaEnElSuelo() {
        Escenario e = Escenario.aterrizaje();
        assertEquals(0.0, e.objetivo().apply(e.duracion()));
        assertEquals(FaseVuelo.APROXIMACION, e.fase().apply(60.0));
    }

    @Test
    void rafagasSeverasModelaDosBloquesDeTurbulenciaYAproximacionFinal() {
        Escenario e = Escenario.rafagasSeveras();
        assertEquals("rafagas-severas", e.nombre());
        assertEquals(180.0, e.duracion());
        assertEquals(700.0, e.altitudInicial());
        assertEquals(5000.0, e.combustible());

        // Crucero inicial tranquilo
        assertEquals(FaseVuelo.CRUCERO, e.fase().apply(10.0));
        assertTrue(e.turbulencia().apply(10.0) < 0.5);

        // Primer y segundo bloque de ráfagas severas con calma intermedia
        assertEquals(0.9, e.turbulencia().apply(30.0), 1e-9);
        assertTrue(e.turbulencia().apply(70.0) < 0.5);
        assertEquals(0.9, e.turbulencia().apply(100.0), 1e-9);

        // Transición final a fase de aproximación con descenso progresivo
        assertEquals(FaseVuelo.APROXIMACION, e.fase().apply(140.0));
        assertTrue(e.objetivo().apply(150.0) < e.objetivo().apply(130.0));
        assertEquals(200.0, e.objetivo().apply(180.0), 1e-9);
    }

    @Test
    void escenarioRechazaParametrosInvalidosYFuncionesNulas() {
        assertThrows(IllegalArgumentException.class, () -> new Escenario(
                null, 60, 100, 1000, 1L, t -> 100.0, t -> FaseVuelo.CRUCERO, t -> 0.1));
        assertThrows(IllegalArgumentException.class, () -> new Escenario(
                "   ", 60, 100, 1000, 1L, t -> 100.0, t -> FaseVuelo.CRUCERO, t -> 0.1));
        assertThrows(IllegalArgumentException.class, () -> new Escenario(
                "invalido", 0, 100, 1000, 1L, t -> 100.0, t -> FaseVuelo.CRUCERO, t -> 0.1));
        assertThrows(IllegalArgumentException.class, () -> new Escenario(
                "invalido", -10, 100, 1000, 1L, t -> 100.0, t -> FaseVuelo.CRUCERO, t -> 0.1));
        assertThrows(IllegalArgumentException.class, () -> new Escenario(
                "invalido", Double.NaN, 100, 1000, 1L, t -> 100.0, t -> FaseVuelo.CRUCERO, t -> 0.1));
        assertThrows(IllegalArgumentException.class, () -> new Escenario(
                "invalido", 60, -5, 1000, 1L, t -> 100.0, t -> FaseVuelo.CRUCERO, t -> 0.1));
        assertThrows(IllegalArgumentException.class, () -> new Escenario(
                "invalido", 60, 100, -1, 1L, t -> 100.0, t -> FaseVuelo.CRUCERO, t -> 0.1));
        assertThrows(NullPointerException.class, () -> new Escenario(
                "invalido", 60, 100, 1000, 1L, null, t -> FaseVuelo.CRUCERO, t -> 0.1));
        assertThrows(NullPointerException.class, () -> new Escenario(
                "invalido", 60, 100, 1000, 1L, t -> 100.0, null, t -> 0.1));
        assertThrows(NullPointerException.class, () -> new Escenario(
                "invalido", 60, 100, 1000, 1L, t -> 100.0, t -> FaseVuelo.CRUCERO, null));
    }

    @Test
    void puntoYRegistroDecisionValidanSusInvariantes() {
        Punto p = new Punto(5.0, 580.0, 600.0, "economy-p");
        assertEquals(20.0, p.errorAbsoluto(), 1e-9);

        assertThrows(IllegalArgumentException.class, () -> new Punto(-1, 100, 100, "economy-p"));
        assertThrows(IllegalArgumentException.class, () -> new Punto(0, Double.NaN, 100, "economy-p"));
        assertThrows(IllegalArgumentException.class, () -> new Punto(0, 100, -10, "economy-p"));
        assertThrows(IllegalArgumentException.class, () -> new Punto(0, 100, 100, " "));

        assertThrows(IllegalArgumentException.class,
                () -> new RegistroDecision(-0.1, "economy-p", "normal", 1.0, 0.1));
        assertThrows(IllegalArgumentException.class,
                () -> new RegistroDecision(0.0, "", "normal", 1.0, 0.1));
        assertThrows(IllegalArgumentException.class,
                () -> new RegistroDecision(0.0, "economy-p", " ", 1.0, 0.1));
        assertThrows(IllegalArgumentException.class,
                () -> new RegistroDecision(0.0, "economy-p", "normal", -1.0, 0.1));
        assertThrows(IllegalArgumentException.class,
                () -> new RegistroDecision(0.0, "economy-p", "normal", 1.0, Double.POSITIVE_INFINITY));
    }

    @Test
    void vueloProtegeSusColeccionesYCalculaErrorMaximo() {
        List<RegistroDecision> decisionesMutables = new ArrayList<>();
        decisionesMutables.add(new RegistroDecision(0, "economy-p", "inicio", 0.0, 0.1));
        List<Punto> trayectoriaMutable = new ArrayList<>();
        trayectoriaMutable.add(new Punto(0, 595, 600, "economy-p"));
        trayectoriaMutable.add(new Punto(1, 575, 600, "stability-pid"));

        Vuelo vuelo = new Vuelo(null, "prueba", "stability-pid", 15.0, 25.0, 1,
                decisionesMutables, trayectoriaMutable);

        // Mutar listas originales no afecta al record Vuelo
        decisionesMutables.clear();
        trayectoriaMutable.clear();
        assertEquals(1, vuelo.decisiones().size());
        assertEquals(2, vuelo.trayectoria().size());
        assertEquals(25.0, vuelo.errorMaximoM(), 1e-9);
        assertThrows(UnsupportedOperationException.class, () -> vuelo.trayectoria().add(
                new Punto(2, 600, 600, "economy-p")));

        Vuelo conId = vuelo.conId(42L);
        assertEquals(42L, conId.id());
        assertEquals(vuelo.escenario(), conId.escenario());

        assertThrows(IllegalArgumentException.class, () -> new Vuelo(
                null, " ", "economy-p", 1.0, 10.0, 0, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Vuelo(
                null, "prueba", "economy-p", -1.0, 10.0, 0, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Vuelo(
                null, "prueba", "economy-p", 1.0, Double.NaN, 0, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Vuelo(
                null, "prueba", "economy-p", 1.0, 10.0, -1, List.of(), List.of()));
    }
}
