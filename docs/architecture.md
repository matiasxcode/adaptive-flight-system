# Arquitectura

## Problema

Un controlador de vuelo único es un mal compromiso: el que ahorra combustible sufre en la
turbulencia, y el más preciso es caro de calcular en todo momento. El sistema **sustituye en
caliente solo la parte que cambia** (el controlador) y deja igual el resto de la aplicación.

## Flujo (7 etapas de la consigna)

| Etapa | Dónde está |
|---|---|
| 1. Entrada (altitud, velocidad vertical, combustible, viento, dt) | `FlightState` (plugin-api) |
| 2. Monitor (error de altitud %, turbulencia) | `Monitor` (adaptive-core) |
| 3. Adaptación (reglas) | `Reglas`, `Regla`, `Selector`, `MotorAdaptativo` |
| 4. Plugin (Java A, Java B, Scala C) | `plugins-java`, `plugins-scala` |
| 5. Resultado (orden de control y trayectoria) | `ControlOutput`, `Vuelo.trayectoria` |
| 6. Registro (qué se usó y por qué) | `RegistroDecision` |
| 7. Persistencia (JDBC + JSON) | `persistence`, `config/config.json` |

## Contrato del plugin

```java
public interface FlightController {
    String id();
    boolean supports(Context c);
    Result<ControlOutput> execute(FlightState input);
}
```

Reglas para escribir un plugin nuevo: implementar la interfaz, tener constructor público sin
parámetros y agregar el nombre de la clase a `plugins` en `config/config.json`. No hay que tocar
el núcleo.

## Java Reflection

`PluginLoader.cargar(nombre)` hace tres cosas:

1. **Descubre:** `Class.forName(nombre)` con los nombres de la configuración.
2. **Valida:** comprueba `FlightController.class.isAssignableFrom(clase)` y rechaza lo que no
   cumple el contrato, no existe o no tiene constructor vacío (`PluginInvalidoException`).
3. **Construye:** `getDeclaredConstructor().newInstance()`.

`cargarTodos` además rechaza ids repetidos. Cada escenario carga plugins nuevos, así el PID
comienza sin memoria del vuelo anterior.

## Java y Scala en una sola JVM

`PrecisionController.scala` implementa la misma interfaz Java. Java lo carga por Reflection y lo
invoca como a cualquier otro plugin; Scala usa a su vez `ModeloVertical` y los records de Java.
Ambos compilan con `release 21`. El módulo Scala se compila con `scala-maven-plugin` y
`scala3-library_3` 3.3.4.

## Modelo físico

Dinámica vertical simplificada, compartida por el avión y por el controlador predictivo:

`a = 4.0 · elevador − 0.5 · vz + ráfaga`, con `ráfaga = turbulencia · 3.0 · N(0,1)`.

La simulación usa paso fijo de 0.1 s y semilla por escenario (resultados reproducibles).
El consumo de combustible depende del empuje que pide cada controlador.

## Requisitos de POO y dónde se ven

| Requisito | Evidencia |
|---|---|
| Encapsulamiento | `Aeronave` (estado privado, `actualizar` protegido), records inmutables |
| Composición | `Avion` tiene un `Motor`; `MotorAdaptativo` tiene `Monitor` y `Selector` |
| Herencia útil | `Avion extends Aeronave` |
| Clase abstracta | `Aeronave` |
| Interfaces | `FlightController` |
| Polimorfismo | Los tres controladores se usan como `FlightController`; `Aeronave.consumo` |
| Colecciones y genéricos | `Map<String, FlightController>`, `List<Regla>`, `Result<T>` |
| Streams y lambdas | `Selector` (stream de reglas), `Regla` (`Predicate`), `Escenario` (`DoubleFunction`) |
| Reflection | `PluginLoader` |
| CRUD JDBC | `VueloDao` (crear, buscar, listar, actualizar, eliminar) |
| Sin credenciales en GitHub | `Entorno` lee `.env` (ignorado) o variables de entorno |
| Dos métricas, dos reglas, tres escenarios | Error de altitud y turbulencia; reglas en `Reglas`; `Escenario.predefinidos()` |

## Decisiones de diseño

- **El núcleo no importa plugins.** Solo `launcher` los incluye, como dependencias de ejecución.
- **Permanencia mínima:** evita el rebote entre controladores cuando una métrica oscila cerca de
  su umbral. Un cambio de fase del vuelo la omite porque cambia el objetivo del control.
- **Respaldo en el selector:** si el controlador elegido no soporta la condición (por ejemplo,
  `economy-p` con turbulencia ≥ 0.7), se usa el primero que sí la soporte y queda anotado.
- **Configuración JSON sin librerías:** el archivo es corto y plano; un lector de ~40 líneas evita
  una dependencia. Si crece, conviene pasar a Jackson.
- **El esquema vive en `db/schema.sql`** y Maven lo empaqueta como recurso del módulo
  `persistence`; así no hay dos copias que se desincronicen.

## Limitaciones conocidas

- El modelo es solo vertical (altitud); no simula rumbo ni actitud completa.
- El controlador de precisión busca entre 41 candidatos de elevador; es suficiente para este
  modelo, no un optimizador general.
