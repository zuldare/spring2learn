---
title: Bean-Scopes
summary: Die Bestenliste der Box gibt es nur einmal für alle, aber jeder Athlet braucht seinen eigenen Timer. Wähle den Scope jeder Bean, finde heraus, warum ein Prototype in einem Singleton einfriert und wie ObjectProvider, @Lookup und Scoped Proxies das beheben.
minutes: 13
level: intermediate
recap:
  intent: Der Scope sagt, wie viele Instanzen einer Bean der Container erzeugt und wie lange sie leben. Singleton (der Standard) heißt eine pro Container; prototype eine neue bei jeder Anforderung; request und session eine pro HTTP-Request bzw. Session.
  pieces:
    - "`@Scope(\"singleton\" | \"prototype\" | \"request\" | \"session\" | \"application\")` oder die Konstanten in `ConfigurableBeanFactory` und `WebApplicationContext`"
    - "`@RequestScope`, `@SessionScope`, `@ApplicationScope`: Abkürzungen, die bereits `proxyMode = TARGET_CLASS` setzen"
    - "`ObjectProvider<T>` (oder `jakarta.inject.Provider<T>`): fragt den Container bei jeder Nutzung nach der Bean"
    - "`@Lookup`: Spring überschreibt eine Methode, damit sie eine frische Bean liefert"
    - "`@Lazy`: verzögert die Erzeugung eines Singletons bis zur ersten Nutzung"
  remember:
    - "Singleton = eine Instanz **pro Container** (nicht pro JVM wie beim GoF-Singleton-Muster)"
    - Singletons werden beim Start des Context erzeugt; Prototypes, wenn sie angefordert werden
    - Ein Singleton mit veränderlichem Zustand muss thread-safe sein; am besten hat er gar keinen Zustand
    - "Der Container verwaltet nicht das Ende eines Prototype: Er ruft weder `@PreDestroy` noch `destroy-method` auf"
    - "request, session und application gibt es nur in einem Web-Context"
    - "Um eine kurzlebige Bean in eine langlebige zu stecken, injiziere einen **Proxy** (`proxyMode`) oder einen `ObjectProvider`"
  traps:
    - "Einen Prototype per Konstruktor in einen Singleton zu injizieren erzeugt ihn **nur einmal**: Der Singleton nutzt immer denselben"
    - "`@Scope(\"request\")` ohne `proxyMode`, in einen Singleton injiziert, scheitert beim Start: Es gibt keinen aktiven Request"
    - "Das Schließen des Context zerstört keine Prototypes"
    - "`@Lazy` an der Klasse verzögert nur die Erzeugung; injiziert eine nicht-lazy Bean sie, wird sie trotzdem beim Start erzeugt (außer die Injektionsstelle ist ebenfalls `@Lazy`)"
  related:
    - ioc-container
    - bean-lifecycle
    - aop-concepts
