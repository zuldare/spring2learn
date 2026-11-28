---
title: Transactions
summary: Renewing a box membership is two writes, extending the membership and charging the wallet, and they go together or not at all. Let @Transactional begin, commit and roll back for you, and learn which exceptions roll back, which attributes it has and how to test it.
minutes: 15
level: intermediate
recap:
  intent: "A transaction groups several operations into one atomic unit: either all of them are committed or none. In Spring you declare it with `@Transactional`; a proxy begins the transaction through the `PlatformTransactionManager`, calls your method and commits, or rolls back if an unchecked exception comes out."
  pieces:
    - "`PlatformTransactionManager`: the abstraction (`DataSourceTransactionManager`/`JdbcTransactionManager`, `JpaTransactionManager`, `JtaTransactionManager`)"
    - "`@EnableTransactionManagement`: enables `@Transactional` in plain Spring; Spring Boot does it on its own"
    - "`@Transactional` on a method or class: `readOnly`, `isolation`, `timeout`, `propagation`, `rollbackFor`, `noRollbackFor`"
    - "`TransactionTemplate` and `TransactionStatus.setRollbackOnly()`: programmatic transactions"
    - "In tests, `@Transactional` rolls back at the end; `@Commit` or `@Rollback(false)` to commit"
  remember:
    - "ACID: atomicity, consistency, isolation and durability"
    - "By default rollback happens on `RuntimeException` and `Error`; on **checked** exceptions it **commits**"
    - "`@Transactional` works through a **proxy**: it only intercepts calls coming from outside, to public methods"
    - "`@Transactional` on the class applies to all its public methods; on a method, it overrides the class one"
    - "Isolation levels: `READ_UNCOMMITTED`, `READ_COMMITTED`, `REPEATABLE_READ`, `SERIALIZABLE` and `DEFAULT` (the database's)"
    - "Phenomena they prevent: dirty reads, non-repeatable reads and phantom reads"
    - "Repositories use the current transaction's connection: the manager binds it to the thread"
  traps:
    - "A checked exception does **not** roll the transaction back: what was written is committed (unless `rollbackFor`)"
    - "`this.method()` inside the same class skips the proxy: no transaction"
    - "`@Transactional` on a `private` method (or a class without a proxy) is ignored"
    - "`readOnly = true` is a **hint** for the manager and the driver; it doesn't prevent writes in every case"
    - "Catching the exception inside the transactional method and not rethrowing it makes it commit"
  related:
    - tx-propagation
    - jdbc-template
    - aop-concepts
quiz:
  - q: A @Transactional method throws an IOException (checked) after two UPDATEs. What happens to the changes?
    options:
      - They're rolled back, as with any exception
      - They're committed, because by default only RuntimeException and Error cause a rollback
      - Spring throws UnexpectedRollbackException
      - They stay pending until the next transaction
    answer: 1
    explain: It's the default rule (inherited from EJB). To roll back on checked exceptions too, use @Transactional(rollbackFor = IOException.class) or rollbackFor = Exception.class.
  - q: What actually makes @Transactional work on a Spring bean?
    options:
      - A Java agent that modifies bytecode when the class is loaded
      - A proxy that wraps the bean and delegates beginning and ending the transaction to the PlatformTransactionManager
      - The JDBC driver, which reads the annotation
      - A separate thread watching the methods
    answer: 1
    explain: By default Spring uses proxy-based AOP. The proxy asks the manager to begin the transaction, calls your method and commits or rolls back. That's why internal calls and private methods aren't transactional.
  - q: renewTwice() isn't @Transactional and calls this.renew(), which is, twice. The second call fails. What's left in the database?
    options:
      - Nothing; Spring rolls back both renewals
      - Only the first renewal
      - The first renewal in full and also the second one's first write, because there was no transaction
      - Spring fails at startup because of the internal call
    answer: 2
    explain: this.renew() is a plain Java call that doesn't go through the proxy, so there's no transaction and each statement commits on its own (auto-commit). The example test proves it.
  - q: Which isolation level prevents dirty, non-repeatable and phantom reads?
    options:
      - READ_UNCOMMITTED
      - READ_COMMITTED
      - REPEATABLE_READ
      - SERIALIZABLE
    answer: 3
    explain: READ_COMMITTED prevents dirty reads; REPEATABLE_READ also prevents non-repeatable ones; SERIALIZABLE prevents phantoms too, at the cost of concurrency. DEFAULT uses the database's default level.
  - q: A test with @SpringBootTest and @Transactional inserts a row. What happens to it when the test ends?
    options:
      - It's committed, as in production
      - It's rolled back automatically; to commit it you need @Commit or @Rollback(false)
      - It depends on whether the test passes or fails
      - The test doesn't compile, @Transactional isn't valid in tests
    answer: 1
    explain: Spring's TestContext opens a transaction per test and, by default, rolls it back at the end. That way every test starts with the same data.
  - q: In a Spring Boot application with spring-boot-starter-jdbc, do you need @EnableTransactionManagement for @Transactional to work?
    options:
      - No; Boot's auto-configuration enables transaction management and creates the PlatformTransactionManager
      - Yes, always
      - Only if you use JPA
      - Only in tests
    answer: 0
    explain: Spring Boot detects a DataSource and registers a JdbcTransactionManager (a DataSourceTransactionManager) and the @Transactional infrastructure. In plain Spring you do need @EnableTransactionManagement and to declare the manager.
