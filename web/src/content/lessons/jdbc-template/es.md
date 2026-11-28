---
title: JdbcTemplate
summary: Leer el nombre de un atleta con JDBC puro eran quince líneas de fontanería. JdbcTemplate se queda con la fontanería y te deja el SQL y el mapeo. Aprende sus métodos de consulta, las tres formas de callback y cómo traduce las excepciones.
minutes: 14
level: intermediate
recap:
  intent: "`JdbcTemplate` aplica el patrón Template Method a JDBC: abre y cierra la conexión, prepara la sentencia, itera el resultado y traduce las excepciones. Tú solo das el SQL, los parámetros y, si hace falta, un callback que convierte filas en objetos."
  pieces:
    - "`JdbcTemplate(DataSource)`: seguro para hilos, se crea una vez y se comparte (Spring Boot lo autoconfigura)"
    - "`queryForObject(sql, Class, args…)` / `queryForObject(sql, RowMapper, args…)`: exactamente una fila"
    - "`query(sql, RowMapper, args…)` → `List<T>`; `queryForList(sql)` → `List<Map<String, Object>>`; `queryForMap(sql)` → `Map`"
    - "`update(sql, args…)` → filas afectadas (INSERT, UPDATE, DELETE); `batchUpdate(…)`; `KeyHolder` para claves generadas"
    - "Callbacks: `RowMapper<T>` (fila → objeto), `RowCallbackHandler` (fila → nada), `ResultSetExtractor<T>` (todo el resultado → un objeto)"
    - "`NamedParameterJdbcTemplate`: parámetros `:nombre` y listas en `IN (:lista)`"
  remember:
    - "`JdbcTemplate` gestiona conexión, sentencia, `ResultSet`, cierre de recursos y excepciones; tú no escribes `try/finally`"
    - "Los parámetros van como `?` y se pasan como varargs: protege contra inyección SQL"
    - "`RowMapper` y `RowCallbackHandler`: Spring itera y te llama por fila. `ResultSetExtractor`: **tú** iteras con `rs.next()`"
    - "Las `SQLException` (comprobadas, dependientes del fabricante) se traducen a la jerarquía `DataAccessException` (no comprobada, neutra)"
    - "Ejemplos de la jerarquía: `DuplicateKeyException`, `BadSqlGrammarException`, `EmptyResultDataAccessException`, `DataIntegrityViolationException`"
    - "`JdbcClient` (Spring 6.1+) es una API fluida sobre los mismos templates"
  traps:
    - "`queryForObject` con 0 filas lanza `EmptyResultDataAccessException`; con más de 1, `IncorrectResultSizeDataAccessException`. Nunca devuelve `null` por «no encontrado»"
    - "`queryForList(sql, String.class)` sirve para una sola columna; para varias columnas usa un `RowMapper` o `queryForList(sql)` (mapas)"
    - "`update()` devuelve un `int` (filas afectadas), no la clave generada; para la clave hace falta `KeyHolder`"
    - "`DataAccessException` es **no comprobada**: no estás obligado a capturarla"
  related:
    - transactions
    - spring-data-jpa
    - boot-test
quiz:
  - q: "¿Qué pasa con jdbc.queryForObject(\"SELECT name FROM athlete WHERE id = ?\", String.class, 99) si no hay ningún atleta con id 99?"
    options:
      - Devuelve null
      - Devuelve una cadena vacía
      - Lanza EmptyResultDataAccessException
      - Lanza SQLException
    answer: 2
    explain: queryForObject exige exactamente una fila. Con cero lanza EmptyResultDataAccessException y con más de una, IncorrectResultSizeDataAccessException (su superclase). Para «puede no existir», captura la excepción o usa query(...) y mira si la lista está vacía.
  - q: Necesitas recorrer todas las filas para construir un único Map con el mejor tiempo de cada atleta. ¿Qué callback encaja mejor?
    options:
      - RowMapper
      - ResultSetExtractor
      - RowCallbackHandler
      - PreparedStatementSetter
    answer: 1
    explain: ResultSetExtractor recibe el ResultSet completo, tú iteras con rs.next() y devuelves un solo objeto. RowMapper convierte cada fila en un objeto (y el resultado es una lista); RowCallbackHandler procesa cada fila sin devolver nada.
  - q: ¿Qué devuelve jdbc.update("UPDATE athlete SET division = ? WHERE division = ?", "RX", "SCALED")?
    options:
      - El número de filas modificadas
      - La lista de ids modificados
      - true si se modificó alguna fila
      - Nada (void)
    answer: 0
    explain: update() devuelve un int con las filas afectadas. Sirve para INSERT, UPDATE y DELETE. Para recuperar una clave autogenerada se usa la variante con un KeyHolder.
  - q: Insertas un atleta con un nombre que ya existe y la columna es UNIQUE. ¿Qué excepción ves al usar JdbcTemplate?
    options:
      - java.sql.SQLIntegrityConstraintViolationException, comprobada
      - DuplicateKeyException, una DataAccessException no comprobada
      - Ninguna, JdbcTemplate ignora el error
      - IllegalStateException
    answer: 1
    explain: JdbcTemplate traduce las SQLException a la jerarquía DataAccessException mediante un SQLExceptionTranslator (con los códigos de error del fabricante). Así tu código no depende de la base de datos ni está obligado a capturar excepciones comprobadas.
  - q: ¿Cuál es la diferencia entre RowMapper y RowCallbackHandler?
    options:
      - Ninguna
      - RowCallbackHandler solo funciona con una fila
      - RowMapper requiere que tú llames a rs.next()
      - RowMapper devuelve un objeto por fila (y query devuelve una lista); RowCallbackHandler procesa cada fila y no devuelve nada
    answer: 3
    explain: En los dos casos Spring itera. RowMapper.mapRow(rs, rowNum) devuelve T; RowCallbackHandler.processRow(rs) es void y sirve, por ejemplo, para escribir directamente en un fichero sin cargar todo en memoria.
  - q: ¿Qué afirmación sobre JdbcTemplate es correcta?
    options:
      - Hay que crear uno nuevo por cada consulta, porque guarda estado de la conexión
      - Es seguro para hilos y se suele crear una sola vez, inyectando un DataSource
      - Solo funciona con H2
      - Obliga a capturar SQLException en cada método
    answer: 1
    explain: JdbcTemplate no guarda estado de una consulta concreta; pide una conexión al DataSource en cada operación y la libera. Por eso se registra como un bean singleton (Spring Boot lo hace por ti) y se comparte.