quiz:
  - q: Was ist der Standard-Scope einer Spring-Bean und was bedeutet er?
    options:
      - prototype; eine neue Instanz pro Injection
      - singleton; eine Instanz pro Spring-Container
      - singleton; eine Instanz pro JVM
      - request; eine Instanz pro HTTP-Request
    answer: 1
    explain: Springs Singleton ist eine Instanz pro ApplicationContext. Startest du zwei Contexts in derselben JVM, hat jeder seine eigene, anders als beim GoF-Singleton-Muster.
  - q: CoachBoard (singleton) bekommt einen WodTimer (prototype) über seinen Konstruktor. Wie viele WodTimer-Objekte nutzt CoachBoard während der Laufzeit der Anwendung?
    options:
      - Eines; es wurde bei der Erzeugung des Singletons injiziert und nie wieder angefordert
      - Eines pro Aufruf seiner Methoden
      - Keines; ein Prototype kann nicht in einen Singleton injiziert werden
      - Eines pro Thread
    answer: 0
    explain: Die Injection passiert nur einmal, bei der Erzeugung des Singletons. Um jedes Mal einen neuen zu bekommen, musst du den Container erneut fragen, mit ObjectProvider, Provider, @Lookup oder einem Scoped Proxy.
  - q: Du schließt den Context mit close(). Bei welchen Beans wird die @PreDestroy-Methode aufgerufen?
    options:
      - Bei allen Beans, egal welcher Scope
      - Nur bei Prototypes
      - Nur bei Singletons (und Beans von Scopes, die ihre Zerstörung verwalten)
      - Bei keiner; @PreDestroy wird erst beim Stoppen der JVM aufgerufen
    answer: 2
    explain: Der Container erzeugt Prototypes, konfiguriert sie und übergibt sie dem Client, danach vergisst er sie. Sie aufzuräumen ist Aufgabe dessen, der sie angefordert hat.
  - q: Ein Singleton TraceController injiziert eine @Scope("request")-Bean ohne proxyMode. Was passiert beim Start der Webanwendung?
    options:
      - Es funktioniert; Spring erzeugt die Request-Bean beim Start
      - Spring stellt den Scope automatisch auf singleton um
      - Bis zum ersten Request wird null injiziert
      - Es scheitert, weil es bei der Erzeugung des Singletons keinen aktiven Request gibt, aus dem die Bean kommen könnte
    answer: 3
    explain: Ohne Proxy versucht Spring, die Request-Bean beim Start aufzulösen, und es läuft kein Request (es wirft eine Exception in der Art von "Scope 'request' is not active"). Mit proxyMode = TARGET_CLASS oder mit @RequestScope wird ein Proxy injiziert, der bei jedem Aufruf die Bean des aktuellen Requests sucht.
  - q: Was macht @Lookup an einer abstrakten Methode `protected abstract WodTimer newTimer()`?
    options:
      - Sucht die Bean WodTimer zur Compile-Zeit im Classpath
      - Spring generiert eine Unterklasse, die die Methode so implementiert, dass sie bei jedem Aufruf die WodTimer-Bean des Containers liefert
      - Markiert die Methode als optional
      - Macht die Klasse zum Prototype
    answer: 1
    explain: Das ist „Method Injection“. Spring überschreibt die Methode mit CGLIB, und jeder Aufruf macht getBean(WodTimer.class); ist die Bean ein Prototype, bekommst du jedes Mal einen neuen.
  - q: LazyReport trägt @Lazy und niemand injiziert sie. Wann wird sie erzeugt?
    options:
      - Wenn jemand den Container zum ersten Mal nach ihr fragt
      - Beim Start des Context, wie jeder Singleton
      - Nie; @Lazy-Beans muss man von Hand erzeugen
      - Bei jeder Anforderung, weil @Lazy prototype impliziert
    answer: 0
    explain: "@Lazy ändert nicht den Scope, sondern nur, wann der Singleton erzeugt wird. Vorsicht: Injiziert eine nicht-lazy Bean sie, wird sie beim Start erzeugt, um diese Abhängigkeit zu erfüllen, außer die Injektionsstelle ist ebenfalls @Lazy (dann wird ein Lazy-Proxy injiziert)."
---
## @step:singleton — Eine Bestenliste für alle
`Leaderboard` speichert die Bestzeit jedes Athleten. Es darf **nur eine** geben, geteilt von der ganzen Box. Das ist das Standardverhalten: **singleton**.

- Eine Instanz **pro Container**, erzeugt beim Start.
- Jede Bean, die sie injiziert, bekommt dieselbe.
- Alle Requests (und alle Threads) nutzen sie gleichzeitig.

> [!warning]
> Hat ein Singleton veränderlichen Zustand, muss er **thread-safe** sein. Deshalb nutzt `Leaderboard` eine `ConcurrentHashMap`. Am besten hält ein Service gar keinen requestbezogenen Zustand in seinen Feldern.
@describe: Der Athlet schickt record() an Leaderboard, markiert im Context: eine einzige, geteilte Bestenliste.

