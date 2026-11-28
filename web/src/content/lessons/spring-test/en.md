---
title: Testing with Spring
summary: Every test of the box leaderboard built its own Spring context by hand. Tell unit tests from integration tests, let Spring's TestContext create, inject and cache the context, and control profiles, properties, SQL data and rollback with annotations.
minutes: 14
level: intermediate
recap:
  intent: "Spring's *TestContext framework* manages the `ApplicationContext` of integration tests: it creates it from the configuration you declare, injects beans into the test class, **caches** it to reuse it across classes with the same configuration and applies transactions, SQL scripts, profiles and properties through annotations."
  pieces:
    - "`@ExtendWith(SpringExtension.class)` + `@ContextConfiguration(classes = …)` = `@SpringJUnitConfig(…)`"
    - "`@SpringJUnitWebConfig` for web contexts (`WebApplicationContext`)"
    - "`@ActiveProfiles`, `@TestPropertySource(properties = …, locations = …)`"
    - "`@Sql(scripts, executionPhase)`, `@SqlConfig`, `@SqlGroup`"
    - "`@Transactional` in tests (rollback by default), `@Commit`, `@Rollback`, `@BeforeTransaction`/`@AfterTransaction`"
    - "`@DirtiesContext(classMode, methodMode)`"
  remember:
    - "A **unit** test: one isolated class, mocked dependencies (Mockito), no Spring. An **integration** test: several real pieces together, with a Spring context"
    - "The context is **cached** and reused across test classes with the same key: configuration classes, profiles, properties, initializers…"
    - "Changing profiles or properties creates **another** cache entry (another context, slower)"
    - "`@DirtiesContext` marks the context as dirty: it's closed and the next test gets a new one"
    - "With no classes in `@ContextConfiguration`, Spring looks for `static` nested classes annotated with `@Configuration`"
    - "`@Sql` runs **before** each method by default, inside the test transaction if there is one"
    - "`@TestPropertySource` has higher priority than every other property source"
  traps:
    - "A `@Transactional` test rolls back its changes when it ends, including the `@Sql` ones"
    - "Too much `@DirtiesContext` kills the cache and makes tests slow"
    - "A test that needs Spring to check a business rule usually means a unit test is missing"
    - "`@ContextConfiguration` alone isn't enough in JUnit 5: you need the `SpringExtension` (or `@SpringJUnitConfig`)"
  related:
    - boot-test
    - transactions
    - properties-profiles
quiz:
  - q: What is @SpringJUnitConfig(LeaderboardConfig.class)?
    options:
      - An alias for @SpringBootTest
      - The combination of @ExtendWith(SpringExtension.class) and @ContextConfiguration(classes = LeaderboardConfig.class)
      - A JUnit 5 annotation that doesn't depend on Spring
      - A way to create mocks of every bean
    answer: 1
    explain: It's a composed annotation. The SpringExtension plugs the TestContext framework into JUnit 5 and @ContextConfiguration says which configuration to load. It starts nothing from Spring Boot.
  - q: Two test classes use exactly the same configuration, profiles and properties. How many contexts does Spring create?
    options:
      - One; it's cached and reused
      - Two, one per class
      - One per test method
      - It depends on alphabetical order
    answer: 0
    explain: The TestContext framework keeps contexts in a static (per-JVM) cache whose key includes the configuration, active profiles, test properties, etc. Same key, same context.
  - q: What is @DirtiesContext for?
    options:
      - Cleaning the database after each test
      - Disabling the context cache globally
      - Saying the test modified the context, so it's closed and the next test uses a new one
      - Rolling back the transaction
    answer: 2
    explain: If a test changes the state of a singleton bean (or the context), the next one could be affected. @DirtiesContext prevents that at the cost of recreating the context. It applies to the class or the method, before or after.
  - q: A test method carries @Sql("/fran-results.sql") and @Transactional. What happens to the rows the script inserted when the test ends?
    options:
      - They stay in the database
      - They're removed with an automatic DELETE
      - The test fails because @Sql and @Transactional are incompatible
      - They're rolled back, because the script runs inside the test transaction, which rolls back
    answer: 3
    explain: By default, @Sql runs before the method and inside the test-managed transaction. On rollback, everything is undone. With @Commit they'd be kept.
  - q: What characterizes a unit test compared with an integration test?
    options:
      - A unit test always uses @SpringBootTest
      - A unit test checks one isolated class, replacing its dependencies with doubles (for instance Mockito mocks), without starting Spring
      - A unit test needs a real database
      - There's no difference in Spring
    answer: 1
    explain: Unit tests are fast and precise; integration tests check the real pieces fit together (configuration, database, transactions). You need both.
  - q: A test class uses @SpringJUnitConfig with no classes. Where does Spring get the configuration from?
    options:
      - From static nested classes annotated with @Configuration inside the test class
      - From application.properties
      - It scans the whole classpath
      - It always fails
    answer: 0
    explain: If @ContextConfiguration has neither classes nor locations, Spring looks for static nested configuration classes. Handy for tests with a small configuration of their own.
---
## @step:problem — A hand-built context in every test
`ManualContextTest` tests the box leaderboard like this:

1. It creates an `AnnotationConfigApplicationContext` by hand.
2. It activates the profile, registers the configuration and starts it.
3. It looks up the service with `getBean`.
4. It closes it at the end.

It works, but it's repeated in every test and, above all, **starts a new context every time**. With hundreds of tests, the time explodes.

> [!problem]
> Building and tearing down the context isn't what you want to test. And most tests could share the same context.
@describe: JUnit calls a hand-built context, highlighted in red, which is built, started and closed in every test.

