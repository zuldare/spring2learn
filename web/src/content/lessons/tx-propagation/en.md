---
title: Propagation and rollback
summary: If a booking fails, the audit record should stay; if the loyalty points fail, the booking shouldn't be lost. Decide what happens when a transactional method calls another one with propagation, and fine-tune rollback with rollbackFor and noRollbackFor.
minutes: 15
level: advanced
recap:
  intent: "Propagation decides what a `@Transactional` method does when it's called: join the current transaction (`REQUIRED`), open a new independent one (`REQUIRES_NEW`), create a savepoint (`NESTED`) or require that there is, or isn't, a transaction. `rollbackFor` and `noRollbackFor` change which exceptions roll back."
  pieces:
    - "`REQUIRED` (default): joins the existing one or creates one"
    - "`REQUIRES_NEW`: suspends the existing one and creates another; commits or rolls back on its own"
    - "`NESTED`: a savepoint inside the existing one; JDBC only (`DataSourceTransactionManager`)"
    - "`SUPPORTS` (joins if there is one), `NOT_SUPPORTED` (suspends it), `MANDATORY` (requires one), `NEVER` (forbids one)"
    - "`rollbackFor`/`rollbackForClassName` and `noRollbackFor`/`noRollbackForClassName`"
    - "`UnexpectedRollbackException`, `IllegalTransactionStateException`"
  remember:
    - "With `REQUIRED`, every method shares **one physical transaction**: if any of them marks it for rollback, everything is undone"
    - "With `REQUIRES_NEW`, the inner one commits **before** returning; even if the outer one fails later, the inner work stays"
    - "`NESTED` rolls back only to the savepoint; the outer one can carry on and commit"
    - "`MANDATORY` without a transaction and `NEVER` with one throw `IllegalTransactionStateException`"
    - "`rollbackFor = Exception.class` makes checked exceptions roll back too"
    - "Propagation needs the proxy as well: it only applies between different beans"
  traps:
    - "Catching in the outer method the exception of an inner `REQUIRED` one doesn't save the transaction: it's already marked *rollback-only* and the commit throws `UnexpectedRollbackException`"
    - "`this.requiresNewMethod()` from the same class does **not** open a new transaction"
    - "`REQUIRES_NEW` uses another connection; with a small pool it can run out"
    - "`NESTED` with JPA (`JpaTransactionManager`) isn't supported by default"
  related:
    - transactions
    - aop-advice
    - spring-data-jpa
quiz:
  - q: BookingService.book() is @Transactional and calls AuditService.log(), which is @Transactional(propagation = REQUIRES_NEW). After calling log(), book() throws a RuntimeException. What's left in the database?
    options:
      - Nothing; everything is rolled back
      - The audit record, because it was committed in its own transaction; the booking is rolled back
      - The booking and the audit
      - Only the booking
    answer: 1
    explain: REQUIRES_NEW suspends book()'s transaction, opens another one for log() and commits it on return. The later rollback of the outer transaction doesn't affect something already committed.
  - q: book() (REQUIRED) calls addPoints() (REQUIRED), which throws a RuntimeException; book() catches it and carries on. What happens when book() finishes?
    options:
      - The booking is committed, because the exception was caught
      - Spring throws UnexpectedRollbackException, because the shared transaction was marked rollback-only
      - The booking and the points are committed
      - It hangs until the timeout
    answer: 1
    explain: Both calls share a single physical transaction. When the exception goes through addPoints()'s proxy, it marks it rollback-only. Catching it afterwards doesn't undo that, and when trying to commit, Spring signals it with UnexpectedRollbackException.
  - q: Which propagation creates a savepoint inside the existing transaction, so that an inner failure only rolls back to that point?
    options:
      - REQUIRES_NEW
      - SUPPORTS
      - NESTED
      - MANDATORY
    answer: 2
    explain: NESTED uses JDBC savepoints. If the inner method fails, it goes back to the savepoint and the outer one can carry on. Unlike REQUIRES_NEW, the inner work is only committed if the outer one commits.
  - q: You call a method with propagation = MANDATORY from code that has no open transaction. What happens?
    options:
      - Spring opens a new transaction
      - It runs without a transaction
      - It throws IllegalTransactionStateException
      - It throws UnexpectedRollbackException
    answer: 2
    explain: MANDATORY requires a transaction in progress. Its opposite, NEVER, throws the same exception if there is one. SUPPORTS adapts, and NOT_SUPPORTED suspends the existing one.
  - q: A method throws InvoiceException (checked). How do you make the transaction roll back?
    options:
      - You can't; checked exceptions always commit
      - "@Transactional(rollbackFor = InvoiceException.class)"
      - "@Transactional(noRollbackFor = RuntimeException.class)"
      - "@Transactional(propagation = REQUIRES_NEW)"
    answer: 1
    explain: rollbackFor adds exceptions (checked or not) that cause a rollback. noRollbackFor does the opposite, for instance a "soft" RuntimeException that mustn't undo anything.
  - q: In BookingService, book() (REQUIRED) calls this.selfAudit(), annotated @Transactional(propagation = REQUIRES_NEW). Then book() fails. Is the audit kept?
    options:
      - No; the call through this doesn't go through the proxy, so selfAudit() runs inside book()'s transaction and is rolled back with it
      - Yes, REQUIRES_NEW always creates a new transaction
      - Yes, but only with CGLIB
      - Spring throws an exception when it detects the internal call
    answer: 0
    explain: "@Transactional's attributes, propagation included, are applied by the proxy. An internal call doesn't go through it. For it to work, selfAudit() must live in another bean."
