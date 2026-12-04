---
title: Testen mit Spring Boot
summary: Um eine einzige Regel des Mitgliedschafts-Controllers zu testen, wurde die ganze Anwendung gestartet, samt echtem Bank-Gateway. Wähle den passenden Test, @SpringBootTest oder Slices wie @WebMvcTest, ersetze Beans mit @MockitoBean und teste mit MockMvc oder einem echten Server.
minutes: 15
level: intermediate
recap:
  intent: "Spring Boot ergänzt den TestContext um zwei Werkzeuge: `@SpringBootTest` lädt die ganze Anwendung (und findet dazu deine `@SpringBootApplication`), und *Test-Slices* (`@WebMvcTest`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`…) laden nur eine Schicht. `@MockitoBean` ersetzt ein Bean im Kontext durch einen Mockito-Mock."
  pieces:
    - "`@SpringBootTest(webEnvironment = MOCK | RANDOM_PORT | DEFINED_PORT | NONE)`"
    - "`@AutoConfigureMockMvc` + `MockMvc`; `TestRestTemplate`/`RestTestClient` + `@LocalServerPort` für einen echten Server"
    - "Slices: `@WebMvcTest(Controller.class)`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`"
    - "`@MockitoBean` und `@MockitoSpyBean` (Spring Framework 6.2+); früher `@MockBean`/`@SpyBean`"
    - "`@TestConfiguration`: zusätzliche Beans für Tests, vom Scanning nicht erfasst"
    - "`spring-boot-starter-test`: JUnit 5, AssertJ, Hamcrest, Mockito, JSONassert, JsonPath, Spring Test"
  remember:
    - "`@SpringBootTest` sucht aufwärts nach der Klasse mit `@SpringBootConfiguration` und startet den vollständigen Kontext mit Auto-Configuration"
    - "Das Standard-`webEnvironment` ist `MOCK`: ein Web-Kontext, aber **kein Server**; du testest mit `MockMvc`"
    - "`RANDOM_PORT` startet einen echten Server auf einem freien Port; du liest ihn mit `@LocalServerPort` aus"
    - "`@WebMvcTest` lädt Controller, `@ControllerAdvice`, Converter, Filter und `MockMvc`, aber **keine** `@Service`- oder `@Repository`-Klassen"
    - "`@MockitoBean` fügt ein Bean als Mock hinzu oder ersetzt es; nach jedem Test wird er zurückgesetzt"
    - "Auch Slices und `@SpringBootTest` werden gecacht; jedes abweichende `@MockitoBean` ändert den Cache-Schlüssel"
  traps:
    - "Braucht der Controller in einem `@WebMvcTest` einen Service und du mockst ihn nicht, **startet der Kontext nicht** (`NoSuchBeanDefinitionException`)"
    - "`@MockBean` ist seit Boot 3.4 deprecated und in Boot 4 entfernt: Das Gegenstück ist `@MockitoBean` (Package `org.springframework.test.context.bean.override.mockito`)"
    - "Mit `MockMvc` gibt es weder Server noch Netzwerk: Um Ports, TLS oder Container-Filter zu testen, brauchst du `RANDOM_PORT`"
    - "Ein `@SpringBootTest` mit `RANDOM_PORT` und `@Transactional` rollt das, was der Server tut, **nicht** zurück (es läuft in einem anderen Thread)"
    - "Eine verschachtelte `@TestConfiguration` wird automatisch erkannt; eine eigenständige (Top-Level) musst du mit `@Import` einbinden"
  related:
    - spring-test
    - spring-mvc
    - spring-data-jpa
