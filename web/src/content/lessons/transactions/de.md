---
title: Transaktionen
summary: Eine Box-Mitgliedschaft zu verlängern sind zwei Schreibvorgänge, die Mitgliedschaft verlängern und das Guthaben belasten, und sie gelingen zusammen oder gar nicht. Lass @Transactional für dich beginnen, committen und zurückrollen, und lerne, welche Exceptions ein Rollback auslösen, welche Attribute es gibt und wie man es testet.
minutes: 15
level: intermediate
recap:
  intent: "Eine Transaktion fasst mehrere Operationen zu einer atomaren Einheit zusammen: Entweder werden alle committet oder keine. In Spring deklarierst du sie mit `@Transactional`; ein Proxy beginnt die Transaktion über den `PlatformTransactionManager`, ruft deine Methode auf und committet, oder rollt zurück, wenn eine unchecked Exception herauskommt."
  pieces:
    - "`PlatformTransactionManager`: die Abstraktion (`DataSourceTransactionManager`/`JdbcTransactionManager`, `JpaTransactionManager`, `JtaTransactionManager`)"
    - "`@EnableTransactionManagement`: aktiviert `@Transactional` in reinem Spring; Spring Boot macht das selbst"
    - "`@Transactional` an einer Methode oder Klasse: `readOnly`, `isolation`, `timeout`, `propagation`, `rollbackFor`, `noRollbackFor`"
    - "`TransactionTemplate` und `TransactionStatus.setRollbackOnly()`: programmatische Transaktionen"
    - "In Tests rollt `@Transactional` am Ende zurück; `@Commit` oder `@Rollback(false)` zum Committen"
  remember:
    - "ACID: Atomarität, Konsistenz, Isolation und Dauerhaftigkeit"
    - "Standardmäßig gibt es ein Rollback bei `RuntimeException` und `Error`; bei **checked** Exceptions wird **committet**"
    - "`@Transactional` funktioniert über einen **Proxy**: Er fängt nur Aufrufe von außen an public Methoden ab"
    - "`@Transactional` an der Klasse gilt für alle ihre public Methoden; an einer Methode überschreibt es das der Klasse"
    - "Isolationslevel: `READ_UNCOMMITTED`, `READ_COMMITTED`, `REPEATABLE_READ`, `SERIALIZABLE` und `DEFAULT` (das der Datenbank)"
    - "Phänomene, die sie verhindern: Dirty Reads, Non-Repeatable Reads und Phantom Reads"
    - "Repositories nutzen die Verbindung der aktuellen Transaktion: Der Manager bindet sie an den Thread"
  traps:
    - "Eine checked Exception rollt die Transaktion **nicht** zurück: Was geschrieben wurde, wird committet (außer mit `rollbackFor`)"
    - "`this.method()` innerhalb derselben Klasse umgeht den Proxy: keine Transaktion"
    - "`@Transactional` an einer `private` Methode (oder einer Klasse ohne Proxy) wird ignoriert"
    - "`readOnly = true` ist ein **Hinweis** für Manager und Treiber; es verhindert Schreibzugriffe nicht in jedem Fall"
    - "Fängst du die Exception in der transaktionalen Methode und wirfst sie nicht weiter, wird committet"
  related:
    - tx-propagation
    - jdbc-template
    - aop-concepts
