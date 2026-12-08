package com.utp.vuelo.plugins.scalaimpl;

import com.utp.vuelo.api.Context;
import com.utp.vuelo.api.ControlOutput;
import com.utp.vuelo.api.FaseVuelo;
import com.utp.vuelo.api.FlightController;
import com.utp.vuelo.api.FlightState;
import com.utp.vuelo.api.Result;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PrecisionControllerIntegracionTest {

    @Test
    void seInstanciaCorrectamenteMedianteJavaReflection() throws Exception {
        Class<?> clazz = Class.forName("com.utp.vuelo.plugins.scalaimpl.PrecisionController");
        Object instancia = clazz.getDeclaredConstructor().newInstance();

        assertInstanceOf(FlightController.class, instancia);
        FlightController controller = (FlightController) instancia;
        assertEquals("precision-rk4", controller.id());
        assertFalse(controller.supports(null));
        assertTrue(controller.supports(new Context(FaseVuelo.APROXIMACION, 3.0, 0.4, 250.0)));
    }

    @Test
    void ajustaEmpujeSegunFaseDeVueloYMantieneLimitesFisicos() {
        FlightController controller = new PrecisionController();

        FlightState despegue = new FlightState(1.0, 200.0, 5.0, 3000.0, 900.0, 0.1, 0.25, FaseVuelo.DESPEGUE);
        FlightState crucero = new FlightState(50.0, 3000.0, 0.0, 3000.0, 700.0, 0.2, 0.25, FaseVuelo.CRUCERO);
        FlightState aproximacion = new FlightState(120.0, 500.0, -3.0, 0.0, 300.0, 0.1, 0.25, FaseVuelo.APROXIMACION);

        Result<ControlOutput> resDespegue = controller.execute(despegue);
        Result<ControlOutput> resCrucero = controller.execute(crucero);
        Result<ControlOutput> resAprox = controller.execute(aproximacion);

        assertTrue(resDespegue.valor().empuje() > resCrucero.valor().empuje());
        assertTrue(resCrucero.valor().empuje() > resAprox.valor().empuje());
        assertTrue(resAprox.valor().elevador() >= -1.0 && resAprox.valor().elevador() <= 1.0);
    }

    @Test
    void esDeterministaAnteLaMismaEntrada() {
        FlightController controller = new PrecisionController();
        FlightState estado = new FlightState(20.0, 1500.0, -4.0, 1000.0, 500.0, 0.5, 0.25, FaseVuelo.CRUCERO);

        Result<ControlOutput> r1 = controller.execute(estado);
        Result<ControlOutput> r2 = controller.execute(estado);

        assertEquals(r1.valor(), r2.valor());
    }
}