quiz:
  - q: Was lädt @WebMvcTest(MembershipController.class)?
    options:
      - Die ganze Anwendung, inklusive Services und Repositories
      - Diesen Controller und die Spring-MVC-Infrastruktur (Advice, Converter, Filter, MockMvc), aber keine Services oder Repositories
      - Nur die Repositories
      - Einen echten Tomcat
    answer: 1
    explain: Es ist ein Test-Slice für die Web-Schicht. Die Abhängigkeiten des Controllers (Services) musst du als @MockitoBean bereitstellen oder importieren; fehlen sie, startet der Kontext nicht.
  - q: Was ist das Standard-webEnvironment von @SpringBootTest?
    options:
      - RANDOM_PORT
      - DEFINED_PORT
      - MOCK, ein Web-Kontext ohne echten Server
      - NONE
    answer: 2
    explain: Mit MOCK (Standard) wird ein WebApplicationContext mit einer Mock-Servlet-Umgebung erzeugt. Für Tests über echtes HTTP brauchst du RANDOM_PORT oder DEFINED_PORT.
  - q: Was bewirkt @MockitoBean PaymentGateway payments in einer @SpringBootTest-Klasse?
    options:
      - Es erzeugt einen Mock, der nur in der Testklasse existiert
      - Es deaktiviert das PaymentGateway
      - Es erzeugt einen Spy des echten Beans
      - Es registriert einen Mockito-Mock als Bean im Kontext und ersetzt das vorhandene PaymentGateway, sodass die Beans, die es nutzen, den Mock bekommen
    answer: 3
    explain: Anders als Mockito.mock() wirkt @MockitoBean auf den Spring-Kontext. Für einen Spy, der das echte Bean umhüllt, gibt es @MockitoSpyBean.
  - q: Welche Annotation ersetzt @MockBean in Spring Boot 4?
    options:
      - "@Mock"
      - "@MockitoBean"
      - "@InjectMocks"
      - "@TestBean"
    answer: 1
    explain: "@MockBean und @SpyBean wurden in Spring Boot 3.4 deprecated und in Boot 4 entfernt. Ihre Nachfolger, @MockitoBean und @MockitoSpyBean, leben im Spring Framework (spring-test). @TestBean gibt es auch, aber es ersetzt das Bean durch eines aus einer Factory-Methode, nicht durch einen Mock. In Prüfungen auf Basis von Boot 2–3 begegnet dir noch @MockBean."
  - q: Du willst die API mit echten HTTP-Requests gegen den Embedded Server testen. Was richtest du ein?
    options:
      - "@SpringBootTest(webEnvironment = RANDOM_PORT) mit TestRestTemplate (oder RestTestClient) und @LocalServerPort"
      - "@WebMvcTest"
      - "@DataJpaTest"
      - "@SpringBootTest mit MockMvc"
    answer: 0
    explain: RANDOM_PORT startet den Server auf einem freien Port. TestRestTemplate zeigt bereits auf localhost:{port}, also verwendest du relative Pfade.
  - q: Wofür ist @TestConfiguration da?
    options:
      - Um application.properties in Tests zu ersetzen
      - Um zusätzliche (oder ersetzende) Beans nur für Tests zu deklarieren, ohne dass der Component Scan der Anwendung sie erfasst
      - Um eine Klasse als Integrationstest zu markieren
      - Um die Auto-Configuration zu deaktivieren
    answer: 1
    explain: Eine im Test verschachtelte @TestConfiguration greift automatisch; eine Top-Level-Klasse bindest du mit @Import ein. Um ein Bean desselben Typs zu ersetzen, nimm @Primary oder ein @Bean mit demselben Namen (falls Overriding erlaubt ist).
---
## @step:problem — Die ganze Anwendung, um eine Sache zu testen
`EverythingTest` will eine Verlängerung der Mitgliedschaft prüfen. Dafür startet er mit `@SpringBootTest` **die ganze Anwendung**… inklusive `BankPaymentGateway`, das mit der Bank sprechen will und scheitert.

Zwei Probleme:

- Der Test hängt von einem **externen System** ab: Ohne Netzwerk schlägt er fehl, oder schlimmer, er bucht wirklich ab.
- Um eine einzige Controller-Regel zu prüfen, startet er alles, auch das, was er nicht braucht.