---
## @step:problem — Quince líneas para leer un nombre
`RawJdbcAthleteDao` lee el nombre de un atleta con JDBC puro. La consulta es una línea; el resto es **fontanería**:

1. Pedir una conexión al `DataSource`.
2. Preparar la sentencia y **enlazar** el parámetro.
3. Ejecutar y **recorrer** el `ResultSet`.
4. Cerrar todo, también si algo falla.
5. Capturar la `SQLException`, que es **comprobada** y además depende del fabricante de la base de datos.

> [!problem]
> Cada DAO repite los pasos 1, 2, 4 y 5. Lo único que cambia de una consulta a otra es el SQL, los parámetros y cómo se convierte una fila en un objeto.
@describe: El controlador llama a findName() en RawJdbcAthleteDao, resaltado en rojo, que pide getConnection() al DataSource, conectado a la base de datos H2.

## @step:template — JdbcTemplate: tú pones el SQL
`JdbcTemplate` es el patrón **Template Method** aplicado a JDBC: el algoritmo fijo (conexión, sentencia, ejecución, cierre, excepciones) es suyo; la parte variable (SQL, parámetros, mapeo) es tuya.

- **Spring Boot** crea el `DataSource` (aquí, un H2 en memoria que inicializa con `schema.sql` y `data.sql`) y un `JdbcTemplate` listo para inyectar.
- `queryForObject(sql, Integer.class)` devuelve **un valor** de una fila: el `COUNT(*)`.
- Los parámetros van como `?` y se pasan al final, como *varargs*. Nunca concatenes valores en el SQL.

> [!key-idea]
> `JdbcTemplate` es seguro para hilos: se crea una vez (es un bean singleton) y lo comparten todos los repositorios.
@describe: Aparece JdbcTemplate, resaltado entre AthleteRepository y el DataSource. El repositorio le envía queryForObject() y la plantilla pide la conexión.

## @step:row-mapper — RowMapper: de fila a objeto
Para filas completas, das un **`RowMapper<T>`**: una función `(rs, rowNum) -> T` que convierte **la fila actual** en un objeto. Spring recorre el resultado y te llama una vez por fila.

- `query(sql, ATHLETE, "RX")` devuelve una `List<Athlete>`.
- `queryForObject(sql, ATHLETE, id)` devuelve un solo `Athlete`.
- Sin mapper, `queryForList(sql)` devuelve una `List<Map<String, Object>>` (columna → valor) y `queryForMap(sql)`, un solo mapa.

> [!warning]
> Los nombres de columna que devuelve la base de datos pueden venir en mayúsculas (H2 lo hace: `NAME`). En un `RowMapper` usas `rs.getString("name")`, que no distingue mayúsculas.
@describe: Aparece RowMapper, resaltado debajo de JdbcTemplate, que le envía mapRow(rs, n) por cada fila.

## @step:single-row — Trampa: queryForObject quiere una fila exacta
`queryForObject` promete **exactamente una fila**:

- **0 filas** → `EmptyResultDataAccessException`.
- **2 o más** → `IncorrectResultSizeDataAccessException`.