## @step:unit — First: do you need Spring?
Not every test needs a context. **`LeaderboardServiceUnitTest`** tests `LeaderboardService` **in isolation**:

- The repository is a **Mockito mock**: `mock(ResultRepository.class)`.
- `when(...).thenReturn(...)` prepares answers; `verify(..., never())` checks interactions.
- `new LeaderboardService(mock, clock, 3)`: plain Java, milliseconds.

Thanks to constructor injection, the class is tested without Spring. That's a **unit test**. An **integration test** checks several real pieces fit together: configuration, database, transactions. For that you do need Spring.

> [!key-idea]
> Many fast unit tests for the logic; fewer integration tests for the wiring. The exam asks about the difference.
@describe: JUnit calls podium("Fran") on LeaderboardService, which queries a ResultRepository mock; both are highlighted and there's no Spring context.

## @step:junit-config — @SpringJUnitConfig and the SpringExtension
For integration tests, Spring's **TestContext framework** does the work:

- **`@ExtendWith(SpringExtension.class)`** connects Spring with JUnit 5.
- **`@ContextConfiguration(classes = LeaderboardConfig.class)`** says which configuration to load.
- **`@SpringJUnitConfig(LeaderboardConfig.class)`** combines both.

The `TestContextManager` creates the context (or takes it from the cache) and **injects** whatever you ask for with `@Autowired` into the test class, as in any bean.

> [!exam]
> In JUnit 5, `@ContextConfiguration` alone does **nothing**: the extension is missing. For web there's `@SpringJUnitWebConfig`. None of this is Spring Boot: it works with plain Spring.
@describe: JUnit passes @SpringJUnitConfig to the SpringExtension, which asks the TestContextManager to prepare the test; both are highlighted.

## @step:cache — The context cache
Starting a context is expensive, so the framework **caches** them (in memory, for the whole test JVM run):

- The **key** is the full configuration: classes, active profiles, test properties, initializers, customizers…
- Another test class with **the same key** gets **the same context**, already started.

`FirstCachedTest` and `SecondCachedTest` use the same configuration. A bean counts how many times it was created and both tests see `1`.

> [!warning]
> Each different combination of profiles or properties creates **another** cache entry. Group your tests by configuration so you don't start more contexts than needed.
@describe: The context cache, highlighted, returns context #1 already created: same key, it's reused.

## @step:dirties — @DirtiesContext: throwing the context away
If a test **modifies** the context's state (a singleton holding data, a changed property…), the next ones could be affected. **`@DirtiesContext`** marks the context as dirty: it's closed and removed from the cache, and the next test gets **a new one**.

In `DirtiesContextTest`, the first method writes to a shared bean and carries `@DirtiesContext`; the second gets an empty bean and the context counter is `2`.

It goes on the class or the method, and you choose when (`classMode`, `methodMode`: before or after).

> [!exam]
> `@DirtiesContext` is the tool for shared state, but each use costs a context start. Use it sparingly.
@describe: Context #2 appears, highlighted: after @DirtiesContext, the cache creates a new one.

## @step:profiles — @ActiveProfiles and @TestPropertySource
Two annotations to tune the test context:

- **`@ActiveProfiles("test")`**: activates profiles. Here it picks the fixed clock (`@Profile("test")`), so the title doesn't depend on today's date.
- **`@TestPropertySource(properties = "leaderboard.size=2")`**: adds properties with **the highest priority**. It also takes `locations = "classpath:test.properties"`.

Both are part of the **cache key**: a test with other profiles or properties uses another context.
@describe: The TestContextManager sends the cache, highlighted, the key made of classes, profiles and properties.

## @step:sql — @Sql and rollback
To prepare data, **`@Sql("/fran-results.sql")`** runs a script **before** the method (with `executionPhase = AFTER_TEST_METHOD`, after).

With **`@Transactional`** on the test, the script and everything the test does go in a transaction that is **rolled back** at the end. That's why the second test finds the table empty.

> [!spring]
> For the test transaction, the framework uses the context's `PlatformTransactionManager` (here, a `DataSourceTransactionManager` declared in `LeaderboardConfig`). `@Commit` or `@Rollback(false)` commit it.
@describe: The fran-results.sql script, highlighted, inserts data into context #1 and, when the test ends, a ROLLBACK happens.

## @step:nested — Nested configuration
`DirtiesContextTest` carries `@SpringJUnitConfig` **with no classes**. Where does the configuration come from?

From the **`static` nested** class annotated with `@Configuration`. If `@ContextConfiguration` names neither `classes` nor `locations`, Spring looks for nested configurations in the test class. Handy for tests with a small configuration of their own.

> [!exam]
> The nested class must be **`static`**. And if you name `classes`, nested ones are ignored.
@describe: The TestContextManager, highlighted, receives the configuration from a static class nested in the test itself.

## @step:recap — Recap
- **Unit** (Mockito, no Spring) versus **integration** (real context).
- **`@SpringJUnitConfig`** = `SpringExtension` + `@ContextConfiguration`; beans are injected into the test.
- **Context cache** by key (classes, profiles, properties…); **`@DirtiesContext`** invalidates it.
- **`@ActiveProfiles`**, **`@TestPropertySource`** (highest priority).
- **`@Sql`** + **`@Transactional`** → prepared data and rollback.
- No classes: **`static` nested configuration**.

> [!key-idea]
> A good integration test is written with annotations; the TestContext framework takes care of the context's lifecycle.
@describe: Final view: JUnit, the SpringExtension, the TestContextManager and the cache with its two contexts; below, the unit test with its mock and the SQL script.