---
## @step:problem — The audit goes down with the booking
Every booking attempt must be **audited**, even when it fails. `bookWithSharedAudit()` is `@Transactional` and calls `audit.logRequired(...)` before checking capacity.

If the class is full, `ClassFullException` is thrown, the proxy rolls back… and **the audit record disappears too**. The test checks it: zero bookings, zero audits.

> [!problem]
> The audit joined the booking's transaction and shares its fate. You need to decide **how transactions relate** when one transactional method calls another.
@describe: The athlete sends book(full) to BookingService, which calls logRequired() on AuditService, highlighted; transaction #1's ROLLBACK reaches the database and takes both writes with it.

## @step:required — REQUIRED: all in the same boat
A bare `@Transactional` uses **`propagation = REQUIRED`**:

- If there's **already** a transaction in progress, the method **joins** it.
- If there **isn't**, it creates a new one.

That's why `logRequired()` writes inside the booking's transaction #1: there's **a single physical transaction**, and the commit or rollback affects everything done in it.

> [!key-idea]
> `REQUIRED` is what you want almost always: one use case, one transaction. The problem is when one part **must survive** the failure of the rest.
@describe: BookingService sends BEGIN to transaction #1, highlighted, and AuditService joins it: both writes go in the same transaction.

## @step:requires-new — REQUIRES_NEW: a transaction of its own
With `@Transactional(propagation = Propagation.REQUIRES_NEW)` on `logRequiresNew()`:

1. Spring **suspends** the booking's transaction #1.
2. It opens **transaction #2** (with another connection), inserts the audit and **commits** on return.
3. It resumes #1. If the booking fails afterwards, only #1 is rolled back.

The test: zero bookings, **one** audit.

> [!warning]
> Each `REQUIRES_NEW` holds **another pool connection** while the outer one waits suspended. With many levels and a small pool, you can exhaust it.
@describe: BookingService calls logRequiresNew(); AuditService opens and commits transaction #2, highlighted; transaction #1 rolls back on its own.

## @step:rollback-only — Trap: catching isn't enough
`bookIgnoringLoyalty()` inserts the booking and calls `loyalty.addPoints()`, which is `REQUIRED` and throws `LoyaltyDownException`. The booking **catches** the exception and carries on, thinking "we'll give the points later".

But when the exception leaves `addPoints()`'s proxy, the proxy **marks the shared transaction as *rollback-only***. When `bookIgnoringLoyalty()` finishes and its proxy tries to commit, Spring throws **`UnexpectedRollbackException`** and rolls everything back.