quiz:
  - q: Eine @Transactional-Methode wirft nach zwei UPDATEs eine IOException (checked). Was passiert mit den Änderungen?
    options:
      - Sie werden zurückgerollt, wie bei jeder Exception
      - Sie werden committet, weil standardmäßig nur RuntimeException und Error ein Rollback auslösen
      - Spring wirft UnexpectedRollbackException
      - Sie bleiben bis zur nächsten Transaktion ausstehend
    answer: 1
    explain: Das ist die Standardregel (von EJB geerbt). Um auch bei checked Exceptions zurückzurollen, nutzt du @Transactional(rollbackFor = IOException.class) oder rollbackFor = Exception.class.
  - q: Was sorgt tatsächlich dafür, dass @Transactional an einer Spring-Bean funktioniert?
    options:
      - Ein Java-Agent, der beim Laden der Klasse den Bytecode verändert
      - Ein Proxy, der die Bean umhüllt und Beginn und Ende der Transaktion an den PlatformTransactionManager delegiert
      - Der JDBC-Treiber, der die Annotation liest
      - Ein separater Thread, der die Methoden überwacht
    answer: 1
    explain: Standardmäßig nutzt Spring proxybasiertes AOP. Der Proxy bittet den Manager, die Transaktion zu beginnen, ruft deine Methode auf und committet oder rollt zurück. Deshalb sind interne Aufrufe und private Methoden nicht transaktional.
  - q: renewTwice() ist nicht @Transactional und ruft zweimal this.renew() auf, das es ist. Der zweite Aufruf schlägt fehl. Was bleibt in der Datenbank?
    options:
      - Nichts; Spring rollt beide Verlängerungen zurück
      - Nur die erste Verlängerung
      - Die erste Verlängerung vollständig und auch der erste Schreibvorgang der zweiten, weil es keine Transaktion gab
      - Spring scheitert beim Start wegen des internen Aufrufs
    answer: 2
    explain: this.renew() ist ein normaler Java-Aufruf, der nicht durch den Proxy geht. Es gibt also keine Transaktion und jedes Statement committet für sich (Auto-Commit). Der Beispieltest beweist es.
  - q: Welches Isolationslevel verhindert Dirty, Non-Repeatable und Phantom Reads?
    options:
      - READ_UNCOMMITTED
      - READ_COMMITTED
      - REPEATABLE_READ
      - SERIALIZABLE
    answer: 3
    explain: READ_COMMITTED verhindert Dirty Reads; REPEATABLE_READ zusätzlich Non-Repeatable Reads; SERIALIZABLE verhindert auch Phantoms, auf Kosten der Nebenläufigkeit. DEFAULT nutzt das Standardlevel der Datenbank.
  - q: Ein Test mit @SpringBootTest und @Transactional fügt eine Zeile ein. Was passiert mit ihr, wenn der Test endet?
    options:
      - Sie wird committet, wie in Produktion
      - Sie wird automatisch zurückgerollt; zum Committen brauchst du @Commit oder @Rollback(false)
      - Das hängt davon ab, ob der Test besteht oder fehlschlägt
      - Der Test kompiliert nicht, @Transactional ist in Tests nicht erlaubt
    answer: 1
    explain: Der TestContext von Spring öffnet pro Test eine Transaktion und rollt sie standardmäßig am Ende zurück. So startet jeder Test mit denselben Daten.
  - q: Brauchst du in einer Spring-Boot-Anwendung mit spring-boot-starter-jdbc @EnableTransactionManagement, damit @Transactional funktioniert?
    options:
      - Nein; die Auto-Configuration von Boot aktiviert das Transaktionsmanagement und erzeugt den PlatformTransactionManager
      - Ja, immer
      - Nur wenn du JPA nutzt
      - Nur in Tests
    answer: 0
    explain: Spring Boot erkennt eine DataSource und registriert einen JdbcTransactionManager (einen DataSourceTransactionManager) und die @Transactional-Infrastruktur. In reinem Spring brauchst du @EnableTransactionManagement und musst den Manager deklarieren.
---
## @step:problem — Zwei Schreibvorgänge, die zusammengehören
Leos Mitgliedschaft zu verlängern sind **zwei Schreibvorgänge**: Monate zu seiner Mitgliedschaft hinzufügen und den Preis von seinem Guthaben abziehen. Wenn der zweite fehlschlägt (zu wenig Guthaben), **darf der erste nicht bleiben**.

`ManualTxRenewalService` löst das von Hand: Es fordert beim `PlatformTransactionManager` eine Transaktion an, führt beide Schreibvorgänge aus, committet und rollt zurück, falls etwas schiefgeht.

> [!problem]
> Zwei Zeilen Geschäftslogik, eingepackt in `getTransaction`, `commit`, `rollback` und ein `try/catch`. Und dasselbe in jedem Service, der in die Datenbank schreibt.
@describe: Der Controller ruft renew() auf ManualTxRenewalService auf, rot hervorgehoben, das beim Transaktionsmanager, der mit der Datenbank verbunden ist, getTransaction() anfordert.

## @step:tx-manager — PlatformTransactionManager: die Abstraktion
Spring trennt, **was** du willst (eine Transaktion), davon, **wie** jede Technologie es umsetzt. Das Bauteil ist `PlatformTransactionManager`, mit einer Implementierung für jeden Fall:

