---
title: Spring Data JPA
summary: Jede Query der Box war eine handgeschriebene EntityManager-Methode. Deklariere ein Interface, lass Spring Data es implementieren, schreib Queries allein über Methodennamen und verstehe, was Spring Boot darunter tut und was der Persistenzkontext ist.
minutes: 15
level: intermediate
recap:
  intent: "Mit Spring Data JPA deklarierst du ein Interface, das `JpaRepository<Entity, Id>` erweitert, und Spring erzeugt die Implementierung zur Laufzeit: CRUD, Paging, aus dem Methodennamen abgeleitete Queries und `@Query`-Queries. Darunter bildet JPA (Hibernate) Entities auf Tabellen ab und der `EntityManager` verfolgt sie innerhalb jeder Transaktion."
  pieces:
    - "`@Entity`, `@Id`, `@GeneratedValue`, `@Column`, `@OneToMany`/`@ManyToOne`"
    - "`Repository` → `CrudRepository`/`ListCrudRepository` → `PagingAndSortingRepository` → `JpaRepository`"
    - "Abgeleitete Queries: `findBy…`, `countBy…`, `existsBy…`, `deleteBy…`, `findTop3By…OrderBy…`, `IgnoreCase`, `Containing`, `Between`…"
    - "`@Query` (JPQL oder `nativeQuery = true`) + `@Param`; `@Modifying` für UPDATE/DELETE"
    - "`Pageable`, `PageRequest.of(page, size, Sort)`, `Page<T>`, `Sort`"
    - "`@DataJpaTest` und `TestEntityManager`, um die Persistenzschicht zu testen"
  remember:
    - "Das Repository ist ein generierter (JDK-)**Proxy**, dessen Arbeit `SimpleJpaRepository` erledigt"
    - "`findById` gibt `Optional<T>` zurück; `save` fügt ein, wenn neu, und macht sonst ein *Merge*"
    - "Die Methoden von `SimpleJpaRepository` sind bereits `@Transactional` (die lesenden mit `readOnly = true`)"
    - "Eine innerhalb einer Transaktion gelesene Entity ist **managed**: Ihre Änderungen werden beim Commit gespeichert (*Dirty Checking*), ohne `save` aufzurufen"
    - "Spring Boot konfiguriert `DataSource`, `EntityManagerFactory` und `JpaTransactionManager` automatisch und scannt Entities und Repositories ab dem Paket von `@SpringBootApplication`"
    - "`spring.jpa.hibernate.ddl-auto`: `none`, `validate`, `update`, `create`, `create-drop` (Standard bei eingebetteten Datenbanken)"
  traps:
    - "Ein Methodenname, der zu keiner Property der Entity passt, lässt den **Start** scheitern (`PropertyReferenceException`)"
    - "`@Modifying` ist bei einer UPDATE/DELETE-`@Query` Pflicht und braucht eine Transaktion"
    - "`nativeQuery`-Queries nutzen Tabellen- und Spaltennamen; JPQL-Queries Entity- und Property-Namen"
    - "Außerhalb von `@SpringBootApplication` (anderes Wurzelpaket) brauchst du `@EnableJpaRepositories` und `@EntityScan`"
    - "`Page` führt eine zusätzliche `count`-Query aus; brauchst du die Gesamtzahl nicht, nimm `Slice` oder `List`"
  related:
    - jdbc-template
    - transactions
    - boot-test