> [!exam]
> Classic question. With `REQUIRED`, the inner method has no transaction of its own: when it fails, it "poisons" everyone's. Fixes: don't throw from the inner method, use `REQUIRES_NEW` or `NESTED`, or let the exception propagate.
@describe: BookingService calls addPoints(), which fails; LoyaltyService, highlighted, marks transaction #1 as rollback-only.

## @step:nested — NESTED: a savepoint
`NESTED` creates a **savepoint** inside the current transaction:

- If the inner method fails, it goes back **to the savepoint**: only the points are undone.
- The outer transaction stays alive and can commit: the booking is saved.
- If the outer one fails later, **everything** is undone, including the inner work (unlike `REQUIRES_NEW`).

> [!warning]
> `NESTED` needs JDBC savepoints: it works with `DataSourceTransactionManager`/`JdbcTransactionManager`, but not with `JpaTransactionManager` by default nor with JTA.
@describe: LoyaltyService, highlighted, sends SAVEPOINT to transaction #1: its failure only rolls back to that point.

## @step:strict — The other four propagations
| Propagation | Transaction exists | No transaction |
|---|---|---|
| `REQUIRED` | joins | creates one |
| `REQUIRES_NEW` | suspends it and creates another | creates one |
| `NESTED` | savepoint inside | creates one |
| `SUPPORTS` | joins | no transaction |
| `NOT_SUPPORTED` | suspends it | no transaction |
| `MANDATORY` | joins | **`IllegalTransactionStateException`** |
| `NEVER` | **`IllegalTransactionStateException`** | no transaction |

The test calls `issueReceipt()` (`MANDATORY`) from outside and it fails, and from `bookAndIssueReceipt()`, inside a transaction, and it works. `exportReport()` (`NEVER`) fails the other way round.
@describe: StrictServices, highlighted, receives from BookingService one call that satisfies MANDATORY and another that breaks NEVER.

## @step:rules — rollbackFor and noRollbackFor
The default rules (rollback on `RuntimeException`/`Error`, commit on checked ones) are tuned with:

- **`rollbackFor = InvoiceException.class`**: a checked exception that **does** roll back.
- **`noRollbackFor = SoftWarningException.class`**: a `RuntimeException` that does **not** roll back (here, a warning that the waiver isn't signed yet; the booking is saved anyway).

There are also `rollbackForClassName` and `noRollbackForClassName`, with the name as text. A common choice is `rollbackFor = Exception.class` so any exception rolls back.

> [!exam]
> The rules are evaluated on the exception that **leaves the proxy**. If you catch it inside the method, it doesn't count.
@describe: InvoiceService, highlighted in BookingService's place, sends rollbackFor to transaction #1: its checked exception does roll back.

## @step:self-call — Trap: propagation needs the proxy too
`bookWithSelfAudit()` calls `this.selfAudit()`, which has `REQUIRES_NEW`. It looks like the audit will get its own transaction…

No: the call through `this` doesn't go through the proxy, so the attribute **is ignored**. `selfAudit()` writes inside the booking's transaction and disappears with its rollback. The test proves it: zero audits.

> [!key-idea]
> Propagation only works between **different beans**. That's why the audit lives in its own `AuditService`.
@describe: BookingService, highlighted, has only transaction #1: the internal call didn't create the second one.

## @step:recap — Recap
- **`REQUIRED`** (default): join or create; one shared physical transaction.
- **`REQUIRES_NEW`**: suspend and create another; commits on its own.
- **`NESTED`**: savepoint; JDBC only.
- **`SUPPORTS`, `NOT_SUPPORTED`, `MANDATORY`, `NEVER`**: depending on whether a transaction exists.
- **`rollbackFor` / `noRollbackFor`** change the default rules.
- **Traps**: catching an inner `REQUIRED` failure → `UnexpectedRollbackException`; `this` ignores propagation.

> [!key-idea]
> Before annotating, ask yourself: if this fails, what has to survive?
@describe: Final view: BookingService, AuditService and LoyaltyService with the two physical transactions and the database.