- `DataSourceTransactionManager` / `JdbcTransactionManager`: JDBC (das nutzt dieses Beispiel).
- `JpaTransactionManager`: JPA/Hibernate.
- `JtaTransactionManager`: verteilte Transaktionen (JTA).

Der Manager schaltet das *Auto-Commit* der Verbindung ab, **bindet sie an den aktuellen Thread** (damit `JdbcTemplate` und die Repositories dieselbe nutzen) und ruft am Ende `commit` oder `rollback` auf.

> [!spring]
> In reinem Spring musst du einen Manager als `@Bean` deklarieren und `@EnableTransactionManagement` hinzufügen. **Spring Boot macht das selbst**, sobald es eine `DataSource` sieht: Der Test prüft, dass es einen `JdbcTransactionManager` gibt und dass der Service ein Proxy ist.
@describe: Der Transaktionsmanager, hervorgehoben, schickt setAutoCommit(false) an die Datenbank. Oben der Fluss Controller, Proxy und RenewalService; unten die beiden Repositories.

## @step:transactional — @Transactional: deklarativ
Mit `@Transactional` an `renew()` behält der Service nur seine Logik. Den Rest erledigt ein **Proxy** (derselbe Mechanismus wie in der AOP-Lektion):

1. Der Controller ruft `renew()` am Proxy auf.
2. Der Proxy bittet den Manager, eine Transaktion zu beginnen.
3. Er ruft deine Methode auf.
4. Läuft sie durch, **Commit**; wirft sie eine `RuntimeException` oder einen `Error`, **Rollback**.

`@Transactional` funktioniert an einer Methode oder an der Klasse (dann für alle ihre public Methoden); haben es beide, gewinnt die Methode.

> [!warning]
> Hier gelten die Fallen von AOP-Proxys: `this.renew()` aus derselben Klasse beginnt **keine** Transaktion, und an `private` Methoden wird die Annotation ignoriert. Der Test `selfInvocationRunsWithoutATransaction` beweist es.
@describe: Der Proxy von RenewalService und der Service selbst, hervorgehoben: Der Service enthält jetzt nur noch die beiden Schreibvorgänge.

## @step:request — Eine Verlängerung ohne genug Geld
Leo hat 50 € und versucht, einen Monat zu verlängern (79 €):

1. Der Proxy beginnt die Transaktion (`BEGIN`).
2. `extend()` fügt seiner Mitgliedschaft einen Monat hinzu.
3. `debit()` findet nicht genug Guthaben und wirft `InsufficientFundsException`, eine `RuntimeException`.
4. Der Proxy sieht die Exception und **rollt zurück**: Der hinzugefügte Monat verschwindet.

Der Test prüft es: Die Exception erreicht den Aufrufer, die Mitgliedschaft steht weiter bei 0 Monaten und das Guthaben bei 50 €.
@describe: Pakete durchlaufen den Fluss: renew(Leo) zum Proxy, BEGIN zum Manager, extend() zum Mitgliedschafts-Repository und ein fehlgeschlagenes debit() zum Guthaben-Repository; zuletzt geht ROLLBACK zurück zum Manager. Proxy und WalletRepository sind hervorgehoben.

## @step:checked — Falle: Checked Exceptions committen
`renewWithInvoice()` führt beide Schreibvorgänge aus und wirft dann `InvoiceException`, eine **checked** Exception. Rollback?

**Nein.** Die Standardregel (von EJB geerbt) lautet:

- `RuntimeException` und `Error` → **Rollback**.
- Checked Exceptions → **Commit** von allem, was getan wurde.

Der Test bestätigt, dass Ana einen Monat mehr und 79 € weniger hat, obwohl die Methode eine Exception geworfen hat. Ändern lässt sich das mit `@Transactional(rollbackFor = InvoiceException.class)`, das du in der nächsten Lektion siehst.

> [!exam]
> Zusammen mit der Self-Invocation die meistgefragte Transaktionsfalle. Eine weitere Variante: Wenn du die Exception in der Methode **fängst** und nicht weiterwirfst, erfährt der Proxy nichts davon und committet.
@describe: RenewalService, hervorgehoben, hat eine checked Exception geworfen, und trotzdem erreicht das COMMIT-Paket den Manager.