---
## @step:problem — Two writes that go together
Renewing Leo's membership is **two writes**: add months to his membership and subtract the price from his wallet. If the second one fails (not enough balance), the first one **can't stay**.

`ManualTxRenewalService` solves it by hand: it asks the `PlatformTransactionManager` for a transaction, does both writes, commits and, if anything fails, rolls back.

> [!problem]
> Two lines of business logic wrapped in `getTransaction`, `commit`, `rollback` and a `try/catch`. And the same in every service that writes to the database.
@describe: The controller calls renew() on ManualTxRenewalService, highlighted in red, which asks the transaction manager, connected to the database, for getTransaction().

## @step:tx-manager — PlatformTransactionManager: the abstraction
Spring separates **what** you want (a transaction) from **how** each technology does it. The piece is `PlatformTransactionManager`, with an implementation for each case:

- `DataSourceTransactionManager` / `JdbcTransactionManager`: JDBC (what this example uses).
- `JpaTransactionManager`: JPA/Hibernate.
- `JtaTransactionManager`: distributed transactions (JTA).

The manager turns off the connection's *auto-commit*, **binds it to the current thread** (so `JdbcTemplate` and the repositories use the same one) and at the end calls `commit` or `rollback`.

> [!spring]
> In plain Spring you need to declare a manager as a `@Bean` and add `@EnableTransactionManagement`. **Spring Boot does it on its own** when it sees a `DataSource`: the test checks there's a `JdbcTransactionManager` and that the service is a proxy.
@describe: The transaction manager, highlighted, sends setAutoCommit(false) to the database. Above, the controller, proxy and RenewalService flow; below, the two repositories.

## @step:transactional — @Transactional: declarative
With `@Transactional` on `renew()`, the service keeps only its logic. The rest is done by a **proxy** (the same mechanism as in the AOP lesson):

1. The controller calls `renew()` on the proxy.
2. The proxy asks the manager to begin a transaction.
3. It calls your method.
4. If it completes, **commit**; if it throws a `RuntimeException` or an `Error`, **rollback**.

`@Transactional` works on a method or on the class (applying to all its public methods); if both have it, the method one wins.

> [!warning]
> The AOP proxy traps apply here: `this.renew()` from the same class does **not** begin a transaction, and on `private` methods the annotation is ignored. The `selfInvocationRunsWithoutATransaction` test proves it.
@describe: The RenewalService proxy and the service itself, highlighted: the service now contains only the two writes.

## @step:request — A renewal without enough money
Leo has €50 and tries to renew one month (€79):

1. The proxy begins the transaction (`BEGIN`).
2. `extend()` adds a month to his membership.
3. `debit()` doesn't find enough balance and throws `InsufficientFundsException`, a `RuntimeException`.
4. The proxy sees the exception and **rolls back**: the added month disappears.

The test checks it: the exception reaches the caller, and the membership is still at 0 months and the wallet at €50.
@describe: Packets travel the flow: renew(Leo) to the proxy, BEGIN to the manager, extend() to the membership repository and a failed debit() to the wallet one; finally ROLLBACK goes back to the manager. The proxy and WalletRepository are highlighted.

