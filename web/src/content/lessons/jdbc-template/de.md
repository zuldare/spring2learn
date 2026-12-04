---
title: JdbcTemplate
summary: Den Namen eines Athleten mit reinem JDBC zu lesen kostete fünfzehn Zeilen Infrastruktur-Code. JdbcTemplate übernimmt diese Arbeit und lässt dir nur das SQL und das Mapping. Lerne die Query-Methoden, die drei Arten von Callbacks und wie Exceptions übersetzt werden.
minutes: 14
level: intermediate
recap:
  intent: "`JdbcTemplate` wendet das Template-Method-Pattern auf JDBC an: Es öffnet und schließt die Verbindung, bereitet das Statement vor, iteriert über das Ergebnis und übersetzt Exceptions. Du lieferst nur das SQL, die Parameter und bei Bedarf einen Callback, der Zeilen in Objekte umwandelt."
  pieces:
    - "`JdbcTemplate(DataSource)`: thread-safe, wird einmal erzeugt und geteilt (Spring Boot konfiguriert es automatisch)"
    - "`queryForObject(sql, Class, args…)` / `queryForObject(sql, RowMapper, args…)`: genau eine Zeile"
    - "`query(sql, RowMapper, args…)` → `List<T>`; `queryForList(sql)` → `List<Map<String, Object>>`; `queryForMap(sql)` → `Map`"
    - "`update(sql, args…)` → betroffene Zeilen (INSERT, UPDATE, DELETE); `batchUpdate(…)`; `KeyHolder` für generierte Schlüssel"
    - "Callbacks: `RowMapper<T>` (Zeile → Objekt), `RowCallbackHandler` (Zeile → nichts), `ResultSetExtractor<T>` (gesamtes Ergebnis → ein Objekt)"
    - "`NamedParameterJdbcTemplate`: `:name`-Parameter und Listen in `IN (:list)`"
  remember:
    - "`JdbcTemplate` kümmert sich um Verbindung, Statement, `ResultSet`, das Schließen der Ressourcen und Exceptions; du schreibst kein `try/finally`"
    - "Parameter werden als `?` geschrieben und als Varargs übergeben: Das schützt vor SQL-Injection"
    - "`RowMapper` und `RowCallbackHandler`: Spring iteriert und ruft dich pro Zeile auf. `ResultSetExtractor`: **du** iterierst mit `rs.next()`"
    - "`SQLException`s (checked, herstellerspezifisch) werden in die `DataAccessException`-Hierarchie übersetzt (unchecked, herstellerneutral)"
    - "Beispiele aus der Hierarchie: `DuplicateKeyException`, `BadSqlGrammarException`, `EmptyResultDataAccessException`, `DataIntegrityViolationException`"
    - "`JdbcClient` (Spring 6.1+) ist eine Fluent API auf Basis derselben Templates"
  traps:
    - "`queryForObject` wirft bei 0 Zeilen `EmptyResultDataAccessException`, bei mehr als 1 `IncorrectResultSizeDataAccessException`. Es gibt für \"nicht gefunden\" nie `null` zurück"
    - "`queryForList(sql, String.class)` ist für eine einzelne Spalte; für mehrere Spalten nimmst du einen `RowMapper` oder `queryForList(sql)` (Maps)"
    - "`update()` gibt einen `int` zurück (betroffene Zeilen), nicht den generierten Schlüssel; dafür brauchst du einen `KeyHolder`"
    - "`DataAccessException` ist **unchecked**: Du bist nicht gezwungen, sie zu fangen"
  related:
    - transactions
    - spring-data-jpa
    - boot-test
