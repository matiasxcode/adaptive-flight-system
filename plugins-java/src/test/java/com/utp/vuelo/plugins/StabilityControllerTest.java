/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.utp.vuelo.plugins;

import com.utp.vuelo.api.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de límites y anti-windup de {@link StabilityController}.
 * <p>
 * La integral es privada, así que su efecto se comprueba a través del
 * elevador que produce el controlador.
 */
public class StabilityControllerTest {
    private static final double DELTA = 1e-9;

    /** Estado sin turbulencia y con paso de tiempo de 0.1 s. */
    private static FlightState estado(double altitud, double objetivo, double vz) {
        return new FlightState(0, altitud, vz, objetivo, 1000, 0, 0.1, FaseVuelo.CRUCERO);
    }

    /** Ejecuta el controlador n veces con el mismo estado y devuelve la última salida. */
    private static ControlOutput repetir(StabilityController c, FlightState s, int n) {
        ControlOutput salida = null;
        for (int i = 0; i < n; i++) {
            salida = c.execute(s).valor();
        }
        return salida;
    }

    // ---------- Límites ----------

    @Test
    void elevadorRespetaLosLimitesConErrorEnorme() {
        StabilityController c = new StabilityController();
        ControlOutput arriba = c.execute(estado(0, 1_000_000, 0)).valor();
        ControlOutput abajo = c.execute(estado(1_000_000, 0, 0)).valor();

        assertTrue(arriba.elevador() >= -1 && arriba.elevador() <= 1);
        assertTrue(abajo.elevador() >= -1 && abajo.elevador() <= 1);
    }

    @Test
    void elevadorRespetaLosLimitesConVelocidadVerticalExtrema() {
        StabilityController c = new StabilityController();
        ControlOutput subiendo = c.execute(estado(100, 100, 1000)).valor();
        ControlOutput bajando = c.execute(estado(100, 100, -1000)).valor();

        assertTrue(subiendo.elevador() >= -1 && subiendo.elevador() <= 1);
        assertTrue(bajando.elevador() >= -1 && bajando.elevador() <= 1);
    }

    @Test
    void empujeSiempreEsElFijoYEstaEnRango() {
        StabilityController c = new StabilityController();
        ControlOutput salida = c.execute(estado(0, 1_000_000, 0)).valor();

        assertEquals(0.70, salida.empuje(), DELTA);
        assertTrue(salida.empuje() >= 0 && salida.empuje() <= 1);
    }

    // ---------- Anti-windup ----------

    @Test
    void lejosDelObjetivoNoAcumulaIntegral() {
        StabilityController gastado = new StabilityController();
        repetir(gastado, estado(0, 1000, 0), 1000); // error de 1000 durante mucho tiempo

        StabilityController nuevo = new StabilityController();

        // Cerca del objetivo (error = 10) ambos deben responder igual
        double conHistorial = gastado.execute(estado(990, 1000, 0)).valor().elevador();
        double sinHistorial = nuevo.execute(estado(990, 1000, 0)).valor().elevador();

        assertEquals(sinHistorial, conHistorial, DELTA);
    }

    @Test
    void laIntegralPositivaSeLimitaA200() {
        StabilityController c = new StabilityController();
        // error = 10 y dt = 0.1: sin límite la integral llegaría a 1000
        ControlOutput salida = repetir(c, estado(990, 1000, 0), 1000);

        // KP * 10 + KI * 200 = 0.3 + 0.4
        assertEquals(0.7, salida.elevador(), DELTA);
    }

    @Test
    void laIntegralNegativaSeLimitaAMenos200() {
        StabilityController c = new StabilityController();
        ControlOutput salida = repetir(c, estado(1010, 1000, 0), 1000); // error = -10

        // KP * (-10) + KI * (-200) = -0.3 - 0.4
        assertEquals(-0.7, salida.elevador(), DELTA);
    }

    @Test
    void trasSaturarLaIntegralSeRecuperaEnUnSoloPaso() {
        StabilityController c = new StabilityController();
        repetir(c, estado(990, 1000, 0), 1000); // integral saturada en 200

        // El error cambia de signo: la integral baja de 200 a 199 en un paso
        ControlOutput salida = c.execute(estado(1010, 1000, 0)).valor();

        // KP * (-10) + KI * 199 = -0.3 + 0.398
        assertEquals(0.098, salida.elevador(), DELTA);
    }
}
