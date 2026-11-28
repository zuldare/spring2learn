---
title: Spring Data JPA
summary: Every box query was a hand-written EntityManager method. Declare an interface, let Spring Data implement it, write queries just by naming methods, and understand what Spring Boot does underneath and what the persistence context is.
minutes: 15
level: intermediate
recap:
  intent: "With Spring Data JPA you declare an interface extending `JpaRepository<Entity, Id>` and Spring generates the implementation at runtime: CRUD, paging, queries derived from the method name and `@Query` queries. Underneath, JPA (Hibernate) maps entities to tables and the `EntityManager` tracks them within each transaction."
  pieces:
    - "`@Entity`, `@Id`, `@GeneratedValue`, `@Column`, `@OneToMany`/`@ManyToOne`"
    - "`Repository` → `CrudRepository`/`ListCrudRepository` → `PagingAndSortingRepository` → `JpaRepository`"
    - "Derived queries: `findBy…`, `countBy…`, `existsBy…`, `deleteBy…`, `findTop3By…OrderBy…`, `IgnoreCase`, `Containing`, `Between`…"
    - "`@Query` (JPQL or `nativeQuery = true`) + `@Param`; `@Modifying` for UPDATE/DELETE"
    - "`Pageable`, `PageRequest.of(page, size, Sort)`, `Page<T>`, `Sort`"
    - "`@DataJpaTest` and `TestEntityManager` to test the persistence layer"
  remember:
    - "The repository is a generated (JDK) **proxy** whose work is done by `SimpleJpaRepository`"
    - "`findById` returns `Optional<T>`; `save` inserts if new and *merges* otherwise"
    - "`SimpleJpaRepository`'s methods are already `@Transactional` (read ones, `readOnly = true`)"
    - "An entity read inside a transaction is **managed**: its changes are saved on commit (*dirty checking*), without calling `save`"
    - "Spring Boot auto-configures the `DataSource`, `EntityManagerFactory` and `JpaTransactionManager`, and scans entities and repositories from the `@SpringBootApplication` package"
    - "`spring.jpa.hibernate.ddl-auto`: `none`, `validate`, `update`, `create`, `create-drop` (default for embedded databases)"
  traps:
    - "A method name that doesn't match an entity property makes **startup** fail (`PropertyReferenceException`)"
    - "`@Modifying` is mandatory on an UPDATE/DELETE `@Query`, and it needs a transaction"
    - "`nativeQuery` queries use table and column names; JPQL ones, entity and property names"
    - "Outside `@SpringBootApplication` (another root package) you need `@EnableJpaRepositories` and `@EntityScan`"
    - "`Page` runs an extra `count` query; if you don't need the total, use `Slice` or `List`"
  related:
    - jdbc-template
    - transactions
    - boot-test
quiz:
  - q: "You declare `interface AthleteRepository extends JpaRepository<Athlete, Long>` without implementing it. What does Spring inject?"
    options:
      - Nothing; it fails because there's no implementation
      - A proxy generated at runtime that delegates to SimpleJpaRepository
      - A class generated at compile time by a plugin
      - An EntityManager
    answer: 1
    explain: Spring Data creates a proxy of the interface at startup. Inherited methods are handled by SimpleJpaRepository and derived or @Query methods are translated into queries.
  - q: What query does `List<Athlete> findByDivisionOrderByNameAsc(String division)` generate?
    options:
      - "select a from Athlete a where a.division = ?1 order by a.name asc"
      - "select a from Athlete a order by a.division, a.name"
      - "select a from Athlete a where a.name = ?1"
      - None; it needs @Query
    answer: 0
    explain: Spring Data reads the method name. findBy marks the start of the criteria, Division is the property and OrderByNameAsc the ordering. The name must match real properties; otherwise startup fails.
  - q: You have @Query("update Athlete a set a.division = :to where a.division = :from"). What's missing for it to work?
    options:
      - Nothing
      - nativeQuery = true
      - "@Modifying, and running it inside a transaction"
      - "@Lock"
    answer: 2
    explain: Without @Modifying, Spring Data treats the query as a select and fails. Also, a write needs an active transaction, for instance a @Transactional service.
  - q: In a @Transactional method you read an athlete with findById and call setName("Leonardo"), without calling save. What happens when it finishes?
    options:
      - Nothing; without save it isn't stored
      - It's stored; the entity is managed by the persistence context and Hibernate detects the change when flushing before the commit
      - It throws for modifying an entity without saving it
      - It's stored only if the entity has @Version
    answer: 1
    explain: Inside a transaction, loaded entities are managed. On flush (before commit), Hibernate compares their state with the original and issues the needed UPDATEs. That's dirty checking.
  - q: What does findByDivision("RX", PageRequest.of(0, 1)) return if there are 2 RX athletes?
    options:
      - A list with both
      - An empty Page, because pages start at 1
      - An Optional
      - A Page with 1 element, getTotalElements() = 2 and getTotalPages() = 2
    answer: 3
    explain: Pages start at 0. A Page includes the page content and the totals, for which Spring Data runs an extra count query.
  - q: What does @DataJpaTest do?
    options:
      - Starts the whole application with the web server
      - Starts only the JPA layer (entities, repositories, embedded database) and rolls back at the end of each test
      - Creates mocks for every repository
      - Only validates entities without a database
    answer: 1
    explain: It's a test slice. It loads what JPA needs, uses an embedded database if one is on the classpath and makes every test transactional with rollback. Services and controllers aren't loaded (if you need them, @Import).
