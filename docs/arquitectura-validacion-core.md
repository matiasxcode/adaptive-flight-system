# Arquitectura de Validación de Dominio y Núcleo Adaptativo

Este documento detalla las invariantes defensivas del módulo `domain`, las precondiciones y trazabilidad del módulo `adaptive-core`, la jerarquía de prioridad de las reglas de adaptación y los principios de Programación Orientada a Objetos (POO) aplicados en la simulación adaptativa de vuelo.

## 1. Flujo de validación de extremo a extremo

La validación se aplica en capas desde el momento en que se construyen las entidades de dominio hasta cada paso del bucle de simulación, garantizando que telemetría corrupta (`NaN`, `Infinity`, valores negativos o referencias nulas) falle de forma explícita y temprana (*fail-fast*).

```mermaid
flowchart TD
    E["Escenario (domain)"] -->|Valida nombre, duracion > 0, altitud/combustible >= 0, lambdas no nulas| S["SimuladorVuelo (adaptive-core)"]
    S -->|Valida esc != null, motor != null, pasos >= 1| P["Paso t = i * DT"]
    P -->|Valida objetivo, turbulencia finitos >= 0 y fase != null| M["MotorAdaptativo.paso"]
    M -->|Valida FlightState != null| Mon["Monitor.medir"]
    Mon -->|Valida campos finitos, dt > 0, fase != null| Ctx["Context"]
    Ctx -->|Valida contexto finito y no negativo| Sel["Selector.seleccionar"]
    Sel -->|Aplica Reglas en prioridad + respaldo| FC["FlightController.execute"]
    FC -->|Valida Result y ControlOutput finitos| Av["Avion.avanzar"]
    Av -->|Valida orden != null, viento finito, dt > 0, suelo >= 0 y combustible >= 0| Tr["Trayectoria y ResumenSimulacion"]
```

## 2. Invariantes y validaciones de dominio (`domain`)

| Clase / Record | Invariantes protegidas | Comportamiento defensivo |
|---|---|---|
| `Aeronave` | `matricula` no nula ni vacía; `altitudInicial` y `combustibleInicial` finitos y `>= 0`. | `actualizar(...)` (protegido) vuelve a verificar finitud y no negatividad antes de mutar el estado. Expone `sinCombustible()`. |
| `Motor` | `consumoBase` finito y `> 0`; `empuje` finito en `[0, 1]`. | Lanza `IllegalArgumentException` si el empuje o el consumo base incumplen el rango físico. |
| `Avion` | `motor` no nulo; `orden` no nula; `viento` finito; `dt` finito y `> 0`. | Al tocar el suelo (`alt < 0`), fija `altitud = 0` y `velocidadVertical = 0`. Cuando el combustible llega a `0`, `consumo(...)` retorna `0.0` y el combustible nunca se vuelve negativo. |
| `Escenario` | `nombre` no vacío; `duracion` finita y `> 0`; `altitudInicial` y `combustible` finitos y `>= 0`; lambdas `objetivo`, `fase` y `turbulencia` no nulas. | Preserva los 3 escenarios en `predefinidos()` (`despegueCrucero`, `tormenta`, `aterrizaje`) e incorpora `rafagasSeveras()` como escenario adicional de estrés con dos bloques de turbulencia severa (`0.9`) y transición final a aproximación. |
| `Punto` | `tiempo`, `altitud` y `objetivo` finitos y `>= 0`; `controlador` no vacío. | Expone `errorAbsoluto()` para consultas limpias de error instantáneo. |
| `RegistroDecision` | `tiempo`, `errorPct` y `turbulencia` finitos y `>= 0`; `controlador` y `motivo` no vacíos. | Garantiza trazabilidad completa de cada decisión registrada. |
| `Vuelo` | `escenario` y `controladorFinal` no vacíos; `errorMedioM`, `combustibleUsado` finitos y `>= 0`; `cambios >= 0`. | Protege `decisiones` y `trayectoria` mediante copias inmutables (`List.copyOf`) y expone `errorMaximoM()`. |

## 3. Precondiciones y trazabilidad en `adaptive-core`

### 3.1 `Monitor`
- Valida `Objects.requireNonNull` sobre `FlightState` y `FaseVuelo`.
- Verifica que `tiempo`, `altitud`, `altitudObjetivo`, `combustible` y `turbulencia` sean finitos y no negativos, que `velocidadVertical` sea finita y que `dt` sea finito y estrictamente positivo.
- Calcula el error porcentual usando `Math.max(altitudObjetivo, 100.0)` como referencia mínima para evitar divisiones cercanas a cero en aterrizajes.

### 3.2 `MotorAdaptativo`
- Valida en el constructor que `monitor`, `selector` y `plugins` no sean nulos, que `plugins` no esté vacío ni contenga entradas nulas y que `permanenciaMinima >= 0`.
- Clona el mapa de plugins en un `LinkedHashMap` inmutable (`Collections.unmodifiableMap`) para impedir mutaciones externas sin perder el orden determinista requerido por el respaldo de `Selector`.
- Verifica en cada paso que el plugin devuelva `Result<ControlOutput>` no nulo, `ControlOutput` no nulo y componentes finitos.
- Registra métricas de trazabilidad sin romper la API pública: `totalPasos()`, `cambios()`, `pasosDesdeUltimoCambio()` y `pasosPorControlador()`.