quiz:
  - q: "Was passiert bei jdbc.queryForObject(\"SELECT name FROM athlete WHERE id = ?\", String.class, 99), wenn es keinen Athleten mit der id 99 gibt?"
    options:
      - Es gibt null zurück
      - Es gibt einen leeren String zurück
      - Es wirft EmptyResultDataAccessException
      - Es wirft SQLException
    answer: 2
    explain: queryForObject verlangt genau eine Zeile. Bei null Zeilen wirft es EmptyResultDataAccessException, bei mehr als einer IncorrectResultSizeDataAccessException (ihre Superklasse). Für "existiert vielleicht nicht" fängst du die Exception oder nutzt query(...) und prüfst, ob die Liste leer ist.
  - q: Du musst alle Zeilen durchgehen, um eine einzige Map mit der Bestzeit jedes Athleten aufzubauen. Welcher Callback passt am besten?
    options:
      - RowMapper
      - ResultSetExtractor
      - RowCallbackHandler
      - PreparedStatementSetter
    answer: 1
    explain: ResultSetExtractor erhält das gesamte ResultSet, du iterierst mit rs.next() und gibst ein einziges Objekt zurück. RowMapper wandelt jede Zeile in ein Objekt um (das Ergebnis ist eine Liste); RowCallbackHandler verarbeitet jede Zeile, ohne etwas zurückzugeben.
  - q: Was gibt jdbc.update("UPDATE athlete SET division = ? WHERE division = ?", "RX", "SCALED") zurück?
    options:
      - Die Anzahl der geänderten Zeilen
      - Die Liste der geänderten ids
      - true, wenn sich irgendeine Zeile geändert hat
      - Nichts (void)
    answer: 0
    explain: update() gibt einen int mit den betroffenen Zeilen zurück. Es funktioniert für INSERT, UPDATE und DELETE. Um einen automatisch generierten Schlüssel zu bekommen, nutzt du die Variante mit einem KeyHolder.
  - q: Du fügst einen Athleten ein, dessen Name schon existiert, und die Spalte ist UNIQUE. Welche Exception siehst du mit JdbcTemplate?
    options:
      - java.sql.SQLIntegrityConstraintViolationException, checked
      - DuplicateKeyException, eine unchecked DataAccessException
      - Keine, JdbcTemplate ignoriert den Fehler
      - IllegalStateException
    answer: 1
    explain: JdbcTemplate übersetzt SQLExceptions über einen SQLExceptionTranslator (anhand der Fehlercodes des Herstellers) in die DataAccessException-Hierarchie. So hängt dein Code nicht von der Datenbank ab und muss keine checked Exceptions fangen.
  - q: Was ist der Unterschied zwischen RowMapper und RowCallbackHandler?
    options:
      - Keiner
      - RowCallbackHandler funktioniert nur mit einer Zeile
      - RowMapper verlangt, dass du rs.next() aufrufst
      - RowMapper gibt ein Objekt pro Zeile zurück (und query liefert eine Liste); RowCallbackHandler verarbeitet jede Zeile und gibt nichts zurück
    answer: 3
    explain: In beiden Fällen iteriert Spring. RowMapper.mapRow(rs, rowNum) gibt T zurück; RowCallbackHandler.processRow(rs) ist void und eignet sich zum Beispiel, um direkt in eine Datei zu schreiben, ohne alles in den Speicher zu laden.
  - q: Welche Aussage über JdbcTemplate ist richtig?
    options:
      - Du musst für jede Query ein neues erzeugen, weil es Verbindungszustand hält
      - Es ist thread-safe und wird normalerweise einmal erzeugt, mit injizierter DataSource
      - Es funktioniert nur mit H2
      - Es zwingt dich, in jeder Methode SQLException zu fangen
    answer: 1
    explain: JdbcTemplate hält keinen Zustand pro Query; es holt sich bei jeder Operation eine Verbindung von der DataSource und gibt sie wieder frei. Deshalb wird es als Singleton-Bean registriert (Spring Boot erledigt das für dich) und geteilt.
---
## @step:problem — Fünfzehn Zeilen, um einen Namen zu lesen
`RawJdbcAthleteDao` liest den Namen eines Athleten mit reinem JDBC. Die Query ist eine Zeile; der Rest ist **Infrastruktur-Code**:

1. Eine Verbindung von der `DataSource` holen.
2. Das Statement vorbereiten und den Parameter **binden**.
3. Ausführen und über das `ResultSet` **iterieren**.
4. Alles schließen, auch wenn etwas schiefgeht.
5. Die `SQLException` fangen, die **checked** und obendrein herstellerspezifisch ist.

