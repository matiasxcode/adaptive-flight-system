# Reporte de pruebas y cobertura

## Cómo generarlo

```bash
./mvnw clean verify        # Windows: mvnw.cmd clean verify
```

|Informe|Dónde queda|
|-|-|
|Resultados de pruebas (Surefire)|`<módulo>/target/surefire-reports/`|
|Cobertura (JaCoCo, HTML)|`<módulo>/target/site/jacoco/index.html`|

Antes de entregar, pega aquí el resumen que muestra Maven (`Tests run: N, Failures: 0`) y una
captura de la cobertura de `adaptive-core`.

## Inventario de pruebas (JUnit 5)

|Módulo|Clase de prueba|Pruebas|Qué comprueba|
|-|-|-|-|
|domain|`AvionTest`|6|Dinámica del avión, consumo, suelo, polimorfismo, límites de la orden|
|domain|`EscenarioTest`|3|Tres escenarios, tormenta, final del aterrizaje|
|plugins-java|`ControladoresTest`|6|Mismo contrato para ambos plugins, ids únicos, sentido de la corrección, `supports`, amortiguamiento|
|plugins-scala|`PrecisionControllerTest`|4|Java invoca al plugin Scala por el contrato; sube, baja y frena|
|adaptive-core|`PluginLoaderTest`|6|Reflection: carga válida, rechaza no-plugin, inexistente, sin constructor vacío, ids repetidos|
|adaptive-core|`SelectorTest`|7|Las reglas, prioridad de la aproximación, respaldo, Monitor|
|adaptive-core|`ConfigJsonTest`|3|Lectura del JSON y valores por defecto|
|adaptive-core|`MotorAdaptativoTest`|4|Cambio automático, permanencia mínima, cambio de fase, registro|
|persistence|`VueloDaoTest`|5|CRUD completo sobre H2 en memoria y lectura de entorno|
|launcher|`EscenariosTest`|5|Integración Java + Scala: los tres escenarios y reproducibilidad|
||**Total**|**49**||

## Validación previa

El código se compiló con `javac --release 21` (con `-Xlint:all -Werror`) y el módulo Scala con
`scalac 3.3.4 -release 21`. Las 49 pruebas se ejecutaron con la consola de JUnit Platform:
**49 exitosas, 0 fallidas**. Además se ejecutó el `Main` completo, incluyendo el guardado en H2.

Lo que no se pudo ejecutar fuera de tu máquina es el propio Maven (`./mvnw clean verify`), porque
requiere descargar dependencias de Maven Central. Si al correrlo te aparece algún error de
configuración del POM, avísalo con el mensaje completo para corregirlo.



\## Resultados de la ejecución



Resultado de `mvnw.cmd clean verify`: BUILD SUCCESS en los 7 módulos del proyecto.



!\[Resultado del build](build-success.png)



Cobertura de pruebas del módulo adaptive-core (JaCoCo): 75 % de instrucciones y 82 % de ramas.



!\[Cobertura de pruebas](cobertura.png)