No devuelve `null` para «no encontrado». Por eso `divisionOf()` captura la excepción y devuelve `Optional.empty()`, y `findById()` usa `query(...)` y se queda con el primero de la lista.

> [!exam]
> Pregunta muy repetida. Recuerda también que `EmptyResultDataAccessException` es subclase de `IncorrectResultSizeDataAccessException`, y las dos de `DataAccessException`.
@describe: El repositorio envía a JdbcTemplate, resaltado, una consulta con 0 o 2 filas: queryForObject lanza una excepción en ambos casos.

## @step:update — update(): insertar, modificar, borrar
Para escribir se usa **`update`**, que devuelve **cuántas filas** ha tocado:

- `update("UPDATE athlete SET division = ? WHERE division = ?", "RX", "SCALED")` → `2`.
- Para recuperar el **id autogenerado** de un `INSERT`, pasas un `PreparedStatementCreator` con `RETURN_GENERATED_KEYS` y un **`KeyHolder`**.
- Para muchas filas de golpe, `batchUpdate(sql, listaDeArgs)` las envía en lote.

> [!spring]
> `@JdbcTest` arranca solo lo necesario para JDBC (DataSource embebido, `JdbcTemplate`, scripts SQL) y hace **rollback** al final de cada test, así que el atleta insertado no contamina el siguiente.
@describe: Un POST athlete llega al controlador; el repositorio envía update() a JdbcTemplate y la fila INSERT llega a la base de datos. El repositorio y H2 están resaltados.

## @step:callbacks — Tres callbacks, tres usos
Además de `RowMapper`, `JdbcTemplate` acepta otros dos callbacks:

| Callback | Quién itera | Devuelve | Para |
|---|---|---|---|
| `RowMapper<T>` | Spring | un `T` por fila → `List<T>` | convertir filas en objetos |
| `RowCallbackHandler` | Spring | nada (`void`) | procesar fila a fila: escribir un CSV, contar… |
| `ResultSetExtractor<T>` | **tú** (`rs.next()`) | un solo `T` | agregar todo el resultado en un objeto (un mapa, un árbol) |

`bestTimes()` usa un extractor para quedarse con el mejor tiempo de cada atleta en un `Map`, y `exportCsv()`, un callback handler que escribe cada fila.
@describe: ResultSetExtractor y RowCallbackHandler, resaltados, reciben extractData(rs) y processRow(rs) de JdbcTemplate.

## @step:exceptions — Traducción de excepciones
Cuando la base de datos protesta, `JdbcTemplate` captura la `SQLException` y la **traduce** con un `SQLExceptionTranslator`, usando los códigos de error del fabricante:

- Nombre repetido (`UNIQUE`) → `DuplicateKeyException`.
- SQL mal escrito → `BadSqlGrammarException`.
- Otras violaciones → `DataIntegrityViolationException`, etc.

Todas heredan de **`DataAccessException`**, que es **no comprobada** (*unchecked*) e **independiente del fabricante**. Tu código no se ata a H2, PostgreSQL u Oracle, y no te obliga a escribir `catch`. Es la misma jerarquía que usan JPA y Spring Data (gracias a `@Repository`).
@describe: SQLExceptionTranslator, resaltado en rojo, recibe una SQLException de JdbcTemplate y la convierte en una DataAccessException.

## @step:named — Parámetros con nombre
Con muchos `?` es fácil equivocarse de orden. **`NamedParameterJdbcTemplate`** usa `:nombre` y un `SqlParameterSource` o un `Map`:

- `WHERE name IN (:names)` con una lista se expande sola a `(?, ?, …)`.
- Spring Boot también lo autoconfigura.

> [!spring]
> Desde Spring 6.1 tienes **`JdbcClient`**, una API fluida sobre los mismos templates: `jdbcClient.sql("SELECT … WHERE id = :id").param("id", 1).query(Athlete.class).optional()`. Para el examen, lo esencial sigue siendo `JdbcTemplate`.
@describe: NamedParameterJdbcTemplate, resaltado en el lugar de la plantilla, recibe :names del repositorio.

## @step:recap — Resumen
- **`JdbcTemplate`** = Template Method sobre JDBC: conexión, sentencia, iteración, cierre y excepciones.
- **Consultas**: `queryForObject` (una fila exacta), `query` + `RowMapper` (lista), `queryForList`/`queryForMap` (mapas).
- **Escrituras**: `update` (filas afectadas), `KeyHolder`, `batchUpdate`.
- **Callbacks**: `RowMapper`, `RowCallbackHandler`, `ResultSetExtractor`.
- **Excepciones**: `SQLException` → `DataAccessException`, no comprobada y neutra.

> [!key-idea]
> Tú escribes el SQL y el mapeo; todo lo que se repetía en cada DAO lo hace la plantilla.
@describe: Vista final: controlador, repositorio, JdbcTemplate, DataSource y H2 en una fila, con RowMapper y RowCallbackHandler debajo de la plantilla.