> [!problem]
> Jedes DAO wiederholt die Schritte 1, 2, 4 und 5. Von Query zu Query ändern sich nur das SQL, die Parameter und wie aus einer Zeile ein Objekt wird.
@describe: Der Controller ruft findName() auf RawJdbcAthleteDao auf, rot hervorgehoben, das getConnection() von der DataSource anfordert; die DataSource ist mit der H2-Datenbank verbunden.

## @step:template — JdbcTemplate: Du schreibst das SQL
`JdbcTemplate` ist das **Template-Method**-Pattern angewandt auf JDBC: Der feste Algorithmus (Verbindung, Statement, Ausführung, Schließen, Exceptions) ist seine Aufgabe; der variable Teil (SQL, Parameter, Mapping) ist deine.

- **Spring Boot** erzeugt die `DataSource` (hier eine In-Memory-H2, initialisiert mit `schema.sql` und `data.sql`) und ein injizierbares `JdbcTemplate`.
- `queryForObject(sql, Integer.class)` liefert **einen Wert** aus einer Zeile: das `COUNT(*)`.
- Parameter werden als `?` geschrieben und am Ende als *Varargs* übergeben. Verkette nie Werte im SQL.

> [!key-idea]
> `JdbcTemplate` ist thread-safe: Es wird einmal erzeugt (es ist eine Singleton-Bean) und von allen Repositories geteilt.
@describe: JdbcTemplate erscheint, hervorgehoben zwischen AthleteRepository und der DataSource. Das Repository schickt ihm queryForObject() und das Template fordert die Verbindung an.

## @step:row-mapper — RowMapper: von der Zeile zum Objekt
Für ganze Zeilen übergibst du einen **`RowMapper<T>`**: eine Funktion `(rs, rowNum) -> T`, die **die aktuelle Zeile** in ein Objekt umwandelt. Spring iteriert über das Ergebnis und ruft dich einmal pro Zeile auf.

- `query(sql, ATHLETE, "RX")` liefert eine `List<Athlete>`.
- `queryForObject(sql, ATHLETE, id)` liefert einen einzelnen `Athlete`.
- Ohne Mapper liefert `queryForList(sql)` eine `List<Map<String, Object>>` (Spalte → Wert) und `queryForMap(sql)` eine einzelne Map.

> [!warning]
> Die von der Datenbank gelieferten Spaltennamen können großgeschrieben sein (H2 macht das: `NAME`). In einem `RowMapper` nutzt du `rs.getString("name")`, das Groß- und Kleinschreibung ignoriert.
@describe: RowMapper erscheint, hervorgehoben unter JdbcTemplate, das ihm für jede Zeile mapRow(rs, n) schickt.

## @step:single-row — Falle: queryForObject will genau eine Zeile
`queryForObject` verspricht **genau eine Zeile**:

- **0 Zeilen** → `EmptyResultDataAccessException`.
- **2 oder mehr** → `IncorrectResultSizeDataAccessException`.

Für "nicht gefunden" gibt es kein `null` zurück. Deshalb fängt `divisionOf()` die Exception und gibt `Optional.empty()` zurück, und `findById()` nutzt `query(...)` und nimmt das erste Element der Liste.

> [!exam]
> Eine sehr häufige Frage. Merk dir auch, dass `EmptyResultDataAccessException` eine Unterklasse von `IncorrectResultSizeDataAccessException` ist, und beide von `DataAccessException`.
@describe: Das Repository schickt JdbcTemplate, hervorgehoben, eine Query mit 0 oder 2 Zeilen: queryForObject wirft in beiden Fällen.

## @step:update — update(): einfügen, ändern, löschen
Zum Schreiben nutzt du **`update`**, das zurückgibt, **wie viele Zeilen** es betroffen hat:

- `update("UPDATE athlete SET division = ? WHERE division = ?", "RX", "SCALED")` → `2`.
- Um die **automatisch generierte id** eines `INSERT` zu bekommen, übergibst du einen `PreparedStatementCreator` mit `RETURN_GENERATED_KEYS` und einen **`KeyHolder`**.
- Für viele Zeilen auf einmal schickt `batchUpdate(sql, listOfArgs)` sie im Batch.

