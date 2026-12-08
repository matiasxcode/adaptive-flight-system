# Módulo `persistence` — Persistencia de resultados de vuelo

## 1. Propósito

Este módulo conecta el modelo del proyecto con la base de datos relacional. Su responsabilidad es guardar y recuperar los resultados producidos por el simulador, sin intervenir en los cálculos físicos, las reglas adaptativas ni la selección de controladores.

El módulo depende de `domain` porque utiliza los objetos `Vuelo`, `RegistroDecision` y `Punto`. El módulo `launcher` depende de `persistence` para abrir la conexión y guardar cada simulación.

## 2. Relación con los demás módulos

```text
launcher
   │ ejecuta escenarios y obtiene Vuelo
   ▼
persistence
   ├── Entorno.java       lee la configuración de conexión
   ├── Conexion.java     abre JDBC y prepara el esquema
   └── VueloDao.java     guarda y consulta los resultados
   │
   ▼
domain
   ├── Vuelo             resumen de una simulación
   ├── RegistroDecision  historial de decisiones adaptativas
   └── Punto             muestras de la trayectoria
   │
   ▼
 db/schema.sql
   ├── vuelo
   ├── decision
   └── trayectoria
```

`persistence` no importa `launcher`, `adaptive-core` ni los plugins. Recibe objetos del dominio ya calculados. Esta separación evita que la base de datos controle el comportamiento del simulador.

## 3. Estructura de carpetas

```text
persistence/
├── pom.xml
├── README.md
└── src/
    ├── main/java/com/utp/vuelo/persistencia/
    │   ├── Entorno.java
    │   ├── Conexion.java
    │   └── VueloDao.java
    └── test/java/com/utp/vuelo/persistencia/
        └── VueloDaoTest.java

db/
└── schema.sql
```

## 4. Clases principales

### `Entorno`

Lee las opciones de conexión desde un archivo `.env` y desde las variables de entorno del sistema. La prioridad es: variable del sistema, archivo `.env` y valor predeterminado. Permite cambiar la URL, el usuario, la contraseña y el driver sin escribir credenciales en el código fuente.

### `Conexion`

Es el punto único de apertura de JDBC. Lee `DB_URL`, `DB_USER`, `DB_PASSWORD` y `DB_DRIVER`, carga explícitamente el driver y obtiene una conexión mediante `DriverManager`. Después ejecuta el esquema SQL empaquetado como recurso `/schema.sql`. Si falla la preparación del esquema, cierra la conexión para no dejar un recurso abierto.

### `VueloDao`

Es el objeto de acceso a datos (DAO). Traduce entre los objetos del dominio y las tablas SQL. Utiliza `PreparedStatement` para parametrizar las consultas y evita concatenar datos recibidos del simulador dentro de las sentencias SQL.

Operaciones disponibles:

| Método | Responsabilidad |
|---|---|
| `crear(Vuelo)` | Guarda cabecera, decisiones y trayectoria en una transacción |
| `buscar(long)` | Recupera un vuelo completo por su identificador |
| `listar()` | Recupera los vuelos ordenados del más reciente al más antiguo |
| `actualizar(...)` | Modifica los indicadores del resumen |
| `eliminar(long)` | Elimina un vuelo y sus datos relacionados mediante cascada |
| `contar()` | Devuelve el total de simulaciones guardadas |

## 5. Cómo se guarda una simulación

1. `launcher` ejecuta un escenario a través de `Escenarios.correr(...)`.
2. El simulador devuelve un objeto `Vuelo` que contiene los indicadores, las decisiones y la trayectoria.
3. `Main` entrega ese objeto a `VueloDao.crear(vuelo)`.
4. El DAO inicia una transacción y crea primero la fila principal en `vuelo`.
5. Recupera el ID generado y lo utiliza como clave foránea para insertar las filas de `decision` y `trayectoria`.
6. Si todas las inserciones terminan correctamente, confirma la transacción. Si una falla, revierte las inserciones para evitar un vuelo guardado a medias.

## 6. Integridad y seguridad

- Las consultas usan parámetros JDBC (`?`).
- Los datos del vuelo se validan antes de insertarse.
- El guardado de las tres partes se realiza de forma atómica.
- Las claves foráneas relacionan las tablas dependientes con el vuelo principal.
- `ON DELETE CASCADE` elimina las decisiones y los puntos de trayectoria al borrar su vuelo.
- La conexión se administra desde `Conexion`; `VueloDao` no cierra una conexión que recibió desde fuera.
- Las credenciales se mantienen fuera del código fuente.

## 7. Configuración

En la raíz del proyecto, copia `.env.example` como `.env` y ajusta los valores necesarios. Para el uso local con H2 se puede mantener la configuración predeterminada:

```properties
DB_URL=jdbc:h2:file:./data/vuelos;AUTO_SERVER=TRUE
DB_USER=sa
DB_PASSWORD=
DB_DRIVER=org.h2.Driver
```

El archivo `.env` no debe subirse al repositorio. La dependencia H2 está declarada en `persistence/pom.xml` con alcance `runtime`.

## 8. Pruebas

`VueloDaoTest` usa una base H2 en memoria. Comprueba el guardado y lectura de vuelos, la recuperación de decisiones y trayectoria, el listado, la actualización, el borrado en cascada y los valores predeterminados de configuración. Las pruebas no modifican la base local de uso normal.

## 9. Límite de responsabilidad

La persistencia conserva los datos que produce el simulador; no decide qué controlador debe activarse, no calcula el error de altitud y no modifica la trayectoria. Esas tareas pertenecen al dominio, al núcleo adaptativo y a los plugins.
