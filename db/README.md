# Base de datos — Sistema adaptativo de simulación de vuelo

## 1. Objetivo

La base de datos conserva el historial de las simulaciones ejecutadas. Permite consultar el resultado general de cada vuelo, revisar por qué el motor adaptativo cambió de controlador y reconstruir la evolución de la altitud a partir de los puntos registrados.

El esquema está definido en un único archivo: `db/schema.sql`. El módulo `persistence` lo incorpora al classpath como `/schema.sql` mediante su configuración Maven. No se mantiene una segunda copia del esquema dentro del código Java.

## 2. Modelo relacional

```text
                 ┌──────────────────────────┐
                 │          vuelo           │
                 ├──────────────────────────┤
                 │ PK id                    │
                 │ escenario                │
                 │ controlador_final         │
                 │ error_medio_m             │
                 │ combustible_usado         │
                 │ cambios                  │
                 │ creado_en                │
                 └────────────┬─────────────┘
                              │ 1
                  ┌───────────┴───────────┐
                  │                     │
                  │ N                   │ N
       ┌──────────▼─────────┐  ┌────────▼────────────┐
       │      decision      │  │     trayectoria    │
       ├────────────────────┤  ├─────────────────────┤
       │ PK id              │  │ PK id               │
       │ FK vuelo_id        │  │ FK vuelo_id         │
       │ tiempo             │  │ tiempo              │
       │ controlador        │  │ altitud             │
       │ motivo             │  │ objetivo            │
       │ error_pct          │  │ controlador         │
       │ turbulencia        │  └─────────────────────┘
       └────────────────────┘
```

Relaciones:
- Un vuelo puede tener muchas decisiones: `vuelo 1:N decision`.
- Un vuelo puede tener muchos puntos de trayectoria: `vuelo 1:N trayectoria`.
- Cada decisión y cada punto pertenecen obligatoriamente a un vuelo.

## 3. Descripción de las tablas

### 3.1 `vuelo` — resumen de la simulación

Guarda una fila por cada escenario ejecutado.

| Campo | Tipo | Descripción |
|---|---|---|
| `id` | BIGINT, PK | Identificador autogenerado del vuelo |
| `escenario` | VARCHAR(80) | Nombre del escenario simulado |
| `controlador_final` | VARCHAR(80) | Último controlador utilizado |
| `error_medio_m` | DOUBLE | Error medio de altitud expresado en metros |
| `combustible_usado` | DOUBLE | Combustible consumido durante la simulación |
| `cambios` | INT | Cantidad de cambios de controlador |
| `creado_en` | TIMESTAMP | Fecha y hora de registro |

Las restricciones `CHECK` evitan guardar indicadores negativos en los campos que representan cantidades.

### 3.2 `decision` — bitácora del motor adaptativo

Registra cada decisión tomada durante la simulación. Esta tabla permite explicar el comportamiento adaptativo después de que el escenario terminó.

| Campo | Tipo | Descripción |
|---|---|---|
| `id` | BIGINT, PK | Identificador de la decisión |
| `vuelo_id` | BIGINT, FK | Vuelo al que pertenece |
| `tiempo` | DOUBLE | Instante de simulación |
| `controlador` | VARCHAR(80) | Controlador seleccionado |
| `motivo` | VARCHAR(500) | Razón del cambio o selección |
| `error_pct` | DOUBLE | Error porcentual registrado |
| `turbulencia` | DOUBLE | Nivel de turbulencia registrado |

### 3.3 `trayectoria` — evolución vertical del avión

Almacena los puntos que representan la evolución de la aeronave. Cada punto contiene la altitud real y el objetivo que se intentaba alcanzar.

| Campo | Tipo | Descripción |
|---|---|---|
| `id` | BIGINT, PK | Identificador del punto |
| `vuelo_id` | BIGINT, FK | Vuelo al que pertenece |
| `tiempo` | DOUBLE | Instante de simulación |
| `altitud` | DOUBLE | Altitud real de la aeronave |
| `objetivo` | DOUBLE | Altitud objetivo |
| `controlador` | VARCHAR(80) | Controlador activo en ese punto |

## 4. Índices y rendimiento

Se crean índices compuestos sobre `(vuelo_id, tiempo)` para acelerar la consulta cronológica de decisiones y trayectoria. También se crea un índice sobre `(creado_en, id)` para apoyar el listado de vuelos recientes.

## 5. Integridad referencial

Las tablas `decision` y `trayectoria` declaran claves foráneas hacia `vuelo(id)` con `ON DELETE CASCADE`. Por eso, al eliminar un vuelo desde `VueloDao`, la base de datos elimina automáticamente sus filas dependientes. No quedan decisiones ni puntos huérfanos.

## 6. Flujo de información

1. El módulo `domain` representa el resultado mediante `Vuelo`, `RegistroDecision` y `Punto`.
2. `launcher` obtiene el resultado al ejecutar el escenario.
3. `VueloDao` inserta el resumen en `vuelo`.
4. El ID generado se reutiliza como `vuelo_id` al insertar decisiones y trayectoria.
5. Para consultar, el DAO reconstruye el objeto `Vuelo` y carga sus listas relacionadas.

## 7. Motor y creación del esquema

El proyecto utiliza H2 como motor relacional predeterminado. La URL se configura mediante `DB_URL`. `Conexion.abrir(...)` obtiene la conexión JDBC y ejecuta el archivo SQL. Las sentencias `CREATE TABLE/INDEX IF NOT EXISTS` permiten preparar el esquema sin duplicar objetos cuando el programa se inicia más de una vez.

La base local se crea en `./data/vuelos` por defecto. Las pruebas utilizan una base `jdbc:h2:mem:...` independiente.

## 8. Consultas de verificación

```sql
-- Ver los vuelos guardados, del más reciente al más antiguo.
SELECT * FROM vuelo ORDER BY creado_en DESC, id DESC;

-- Consultar la bitácora de decisiones de un vuelo.
SELECT tiempo, controlador, motivo, error_pct, turbulencia
FROM decision
WHERE vuelo_id = 1
ORDER BY tiempo, id;

-- Consultar los puntos de la trayectoria de un vuelo.
SELECT tiempo, altitud, objetivo, controlador
FROM trayectoria
WHERE vuelo_id = 1
ORDER BY tiempo, id;

-- Contar cuántos vuelos se han registrado.
SELECT COUNT(*) AS total_vuelos FROM vuelo;
```

## 9. Consideraciones

- `schema.sql` es la fuente oficial del diseño de la base de datos.
- Las operaciones de guardado se agrupan en una transacción desde `VueloDao`.
- Los valores que llegan desde Java se envían mediante parámetros JDBC.
- La estructura está pensada para H2, el motor configurado y probado por el proyecto.
- La tabla `trayectoria` amplía el registro: ahora se conserva la curva del vuelo, no solamente el resumen y las decisiones.