> [!spring]
> `@JdbcTest` startet nur, was JDBC braucht (eingebettete DataSource, `JdbcTemplate`, SQL-Skripte), und macht am Ende jedes Tests ein **Rollback**, damit der eingefügte Athlet den nächsten Test nicht verfälscht.
@describe: Ein POST athlete erreicht den Controller; das Repository schickt update() an JdbcTemplate und die INSERT-Zeile erreicht die Datenbank. Repository und H2 sind hervorgehoben.

## @step:callbacks — Drei Callbacks, drei Einsatzzwecke
Neben `RowMapper` akzeptiert `JdbcTemplate` zwei weitere Callbacks:

| Callback | Wer iteriert | Rückgabe | Wofür |
|---|---|---|---|
| `RowMapper<T>` | Spring | ein `T` pro Zeile → `List<T>` | Zeilen in Objekte umwandeln |
| `RowCallbackHandler` | Spring | nichts (`void`) | Zeile für Zeile verarbeiten: CSV schreiben, zählen… |
| `ResultSetExtractor<T>` | **du** (`rs.next()`) | ein einzelnes `T` | das gesamte Ergebnis zu einem Objekt zusammenfassen (Map, Baum) |

`bestTimes()` nutzt einen Extractor, um die Bestzeit jedes Athleten in einer `Map` zu sammeln, und `exportCsv()` einen Callback-Handler, der jede Zeile schreibt.
@describe: ResultSetExtractor und RowCallbackHandler, hervorgehoben, erhalten extractData(rs) und processRow(rs) von JdbcTemplate.

## @step:exceptions — Übersetzung von Exceptions
Wenn die Datenbank sich beschwert, fängt `JdbcTemplate` die `SQLException` und **übersetzt** sie mit einem `SQLExceptionTranslator` anhand der Fehlercodes des Herstellers:

- Doppelter Name (`UNIQUE`) → `DuplicateKeyException`.
- Fehlerhaftes SQL → `BadSqlGrammarException`.
- Andere Verletzungen → `DataIntegrityViolationException` und so weiter.

Alle erweitern **`DataAccessException`**, die **unchecked** und **herstellerunabhängig** ist. Dein Code ist nicht an H2, PostgreSQL oder Oracle gebunden und muss kein `catch` schreiben. Es ist dieselbe Hierarchie, die JPA und Spring Data nutzen (dank `@Repository`).
@describe: SQLExceptionTranslator, rot hervorgehoben, erhält eine SQLException von JdbcTemplate und macht daraus eine DataAccessException.

## @step:named — Benannte Parameter
Bei vielen `?` vertut man sich leicht in der Reihenfolge. **`NamedParameterJdbcTemplate`** nutzt `:name` und eine `SqlParameterSource` oder eine `Map`:

- `WHERE name IN (:names)` mit einer Liste wird automatisch zu `(?, ?, …)` expandiert.
- Spring Boot konfiguriert es ebenfalls automatisch.

> [!spring]
> Seit Spring 6.1 gibt es **`JdbcClient`**, eine Fluent API auf Basis derselben Templates: `jdbcClient.sql("SELECT … WHERE id = :id").param("id", 1).query(Athlete.class).optional()`. Für die Prüfung bleibt `JdbcTemplate` das Wichtigste.
@describe: NamedParameterJdbcTemplate, hervorgehoben an der Stelle des Templates, erhält :names vom Repository.

## @step:recap — Zusammenfassung
- **`JdbcTemplate`** = Template Method über JDBC: Verbindung, Statement, Iteration, Schließen und Exceptions.
- **Queries**: `queryForObject` (genau eine Zeile), `query` + `RowMapper` (Liste), `queryForList`/`queryForMap` (Maps).
- **Schreiben**: `update` (betroffene Zeilen), `KeyHolder`, `batchUpdate`.
- **Callbacks**: `RowMapper`, `RowCallbackHandler`, `ResultSetExtractor`.
- **Exceptions**: `SQLException` → `DataAccessException`, unchecked und neutral.

> [!key-idea]
> Du schreibst das SQL und das Mapping; alles, was jedes DAO früher wiederholt hat, erledigt das Template.
@describe: Endansicht: Controller, Repository, JdbcTemplate, DataSource und H2 in einer Reihe, mit RowMapper und RowCallbackHandler unter dem Template.
