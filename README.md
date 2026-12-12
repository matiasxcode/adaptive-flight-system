# Sistema adaptativo de simulación de vuelo

Proyecto final del curso de Programación Orientada a Objetos (UTP).

Es una aplicación en Java 21 que simula el vuelo vertical de un avión. Mientras corre, mide cómo va el vuelo y cambia sola el controlador que está usando. Los controladores están escritos en Java y en Scala, pero todos cumplen el mismo contrato y corren en la misma JVM.

## Por qué elegimos un avión

Un avión no se pilota igual en un crucero tranquilo, dentro de una tormenta o en el último tramo del aterrizaje. Esa diferencia nos servía para mostrar el cambio de comportamiento: según la situación, conviene un controlador distinto.

## Cómo funciona

El sistema mide dos cosas: el error de altitud y la turbulencia. Con eso, una regla decide qué controlador conviene. Java Reflection lo busca y lo crea, el sistema lo ejecuta y anota qué usó y por qué.

```
Entrada → Monitor → Reglas → Reflection → Controlador (Java A / Java B / Scala C) → Salida
                                                     └→ Registro → JDBC + CSV
```

| Controlador | Lenguaje | Cuándo se usa | Característica |
|---|---|---|---|
| `EconomyController` | Java | Condición normal | Control proporcional, el más barato en combustible |
| `StabilityController` | Java | Turbulencia ≥ 0.5 o error de altitud > 5 % | PID con amortiguamiento, estable ante ráfagas |
| `PrecisionController` | Scala | Fase de aproximación | Predice el futuro con Runge-Kutta 4, el más exacto |

Las reglas se evalúan en este orden y gana la primera que se cumple:

1. Fase de aproximación: `precision-rk4`.
2. Turbulencia ≥ umbral: `stability-pid`.
3. Error de altitud > umbral: `stability-pid`.
4. Si ninguna se cumple: `economy-p`.

Los umbrales están en `config/config.json`. Para que el sistema no cambie de controlador a cada paso, se respeta una permanencia mínima de 2 s, salvo que cambie la fase del vuelo.

## Los tres escenarios

1. **despegue-crucero:** sube de 0 a 600 m. Empieza con `stability-pid` porque el error de altitud es enorme, y al acercarse al objetivo pasa a `economy-p`.
2. **turbulencia:** crucero estable que entra en una tormenta entre los 30 y los 130 s. Pasa a `stability-pid` y, cuando termina la tormenta, vuelve a `economy-p`.
3. **aterrizaje:** crucero a 400 m y descenso controlado. Al entrar en aproximación pasa a `precision-rk4`, el de Scala.

## Requisitos y versiones

| Herramienta | Versión |
|---|---|
| JDK | Java 21 (LTS) |
| Scala | 3.3.4, fijada en el POM |
| Maven | Wrapper 3.9.9 (`mvnw` y `mvnw.cmd`) |
| Bytecode | `release 21` en Java y Scala |
| Pruebas | JUnit 5 (Surefire) y JaCoCo |
| Base de datos | H2 por defecto; con `.env` se puede usar otro motor JDBC |

Para comprobar el entorno, los dos comandos deben decir Java 21:

```bash
java -version
./mvnw -version
```

En Windows el segundo es `mvnw.cmd -version`.

## Compilar, probar y ejecutar

En Linux o macOS:

```bash
./mvnw clean verify
./mvnw -pl launcher -am package exec:java
```

En Windows:

```bash
mvnw.cmd clean verify
mvnw.cmd -pl launcher -am package exec:java
```

`clean verify` compila todo, corre las pruebas y genera la cobertura.

Para ejecutar sin guardar en la base de datos, se agrega `-Dexec.args="--sin-bd"`.

Al ejecutar, se imprime el registro de decisiones de cada escenario. La trayectoria se guarda en `output/<escenario>.csv`, que se puede graficar en Excel, y los resultados se guardan en la base de datos.

## Configuración y credenciales

