---
title: Testen mit Spring
summary: Jeder Test der Bestenliste der Box baute seinen eigenen Spring-Kontext von Hand. Unterscheide Unit-Tests von Integrationstests, lass den TestContext von Spring den Kontext erzeugen, injizieren und cachen, und steuere Profile, Properties, SQL-Daten und Rollback mit Annotationen.
minutes: 14
level: intermediate
recap:
  intent: "Das *TestContext Framework* von Spring verwaltet den `ApplicationContext` von Integrationstests: Es erzeugt ihn aus der Konfiguration, die du deklarierst, injiziert Beans in die Testklasse, **cacht** ihn, um ihn in Klassen mit derselben Konfiguration wiederzuverwenden, und wendet Transaktionen, SQL-Skripte, Profile und Properties über Annotationen an."
  pieces:
    - "`@ExtendWith(SpringExtension.class)` + `@ContextConfiguration(classes = …)` = `@SpringJUnitConfig(…)`"
    - "`@SpringJUnitWebConfig` für Web-Kontexte (`WebApplicationContext`)"
    - "`@ActiveProfiles`, `@TestPropertySource(properties = …, locations = …)`"
    - "`@Sql(scripts, executionPhase)`, `@SqlConfig`, `@SqlGroup`"
    - "`@Transactional` in Tests (standardmäßig Rollback), `@Commit`, `@Rollback`, `@BeforeTransaction`/`@AfterTransaction`"
    - "`@DirtiesContext(classMode, methodMode)`"
  remember:
    - "Ein **Unit**-Test: eine isolierte Klasse, gemockte Abhängigkeiten (Mockito), kein Spring. Ein **Integrations**test: mehrere echte Bauteile zusammen, mit einem Spring-Kontext"
    - "Der Kontext wird **gecacht** und in Testklassen mit demselben Schlüssel wiederverwendet: Konfigurationsklassen, Profile, Properties, Initializer…"
    - "Andere Profile oder Properties erzeugen einen **weiteren** Cache-Eintrag (einen weiteren Kontext, langsamer)"
    - "`@DirtiesContext` markiert den Kontext als verschmutzt: Er wird geschlossen und der nächste Test bekommt einen neuen"
    - "Ohne Klassen in `@ContextConfiguration` sucht Spring nach mit `@Configuration` annotierten `static` verschachtelten Klassen"
    - "`@Sql` läuft standardmäßig **vor** jeder Methode, innerhalb der Testtransaktion, falls es eine gibt"
    - "`@TestPropertySource` hat höhere Priorität als jede andere Property-Quelle"
  traps:
    - "Ein `@Transactional`-Test rollt seine Änderungen am Ende zurück, auch die von `@Sql`"
    - "Zu viel `@DirtiesContext` macht den Cache zunichte und die Tests langsam"
    - "Ein Test, der Spring braucht, um eine Geschäftsregel zu prüfen, bedeutet meist, dass ein Unit-Test fehlt"
    - "`@ContextConfiguration` allein reicht in JUnit 5 nicht: Du brauchst die `SpringExtension` (oder `@SpringJUnitConfig`)"
  related:
    - boot-test
    - transactions
    - properties-profiles
