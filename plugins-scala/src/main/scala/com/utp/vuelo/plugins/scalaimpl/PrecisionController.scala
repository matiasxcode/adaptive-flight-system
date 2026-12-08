package com.utp.vuelo.plugins.scalaimpl

import com.utp.vuelo.api.*

/** Controlador predictivo escrito en Scala 3.
  * Simula el horizonte de vuelo mediante integracion numerica Runge-Kutta de orden 4 (RK4)
  * para seleccionar el angulo de elevador optimo y ajusta el empuje segun la fase de vuelo.
  */
class PrecisionController extends FlightController:

  private val Horizonte = 3.0         // segundos de prediccion
  private val Paso = 0.25             // paso de integracion RK4
  private val PesoVelocidad = 6.0     // penalizacion por desviacion de velocidad vertical
  private val GananciaVelocidad = 0.15 // ganancia proporcional de velocidad deseada
  private val VelocidadMax = 6.0      // m/s, limite de velocidad vertical deseada

  override def id(): String = "precision-rk4"

  override def supports(c: Context): Boolean = c != null

  override def execute(s: FlightState): Result[ControlOutput] =
    require(s != null, "El estado de vuelo no puede ser nulo")
    val t0 = System.nanoTime()
    val candidatos = (-20 to 20).map(_ / 20.0)
    val mejorElevador = candidatos.minBy(u => costo(s, u))
    val empujeOptimo = calcularEmpujePorFase(s)
    new Result[ControlOutput](
      new ControlOutput(mejorElevador, empujeOptimo),
      id(),
      System.nanoTime() - t0
    )

  /** Determina el empuje adecuado segun la fase de vuelo para optimizar consumo. */
  private def calcularEmpujePorFase(s: FlightState): Double =
    s.fase() match
      case FaseVuelo.DESPEGUE     => 0.85
      case FaseVuelo.CRUCERO      => 0.60
      case FaseVuelo.APROXIMACION => 0.40

  /** Calcula el costo de aplicar el elevador `u` durante todo el horizonte de prediccion. */
  private def costo(s: FlightState, u: Double): Double =
    val pasos = math.round(Horizonte / Paso).toInt
    var z = s.altitud()
    var v = s.velocidadVertical()
    for _ <- 0 until pasos do
      val (nz, nv) = rk4(z, v, u, Paso)
      z = nz
      v = nv
    val distancia = s.altitudObjetivo() - z
    val vDeseada = math.max(-VelocidadMax, math.min(VelocidadMax, GananciaVelocidad * distancia))
    math.abs(distancia) + PesoVelocidad * math.abs(v - vDeseada)

  /** Ejecuta un paso de Runge-Kutta 4 sobre el sistema (altitud, velocidad vertical). */
  private def rk4(z: Double, v: Double, u: Double, h: Double): (Double, Double) =
    def f(vz: Double): Double = ModeloVertical.aceleracion(u, vz, 0.0)
    val k1z = v;               val k1v = f(v)
    val k2z = v + h / 2 * k1v; val k2v = f(v + h / 2 * k1v)
    val k3z = v + h / 2 * k2v; val k3v = f(v + h / 2 * k2v)
    val k4z = v + h * k3v;     val k4v = f(v + h * k3v)
    (z + h / 6 * (k1z + 2 * k2z + 2 * k3z + k4z),
     v + h / 6 * (k1v + 2 * k2v + 2 * k3v + k4v))