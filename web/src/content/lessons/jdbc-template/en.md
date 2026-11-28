---
title: JdbcTemplate
summary: Reading an athlete's name with plain JDBC took fifteen lines of plumbing. JdbcTemplate keeps the plumbing and leaves you the SQL and the mapping. Learn its query methods, the three kinds of callback and how it translates exceptions.
minutes: 14
level: intermediate
recap:
  intent: "`JdbcTemplate` applies the Template Method pattern to JDBC: it opens and closes the connection, prepares the statement, iterates the result and translates exceptions. You only provide the SQL, the parameters and, when needed, a callback that turns rows into objects."
  pieces:
    - "`JdbcTemplate(DataSource)`: thread-safe, created once and shared (Spring Boot auto-configures it)"
    - "`queryForObject(sql, Class, args…)` / `queryForObject(sql, RowMapper, args…)`: exactly one row"
    - "`query(sql, RowMapper, args…)` → `List<T>`; `queryForList(sql)` → `List<Map<String, Object>>`; `queryForMap(sql)` → `Map`"
    - "`update(sql, args…)` → affected rows (INSERT, UPDATE, DELETE); `batchUpdate(…)`; `KeyHolder` for generated keys"
    - "Callbacks: `RowMapper<T>` (row → object), `RowCallbackHandler` (row → nothing), `ResultSetExtractor<T>` (whole result → one object)"
    - "`NamedParameterJdbcTemplate`: `:name` parameters and lists in `IN (:list)`"
  remember:
    - "`JdbcTemplate` handles the connection, statement, `ResultSet`, resource closing and exceptions; you don't write `try/finally`"
    - "Parameters go as `?` and are passed as varargs: it protects against SQL injection"
    - "`RowMapper` and `RowCallbackHandler`: Spring iterates and calls you per row. `ResultSetExtractor`: **you** iterate with `rs.next()`"
    - "`SQLException`s (checked, vendor-specific) are translated into the `DataAccessException` hierarchy (unchecked, vendor-neutral)"
    - "Examples from the hierarchy: `DuplicateKeyException`, `BadSqlGrammarException`, `EmptyResultDataAccessException`, `DataIntegrityViolationException`"
    - "`JdbcClient` (Spring 6.1+) is a fluent API on top of the same templates"
  traps:
    - "`queryForObject` with 0 rows throws `EmptyResultDataAccessException`; with more than 1, `IncorrectResultSizeDataAccessException`. It never returns `null` for \"not found\""
    - "`queryForList(sql, String.class)` is for a single column; for several columns use a `RowMapper` or `queryForList(sql)` (maps)"
    - "`update()` returns an `int` (affected rows), not the generated key; for the key you need a `KeyHolder`"
    - "`DataAccessException` is **unchecked**: you aren't forced to catch it"
  related:
    - transactions
    - spring-data-jpa
    - boot-test
