package com.utp.vuelo.plugins.scalaimpl

import com.utp.vuelo.api.*

/** Controlador predictivo escrito en Scala. Cumple el mismo contrato Java
  * que los demás: para cada orden candidata de elevador simula el futuro con
  * Runge-Kutta 4 y elige la que deja al avión más cerca del objetivo y con
  * una velocidad vertical acorde a la distancia que le falta. Es el más exacto y el que más cómputo gasta.
  */
class PrecisionController extends FlightController:

  private val Horizonte = 3.0 // segundos que se predicen
  private val Paso = 0.25 // paso de integración RK4
  private val PesoVelocidad = 6.0 // penaliza desviarse de la velocidad vertical deseada
  private val GananciaVelocidad = 0.15 // velocidad deseada = 0.15 * distancia al objetivo
  private val VelocidadMax = 6.0 // m/s, límite de la velocidad deseada

  override def id(): String = "precision-rk4"

  override def supports(c: Context): Boolean = true

  override def execute(s: FlightState): Result[ControlOutput] =
    val t0 = System.nanoTime()
    val candidatos = (-20 to 20).map(_ / 20.0)
    val mejor = candidatos.minBy(u => costo(s, u))
    new Result[ControlOutput](new ControlOutput(mejor, 0.6), id(), System.nanoTime() - t0)

  /** Costo de aplicar el elevador `u` durante el horizonte. */
  private def costo(s: FlightState, u: Double): Double =
    val pasos = math.round(Horizonte / Paso).toInt
    var z = s.altitud()
    var v = s.velocidadVertical()
    for _ <- 0 until pasos do
      val (nz, nv) = rk4(z, v, u, Paso)
      z = nz
      v = nv
    val distancia = s.altitudObjetivo() - z
    // Lejos del objetivo conviene ir rápido; cerca, llegar con velocidad casi cero
    val vDeseada = math.max(-VelocidadMax, math.min(VelocidadMax, GananciaVelocidad * distancia))
    math.abs(distancia) + PesoVelocidad * math.abs(v - vDeseada)

  /** Un paso de Runge-Kutta 4 sobre (altitud, velocidad vertical). */
  private def rk4(z: Double, v: Double, u: Double, h: Double): (Double, Double) =
    def f(vz: Double): Double = ModeloVertical.aceleracion(u, vz, 0.0)
    val k1z = v;                 val k1v = f(v)
    val k2z = v + h / 2 * k1v;   val k2v = f(v + h / 2 * k1v)
    val k3z = v + h / 2 * k2v;   val k3v = f(v + h / 2 * k2v)
    val k4z = v + h * k3v;       val k4v = f(v + h * k3v)
    (z + h / 6 * (k1z + 2 * k2z + 2 * k3z + k4z),
     v + h / 6 * (k1v + 2 * k2v + 2 * k3v + k4v))