---
## @step:problem — One method per query
`JpaAthleteDao` uses JPA's `EntityManager` to talk to the database: `find` to look up by id, `createQuery` with JPQL to filter, `persist` to save…

It works, but every entity needs **its own DAO** with the same methods (find, count, delete, page…) written again, and each new query is another method with its JPQL, its parameters and its `getResultList()`.

> [!problem]
> 80% of these methods are the same for every entity. And the other 20% follow such a clear pattern ("find by X ordered by Y") that they could almost write themselves.
@describe: AthleteService calls findByDivision() on JpaAthleteDao, highlighted in red, which sends createQuery() to the EntityManager connected to the database.

## @step:entity — The entity: one class, one table
JPA maps classes to tables with annotations:

- **`@Entity`**: the class is a persistent entity (table `athlete`).
- **`@Id`** + **`@GeneratedValue`**: the primary key, generated by the database (`IDENTITY`).
- **`@Column`**: column details (`nullable`, `unique`, `length`).
- **`@OneToMany(mappedBy = "athlete")`** / **`@ManyToOne`**: relationships. The `@ManyToOne` side (`WodResult.athlete`) holds the foreign key.
- A **no-arg constructor** (it can be `protected`): JPA needs it to create instances.

> [!spring]
> With `spring.jpa.hibernate.ddl-auto=create-drop` (what Spring Boot uses by default with an embedded database), Hibernate creates the tables from the entities at startup.
@describe: The Athlete entity, highlighted in amber, next to the EntityManager, which creates the athlete table in the database.

## @step:repository — An interface and Spring Data does the rest
`AthleteRepository` is just an **interface** extending `JpaRepository<Athlete, Long>` (entity type and id type). You don't implement it.

At startup, Spring Data creates a **proxy** of that interface. Inherited calls (`save`, `findById`, `findAll`, `count`, `deleteById`, `existsById`…) are handled by **`SimpleJpaRepository`**, which uses the `EntityManager` for you.

The hierarchy:

- `Repository`: a marker, no methods.
- `CrudRepository` / `ListCrudRepository`: CRUD (`Iterable` or `List`).
- `PagingAndSortingRepository`: `findAll(Pageable)` and `findAll(Sort)`.
- `JpaRepository`: all of the above plus `flush`, `saveAndFlush`, batch deletes…