quiz:
  - q: "What happens with jdbc.queryForObject(\"SELECT name FROM athlete WHERE id = ?\", String.class, 99) if there's no athlete with id 99?"
    options:
      - It returns null
      - It returns an empty string
      - It throws EmptyResultDataAccessException
      - It throws SQLException
    answer: 2
    explain: queryForObject requires exactly one row. With zero it throws EmptyResultDataAccessException and with more than one, IncorrectResultSizeDataAccessException (its superclass). For "may not exist", catch the exception or use query(...) and check whether the list is empty.
  - q: You need to go through all rows to build a single Map with each athlete's best time. Which callback fits best?
    options:
      - RowMapper
      - ResultSetExtractor
      - RowCallbackHandler
      - PreparedStatementSetter
    answer: 1
    explain: ResultSetExtractor receives the whole ResultSet, you iterate with rs.next() and return a single object. RowMapper turns each row into an object (and the result is a list); RowCallbackHandler processes each row without returning anything.
  - q: What does jdbc.update("UPDATE athlete SET division = ? WHERE division = ?", "RX", "SCALED") return?
    options:
      - The number of rows changed
      - The list of changed ids
      - true if any row changed
      - Nothing (void)
    answer: 0
    explain: update() returns an int with the affected rows. It works for INSERT, UPDATE and DELETE. To get an auto-generated key you use the variant with a KeyHolder.
  - q: You insert an athlete whose name already exists and the column is UNIQUE. What exception do you see when using JdbcTemplate?
    options:
      - java.sql.SQLIntegrityConstraintViolationException, checked
      - DuplicateKeyException, an unchecked DataAccessException
      - None, JdbcTemplate ignores the error
      - IllegalStateException
    answer: 1
    explain: JdbcTemplate translates SQLExceptions into the DataAccessException hierarchy through an SQLExceptionTranslator (using the vendor's error codes). That way your code doesn't depend on the database and isn't forced to catch checked exceptions.
  - q: What's the difference between RowMapper and RowCallbackHandler?
    options:
      - None
      - RowCallbackHandler only works with one row
      - RowMapper requires you to call rs.next()
      - RowMapper returns one object per row (and query returns a list); RowCallbackHandler processes each row and returns nothing
    answer: 3
    explain: In both cases Spring iterates. RowMapper.mapRow(rs, rowNum) returns T; RowCallbackHandler.processRow(rs) is void and is useful, for instance, to write straight to a file without loading everything into memory.
  - q: Which statement about JdbcTemplate is correct?
    options:
      - You must create a new one for each query, because it keeps connection state
      - It's thread-safe and is usually created once, injecting a DataSource
      - It only works with H2
      - It forces you to catch SQLException in every method
    answer: 1
    explain: JdbcTemplate keeps no per-query state; it asks the DataSource for a connection on each operation and releases it. That's why it's registered as a singleton bean (Spring Boot does it for you) and shared.
---
## @step:problem — Fifteen lines to read a name
`RawJdbcAthleteDao` reads an athlete's name with plain JDBC. The query is one line; the rest is **plumbing**:

1. Ask the `DataSource` for a connection.
2. Prepare the statement and **bind** the parameter.
3. Execute and **iterate** the `ResultSet`.
4. Close everything, also when something fails.
5. Catch the `SQLException`, which is **checked** and vendor-specific too.

> [!problem]
> Every DAO repeats steps 1, 2, 4 and 5. The only things that change from one query to another are the SQL, the parameters and how a row becomes an object.
@describe: The controller calls findName() on RawJdbcAthleteDao, highlighted in red, which asks the DataSource for getConnection(); the DataSource is connected to the H2 database.

## @step:template — JdbcTemplate: you write the SQL
`JdbcTemplate` is the **Template Method** pattern applied to JDBC: the fixed algorithm (connection, statement, execution, closing, exceptions) is its job; the variable part (SQL, parameters, mapping) is yours.

- **Spring Boot** creates the `DataSource` (here an in-memory H2 initialized with `schema.sql` and `data.sql`) and a ready-to-inject `JdbcTemplate`.
- `queryForObject(sql, Integer.class)` returns **one value** from one row: the `COUNT(*)`.
- Parameters go as `?` and are passed at the end, as *varargs*. Never concatenate values into the SQL.

> [!key-idea]
> `JdbcTemplate` is thread-safe: it's created once (it's a singleton bean) and shared by every repository.
@describe: JdbcTemplate appears, highlighted between AthleteRepository and the DataSource. The repository sends it queryForObject() and the template asks for the connection.

## @step:row-mapper — RowMapper: from row to object
For whole rows, you give a **`RowMapper<T>`**: a `(rs, rowNum) -> T` function that turns **the current row** into an object. Spring iterates the result and calls you once per row.

- `query(sql, ATHLETE, "RX")` returns a `List<Athlete>`.
- `queryForObject(sql, ATHLETE, id)` returns a single `Athlete`.
- Without a mapper, `queryForList(sql)` returns a `List<Map<String, Object>>` (column → value) and `queryForMap(sql)`, a single map.

> [!warning]
> Column names returned by the database may come in upper case (H2 does: `NAME`). In a `RowMapper` you use `rs.getString("name")`, which is case-insensitive.
@describe: RowMapper appears, highlighted below JdbcTemplate, which sends it mapRow(rs, n) for each row.

## @step:single-row — Trap: queryForObject wants exactly one row
`queryForObject` promises **exactly one row**:

- **0 rows** → `EmptyResultDataAccessException`.
- **2 or more** → `IncorrectResultSizeDataAccessException`.

It doesn't return `null` for "not found". That's why `divisionOf()` catches the exception and returns `Optional.empty()`, and `findById()` uses `query(...)` and keeps the first element of the list.