## @step:checked — Trap: checked exceptions commit
`renewWithInvoice()` does both writes and then throws `InvoiceException`, a **checked** exception. Rollback?

**No.** The default rule (inherited from EJB) is:

- `RuntimeException` and `Error` → **rollback**.
- Checked exceptions → **commit** whatever was done.

The test confirms Ana has one more month and €79 less, even though the method threw an exception. To change it, `@Transactional(rollbackFor = InvoiceException.class)`, which you'll see in the next lesson.

> [!exam]
> It's the most asked transaction trap, together with self-invocation. Another variant: if you **catch** the exception inside the method and don't rethrow it, the proxy never knows and commits.
@describe: RenewalService, highlighted, has thrown a checked exception and still the COMMIT packet reaches the manager.

## @step:attributes — readOnly, isolation, timeout
`@Transactional` has attributes to tune the transaction:

- **`readOnly = true`**: a **hint** that there will be no writes. The manager and the driver can optimise (Hibernate skips *dirty checking*), but it isn't a guaranteed ban.
- **`isolation`**: what concurrent transactions can see. `READ_UNCOMMITTED` (allows dirty reads), `READ_COMMITTED` (prevents dirty ones), `REPEATABLE_READ` (also prevents non-repeatable ones), `SERIALIZABLE` (also prevents phantoms). `DEFAULT` uses the database's.
- **`timeout`**: seconds before the transaction is rolled back.
- **`propagation`**, **`rollbackFor`** and **`noRollbackFor`**: in the next lesson.

> [!exam]
> Pair each level with what it **prevents**: dirty → non-repeatable → phantom, in that order. More isolation means less concurrency.
@describe: The proxy and the manager, highlighted, exchange the transaction's readOnly and isolation attributes.

## @step:programmatic — TransactionTemplate: programmatic
Sometimes you want the transaction around a specific piece of code, or to decide on rollback without throwing. That's what **`TransactionTemplate`** is for (Spring Boot auto-configures it):

- `tx.execute(status -> { … })` begins the transaction, runs the lambda and commits.
- If the lambda throws an unchecked exception, it rolls back.
- `status.setRollbackOnly()` marks the transaction for **rollback without throwing anything**: `tryRenew()` returns `false` and undoes the month it had already added.

> [!key-idea]
> Declarative (`@Transactional`) for 95% of cases. Programmatic when you need fine control inside a method.
@describe: TransactionTemplate, highlighted in place of the proxy, sends execute() to the manager and setRollbackOnly() towards the service.

## @step:testing — Transactions in tests
A test annotated with `@Transactional` (with `@SpringBootTest`, `@DataJpaTest`, `@JdbcTest`…) runs inside a transaction that is **rolled back when it finishes**. Every test starts with the same data.

- `TestTransaction.isActive()` and `isFlaggedForRollback()` show it.
- To make a test **commit**, `@Commit` or `@Rollback(false)`.
- `@JdbcTest` and `@DataJpaTest` are transactional out of the box.

> [!warning]
> If the test is transactional, the service joins the test's transaction and you **won't see** its real commit or rollback. That's why `RenewalServiceTest` has no `@Transactional` and resets the data in a `@BeforeEach`.
@describe: Only the manager, the repositories and the database remain; the manager, highlighted, sends ROLLBACK after test to the database.

## @step:recap — Recap
- **`PlatformTransactionManager`** abstracts the technology; Boot creates it and enables `@Transactional`.
- **`@Transactional`** = proxy: begins, calls, commits or rolls back.
- **Default rollback**: `RuntimeException` and `Error`; checked → commit.
- **Attributes**: `readOnly`, `isolation`, `timeout` (and `propagation`/`rollbackFor`, next).
- **Programmatic**: `TransactionTemplate`, `setRollbackOnly()`.
- **Transactional tests**: rollback at the end.

> [!key-idea]
> If a transaction doesn't behave as you expect, check three things: did it go through the proxy? what kind of exception came out? did somebody catch it?
@describe: Final view: controller, proxy and RenewalService on top; the transaction manager and the two repositories below, connected to the database.