Las credenciales no están en el código ni en GitHub. Para usar una base propia, se copia el ejemplo y se edita:

```bash
cp .env.example .env
```

En Windows: `copy .env.example .env`.

Si no existe `.env`, se usa una base H2 local en `./data/vuelos`, que Git ya ignora.

## Estructura del proyecto

```
adaptive-flight-system/
├── plugin-api/       contrato Java: FlightController, FlightState, Context, Result
├── domain/           Aeronave (abstracta), Avion, Motor, Escenario, Vuelo
├── adaptive-core/    Monitor, Reglas, Selector, PluginLoader (Reflection), simulador
├── plugins-java/     EconomyController y StabilityController
├── plugins-scala/    PrecisionController.scala
├── persistence/      JDBC: conexión, entorno (.env) y CRUD de vuelos
├── launcher/         Main y ejecución de los escenarios
├── db/schema.sql     esquema de la base de datos
├── config/config.json
├── docs/             arquitectura, diagramas, reporte de pruebas, presentación
├── Doxyfile  pom.xml  mvnw  mvnw.cmd  .env.example
└── .github/          plantilla de pull request e issues
```

El núcleo (`adaptive-core`) solo conoce la interfaz `FlightController` y nunca nombra una clase concreta. Los controladores se cargan por nombre desde `config/config.json`.

## Lo que nos costó

- Al ejecutar con `-pl launcher` solo, Maven no encontraba los demás módulos. Lo resolvimos agregando `-am package`, para que construya primero los módulos de los que depende el launcher.
- [COMPLETAR: otro problema real del grupo, por ejemplo con Scala en Maven o con Reflection, y cómo lo resolvieron.]

## Cómo trabajamos

Nadie sube directo a `main`. Cada integrante crea una rama (`feature/nombre-de-la-tarea`), hace commits pequeños, abre un pull request enlazando su issue y otro integrante lo revisa antes de aceptarlo.

## Integrantes

| Integrante | Usuario de GitHub | Módulos |
|---|---|---|
| Delgado Lopez Matias | matiasxcode | `plugin-api` y `plugins-java` |
| Yordan Quispe Chavez | CHOPESZZ | `plugins-scala` y `launcher` |
| Llave Ccapa Andy Yhandel | 4ndyyhandel | `adaptive-core` |
| Luis Fernando Calisaya Bernal | raszor | `persistence` y `db` |
| Zea Butron Angelo Zaid | nightfall2-stacks | `domain`, pruebas y documentación |

## Documentación

- Diseño y decisiones: [`docs/architecture.md`](docs/architecture.md)
- Diagramas UML y de flujo, en Mermaid y PlantUML: [`docs/diagrams/`](docs/diagrams)
- Presentación de la entrega final: [`docs/presentacion/`](docs/presentacion)
- Pruebas y cobertura: [`docs/reporte-pruebas.md`](docs/reporte-pruebas.md)
- Doxygen, que necesita Doxygen y Graphviz instalados: se ejecuta `doxygen Doxyfile` y se abre `docs/doxygen/html/index.html`. Las clases Scala aparecen como archivos fuente.

## Interfaz gráfica interactiva

El launcher incluye una ventana Swing para configurar simulaciones personalizadas. Permite modificar nombre del escenario, altitud inicial y objetivo, combustible inicial, duración, intensidad de turbulencia y fase del vuelo. El motor adaptativo y los plugins Java/Scala existentes se reutilizan sin cambios.

Desde la carpeta raíz del proyecto, ejecutar:

```powershell
.\mvnw.cmd -pl launcher -am package exec:java "-Dexec.args=--gui"
```

La interfaz muestra el registro de decisiones, los cambios de controlador, el error medio, el combustible consumido y los últimos puntos de trayectoria. También guarda la trayectoria en `output/<nombre-del-escenario>.csv`.

Para volver a ejecutar los tres escenarios originales por consola:

```powershell
.\mvnw.cmd -pl launcher -am package exec:java "-Dexec.args=--sin-bd"
```