> [!exam]
> A very common question. Also remember that `EmptyResultDataAccessException` is a subclass of `IncorrectResultSizeDataAccessException`, and both of `DataAccessException`.
@describe: The repository sends JdbcTemplate, highlighted, a query with 0 or 2 rows: queryForObject throws in both cases.

## @step:update — update(): insert, modify, delete
To write you use **`update`**, which returns **how many rows** it touched:

- `update("UPDATE athlete SET division = ? WHERE division = ?", "RX", "SCALED")` → `2`.
- To get an `INSERT`'s **auto-generated id**, you pass a `PreparedStatementCreator` with `RETURN_GENERATED_KEYS` and a **`KeyHolder`**.
- For many rows at once, `batchUpdate(sql, listOfArgs)` sends them in a batch.

> [!spring]
> `@JdbcTest` starts only what JDBC needs (embedded DataSource, `JdbcTemplate`, SQL scripts) and **rolls back** at the end of each test, so the inserted athlete doesn't pollute the next one.
@describe: A POST athlete reaches the controller; the repository sends update() to JdbcTemplate and the INSERT row reaches the database. The repository and H2 are highlighted.

## @step:callbacks — Three callbacks, three uses
Besides `RowMapper`, `JdbcTemplate` takes two other callbacks:

| Callback | Who iterates | Returns | For |
|---|---|---|---|
| `RowMapper<T>` | Spring | one `T` per row → `List<T>` | turning rows into objects |
| `RowCallbackHandler` | Spring | nothing (`void`) | processing row by row: writing a CSV, counting… |
| `ResultSetExtractor<T>` | **you** (`rs.next()`) | a single `T` | aggregating the whole result into one object (a map, a tree) |

`bestTimes()` uses an extractor to keep each athlete's best time in a `Map`, and `exportCsv()` a callback handler that writes each row.
@describe: ResultSetExtractor and RowCallbackHandler, highlighted, receive extractData(rs) and processRow(rs) from JdbcTemplate.

## @step:exceptions — Exception translation
When the database complains, `JdbcTemplate` catches the `SQLException` and **translates** it with an `SQLExceptionTranslator`, using the vendor's error codes:

- Repeated name (`UNIQUE`) → `DuplicateKeyException`.
- Malformed SQL → `BadSqlGrammarException`.
- Other violations → `DataIntegrityViolationException`, and so on.

All of them extend **`DataAccessException`**, which is **unchecked** and **vendor-independent**. Your code isn't tied to H2, PostgreSQL or Oracle, and it isn't forced to write `catch`. It's the same hierarchy JPA and Spring Data use (thanks to `@Repository`).
@describe: SQLExceptionTranslator, highlighted in red, receives an SQLException from JdbcTemplate and turns it into a DataAccessException.

## @step:named — Named parameters
With many `?` it's easy to get the order wrong. **`NamedParameterJdbcTemplate`** uses `:name` and an `SqlParameterSource` or a `Map`:

- `WHERE name IN (:names)` with a list expands to `(?, ?, …)` on its own.
- Spring Boot auto-configures it too.

> [!spring]
> Since Spring 6.1 there's **`JdbcClient`**, a fluent API on top of the same templates: `jdbcClient.sql("SELECT … WHERE id = :id").param("id", 1).query(Athlete.class).optional()`. For the exam, `JdbcTemplate` is still the essential one.
@describe: NamedParameterJdbcTemplate, highlighted in the template's place, receives :names from the repository.

## @step:recap — Recap
- **`JdbcTemplate`** = Template Method over JDBC: connection, statement, iteration, closing and exceptions.
- **Queries**: `queryForObject` (exactly one row), `query` + `RowMapper` (list), `queryForList`/`queryForMap` (maps).
- **Writes**: `update` (affected rows), `KeyHolder`, `batchUpdate`.
- **Callbacks**: `RowMapper`, `RowCallbackHandler`, `ResultSetExtractor`.
- **Exceptions**: `SQLException` → `DataAccessException`, unchecked and neutral.

> [!key-idea]
> You write the SQL and the mapping; everything every DAO used to repeat, the template does.
@describe: Final view: controller, repository, JdbcTemplate, DataSource and H2 in a row, with RowMapper and RowCallbackHandler below the template.