quiz:
  - q: Was ist @SpringJUnitConfig(LeaderboardConfig.class)?
    options:
      - Ein Alias für @SpringBootTest
      - Die Kombination aus @ExtendWith(SpringExtension.class) und @ContextConfiguration(classes = LeaderboardConfig.class)
      - Eine JUnit-5-Annotation, die nicht von Spring abhängt
      - Eine Möglichkeit, Mocks aller Beans zu erzeugen
    answer: 1
    explain: Es ist eine zusammengesetzte Annotation. Die SpringExtension bindet das TestContext Framework in JUnit 5 ein und @ContextConfiguration sagt, welche Konfiguration geladen wird. Es startet nichts von Spring Boot.
  - q: Zwei Testklassen nutzen genau dieselbe Konfiguration, dieselben Profile und Properties. Wie viele Kontexte erzeugt Spring?
    options:
      - Einen; er wird gecacht und wiederverwendet
      - Zwei, einen pro Klasse
      - Einen pro Testmethode
      - Das hängt von der alphabetischen Reihenfolge ab
    answer: 0
    explain: Das TestContext Framework hält Kontexte in einem statischen Cache (pro JVM), dessen Schlüssel Konfiguration, aktive Profile, Test-Properties usw. umfasst. Gleicher Schlüssel, gleicher Kontext.
  - q: Wofür ist @DirtiesContext da?
    options:
      - Um die Datenbank nach jedem Test zu leeren
      - Um den Kontext-Cache global abzuschalten
      - Um zu sagen, dass der Test den Kontext verändert hat, sodass er geschlossen wird und der nächste Test einen neuen nutzt
      - Um die Transaktion zurückzurollen
    answer: 2
    explain: Verändert ein Test den Zustand einer Singleton-Bean (oder des Kontexts), könnte der nächste betroffen sein. @DirtiesContext verhindert das, auf Kosten eines neu erzeugten Kontexts. Es gilt für Klasse oder Methode, vorher oder nachher.
  - q: Eine Testmethode trägt @Sql("/fran-results.sql") und @Transactional. Was passiert mit den vom Skript eingefügten Zeilen, wenn der Test endet?
    options:
      - Sie bleiben in der Datenbank
      - Sie werden mit einem automatischen DELETE entfernt
      - Der Test schlägt fehl, weil @Sql und @Transactional nicht kompatibel sind
      - Sie werden zurückgerollt, weil das Skript in der Testtransaktion läuft, die zurückgerollt wird
    answer: 3
    explain: Standardmäßig läuft @Sql vor der Methode und innerhalb der vom Test verwalteten Transaktion. Beim Rollback wird alles rückgängig gemacht. Mit @Commit blieben sie erhalten.
  - q: Was kennzeichnet einen Unit-Test im Vergleich zu einem Integrationstest?
    options:
      - Ein Unit-Test nutzt immer @SpringBootTest
      - Ein Unit-Test prüft eine isolierte Klasse und ersetzt ihre Abhängigkeiten durch Doubles (zum Beispiel Mockito-Mocks), ohne Spring zu starten
      - Ein Unit-Test braucht eine echte Datenbank
      - In Spring gibt es keinen Unterschied
    answer: 1
    explain: Unit-Tests sind schnell und präzise; Integrationstests prüfen, ob die echten Bauteile zusammenpassen (Konfiguration, Datenbank, Transaktionen). Du brauchst beide.
  - q: Eine Testklasse nutzt @SpringJUnitConfig ohne Klassen. Woher nimmt Spring die Konfiguration?
    options:
      - Aus mit @Configuration annotierten static verschachtelten Klassen innerhalb der Testklasse
      - Aus application.properties
      - Es scannt den gesamten Classpath
      - Es scheitert immer
    answer: 0
    explain: Hat @ContextConfiguration weder classes noch locations, sucht Spring nach statischen verschachtelten Konfigurationsklassen. Praktisch für Tests mit einer kleinen eigenen Konfiguration.
---
## @step:problem — Ein handgebauter Kontext in jedem Test
`ManualContextTest` testet die Bestenliste der Box so:

1. Es erzeugt von Hand einen `AnnotationConfigApplicationContext`.
2. Es aktiviert das Profil, registriert die Konfiguration und startet ihn.
3. Es holt den Service mit `getBean`.
4. Am Ende schließt es ihn.

Das funktioniert, wird aber in jedem Test wiederholt und **startet** vor allem **jedes Mal einen neuen Kontext**. Bei Hunderten von Tests explodiert die Laufzeit.

> [!problem]
> Den Kontext auf- und abzubauen ist nicht das, was du testen willst. Und die meisten Tests könnten sich denselben Kontext teilen.
@describe: JUnit ruft einen handgebauten Kontext auf, rot hervorgehoben, der in jedem Test aufgebaut, gestartet und geschlossen wird.

