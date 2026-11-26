# Diagrama de clases (Mermaid)

GitHub lo muestra renderizado. También se puede pegar en https://mermaid.live

```mermaid
classDiagram
    direction LR

    class FlightController {
        <<interface>>
        +id() String
        +supports(Context) boolean
        +execute(FlightState) Result~ControlOutput~
    }
    class EconomyController {
        +id() String
        +supports(Context) boolean
        +execute(FlightState) Result~ControlOutput~
    }
    class StabilityController {
        -integral double
        +id() String
        +supports(Context) boolean
        +execute(FlightState) Result~ControlOutput~
    }
    class PrecisionController {
        <<Scala>>
        +id() String
        +supports(Context) boolean
        +execute(FlightState) Result~ControlOutput~
    }
    FlightController <|.. EconomyController
    FlightController <|.. StabilityController
    FlightController <|.. PrecisionController

    class FlightState {
        <<record>>
        tiempo, altitud, velocidadVertical
        altitudObjetivo, combustible
        turbulencia, dt, fase
    }
    class Context {
        <<record>>
        fase, errorAltitudPct
        turbulencia, combustible
    }
    class ControlOutput {
        <<record>>
        elevador, empuje
    }
    class Result~T~ {
        <<record>>
        valor, controlador, nanos
    }
    FlightController ..> FlightState
    FlightController ..> Context
    FlightController ..> Result

    class MotorAdaptativo {
        -permanenciaMinima int
        +paso(FlightState) ControlOutput
        +decisiones() List~RegistroDecision~
    }
    class Monitor {
        +medir(FlightState) Context
    }
    class Selector {
        +seleccionar(Context, Map) Decision
    }
    class Regla {
        <<record>>
        nombre, condicion, idControlador, motivo
    }
    class PluginLoader {
        +cargar(String) FlightController
        +cargarTodos(List) Map
    }
    class SimuladorVuelo {
        +ejecutar(Escenario, MotorAdaptativo) Vuelo
    }
    MotorAdaptativo *-- Monitor
    MotorAdaptativo *-- Selector
    MotorAdaptativo o-- FlightController : usa
    Selector o-- Regla
    PluginLoader ..> FlightController : crea por Reflection
    SimuladorVuelo ..> MotorAdaptativo
    SimuladorVuelo ..> Avion

    class Aeronave {
        <<abstract>>
        -matricula String
        -altitud double
        -velocidadVertical double
        -combustible double
        +avanzar(ControlOutput, double, double)*
        +consumo(double)* double
    }
    class Avion {
        +avanzar(ControlOutput, double, double)
        +consumo(double) double
    }
    class Motor {
        +consumo(double) double
    }
    class Escenario {
        <<record>>
        nombre, duracion, altitudInicial
        objetivo, fase, turbulencia
    }
    class Vuelo {
        <<record>>
        id, escenario, controladorFinal
        errorMedioM, combustibleUsado, cambios
    }
    class RegistroDecision {
        <<record>>
        tiempo, controlador, motivo
    }
    Aeronave <|-- Avion
    Avion *-- Motor
    Vuelo o-- RegistroDecision

    class VueloDao {
        +crear(Vuelo) long
        +buscar(long) Optional~Vuelo~
        +listar() List~Vuelo~
        +actualizar(...) boolean
        +eliminar(long) boolean
    }
    VueloDao ..> Vuelo
```
