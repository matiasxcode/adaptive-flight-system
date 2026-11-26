# Flujo y secuencia (Mermaid)

## Qué pasa en cada paso de la simulación

```mermaid
flowchart LR
    A[Entrada<br/>FlightState] --> B[Monitor<br/>error % y turbulencia]
    B --> C{Reglas}
    C -->|aproximación| P[precision-rk4<br/>Scala]
    C -->|turbulencia o error alto| S[stability-pid<br/>Java]
    C -->|normal| E[economy-p<br/>Java]
    P --> R[ControlOutput]
    S --> R
    E --> R
    R --> V[Avion.avanzar]
    C --> L[(Registro de decisiones)]
    L --> D[(JDBC + CSV)]
```

## Secuencia de un cambio de controlador

```mermaid
sequenceDiagram
    participant Sim as SimuladorVuelo
    participant M as MotorAdaptativo
    participant Mon as Monitor
    participant Sel as Selector
    participant C as FlightController

    Sim->>M: paso(estado)
    M->>Mon: medir(estado)
    Mon-->>M: Context
    M->>Sel: seleccionar(Context, plugins)
    Sel-->>M: Decision (id + motivo)
    Note over M: si el id cambió, se anota en el registro
    M->>C: execute(estado)
    C-->>M: Result(ControlOutput)
    M-->>Sim: ControlOutput
```