## @step:unit — Zuerst: Brauchst du Spring?
Nicht jeder Test braucht einen Kontext. **`LeaderboardServiceUnitTest`** testet `LeaderboardService` **isoliert**:

- Das Repository ist ein **Mockito-Mock**: `mock(ResultRepository.class)`.
- `when(...).thenReturn(...)` bereitet Antworten vor; `verify(..., never())` prüft Interaktionen.
- `new LeaderboardService(mock, clock, 3)`: reines Java, Millisekunden.

Dank Constructor Injection wird die Klasse ohne Spring getestet. Das ist ein **Unit-Test**. Ein **Integrationstest** prüft, ob mehrere echte Bauteile zusammenpassen: Konfiguration, Datenbank, Transaktionen. Dafür brauchst du Spring.

> [!key-idea]
> Viele schnelle Unit-Tests für die Logik; weniger Integrationstests für die Verdrahtung. Die Prüfung fragt nach dem Unterschied.
@describe: JUnit ruft podium("Fran") auf LeaderboardService auf, der einen ResultRepository-Mock abfragt; beide sind hervorgehoben und es gibt keinen Spring-Kontext.

## @step:junit-config — @SpringJUnitConfig und die SpringExtension
Bei Integrationstests übernimmt das **TestContext Framework** von Spring die Arbeit:

- **`@ExtendWith(SpringExtension.class)`** verbindet Spring mit JUnit 5.
- **`@ContextConfiguration(classes = LeaderboardConfig.class)`** sagt, welche Konfiguration geladen wird.
- **`@SpringJUnitConfig(LeaderboardConfig.class)`** kombiniert beides.

Der `TestContextManager` erzeugt den Kontext (oder holt ihn aus dem Cache) und **injiziert**, was du mit `@Autowired` anforderst, in die Testklasse, wie in jede Bean.

> [!exam]
> In JUnit 5 **bewirkt** `@ContextConfiguration` allein **nichts**: Die Extension fehlt. Für Web gibt es `@SpringJUnitWebConfig`. Nichts davon ist Spring Boot: Es funktioniert mit reinem Spring.
@describe: JUnit übergibt @SpringJUnitConfig an die SpringExtension, die den TestContextManager bittet, den Test vorzubereiten; beide sind hervorgehoben.

## @step:cache — Der Kontext-Cache
Einen Kontext zu starten ist teuer, deshalb **cacht** das Framework sie (im Speicher, für den gesamten Lauf der Test-JVM):

- Der **Schlüssel** ist die gesamte Konfiguration: Klassen, aktive Profile, Test-Properties, Initializer, Customizer…
- Eine andere Testklasse mit **demselben Schlüssel** bekommt **denselben Kontext**, bereits gestartet.

`FirstCachedTest` und `SecondCachedTest` nutzen dieselbe Konfiguration. Eine Bean zählt, wie oft sie erzeugt wurde, und beide Tests sehen `1`.

> [!warning]
> Jede andere Kombination aus Profilen oder Properties erzeugt einen **weiteren** Cache-Eintrag. Gruppiere deine Tests nach Konfiguration, damit du nicht mehr Kontexte startest als nötig.
@describe: Der Kontext-Cache, hervorgehoben, gibt den bereits erzeugten Kontext #1 zurück: gleicher Schlüssel, er wird wiederverwendet.

## @step:dirties — @DirtiesContext: den Kontext wegwerfen
**Verändert** ein Test den Zustand des Kontexts (ein Singleton, das Daten hält, eine geänderte Property…), könnten die nächsten betroffen sein. **`@DirtiesContext`** markiert den Kontext als verschmutzt: Er wird geschlossen und aus dem Cache entfernt, und der nächste Test bekommt **einen neuen**.

In `DirtiesContextTest` schreibt die erste Methode in eine geteilte Bean und trägt `@DirtiesContext`; die zweite bekommt eine leere Bean und der Kontextzähler steht bei `2`.