### 3.3 `SimuladorVuelo`
- Mantiene intacta la firma `public Vuelo ejecutar(Escenario esc, MotorAdaptativo motor)` usada por `launcher` y `persistence`.
- Añade `public ResumenSimulacion ejecutarConResumen(Escenario esc, MotorAdaptativo motor)` que valida precondiciones (`Objects.requireNonNull`, duración finita positiva y `pasos >= 1`), valida la telemetría generada por las lambdas del escenario en cada paso `t`, y retorna un resumen inmutable con `errorMaximoM`, `altitudMinimaM`, `altitudMaximaM`, `pasosEjecutados` y `pasosPorControlador`.

## 4. Jerarquía de prioridad de reglas e histéresis

Las reglas por defecto en `Reglas.porDefecto(Config)` se evalúan en orden estricto (la primera regla cuyo predicado retorna `true` gana):

| Prioridad | Regla | Condición | Controlador objetivo | Criterio de frontera |
|---:|---|---|---|---|
| 1 | `aproximacion` | `fase == FaseVuelo.APROXIMACION` | `precision-rk4` | Prioridad máxima sobre turbulencia y error de altitud |
| 2 | `turbulencia` | `turbulencia >= umbralTurbulencia` | `stability-pid` | Inclusivo (`>=`), por defecto `0.5` |
| 3 | `error-altitud` | `errorAltitudPct > umbralErrorPct` | `stability-pid` | Estricto (`>`), por defecto `5.0 %` |
| 4 | *(omisión)* | Ninguna regla anterior aplica | `economy-p` | `Reglas.porOmision()` |

### Histéresis y estabilidad de cambios
- **Permanencia mínima (`permanenciaMinima`):** una vez activado un controlador, `MotorAdaptativo` evita conmutar mientras `pasosDesdeCambio < permanenciaMinima`, siempre que la fase no cambie y el controlador actual siga cumpliendo `supports(ctx)`. Esto elimina el efecto rebote cuando una métrica oscila cerca del umbral.
- **Interrupción por cambio de fase:** si `estado.fase() != faseActual` (por ejemplo, transición de `CRUCERO` a `APROXIMACION`), la histéresis se omite de inmediato para priorizar la seguridad operacional.
- **Respaldo seguro (`Selector`):** si el controlador seleccionado no está disponible o devuelve `supports(ctx) == false`, se elige el primer plugin compatible en el orden registrado y se deja constancia en el motivo de la decisión.

## 5. Principios de POO aplicados

1. **Encapsulamiento:**
   - En `Aeronave`, los atributos físicos (`matricula`, `altitud`, `velocidadVertical`, `combustible`) son privados y solo modificables por subclases a través de `actualizar(...)`, que impone todas las invariantes.
   - Los records (`Escenario`, `Punto`, `RegistroDecision`, `Vuelo`, `Regla`, `Decision`, `ResumenSimulacion`) validan sus parámetros en constructores compactos y realizan copias defensivas inmutables de colecciones.
2. **Herencia y composición:**
   - `Avion extends Aeronave` reutiliza el contrato y estado encapsulado de la aeronave base.
   - `Avion` compone un `Motor`; `MotorAdaptativo` compone un `Monitor` y un `Selector`.
3. **Polimorfismo mediante `FlightController`:**
   - `MotorAdaptativo`, `Selector` y `SimuladorVuelo` operan exclusivamente contra la interfaz `FlightController` (`id()`, `supports(Context)`, `execute(FlightState)`).
   - Esto permite ejecutar plugins reales en Java y Scala en producción y sustituirlos por `PluginFalso` en pruebas unitarias sin acoplar el núcleo a ninguna implementación concreta.
4. **Inyección de dependencias:**
   - `MotorAdaptativo` recibe `Monitor`, `Selector` y `Map<String, FlightController>` por constructor; `SimuladorVuelo` recibe `Escenario` y `MotorAdaptativo` por parámetro.
   - Gracias a esta inversión de dependencias, cada componente se prueba de forma aislada, determinista y reproducible con JUnit 5.

## 6. Cobertura de pruebas agregadas

- **`domain/src/test/java/com/utp/vuelo/dominio/AvionTest.java`:** dinámica vertical, límites de suelo, validación de constructores de `Avion`/`Aeronave`/`Motor`, rango de empuje, agotamiento de combustible (`sinCombustible()`) y validación de parámetros de `avanzar(...)`.
- **`domain/src/test/java/com/utp/vuelo/dominio/EscenarioTest.java`:** escenarios predefinidos intactos, validación de `rafagasSeveras()`, rechazo de parámetros inválidos y lambdas nulas en `Escenario`, invariantes de `Punto`, `RegistroDecision` y protección inmutable de `Vuelo`.
- **`adaptive-core/src/test/java/com/utp/vuelo/core/ReglasTest.java`:** verificación exhaustiva de la jerarquía `Aproximación > Turbulencia > Error de altitud > Omisión`, valores frontera, umbrales personalizados y validación de telemetría inválida (`NaN`, `Infinity`, `null`).
- **`adaptive-core/src/test/java/com/utp/vuelo/core/SimuladorVueloTest.java`:** simulaciones deterministas reproducibles con `PluginFalso`, ejecución completa de `rafagasSeveras()` con `ResumenSimulacion`, comprobación de histéresis ante oscilaciones rápidas, interrupción inmediata por cambio de fase y validación estricta de precondiciones.
