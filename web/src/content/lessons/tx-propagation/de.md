---
title: Propagation und Rollback
summary: Schlägt eine Buchung fehl, soll der Audit-Eintrag bleiben; schlagen die Treuepunkte fehl, soll die Buchung nicht verloren gehen. Lege mit Propagation fest, was passiert, wenn eine transaktionale Methode eine andere aufruft, und justiere das Rollback mit rollbackFor und noRollbackFor.
minutes: 15
level: advanced
recap:
  intent: "Die Propagation legt fest, was eine `@Transactional`-Methode beim Aufruf tut: der aktuellen Transaktion beitreten (`REQUIRED`), eine neue unabhängige öffnen (`REQUIRES_NEW`), einen Savepoint anlegen (`NESTED`) oder verlangen, dass es eine Transaktion gibt bzw. nicht gibt. `rollbackFor` und `noRollbackFor` ändern, welche Exceptions ein Rollback auslösen."
  pieces:
    - "`REQUIRED` (Standard): tritt der bestehenden bei oder erzeugt eine"
    - "`REQUIRES_NEW`: suspendiert die bestehende und erzeugt eine andere; committet oder rollt eigenständig zurück"
    - "`NESTED`: ein Savepoint innerhalb der bestehenden; nur JDBC (`DataSourceTransactionManager`)"
    - "`SUPPORTS` (tritt bei, falls es eine gibt), `NOT_SUPPORTED` (suspendiert sie), `MANDATORY` (verlangt eine), `NEVER` (verbietet eine)"
    - "`rollbackFor`/`rollbackForClassName` und `noRollbackFor`/`noRollbackForClassName`"
    - "`UnexpectedRollbackException`, `IllegalTransactionStateException`"
  remember:
    - "Mit `REQUIRED` teilen sich alle Methoden **eine physische Transaktion**: Markiert eine sie für ein Rollback, wird alles rückgängig gemacht"
    - "Mit `REQUIRES_NEW` committet die innere **vor** der Rückkehr; auch wenn die äußere später fehlschlägt, bleibt die innere Arbeit erhalten"
    - "`NESTED` rollt nur bis zum Savepoint zurück; die äußere kann weitermachen und committen"
    - "`MANDATORY` ohne Transaktion und `NEVER` mit Transaktion werfen `IllegalTransactionStateException`"
    - "`rollbackFor = Exception.class` lässt auch checked Exceptions zurückrollen"
    - "Auch Propagation braucht den Proxy: Sie gilt nur zwischen verschiedenen Beans"
  traps:
    - "Die Exception einer inneren `REQUIRED`-Methode in der äußeren zu fangen, rettet die Transaktion nicht: Sie ist bereits *rollback-only* markiert und das Commit wirft `UnexpectedRollbackException`"
    - "`this.requiresNewMethod()` aus derselben Klasse öffnet **keine** neue Transaktion"
    - "`REQUIRES_NEW` nutzt eine weitere Verbindung; bei einem kleinen Pool kann er ausgehen"
    - "`NESTED` mit JPA (`JpaTransactionManager`) wird standardmäßig nicht unterstützt"
  related:
    - transactions
    - aop-advice
    - spring-data-jpa