> [!problem]
> Ein guter Test kontrolliert seine externen Abhängigkeiten und lädt nur das, was er testet.
@describe: JUnit ruft renew("Ana") auf MembershipService auf, das charge() auf dem echten, rot hervorgehobenen Bank-Gateway aufruft und scheitert.

## @step:spring-boot-test — @SpringBootTest + MockMvc
`@SpringBootTest` ist der "vollständige" Integrationstest von Spring Boot:

- Er sucht vom Package des Tests aufwärts nach der Klasse mit `@SpringBootConfiguration` (deiner `@SpringBootApplication`).
- Er startet den Kontext **mit Auto-Configuration**, wie in Produktion.
- `webEnvironment = MOCK` (Standard): ein Web-Kontext, aber **kein echter Server**.

Mit **`@AutoConfigureMockMvc`** bekommst du ein `MockMvc`, um Requests ohne Netzwerk an das `DispatcherServlet` zu schicken: `mvc.perform(post(...)).andExpect(status().isOk())`.
@describe: Im Testkontext schickt JUnit perform(post) über MockMvc ab; Kontext und MockMvc sind hervorgehoben.

## @step:mockito-bean — @MockitoBean: ein Bean ersetzen
Damit die Bank nicht aufgerufen wird, **`@MockitoBean PaymentGateway payments`**:

- Erzeugt einen Mockito-Mock und **registriert ihn als Bean**, anstelle von `BankPaymentGateway`.
- Der echte `MembershipService` bekommt den Mock.
- `given(payments.charge(eq("Ana"), any())).willReturn(true)` legt die Antwort fest.
- Der Mock wird nach jedem Test **zurückgesetzt**.

> [!exam]
> `@MockBean` (Spring Boot) ist **seit Boot 3.4 deprecated und in Boot 4 entfernt**. Der Nachfolger ist `@MockitoBean`, der im Spring Framework lebt (`org.springframework.test.context.bean.override.mockito`). Um ein echtes Bean auszuspionieren: `@MockitoSpyBean`. Ist deine Prüfung die ältere Version, siehst du `@MockBean`: Die Idee ist dieselbe.
@describe: Der Request läuft durch das echte MockMvc, den Controller und den Service bis zum Gateway, das jetzt ein hervorgehobenes @MockitoBean ist und true antwortet.

## @step:web-slice — @WebMvcTest: nur die Web-Schicht
Oft willst du nur den **Controller** testen: Routen, Parameter, JSON, Statuscodes. **`@WebMvcTest(MembershipController.class)`** lädt nur die Web-Schicht:

- Diesen Controller, die `@ControllerAdvice`s, die Converter (Jackson), die Filter und ein `MockMvc`.
- **Keine** `@Service`-, `@Repository`- oder normalen `@Component`-Klassen.

Das ist viel schneller als `@SpringBootTest`. Für jede Schicht gibt es einen *Slice*: `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`…
@describe: Nur MockMvc und der hervorgehobene MembershipController sind im Testkontext; JUnit schickt GET /api/memberships/Ana ab.

## @step:mock-service — Im Slice sind Abhängigkeiten Mocks
`MembershipController` braucht einen `MembershipService`, aber der Web-Slice lädt ihn nicht. Tust du nichts, **startet der Kontext nicht**: `NoSuchBeanDefinitionException`.

Deshalb deklariert der Test **`@MockitoBean MembershipService memberships`** und legt fest, was er jeweils zurückgibt: eine Mitgliedschaft, ein `Optional.empty()` für den 404 oder eine Exception für den 402. Mit `verify(memberships).renew("Leo")` prüft er, dass der Controller den Service aufgerufen hat.

> [!exam]
> "Mein `@WebMvcTest` startet nicht" heißt fast immer: Für eine Abhängigkeit des Controllers fehlt ein `@MockitoBean`.
@describe: Der Controller ruft das hervorgehobene @MockitoBean des Service auf, das antwortet, was mit given(...).willReturn(...) vorbereitet wurde.

## @step:real-server — Ein echter Server: RANDOM_PORT
Um mit **echtem HTTP** zu testen (Container-Filter, vollständige Serialisierung, der Port…):

