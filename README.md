# Sistema adaptativo de simulación de vuelo

Proyecto final de Programación Orientada a Objetos (UTP). Es una aplicación Java 21 que simula el
vuelo vertical de un avión y **cambia sola el controlador de vuelo** según lo que va midiendo,
usando componentes Java y Scala que cumplen el mismo contrato.

## La idea en una frase

Un avión no se pilota igual en un crucero tranquilo, dentro de una tormenta o en el último tramo
del aterrizaje. El sistema mide dos cosas (error de altitud y turbulencia), una regla decide qué
controlador conviene, Java Reflection lo encuentra y lo construye, y el sistema lo ejecuta y
anota **qué usó y por qué**.

```
Entrada → Monitor → Reglas → Reflection → Controlador (Java A / Java B / Scala C) → Salida
                                                     └→ Registro → JDBC + CSV
```

|Controlador|Lenguaje|Cuándo se usa|Característica|
|-|-|-|-|
|`EconomyController`|Java|Condición normal|Control proporcional; el más barato en combustible|
|`StabilityController`|Java|Turbulencia ≥ 0.5 o error de altitud > 5 %|PID con amortiguamiento; estable ante ráfagas|
|`PrecisionController`|**Scala**|Fase de aproximación|Predice el futuro con Runge-Kutta 4; el más exacto|

Las reglas se evalúan en este orden (la primera que se cumple gana):

1. Fase de aproximación → `precision-rk4`
2. Turbulencia ≥ umbral → `stability-pid`
3. Error de altitud > umbral → `stability-pid`
4. Si nada se cumple → `economy-p`

Los umbrales están en `config/config.json`. Para no cambiar de controlador a cada paso (rebote),
el sistema respeta una permanencia mínima de 2 s, salvo que cambie la fase del vuelo.

## Los tres escenarios

1. **despegue-crucero:** sube de 0 a 600 m. Arranca con `stability-pid` (error enorme) y, al
acercarse al objetivo, pasa solo a `economy-p`.
2. **turbulencia:** crucero estable que entra en una tormenta entre los 30 y los 130 s. Pasa a
`stability-pid` y, al terminar la tormenta, vuelve a `economy-p`.
3. **aterrizaje:** crucero a 400 m y descenso controlado. Al entrar en aproximación pasa a
`precision-rk4` (Scala).

## Requisitos y versiones

|Herramienta|Versión|
|-|-|
|JDK|Java 21 (LTS)|
|Scala|3.3.4 (fijada en el POM)|
|Maven|Wrapper 3.9.9 (`mvnw` y `mvnw.cmd`)|
|Bytecode|`release 21` en Java y Scala|
|Pruebas|JUnit 5 (Surefire) + JaCoCo|
|Base de datos|H2 por defecto (cualquier motor JDBC sirve cambiando `.env`)|

Comprueba tu entorno (los dos deben decir Java 21):

```bash
java -version
./mvnw -version          # Windows: mvnw.cmd -version
```

## Compilar, probar y ejecutar

```bash
# Linux / macOS
./mvnw clean verify                 # compila, prueba y genera cobertura
./mvnw -pl launcher -am package exec:java

# Windows
mvnw.cmd clean verify
mvnw.cmd -pl launcher -am package exec:java
```

> El comando de ejecución lleva `-am package` para que Maven construya primero los módulos de los
> que depende el launcher. Sin eso, `-pl launcher` solo no encuentra los demás módulos.

Para ejecutar sin guardar en la base de datos: añade `-Dexec.args="--sin-bd"`.

Al ejecutar se imprime el registro de decisiones de cada escenario, se guarda la trayectoria en
`output/<escenario>.csv` (se puede graficar en Excel) y los resultados en la base de datos.

## Configuración y credenciales

Las credenciales **no** están en el código ni en GitHub. Copia el ejemplo y edítalo:

```bash
cp .env.example .env        # Windows: copy .env.example .env
```

Si no existe `.env`, se usa una base H2 local en `./data/vuelos` (ya ignorada por Git).

## Estructura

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
├── docs/             architecture.md, diagramas, reporte de pruebas, presentación
├── Doxyfile  pom.xml  mvnw  mvnw.cmd  .env.example
└── .github/          plantilla de pull request e issues
```

El núcleo (`adaptive-core`) solo conoce la interfaz `FlightController`; nunca nombra una clase
concreta. Los plugins se cargan por nombre desde `config/config.json`.

## Documentación

* Diseño y decisiones: [`docs/architecture.md`](docs/architecture.md)
* Diagramas UML y de flujo (Mermaid y PlantUML): [`docs/diagrams/`](docs/diagrams)
* Presentación de la entrega final: [`docs/presentacion/`](docs/presentacion)
* Pruebas y cobertura: [`docs/reporte-pruebas.md`](docs/reporte-pruebas.md)
* Doxygen (necesita Doxygen y Graphviz instalados): `doxygen Doxyfile` y abrir
`docs/doxygen/html/index.html`. Las clases Scala aparecen como archivos fuente.

## Cómo subir el proyecto a GitHub

1. Crea una cuenta en github.com y un repositorio nuevo **vacío** (sin README ni .gitignore).
2. Instala Git (git-scm.com) y configúralo una sola vez:

```bash
   git config --global user.name "Tu Nombre"
   git config --global user.email "tu@correo.com"
   ```

3. En la carpeta del proyecto:

```bash
   git init
   git add .
   git update-index --chmod=+x mvnw
   git commit -m "Estructura inicial del proyecto"
   git branch -M main
   git remote add origin https://github.com/TU\_USUARIO/adaptive-flight-system.git
   git push -u origin main
   ```

   Si te pide contraseña, usa un *Personal access token* (GitHub → Settings → Developer settings).

4. Comprueba en la web que **no** aparezcan `.env`, `target/` ni `data/`.

### Flujo de trabajo en equipo (cuenta para la nota individual)

Nadie sube directo a `main`. Cada integrante:

1. `git checkout -b feature/nombre-de-la-tarea`
2. Hace commits pequeños con mensajes claros y sube la rama: `git push origin feature/nombre-de-la-tarea`
3. Abre un **Pull Request** (la plantilla ya está lista) enlazando su issue.
4. Otro integrante lo **revisa** y deja comentarios útiles antes de aceptarlo.

Mínimo por persona: 2 pull requests sustanciales, 2 revisiones a otro integrante e issues propios
con pruebas.

## Integrantes

|Nombre|Módulo principal|Usuario de GitHub|
|-|-|-|
|*Delgado Lopez Matias<br /><br />Yordan Quispe Chavez<br /><br />Llave Ccapa Andy Yhandel<br /><br />Huacoto Tintaya Arnie Aljhery*|plugin-api y plugins-java (contrato y controladores Java)<br /><br />plugins-scala y launcher (controlador Scala y ejecución de escenarios)<br /><br />adaptive-core (Monitor, reglas, Selector y Reflection)<br />persistence y db (JDBC, schema.sql y .env)<br /><br />domain, pruebas y documentación (UML, Doxygen y reporte)||