quiz:
  - q: BookingService.book() ist @Transactional und ruft AuditService.log() auf, das @Transactional(propagation = REQUIRES_NEW) ist. Nach dem Aufruf von log() wirft book() eine RuntimeException. Was bleibt in der Datenbank?
    options:
      - Nichts; alles wird zurückgerollt
      - Der Audit-Eintrag, weil er in seiner eigenen Transaktion committet wurde; die Buchung wird zurückgerollt
      - Die Buchung und das Audit
      - Nur die Buchung
    answer: 1
    explain: REQUIRES_NEW suspendiert die Transaktion von book(), öffnet eine andere für log() und committet sie bei der Rückkehr. Das spätere Rollback der äußeren Transaktion betrifft nichts, was schon committet ist.
  - q: book() (REQUIRED) ruft addPoints() (REQUIRED) auf, das eine RuntimeException wirft; book() fängt sie und macht weiter. Was passiert, wenn book() endet?
    options:
      - Die Buchung wird committet, weil die Exception gefangen wurde
      - Spring wirft UnexpectedRollbackException, weil die gemeinsame Transaktion als rollback-only markiert wurde
      - Buchung und Punkte werden committet
      - Es hängt bis zum Timeout
    answer: 1
    explain: Beide Aufrufe teilen sich eine einzige physische Transaktion. Wenn die Exception durch den Proxy von addPoints() geht, markiert er sie als rollback-only. Sie danach zu fangen, macht das nicht rückgängig, und beim Commit-Versuch meldet Spring es mit UnexpectedRollbackException.
  - q: Welche Propagation legt einen Savepoint innerhalb der bestehenden Transaktion an, sodass ein innerer Fehler nur bis zu diesem Punkt zurückrollt?
    options:
      - REQUIRES_NEW
      - SUPPORTS
      - NESTED
      - MANDATORY
    answer: 2
    explain: NESTED nutzt JDBC-Savepoints. Schlägt die innere Methode fehl, geht es zum Savepoint zurück und die äußere kann weitermachen. Anders als bei REQUIRES_NEW wird die innere Arbeit nur committet, wenn die äußere committet.
  - q: Du rufst eine Methode mit propagation = MANDATORY aus Code auf, der keine offene Transaktion hat. Was passiert?
    options:
      - Spring öffnet eine neue Transaktion
      - Sie läuft ohne Transaktion
      - Sie wirft IllegalTransactionStateException
      - Sie wirft UnexpectedRollbackException
    answer: 2
    explain: MANDATORY verlangt eine laufende Transaktion. Das Gegenteil, NEVER, wirft dieselbe Exception, wenn es eine gibt. SUPPORTS passt sich an, und NOT_SUPPORTED suspendiert die bestehende.
  - q: Eine Methode wirft InvoiceException (checked). Wie bringst du die Transaktion dazu, zurückzurollen?
    options:
      - Gar nicht; checked Exceptions committen immer
      - "@Transactional(rollbackFor = InvoiceException.class)"
      - "@Transactional(noRollbackFor = RuntimeException.class)"
      - "@Transactional(propagation = REQUIRES_NEW)"
    answer: 1
    explain: rollbackFor fügt Exceptions (checked oder nicht) hinzu, die ein Rollback auslösen. noRollbackFor macht das Gegenteil, etwa für eine "weiche" RuntimeException, die nichts rückgängig machen soll.
  - q: In BookingService ruft book() (REQUIRED) this.selfAudit() auf, annotiert mit @Transactional(propagation = REQUIRES_NEW). Danach schlägt book() fehl. Bleibt das Audit erhalten?
    options:
      - Nein; der Aufruf über this geht nicht durch den Proxy, also läuft selfAudit() in der Transaktion von book() und wird mit ihr zurückgerollt
      - Ja, REQUIRES_NEW erzeugt immer eine neue Transaktion
      - Ja, aber nur mit CGLIB
      - Spring wirft eine Exception, wenn es den internen Aufruf erkennt
    answer: 0
    explain: "Die Attribute von @Transactional, einschließlich der Propagation, wendet der Proxy an. Ein interner Aufruf geht nicht durch ihn. Damit es funktioniert, muss selfAudit() in einer anderen Bean liegen."
---
## @step:problem — Das Audit geht mit der Buchung unter
Jeder Buchungsversuch muss **auditiert** werden, auch wenn er fehlschlägt. `bookWithSharedAudit()` ist `@Transactional` und ruft `audit.logRequired(...)` auf, bevor es die Kapazität prüft.

Ist der Kurs voll, wird `ClassFullException` geworfen, der Proxy rollt zurück… und **der Audit-Eintrag verschwindet ebenfalls**. Der Test prüft es: null Buchungen, null Audits.