- `@SpringBootTest(webEnvironment = RANDOM_PORT)` startet den **Embedded Tomcat** auf einem freien Port (`DEFINED_PORT` nutzt `server.port`).
- `@LocalServerPort int port` liefert dir den gewählten Port.
- **`TestRestTemplate`** (mit `@AutoConfigureTestRestTemplate` in Boot 4) zeigt bereits auf `http://localhost:{port}`, also nutzt du relative Pfade. In Boot 4 gibt es außerdem `RestTestClient`.

> [!warning]
> Mit einem echten Server wird der Request in **einem anderen Thread** verarbeitet. Ein `@Transactional` am Test umschließt nicht, was der Server tut, also gibt es kein automatisches Rollback.
@describe: JUnit nutzt das hervorgehobene TestRestTemplate, das den Request per HTTP an den Port des Embedded Servers schickt und den Controller erreicht.

## @step:test-configuration — @TestConfiguration: Beans nur für Tests
In `RealServerTest` ist die Bank kein Mock, sondern ein handgeschriebener **Fake**: Er genehmigt Abbuchungen unter 100 €. Er wird in einer **`@TestConfiguration`**-Klasse deklariert:

- Sie fügt dem Testkontext Beans hinzu (hier mit `@Primary`, um gegen `BankPaymentGateway` zu gewinnen).
- Der Component Scan der Anwendung erfasst sie **nicht**, also verschmutzt sie weder andere Tests noch die App.
- Verschachtelt und `static` greift sie automatisch; ist sie Top-Level, bindest du sie mit `@Import` ein.
@describe: Der Service ruft die hervorgehobene Fake-Bank der @TestConfiguration auf, die dank @Primary gegen das echte Gateway gewinnt.

## @step:slices — Weitere Slices: @JsonTest und Co.
Jede Schicht hat ihren *Slice*, der nur die eigenen Teile lädt:

| Slice | Lädt |
|---|---|
| `@WebMvcTest` | Controller, Advice, Converter, `MockMvc` |
| `@DataJpaTest` | Entities, Repositories, eingebettete DB, Rollback |
| `@JdbcTest` | `DataSource`, `JdbcTemplate`, Skripte, Rollback |
| `@JsonTest` | Jackson wie von Boot konfiguriert, `JacksonTester` |
| `@RestClientTest` | REST-Clients und `MockRestServiceServer` |

`MembershipJsonTest` nutzt `@JsonTest` und einen **`JacksonTester`**, um zu prüfen, dass das Datum als `"2026-12-28"` herauskommt und das JSON wieder zum selben Objekt wird.

> [!spring]
> `spring-boot-starter-test` bringt JUnit 5, AssertJ, Hamcrest, Mockito, JSONassert, JsonPath und Spring Test mit: alles, was diese Beispiele verwenden.
@describe: JUnit nutzt den hervorgehobenen JacksonTester, um JSON in einem Kontext zu schreiben und zu lesen, der nur enthält, was Jackson braucht.

## @step:recap — Zusammenfassung
- **`@SpringBootTest`**: die ganze Anwendung; `MOCK` (Standard, mit `MockMvc`) oder `RANDOM_PORT` (echter Server, `TestRestTemplate`, `@LocalServerPort`).
- **Slices** (`@WebMvcTest`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`): eine Schicht, schneller.
- **`@MockitoBean`** ersetzt Beans durch Mocks (früher `@MockBean`); **`@MockitoSpyBean`** spioniert sie aus.
- **`@TestConfiguration`**: Beans nur für Tests.
- Startet ein Slice nicht, fehlt ein Mock für eine Abhängigkeit.

> [!key-idea]
> Wähle den kleinsten Test, der prüft, was du willst: Unit-Test, Slice oder `@SpringBootTest`, in dieser Reihenfolge.
@describe: Gesamtansicht: das echte MockMvc, Controller und Service, und das durch einen Mock ersetzte Gateway im Testkontext.