## @step:attributes — readOnly, isolation, timeout
`@Transactional` hat Attribute, um die Transaktion feinzujustieren:

- **`readOnly = true`**: ein **Hinweis**, dass nicht geschrieben wird. Manager und Treiber können optimieren (Hibernate überspringt das *Dirty Checking*), aber es ist kein garantiertes Verbot.
- **`isolation`**: was nebenläufige Transaktionen sehen können. `READ_UNCOMMITTED` (erlaubt Dirty Reads), `READ_COMMITTED` (verhindert Dirty Reads), `REPEATABLE_READ` (verhindert auch Non-Repeatable Reads), `SERIALIZABLE` (verhindert auch Phantoms). `DEFAULT` nutzt das der Datenbank.
- **`timeout`**: Sekunden, bevor die Transaktion zurückgerollt wird.
- **`propagation`**, **`rollbackFor`** und **`noRollbackFor`**: in der nächsten Lektion.

> [!exam]
> Ordne jedem Level zu, was es **verhindert**: Dirty → Non-Repeatable → Phantom, in dieser Reihenfolge. Mehr Isolation bedeutet weniger Nebenläufigkeit.
@describe: Proxy und Manager, hervorgehoben, tauschen die Attribute readOnly und isolation der Transaktion aus.

## @step:programmatic — TransactionTemplate: programmatisch
Manchmal willst du die Transaktion um ein bestimmtes Stück Code legen oder über ein Rollback entscheiden, ohne zu werfen. Dafür gibt es **`TransactionTemplate`** (Spring Boot konfiguriert es automatisch):

- `tx.execute(status -> { … })` beginnt die Transaktion, führt das Lambda aus und committet.
- Wirft das Lambda eine unchecked Exception, wird zurückgerollt.
- `status.setRollbackOnly()` markiert die Transaktion für ein **Rollback, ohne etwas zu werfen**: `tryRenew()` gibt `false` zurück und macht den bereits hinzugefügten Monat rückgängig.

> [!key-idea]
> Deklarativ (`@Transactional`) für 95 % der Fälle. Programmatisch, wenn du innerhalb einer Methode feine Kontrolle brauchst.
@describe: TransactionTemplate, hervorgehoben an der Stelle des Proxys, schickt execute() an den Manager und setRollbackOnly() Richtung Service.

## @step:testing — Transaktionen in Tests
Ein mit `@Transactional` annotierter Test (mit `@SpringBootTest`, `@DataJpaTest`, `@JdbcTest`…) läuft in einer Transaktion, die **am Ende zurückgerollt wird**. Jeder Test startet mit denselben Daten.

- `TestTransaction.isActive()` und `isFlaggedForRollback()` zeigen es.
- Damit ein Test **committet**, `@Commit` oder `@Rollback(false)`.
- `@JdbcTest` und `@DataJpaTest` sind von Haus aus transaktional.

> [!warning]
> Ist der Test transaktional, tritt der Service der Transaktion des Tests bei und du **siehst** sein echtes Commit oder Rollback **nicht**. Deshalb hat `RenewalServiceTest` kein `@Transactional` und setzt die Daten in einem `@BeforeEach` zurück.
@describe: Nur Manager, Repositories und Datenbank bleiben; der Manager, hervorgehoben, schickt ROLLBACK after test an die Datenbank.

## @step:recap — Zusammenfassung
- **`PlatformTransactionManager`** abstrahiert die Technologie; Boot erzeugt ihn und aktiviert `@Transactional`.
- **`@Transactional`** = Proxy: beginnt, ruft auf, committet oder rollt zurück.
- **Standard-Rollback**: `RuntimeException` und `Error`; checked → Commit.
- **Attribute**: `readOnly`, `isolation`, `timeout` (und `propagation`/`rollbackFor`, als Nächstes).
- **Programmatisch**: `TransactionTemplate`, `setRollbackOnly()`.
- **Transaktionale Tests**: Rollback am Ende.

> [!key-idea]
> Verhält sich eine Transaktion nicht wie erwartet, prüfe drei Dinge: Ging der Aufruf durch den Proxy? Welche Art von Exception kam heraus? Hat sie jemand gefangen?
@describe: Endansicht: Controller, Proxy und RenewalService oben; Transaktionsmanager und die beiden Repositories darunter, verbunden mit der Datenbank.