> [!problem]
> Das Audit ist der Transaktion der Buchung beigetreten und teilt ihr Schicksal. Du musst entscheiden, **wie Transaktionen zueinander stehen**, wenn eine transaktionale Methode eine andere aufruft.
@describe: Der Athlet schickt book(full) an BookingService, das logRequired() auf AuditService aufruft, hervorgehoben; das ROLLBACK von Transaktion #1 erreicht die Datenbank und nimmt beide Schreibvorgänge mit.

## @step:required — REQUIRED: alle im selben Boot
Ein einfaches `@Transactional` nutzt **`propagation = REQUIRED`**:

- Läuft **bereits** eine Transaktion, **tritt** die Methode ihr **bei**.
- Läuft **keine**, erzeugt sie eine neue.

Deshalb schreibt `logRequired()` in der Transaktion #1 der Buchung: Es gibt **eine einzige physische Transaktion**, und Commit oder Rollback betreffen alles, was darin passiert ist.

> [!key-idea]
> `REQUIRED` ist fast immer das, was du willst: ein Anwendungsfall, eine Transaktion. Das Problem entsteht, wenn ein Teil das Scheitern des Rests **überleben muss**.
@describe: BookingService schickt BEGIN an Transaktion #1, hervorgehoben, und AuditService tritt ihr bei: Beide Schreibvorgänge landen in derselben Transaktion.

## @step:requires-new — REQUIRES_NEW: eine eigene Transaktion
Mit `@Transactional(propagation = Propagation.REQUIRES_NEW)` an `logRequiresNew()`:

1. Spring **suspendiert** die Transaktion #1 der Buchung.
2. Es öffnet **Transaktion #2** (mit einer anderen Verbindung), fügt das Audit ein und **committet** bei der Rückkehr.
3. Es setzt #1 fort. Schlägt die Buchung danach fehl, wird nur #1 zurückgerollt.

Der Test: null Buchungen, **ein** Audit.

> [!warning]
> Jedes `REQUIRES_NEW` belegt **eine weitere Verbindung aus dem Pool**, während die äußere suspendiert wartet. Mit vielen Ebenen und einem kleinen Pool kannst du ihn erschöpfen.
@describe: BookingService ruft logRequiresNew() auf; AuditService öffnet und committet Transaktion #2, hervorgehoben; Transaktion #1 rollt für sich zurück.

## @step:rollback-only — Falle: Fangen reicht nicht
`bookIgnoringLoyalty()` fügt die Buchung ein und ruft `loyalty.addPoints()` auf, das `REQUIRED` ist und `LoyaltyDownException` wirft. Die Buchung **fängt** die Exception und macht weiter, nach dem Motto "die Punkte geben wir später".

Doch wenn die Exception den Proxy von `addPoints()` verlässt, **markiert der Proxy die gemeinsame Transaktion als *rollback-only***. Wenn `bookIgnoringLoyalty()` endet und sein Proxy committen will, wirft Spring **`UnexpectedRollbackException`** und rollt alles zurück.

> [!exam]
> Klassische Frage. Mit `REQUIRED` hat die innere Methode keine eigene Transaktion: Wenn sie fehlschlägt, "vergiftet" sie die aller anderen. Lösungen: in der inneren Methode nicht werfen, `REQUIRES_NEW` oder `NESTED` nutzen oder die Exception weiterreichen.
@describe: BookingService ruft addPoints() auf, das fehlschlägt; LoyaltyService, hervorgehoben, markiert Transaktion #1 als rollback-only.

## @step:nested — NESTED: ein Savepoint
`NESTED` legt einen **Savepoint** innerhalb der aktuellen Transaktion an:

- Schlägt die innere Methode fehl, geht es **zum Savepoint** zurück: Nur die Punkte werden rückgängig gemacht.
- Die äußere Transaktion lebt weiter und kann committen: Die Buchung wird gespeichert.
- Schlägt die äußere später fehl, wird **alles** rückgängig gemacht, auch die innere Arbeit (anders als bei `REQUIRES_NEW`).

> [!warning]
> `NESTED` braucht JDBC-Savepoints: Es funktioniert mit `DataSourceTransactionManager`/`JdbcTransactionManager`, aber standardmäßig nicht mit `JpaTransactionManager` und auch nicht mit JTA.
@describe: LoyaltyService, hervorgehoben, schickt SAVEPOINT an Transaktion #1: Sein Fehler rollt nur bis zu diesem Punkt zurück.