quiz:
  - q: "Du deklarierst `interface AthleteRepository extends JpaRepository<Athlete, Long>`, ohne es zu implementieren. Was injiziert Spring?"
    options:
      - Nichts; es scheitert, weil es keine Implementierung gibt
      - Einen zur Laufzeit generierten Proxy, der an SimpleJpaRepository delegiert
      - Eine zur Compile-Zeit von einem Plugin generierte Klasse
      - Einen EntityManager
    answer: 1
    explain: Spring Data erzeugt beim Start einen Proxy des Interfaces. Geerbte Methoden übernimmt SimpleJpaRepository, und abgeleitete oder @Query-Methoden werden in Queries übersetzt.
  - q: Welche Query erzeugt `List<Athlete> findByDivisionOrderByNameAsc(String division)`?
    options:
      - "select a from Athlete a where a.division = ?1 order by a.name asc"
      - "select a from Athlete a order by a.division, a.name"
      - "select a from Athlete a where a.name = ?1"
      - Keine; dafür braucht es @Query
    answer: 0
    explain: Spring Data liest den Methodennamen. findBy markiert den Beginn der Kriterien, Division ist die Property und OrderByNameAsc die Sortierung. Der Name muss zu echten Properties passen, sonst scheitert der Start.
  - q: Du hast @Query("update Athlete a set a.division = :to where a.division = :from"). Was fehlt, damit es funktioniert?
    options:
      - Nichts
      - nativeQuery = true
      - "@Modifying, und die Ausführung innerhalb einer Transaktion"
      - "@Lock"
    answer: 2
    explain: Ohne @Modifying behandelt Spring Data die Query als Select und scheitert. Außerdem braucht ein Schreibvorgang eine aktive Transaktion, zum Beispiel einen @Transactional-Service.
  - q: In einer @Transactional-Methode liest du einen Athleten mit findById und rufst setName("Leonardo") auf, ohne save aufzurufen. Was passiert am Ende?
    options:
      - Nichts; ohne save wird nichts gespeichert
      - Es wird gespeichert; die Entity wird vom Persistenzkontext verwaltet und Hibernate erkennt die Änderung beim Flush vor dem Commit
      - Es wird eine Exception geworfen, weil eine Entity ohne Speichern verändert wurde
      - Es wird nur gespeichert, wenn die Entity @Version hat
    answer: 1
    explain: Innerhalb einer Transaktion sind geladene Entities managed. Beim Flush (vor dem Commit) vergleicht Hibernate ihren Zustand mit dem ursprünglichen und setzt die nötigen UPDATEs ab. Das ist Dirty Checking.
  - q: Was liefert findByDivision("RX", PageRequest.of(0, 1)), wenn es 2 RX-Athleten gibt?
    options:
      - Eine Liste mit beiden
      - Eine leere Page, weil Seiten bei 1 beginnen
      - Ein Optional
      - Eine Page mit 1 Element, getTotalElements() = 2 und getTotalPages() = 2
    answer: 3
    explain: Seiten beginnen bei 0. Eine Page enthält den Inhalt der Seite und die Gesamtzahlen, für die Spring Data eine zusätzliche count-Query ausführt.
  - q: Was macht @DataJpaTest?
    options:
      - Startet die gesamte Anwendung mit dem Webserver
      - Startet nur die JPA-Schicht (Entities, Repositories, eingebettete Datenbank) und rollt am Ende jedes Tests zurück
      - Erzeugt Mocks für alle Repositories
      - Validiert nur Entities ohne Datenbank
    answer: 1
    explain: Es ist ein Test-Slice. Er lädt, was JPA braucht, nutzt eine eingebettete Datenbank, falls eine im Classpath ist, und macht jeden Test transaktional mit Rollback. Services und Controller werden nicht geladen (falls du sie brauchst, @Import).
---
## @step:problem — Eine Methode pro Query
`JpaAthleteDao` nutzt den `EntityManager` von JPA, um mit der Datenbank zu sprechen: `find` für die Suche per id, `createQuery` mit JPQL zum Filtern, `persist` zum Speichern…

Das funktioniert, aber jede Entity braucht **ein eigenes DAO** mit denselben, neu geschriebenen Methoden (suchen, zählen, löschen, paginieren…), und jede neue Query ist eine weitere Methode mit ihrem JPQL, ihren Parametern und ihrem `getResultList()`.

> [!problem]
> 80 % dieser Methoden sind für jede Entity gleich. Und die übrigen 20 % folgen einem so klaren Muster ("finde nach X, sortiert nach Y"), dass sie sich fast von selbst schreiben könnten.
@describe: AthleteService ruft findByDivision() auf JpaAthleteDao auf, rot hervorgehoben, das createQuery() an den mit der Datenbank verbundenen EntityManager schickt.

## @step:entity — Die Entity: eine Klasse, eine Tabelle
JPA bildet Klassen mit Annotationen auf Tabellen ab:

- **`@Entity`**: Die Klasse ist eine persistente Entity (Tabelle `athlete`).
- **`@Id`** + **`@GeneratedValue`**: der Primärschlüssel, von der Datenbank generiert (`IDENTITY`).
- **`@Column`**: Details der Spalte (`nullable`, `unique`, `length`).
- **`@OneToMany(mappedBy = "athlete")`** / **`@ManyToOne`**: Beziehungen. Die `@ManyToOne`-Seite (`WodResult.athlete`) hält den Fremdschlüssel.
- Ein **Konstruktor ohne Argumente** (er darf `protected` sein): JPA braucht ihn, um Instanzen zu erzeugen.