Es steht an der Klasse oder der Methode, und du wählst den Zeitpunkt (`classMode`, `methodMode`: vorher oder nachher).

> [!exam]
> `@DirtiesContext` ist das Werkzeug für geteilten Zustand, aber jede Verwendung kostet einen Kontextstart. Setz es sparsam ein.
@describe: Kontext #2 erscheint, hervorgehoben: Nach @DirtiesContext erzeugt der Cache einen neuen.

## @step:profiles — @ActiveProfiles und @TestPropertySource
Zwei Annotationen, um den Testkontext anzupassen:

- **`@ActiveProfiles("test")`**: aktiviert Profile. Hier wählt es die feste Uhr (`@Profile("test")`), damit der Titel nicht vom heutigen Datum abhängt.
- **`@TestPropertySource(properties = "leaderboard.size=2")`**: fügt Properties mit **höchster Priorität** hinzu. Es akzeptiert auch `locations = "classpath:test.properties"`.

Beide sind Teil des **Cache-Schlüssels**: Ein Test mit anderen Profilen oder Properties nutzt einen anderen Kontext.
@describe: Der TestContextManager schickt dem Cache, hervorgehoben, den Schlüssel aus Klassen, Profilen und Properties.

## @step:sql — @Sql und Rollback
Um Daten vorzubereiten, führt **`@Sql("/fran-results.sql")`** ein Skript **vor** der Methode aus (mit `executionPhase = AFTER_TEST_METHOD` danach).

Mit **`@Transactional`** am Test landen das Skript und alles, was der Test tut, in einer Transaktion, die am Ende **zurückgerollt** wird. Deshalb findet der zweite Test die Tabelle leer vor.

> [!spring]
> Für die Testtransaktion nutzt das Framework den `PlatformTransactionManager` des Kontexts (hier einen in `LeaderboardConfig` deklarierten `DataSourceTransactionManager`). `@Commit` oder `@Rollback(false)` committen sie.
@describe: Das Skript fran-results.sql, hervorgehoben, fügt Daten in Kontext #1 ein, und am Ende des Tests erfolgt ein ROLLBACK.

## @step:nested — Verschachtelte Konfiguration
`DirtiesContextTest` trägt `@SpringJUnitConfig` **ohne Klassen**. Woher kommt die Konfiguration?

Aus der **`static` verschachtelten** Klasse, die mit `@Configuration` annotiert ist. Nennt `@ContextConfiguration` weder `classes` noch `locations`, sucht Spring in der Testklasse nach verschachtelten Konfigurationen. Praktisch für Tests mit einer kleinen eigenen Konfiguration.

> [!exam]
> Die verschachtelte Klasse muss **`static`** sein. Und gibst du `classes` an, werden verschachtelte ignoriert.
@describe: Der TestContextManager, hervorgehoben, erhält die Konfiguration aus einer statischen Klasse, die im Test selbst verschachtelt ist.

## @step:recap — Zusammenfassung
- **Unit** (Mockito, ohne Spring) versus **Integration** (echter Kontext).
- **`@SpringJUnitConfig`** = `SpringExtension` + `@ContextConfiguration`; Beans werden in den Test injiziert.
- **Kontext-Cache** nach Schlüssel (Klassen, Profile, Properties…); **`@DirtiesContext`** invalidiert ihn.
- **`@ActiveProfiles`**, **`@TestPropertySource`** (höchste Priorität).
- **`@Sql`** + **`@Transactional`** → vorbereitete Daten und Rollback.
- Ohne Klassen: **`static` verschachtelte Konfiguration**.

> [!key-idea]
> Einen guten Integrationstest schreibst du mit Annotationen; um den Lebenszyklus des Kontexts kümmert sich das TestContext Framework.
@describe: Endansicht: JUnit, die SpringExtension, der TestContextManager und der Cache mit seinen zwei Kontexten; darunter der Unit-Test mit seinem Mock und das SQL-Skript.