## @step:prototype — Ein Timer für jeden Athleten
Der Timer (`WodTimer`) ist anders: Er speichert, **wann ein bestimmter Athlet gestartet ist**. Wäre er ein Singleton, würde der zweite Athlet die Startzeit des ersten überschreiben.

Mit `@Scope("prototype")` (oder der Konstante `ConfigurableBeanFactory.SCOPE_PROTOTYPE`) erzeugt der Container **jedes Mal eine neue Instanz**, wenn jemand sie anfordert, ob per `getBean()` oder per Injection.

> [!key-idea]
> Singleton für Geteiltes ohne Gesprächszustand (Services, Repositories). Prototype für Objekte mit eigenem Zustand, die nicht geteilt werden dürfen.
@describe: Drei Timer, WodTimer #1, #2 und #3, gelb markiert: Jede Anforderung an den Container erzeugt einen neuen.

## @step:no-destroy — Niemand räumt Prototypes auf
Der Test fordert zwei Timer an und prüft, dass sie verschieden sind. Dann schließt er den Context … und `@PreDestroy` wird bei **keinem** der beiden aufgerufen.

Bei einem Prototype erzeugt der Container das Objekt, konfiguriert es (injiziert Abhängigkeiten, ruft `@PostConstruct` auf) und übergibt es dem Anfragenden. Danach **behält er keine Referenz**: Er kann nicht wissen, wann du es nicht mehr nutzt.

> [!exam]
> „Der Container verwaltet nicht den kompletten Lebenszyklus eines Prototype“ ist fast wörtlich die gesuchte Antwort. Hält er Ressourcen, die freigegeben werden müssen, ist das Aufräumen Sache des Clients.
@describe: Die drei Timer sind noch im Context, nicht markiert: Beim Schließen des Containers bekommt keiner den Destroy-Callback.

## @step:trap — Falle: ein Prototype in einem Singleton
`CoachBoard` ist ein Singleton und bekommt über seinen Konstruktor einen `WodTimer`. Es sieht so aus, als bekäme jeder Athlet seinen eigenen Timer, aber nein:

- Die Injection passiert **einmal**, bei der Erzeugung von `CoachBoard`.
- Ab dann liefert `timerForNextAthlete()` **immer dasselbe** Objekt.

Der Scope prototype bedeutet „jedes Mal ein neuer, wenn **der Container gefragt wird**“, und der Singleton hat nur einmal gefragt.

> [!exam]
> Das ist eine der häufigsten Fragen zu Scopes. Die Antwort: Du musst den Container bei jeder Nutzung erneut fragen (nächster Schritt).
@describe: CoachBoard und WodTimer #1, markiert. Ein Paket only once geht vom Timer zum Singleton: Er wurde ein einziges Mal injiziert.

## @step:provider — ObjectProvider: jedes Mal fragen
`HeatService` injiziert keinen Timer, sondern einen **`ObjectProvider<WodTimer>`**: einen Griff, um den Container nach Timern zu fragen, wann immer er will.