## @step:strict — Die anderen vier Propagations
| Propagation | Transaktion vorhanden | Keine Transaktion |
|---|---|---|
| `REQUIRED` | tritt bei | erzeugt eine |
| `REQUIRES_NEW` | suspendiert sie und erzeugt eine andere | erzeugt eine |
| `NESTED` | Savepoint darin | erzeugt eine |
| `SUPPORTS` | tritt bei | ohne Transaktion |
| `NOT_SUPPORTED` | suspendiert sie | ohne Transaktion |
| `MANDATORY` | tritt bei | **`IllegalTransactionStateException`** |
| `NEVER` | **`IllegalTransactionStateException`** | ohne Transaktion |

Der Test ruft `issueReceipt()` (`MANDATORY`) von außen auf, was fehlschlägt, und aus `bookAndIssueReceipt()` innerhalb einer Transaktion, was funktioniert. `exportReport()` (`NEVER`) scheitert umgekehrt.
@describe: StrictServices, hervorgehoben, erhält von BookingService einen Aufruf, der MANDATORY erfüllt, und einen anderen, der NEVER verletzt.

## @step:rules — rollbackFor und noRollbackFor
Die Standardregeln (Rollback bei `RuntimeException`/`Error`, Commit bei checked) passt du an mit:

- **`rollbackFor = InvoiceException.class`**: eine checked Exception, die **doch** zurückrollt.
- **`noRollbackFor = SoftWarningException.class`**: eine `RuntimeException`, die **nicht** zurückrollt (hier ein Hinweis, dass der Haftungsausschluss noch nicht unterschrieben ist; die Buchung wird trotzdem gespeichert).

Es gibt auch `rollbackForClassName` und `noRollbackForClassName`, mit dem Namen als Text. Verbreitet ist `rollbackFor = Exception.class`, damit jede Exception zurückrollt.

> [!exam]
> Die Regeln werden auf die Exception angewendet, die **den Proxy verlässt**. Fängst du sie in der Methode, zählt sie nicht.
@describe: InvoiceService, hervorgehoben an der Stelle von BookingService, schickt rollbackFor an Transaktion #1: Seine checked Exception rollt doch zurück.

## @step:self-call — Falle: Auch Propagation braucht den Proxy
`bookWithSelfAudit()` ruft `this.selfAudit()` auf, das `REQUIRES_NEW` hat. Es sieht so aus, als bekäme das Audit eine eigene Transaktion…

Nein: Der Aufruf über `this` geht nicht durch den Proxy, also **wird das Attribut ignoriert**. `selfAudit()` schreibt in der Transaktion der Buchung und verschwindet mit deren Rollback. Der Test beweist es: null Audits.

> [!key-idea]
> Propagation funktioniert nur zwischen **verschiedenen Beans**. Deshalb lebt das Audit in einem eigenen `AuditService`.
@describe: BookingService, hervorgehoben, hat nur Transaktion #1: Der interne Aufruf hat keine zweite erzeugt.

## @step:recap — Zusammenfassung
- **`REQUIRED`** (Standard): beitreten oder erzeugen; eine gemeinsame physische Transaktion.
- **`REQUIRES_NEW`**: suspendieren und eine andere erzeugen; committet eigenständig.
- **`NESTED`**: Savepoint; nur JDBC.
- **`SUPPORTS`, `NOT_SUPPORTED`, `MANDATORY`, `NEVER`**: je nachdem, ob eine Transaktion existiert.
- **`rollbackFor` / `noRollbackFor`** ändern die Standardregeln.
- **Fallen**: einen inneren `REQUIRED`-Fehler fangen → `UnexpectedRollbackException`; `this` ignoriert die Propagation.

> [!key-idea]
> Frag dich vor dem Annotieren: Wenn das hier fehlschlägt, was muss überleben?
@describe: Endansicht: BookingService, AuditService und LoyaltyService mit den beiden physischen Transaktionen und der Datenbank.