> [!exam]
> `findById` returns `Optional<T>`. `save` works for inserting and for updating (if the entity isn't new, it *merges*). `SimpleJpaRepository`'s methods already carry `@Transactional`.
@describe: The AthleteRepository proxy and SimpleJpaRepository, highlighted: the proxy passes it save() and count().

## @step:derived — Queries derived from the name
Declare a method whose name follows the rules and Spring Data **generates the query**:

- `findByName(String)` → `where a.name = ?`
- `findByDivisionOrderByNameAsc(String)` → `where a.division = ? order by a.name asc`
- `countByDivision`, `existsByNameIgnoreCase`, `deleteBy…`
- `findByNameContainingIgnoreCase` → case-insensitive `like %…%`
- `findTop3ByWodOrderBySecondsAsc` → the 3 best times

Other keywords: `And`, `Or`, `Between`, `LessThan`, `GreaterThanEqual`, `IsNull`, `In`, `StartingWith`, `Not`, `First`/`Top`…

> [!exam]
> The name is validated **at startup**. If you write `findByDivison` (a typo), the application doesn't start: `PropertyReferenceException`, "No property 'divison' found".
@describe: AthleteService sends findByName("Ana") to the proxy, highlighted, and SimpleJpaRepository translates the name into JPQL for the EntityManager.

## @step:query — @Query: when the name isn't enough
For more complex queries, **`@Query`**:

- **JPQL** (the default): written with **entities and properties**, not tables: `select a from Athlete a where size(a.results) >= :min`.
- **Native SQL**: `nativeQuery = true`, with **table and column** names.
- Parameters by name (`:min` + `@Param("min")`) or by position (`?1`).
- **`@Modifying`** for `UPDATE`/`DELETE`; it returns the affected rows and **needs a transaction**.

> [!warning]
> A bulk `UPDATE` with `@Modifying` goes straight to the database and does **not update** entities already loaded in the persistence context. To refresh them, `@Modifying(clearAutomatically = true)`.
@describe: The proxy and the EntityManager, highlighted: the @Query query reaches the EntityManager exactly as written.

## @step:paging — Paging and sorting
Add a **`Pageable`** parameter and return a **`Page<T>`**:

- `PageRequest.of(0, 1, Sort.by("name").descending())`: page 0 (**pages start at 0**), size 1, by name descending.
- `Page` brings the content and the totals (`getTotalElements()`, `getTotalPages()`), for which Spring Data runs an extra `count` query.
- If you don't need the total, return `Slice<T>` or `List<T>`.
- `findAll(Sort.by("name"))` sorts without paging.
@describe: AthleteService sends PageRequest.of(0, 1) to the AthleteRepository proxy, highlighted.

## @step:dirty-checking — The persistence context
`AthleteService.rename()` is `@Transactional`: it reads the athlete, changes the name… and **doesn't call `save`**. Still, the change is stored. Why?

Inside a transaction, the `EntityManager` keeps a **persistence context**: the entities it loads become **managed**. Before the commit it *flushes*: it compares each managed entity with its original state and issues the needed `UPDATE`s. That's ***dirty checking***.

The test checks it with `TestEntityManager`: `flush()` to send the changes and `clear()` to forget the cache and really read from the database.

> [!exam]
> Outside a transaction (or after `clear()`), entities are **detached** and their changes aren't saved on their own: you have to call `save` (merge).
@describe: AthleteService, the EntityManager and the entity, highlighted: setName() changes the managed entity and the UPDATE goes to the database on commit.

## @step:boot — What Spring Boot does for you
With `spring-boot-starter-data-jpa` and a driver on the classpath, Spring Boot:

- Creates the **`DataSource`** (here an in-memory H2).
- Creates the **`EntityManagerFactory`** with Hibernate and the **`JpaTransactionManager`**.
- Scans **entities** and **repositories** from the package of the `@SpringBootApplication` class (equivalent to `@EntityScan` and `@EnableJpaRepositories`).
- Applies properties like `spring.jpa.hibernate.ddl-auto`, `spring.jpa.show-sql` or `spring.jpa.open-in-view`.

For tests, **`@DataJpaTest`** starts only that layer, with an embedded database and a **rollback** at the end of each test. The first test also checks that the repository is a proxy and its target class is `SimpleJpaRepository`.

> [!exam]
> If your repositories or entities live **outside** the main class's package, add `@EnableJpaRepositories(basePackages = …)` and `@EntityScan(…)`.
@describe: The context, the repository proxy and the EntityManager, highlighted: pieces Spring Boot auto-configures.

## @step:recap — Recap
- **`@Entity`** maps classes to tables; JPA needs `@Id` and a no-arg constructor.
- **`JpaRepository<T, ID>`**: an interface, and Spring generates the proxy (`SimpleJpaRepository`).
- **Derived queries** by name, validated at startup; **`@Query`** for JPQL or native SQL; **`@Modifying`** for writes.
- **`Pageable`/`Page`/`Sort`** to page and sort.
- **Dirty checking**: managed entities save themselves on commit.
- **Boot** auto-configures everything; **`@DataJpaTest`** tests the layer.

> [!key-idea]
> Write only what's specific to your domain: the interface and its method names. The rest is already written.
@describe: Final view: controller, service and repository proxy on top; SimpleJpaRepository, the entity and the EntityManager below, connected to the database.