Jedes `timers.getObject()` ist ein `getBean()` im Kleinen, also bekommt jeder Athlet einen neuen (#2, #3 …). Außerdem gibt es `getIfAvailable()` und `getIfUnique()` für optionale Abhängigkeiten.

> [!spring]
> `jakarta.inject.Provider<T>` macht dasselbe mit dem JSR-330-Standard. Beide kommen in der Prüfung vor. Die „hässliche“ Alternative wäre, den `ApplicationContext` zu injizieren und `getBean()` aufzurufen, was deine Klasse an Spring koppelt.
@describe: HeatService, markiert, schickt zweimal getObject() und bekommt zwei verschiedene Timer, WodTimer #2 und #3, ebenfalls markiert.

## @step:lookup — @Lookup: Method Injection
Ein anderer Weg, ohne Spring-API in deinem Code: Deklariere eine Methode (sie darf abstrakt sein), die den gewünschten Typ liefert, und annotiere sie mit **`@Lookup`**.

Spring generiert eine Unterklasse (wieder CGLIB), die **diese Methode implementiert**, sodass sie jedes Mal `getBean(WodTimer.class)` aufruft. Das nennt man *Method Injection*.

> [!warning]
> Da es eine CGLIB-Unterklasse gibt, darf die Klasse nicht `final` und die Methode nicht `private` sein. `@Lookup` funktioniert nicht bei Beans, die mit `@Bean` erzeugt werden (dort steuert Spring die Instanziierung nicht).
@describe: LookupHeatService, markiert, schickt zweimal newTimer() und bekommt WodTimer #2 und WodTimer #3.

## @step:request-scope — request und session: ein Proxy davor
In einer Webanwendung gibt es an HTTP gebundene Scopes: **request** (einer pro Request), **session** (einer pro Session), **application** (einer pro `ServletContext`).

`RequestTrace` ist `@RequestScope`: Jeder Request hat seine eigene Kennung. Aber `TraceController` ist ein Singleton, erzeugt beim Start, wenn es keinen Request gibt. Was wird ihm injiziert?

Ein **Proxy**. `@RequestScope` entspricht `@Scope(value = "request", proxyMode = ScopedProxyMode.TARGET_CLASS)`. Der Controller behält den Proxy, und bei jedem Aufruf von `id()` sucht der Proxy das `RequestTrace` **des aktuellen Requests**.

> [!exam]
> Mit einem nackten `@Scope("request")` ohne `proxyMode` **scheitert** die Injection in einen Singleton **beim Start** ("Scope 'request' is not active"). Die Abkürzungen `@RequestScope` und `@SessionScope` bringen den Proxy schon mit.
@describe: Der Athlet schickt GET /api/trace an TraceController; der markierte Proxy RequestTrace reicht id() an das Objekt von Request 1 weiter. Das Objekt von Request 2 wartet rechts.

## @step:lazy — @Lazy: erst bei der ersten Nutzung erzeugen
Singletons werden beim Start erzeugt, also fallen Fehler früh auf. Aber eine teure, selten genutzte Bean (ein Monatsbericht) kann warten: **`@Lazy`** verzögert ihre Erzeugung, bis jemand nach ihr fragt.

- `@Lazy` ändert nicht den Scope: Es bleibt ein Singleton.
- Injiziert eine andere, **nicht** lazy Bean sie, wird sie beim Start erzeugt, um die Abhängigkeit zu erfüllen … außer die Injektionsstelle ist ebenfalls `@Lazy`, dann injiziert Spring einen Lazy-Proxy.

> [!spring]
> In Spring Boot kannst du mit `spring.main.lazy-initialization=true` alle Beans lazy machen. Das startet schneller, aber Konfigurationsfehler zeigen sich spät.
@describe: LazyReport, gelb markiert, erscheint im Context neben anderen Beans: Sie wird erst erzeugt, wenn jemand zum ersten Mal nach ihr fragt.

## @step:recap — Zusammenfassung
- **singleton** (Standard): einer pro Container, beim Start erzeugt, geteilt; am besten ohne Zustand.
- **prototype**: ein neuer pro Anforderung an den Container; Spring zerstört ihn nicht.
- **request / session / application**: nur im Web, und mit **Proxy**, wenn in etwas Langlebigeres injiziert.
- **Prototype in einem Singleton**: friert ein. Lösungen: `ObjectProvider`/`Provider`, `@Lookup`, Scoped Proxy.
- **`@Lazy`**: gleicher Scope, Erzeugung bei der ersten Nutzung.

> [!key-idea]
> Der Scope beantwortet eine Frage: Wie lange soll dieser Zustand leben und wer teilt ihn?
@describe: Endansicht: CoachBoard, HeatService und TraceController oben, die drei Timer darunter und der Proxy RequestTrace rechts.