> [!spring]
> Mit `spring.jpa.hibernate.ddl-auto=create-drop` (was Spring Boot bei einer eingebetteten Datenbank standardmäßig nutzt) erzeugt Hibernate die Tabellen beim Start aus den Entities.
@describe: Die Entity Athlete, bernsteinfarben hervorgehoben, neben dem EntityManager, der die Tabelle athlete in der Datenbank anlegt.

## @step:repository — Ein Interface, und Spring Data macht den Rest
`AthleteRepository` ist nur ein **Interface**, das `JpaRepository<Athlete, Long>` erweitert (Typ der Entity und Typ der id). Du implementierst es nicht.

Beim Start erzeugt Spring Data einen **Proxy** dieses Interfaces. Geerbte Aufrufe (`save`, `findById`, `findAll`, `count`, `deleteById`, `existsById`…) übernimmt **`SimpleJpaRepository`**, das den `EntityManager` für dich nutzt.

Die Hierarchie:

- `Repository`: ein Marker, ohne Methoden.
- `CrudRepository` / `ListCrudRepository`: CRUD (`Iterable` oder `List`).
- `PagingAndSortingRepository`: `findAll(Pageable)` und `findAll(Sort)`.
- `JpaRepository`: alles davon plus `flush`, `saveAndFlush`, Batch-Löschungen…

> [!exam]
> `findById` gibt `Optional<T>` zurück. `save` funktioniert zum Einfügen und zum Aktualisieren (ist die Entity nicht neu, macht es ein *Merge*). Die Methoden von `SimpleJpaRepository` tragen bereits `@Transactional`.
@describe: Der Proxy von AthleteRepository und SimpleJpaRepository, hervorgehoben: Der Proxy reicht save() und count() weiter.

## @step:derived — Aus dem Namen abgeleitete Queries
Deklariere eine Methode, deren Name den Regeln folgt, und Spring Data **erzeugt die Query**:

- `findByName(String)` → `where a.name = ?`
- `findByDivisionOrderByNameAsc(String)` → `where a.division = ? order by a.name asc`
- `countByDivision`, `existsByNameIgnoreCase`, `deleteBy…`
- `findByNameContainingIgnoreCase` → `like %…%` ohne Beachtung der Groß-/Kleinschreibung
- `findTop3ByWodOrderBySecondsAsc` → die 3 besten Zeiten

Weitere Schlüsselwörter: `And`, `Or`, `Between`, `LessThan`, `GreaterThanEqual`, `IsNull`, `In`, `StartingWith`, `Not`, `First`/`Top`…

> [!exam]
> Der Name wird **beim Start** validiert. Schreibst du `findByDivison` (Tippfehler), startet die Anwendung nicht: `PropertyReferenceException`, "No property 'divison' found".
@describe: AthleteService schickt findByName("Ana") an den Proxy, hervorgehoben, und SimpleJpaRepository übersetzt den Namen für den EntityManager in JPQL.

## @step:query — @Query: wenn der Name nicht reicht
Für komplexere Queries gibt es **`@Query`**:

- **JPQL** (Standard): geschrieben mit **Entities und Properties**, nicht mit Tabellen: `select a from Athlete a where size(a.results) >= :min`.
- **Natives SQL**: `nativeQuery = true`, mit **Tabellen- und Spaltennamen**.
- Parameter per Name (`:min` + `@Param("min")`) oder per Position (`?1`).
- **`@Modifying`** für `UPDATE`/`DELETE`; liefert die betroffenen Zeilen und **braucht eine Transaktion**.

> [!warning]
> Ein Massen-`UPDATE` mit `@Modifying` geht direkt an die Datenbank und **aktualisiert** bereits im Persistenzkontext geladene Entities **nicht**. Um sie aufzufrischen: `@Modifying(clearAutomatically = true)`.
@describe: Proxy und EntityManager, hervorgehoben: Die @Query-Query erreicht den EntityManager genau so, wie sie geschrieben ist.

## @step:paging — Paging und Sortierung
Füge einen **`Pageable`**-Parameter hinzu und gib eine **`Page<T>`** zurück:

- `PageRequest.of(0, 1, Sort.by("name").descending())`: Seite 0 (**Seiten beginnen bei 0**), Größe 1, nach Name absteigend.
- `Page` bringt den Inhalt und die Gesamtzahlen (`getTotalElements()`, `getTotalPages()`), für die Spring Data eine zusätzliche `count`-Query ausführt.
- Brauchst du die Gesamtzahl nicht, gib `Slice<T>` oder `List<T>` zurück.
- `findAll(Sort.by("name"))` sortiert ohne Paging.
@describe: AthleteService schickt PageRequest.of(0, 1) an den Proxy von AthleteRepository, hervorgehoben.

## @step:dirty-checking — Der Persistenzkontext
`AthleteService.rename()` ist `@Transactional`: Es liest den Athleten, ändert den Namen… und **ruft `save` nicht auf**. Trotzdem wird die Änderung gespeichert. Warum?

Innerhalb einer Transaktion führt der `EntityManager` einen **Persistenzkontext** (persistence context): Die Entities, die er lädt, werden **managed**. Vor dem Commit macht er einen *Flush*: Er vergleicht jede verwaltete Entity mit ihrem ursprünglichen Zustand und setzt die nötigen `UPDATE`s ab. Das ist ***Dirty Checking***.

Der Test prüft es mit `TestEntityManager`: `flush()`, um die Änderungen zu senden, und `clear()`, um den Cache zu vergessen und wirklich aus der Datenbank zu lesen.

> [!exam]
> Außerhalb einer Transaktion (oder nach `clear()`) sind Entities **detached** und ihre Änderungen werden nicht von selbst gespeichert: Du musst `save` (Merge) aufrufen.
@describe: AthleteService, EntityManager und Entity, hervorgehoben: setName() ändert die verwaltete Entity und das UPDATE geht beim Commit an die Datenbank.

## @step:boot — Was Spring Boot für dich tut
Mit `spring-boot-starter-data-jpa` und einem Treiber im Classpath macht Spring Boot Folgendes:

- Es erzeugt die **`DataSource`** (hier eine In-Memory-H2).
- Es erzeugt die **`EntityManagerFactory`** mit Hibernate und den **`JpaTransactionManager`**.
- Es scannt **Entities** und **Repositories** ab dem Paket der `@SpringBootApplication`-Klasse (entspricht `@EntityScan` und `@EnableJpaRepositories`).
- Es wendet Properties wie `spring.jpa.hibernate.ddl-auto`, `spring.jpa.show-sql` oder `spring.jpa.open-in-view` an.

Für Tests startet **`@DataJpaTest`** nur diese Schicht, mit einer eingebetteten Datenbank und einem **Rollback** am Ende jedes Tests. Der erste Test prüft außerdem, dass das Repository ein Proxy ist und seine Zielklasse `SimpleJpaRepository`.

> [!exam]
> Liegen deine Repositories oder Entities **außerhalb** des Pakets der Hauptklasse, füge `@EnableJpaRepositories(basePackages = …)` und `@EntityScan(…)` hinzu.
@describe: Der Kontext, der Repository-Proxy und der EntityManager, hervorgehoben: Bauteile, die Spring Boot automatisch konfiguriert.

## @step:recap — Zusammenfassung
- **`@Entity`** bildet Klassen auf Tabellen ab; JPA braucht `@Id` und einen Konstruktor ohne Argumente.
- **`JpaRepository<T, ID>`**: ein Interface, und Spring erzeugt den Proxy (`SimpleJpaRepository`).
- **Abgeleitete Queries** über den Namen, beim Start validiert; **`@Query`** für JPQL oder natives SQL; **`@Modifying`** für Schreibvorgänge.
- **`Pageable`/`Page`/`Sort`** zum Paginieren und Sortieren.
- **Dirty Checking**: Verwaltete Entities speichern sich beim Commit selbst.
- **Boot** konfiguriert alles automatisch; **`@DataJpaTest`** testet die Schicht.

> [!key-idea]
> Schreib nur, was für deine Domäne spezifisch ist: das Interface und seine Methodennamen. Der Rest ist schon geschrieben.
@describe: Endansicht: Controller, Service und Repository-Proxy oben; SimpleJpaRepository, die Entity und der EntityManager darunter, verbunden mit der Datenbank.
