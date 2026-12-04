---
title: Lebenszyklus einer Bean
summary: Die Türsteuerung der Box wollte schon im Konstruktor öffnen, bevor sie eine Uhr hatte. Geh die Phasen durch, die jede Bean durchläuft, vom Rezept bis zur Zerstörung, und die genaue Callback-Reihenfolge, nach der die Prüfung fragt.
minutes: 14
level: intermediate
recap:
  intent: "Spring erzeugt jede Bean in einer festen Reihenfolge: Zuerst passt es die Rezepte an (BeanFactoryPostProcessor), dann instanziiert es, injiziert, ruft die Aware-Interfaces auf, schickt die Bean vor und nach der Initialisierung durch die BeanPostProcessors und zerstört sie beim Herunterfahren. Wenn du weißt, was in jeder Phase passiert, weißt du, wohin was gehört."
  pieces:
    - "`BeanFactoryPostProcessor`: ändert **Definitionen**, bevor Beans erzeugt werden (z. B. `PropertySourcesPlaceholderConfigurer`)"
    - "`BeanPostProcessor`: `postProcessBeforeInitialization` und `postProcessAfterInitialization`, für **jede** Bean"
    - "Initialisierung: `@PostConstruct` → `InitializingBean.afterPropertiesSet()` → `@Bean(initMethod)`"
    - "Zerstörung: `@PreDestroy` → `DisposableBean.destroy()` → `@Bean(destroyMethod)`"
    - "`Aware`-Interfaces: `BeanNameAware`, `BeanFactoryAware`, `ApplicationContextAware`"
  remember:
    - "Vollständige Reihenfolge: Definitionen → BFPP → Konstruktor → Injection → Aware → BPP before → Init (`@PostConstruct`, `afterPropertiesSet`, `initMethod`) → BPP after → bereit → Zerstörung (`@PreDestroy`, `destroy`, `destroyMethod`)"
    - "Im Konstruktor gibt es noch keine Setter- oder Field-Injection: Startarbeit gehört in `@PostConstruct`"
    - "`@PostConstruct` wird von einem BeanPostProcessor ausgeführt (`CommonAnnotationBeanPostProcessor`); `@Autowired` von einem anderen (`AutowiredAnnotationBeanPostProcessor`)"
    - "Proxies für AOP und `@Transactional` entstehen in `postProcessAfterInitialization`: Der Context behält den Proxy, nicht dein Objekt"
    - "`@Bean`-Methoden, die BFPPs (und am besten auch BPPs) liefern, werden `static` deklariert"
    - "`@PostConstruct` und `@PreDestroy` kommen aus Jakarta (`jakarta.annotation`), nicht aus Spring"
  traps:
    - "Ein BFPP arbeitet mit Definitionen, nicht mit Instanzen: Ruft er `getBean()` auf, erzeugt er Beans zu früh, und sie umgehen die BPPs"
    - "Prototypes bekommen keine Destroy-Callbacks"
    - "Mit `@Bean` wird eine öffentliche Methode `close()` oder `shutdown()` als **abgeleitete** Destroy-Methode genutzt, auch wenn du sie nicht deklarierst"
    - "Startlogik im Konstruktor aufzurufen, wenn die Abhängigkeiten per Setter kommen, ergibt eine `NullPointerException`"
  related:
    - java-config
    - bean-scopes
    - aop-concepts
quiz:
  - q: In welcher Reihenfolge werden die Initialisierungsmethoden einer Bean aufgerufen, die alle drei Mechanismen nutzt?
    options:
      - initMethod → afterPropertiesSet → @PostConstruct
      - "@PostConstruct → afterPropertiesSet → initMethod"
      - afterPropertiesSet → @PostConstruct → initMethod
      - Die Reihenfolge ist undefiniert
    answer: 1
    explain: Zuerst die Annotation (von einem BeanPostProcessor in der Phase „before initialization“ verarbeitet), dann das Interface InitializingBean und schließlich die in @Bean(initMethod) deklarierte Methode. Die Zerstörung folgt demselben Muster, Annotation, Interface und deklarierte Methode.
  - q: Was unterscheidet einen BeanFactoryPostProcessor von einem BeanPostProcessor?
    options:
      - Nichts, der eine ist ein Alias des anderen
      - Der BFPP funktioniert nur in Spring Boot
      - Der BPP läuft einmal und der BFPP einmal pro Bean
      - Der BFPP arbeitet auf Bean-Definitionen, bevor irgendeine Bean erzeugt wird; der BPP auf jeder Instanz, vor und nach ihrer Initialisierung
    answer: 3
    explain: Ein BFPP ändert die „Rezepte“ (Properties, Scope, ${…}-Platzhalter). Ein BPP bekommt jedes Objekt nach seiner Erzeugung und kann es ändern oder ersetzen, zum Beispiel durch einen Proxy.
  - q: In welcher Phase erzeugt Spring den Proxy für eine Bean mit @Transactional-Methoden?
    options:
      - Im Konstruktor der Bean
      - In einem BeanFactoryPostProcessor
      - In postProcessAfterInitialization eines BeanPostProcessors
      - Zur Compile-Zeit, mit einem Maven-Plugin
    answer: 2
    explain: Die Auto-Proxy-Creators von AOP sind BeanPostProcessors, die nach der Initialisierung der Bean an ihrer Stelle einen Proxy liefern. Deshalb wird der Proxy injiziert.
  - q: "Eine Bean bekommt ihre Clock über einen @Autowired-Setter und ruft in ihrem Konstruktor LocalTime.now(clock) auf. Was passiert?"
    options:
      - Es funktioniert, Spring injiziert vor dem Aufruf des Konstruktors
      - NullPointerException beim Erzeugen der Bean, weil die Setter-Injection nach dem Konstruktor passiert
      - Spring erkennt das Problem und ordnet die Aufrufe um
      - Es wird die Standard-Systemuhr genutzt
    answer: 1
    explain: Zuerst wird die Bean instanziiert (Konstruktor), dann werden Setter und Felder injiziert. Logik, die Abhängigkeiten braucht, gehört in @PostConstruct, oder die Abhängigkeiten kommen über den Konstruktor.
  - q: Warum empfiehlt es sich, die @Bean-Methode, die einen BeanFactoryPostProcessor liefert, als static zu deklarieren?
    options:
      - Damit es nur einen pro JVM gibt
      - Weil statische Methoden schneller sind
      - Damit Spring ihn erzeugen kann, ohne zuerst seine @Configuration-Klasse zu instanziieren, die sonst zu früh erzeugt würde
      - Es ist Pflicht, sonst kompiliert es nicht
    answer: 2
    explain: BFPPs laufen vor jeder normalen Bean. Ist die Methode nicht static, muss die Konfigurationsklasse zu früh erzeugt werden und verliert die Verarbeitung von @Autowired und @Value; Spring loggt dazu eine Warnung.
  - q: Du schließt den Context. In welcher Reihenfolge werden die Destroy-Callbacks eines Singletons aufgerufen, der alle drei nutzt?
    options:
      - "@PreDestroy → DisposableBean.destroy() → destroyMethod"
      - destroyMethod → destroy() → @PreDestroy
      - destroy() → @PreDestroy → destroyMethod
      - Nur einer der drei wird aufgerufen
    answer: 0
    explain: Dieselbe Reihenfolge wie bei der Initialisierung, Annotation, Interface und deklarierte Methode. Und denk daran, dass bei Prototypes keiner davon aufgerufen wird.
---
## @step:problem — Die Tür öffnen, bevor es eine Uhr gibt
Die Türsteuerung der Box (`EagerDoor`) muss festhalten, um wie viel Uhr sie öffnet. Sie bekommt die `Clock` über einen `@Autowired`-**Setter** und ruft in ihrem **Konstruktor** `LocalTime.now(clock)` auf.

Ergebnis: `NullPointerException` beim Start. Wenn der Konstruktor läuft, hat Spring noch **nichts injiziert**: Der Setter wird danach aufgerufen.

> [!problem]
> Du brauchst einen Moment „die Bean hat jetzt alle Abhängigkeiten, initialisiere dich“. Diesen Moment gibt es, aber um ihn zu nutzen, musst du die Phasen des Lebenszyklus kennen.
@describe: EagerDoor, rot, bekommt die Clock zu spät: Das Paket too late kommt an, als der Konstruktor schon gescheitert ist.

## @step:definitions — Phase 0: Rezepte und der BeanFactoryPostProcessor
Bevor Spring auch nur eine Bean erzeugt, liest es die Konfiguration und baut pro Bean eine **`BeanDefinition`**: das Rezept (Klasse, Scope, Abhängigkeiten, Properties, Init- und Destroy-Methoden).

Ein **`BeanFactoryPostProcessor`** (BFPP) kann an dieser Stelle **die Rezepte ändern**. `CapacityPostProcessor` ändert die Definition von `doorController`, damit Spring `capacity = 20` setzt.

Der bekannteste BFPP ist `PropertySourcesPlaceholderConfigurer`, der `${…}` ersetzt.

> [!exam]
> Ein BFPP arbeitet mit **Definitionen, nicht mit Objekten**. Deshalb muss seine `@Bean`-Methode `static` sein: Sie läuft, bevor irgendeine Bean existiert, auch seine eigene Konfigurationsklasse.
@describe: LifecycleConfig schickt eine BeanDefinition an CapacityPostProcessor, beide markiert; DoorController ist noch nicht erzeugt.

## @step:build — Phasen 1 bis 3: instanziieren, injizieren, Aware
Mit fertigen Rezepten passiert für jeden Singleton:

1. **Instanziieren**: den Konstruktor aufrufen (hat er Parameter, werden diese Abhängigkeiten hier aufgelöst).
2. Den Rest **injizieren**: `@Autowired` an Settern und Feldern (`setClock`) und die Properties der Definition (`setCapacity(20)`, vom BFPP gesetzt).
3. Die **`Aware`**-Interfaces aufrufen, die sie implementiert: `BeanNameAware.setBeanName`, `BeanFactoryAware`, `ApplicationContextAware` …

> [!key-idea]
> Nach Schritt 3 hat das Objekt alles, was es braucht … aber es ist noch nicht **initialisiert**.
@describe: DoorController, markiert, bekommt capacity=20 vom Post-Processor und setClock() von der ebenfalls markierten Clock.

## @step:bpp — Phasen 4 und 8: der BeanPostProcessor
Ein **`BeanPostProcessor`** (BPP) bekommt **jede Bean** des Context zu zwei Zeitpunkten:

- `postProcessBeforeInitialization`: direkt vor den Init-Callbacks.
- `postProcessAfterInitialization`: direkt danach.

Beide liefern ein Objekt zurück: Das kann dieselbe Bean sein oder **eine andere, die sie ersetzt**.

Ein großer Teil von Spring besteht aus BPPs: `@Autowired` verarbeitet `AutowiredAnnotationBeanPostProcessor` und `@PostConstruct` verarbeitet `CommonAnnotationBeanPostProcessor`. Unser `LoggingBeanPostProcessor` ist `PriorityOrdered`, damit er vor letzterem läuft und das Log die klassische Reihenfolge zeigt.
@describe: LoggingBeanPostProcessor, markiert, schickt before / after an DoorController: Er verarbeitet sie vor und nach der Initialisierung.

## @step:init — Phasen 5 bis 7: die Init-Callbacks
Zwischen „before“ und „after“ kommen die Initialisierungsmethoden, **in dieser Reihenfolge**:

1. **`@PostConstruct`** (Jakarta-Annotation). Hier berechnet `DoorController` `openedAt`: Die Uhr ist da.
2. **`InitializingBean.afterPropertiesSet()`** (Spring-Interface, koppelt deine Klasse an Spring).
3. **`@Bean(initMethod = "openDoors")`** (praktisch für Klassen, die du nicht annotieren kannst, etwa aus einer Bibliothek).

> [!exam]
> Merk dir das Muster: **Annotation → Interface → deklarierte Methode**. Bei der Zerstörung ist es genauso. Die empfohlene Option ist `@PostConstruct`, das dich nicht an Spring bindet.
@describe: DoorController, markiert, führt seine drei Init-Callbacks aus, mit allen Abhängigkeiten bereits injiziert.

## @step:proxy — Nach der Initialisierung kommt der Proxy
`postProcessAfterInitialization` kann **ein anderes Objekt** liefern. `AuditingPostProcessor` macht das für Klassen mit `@Audited`: Er erzeugt mit `ProxyFactory` einen Proxy, der jeden Aufruf protokolliert, und liefert den Proxy zurück.

Ab dann behält und verteilt der Context **den Proxy**, nicht deinen `CheckInDesk`. Der Test prüft das mit `AopUtils.isCglibProxy`.

> [!spring]
> So funktionieren AOP, `@Transactional`, `@Cacheable` und `@Async`: Ein BPP (ein *Auto-Proxy-Creator*) ersetzt die Bean am Ende ihrer Initialisierung durch einen Proxy.
@describe: AuditingPostProcessor, markiert, schickt getProxy() an CheckInDesk (proxy): Der Context behält den Proxy statt des Originalobjekts.

## @step:order — Die vollständige Reihenfolge, überprüft
Der Test startet den Context, schließt ihn und vergleicht das Log mit der exakten Liste:

`BFPP` → `constructor` → `injection` → `BeanNameAware` → `BPP before` → `@PostConstruct` → `afterPropertiesSet` → `initMethod` → `BPP after` → (Bean in Benutzung) → `@PreDestroy` → `destroy()` → `destroyMethod`.

> [!exam]
> Das ist wahrscheinlich das meistgefragte Diagramm in Spring Core. Wenn dich die Namen verwirren, denk an drei Blöcke: **Rezepte** (BFPP), **Konstruktion** (Konstruktor, Injection, Aware) und **Initialisierung, umschlossen von den BPPs**.
@describe: CapacityPostProcessor, DoorController und LoggingBeanPostProcessor markiert: die drei Teile der vollständigen Reihenfolge.

## @step:destroy — Beim Herunterfahren: Zerstörung
Wenn `close()` aufgerufen wird (oder die Anwendung stoppt), zerstört Spring die Singletons in umgekehrter Abhängigkeitsreihenfolge:

1. **`@PreDestroy`**.
2. **`DisposableBean.destroy()`**.
3. **`@Bean(destroyMethod = "lockDoors")`**.

> [!warning]
> Mit `@Bean` ruft Spring eine öffentliche Methode `close()` oder `shutdown()` der Klasse auf, auch wenn du sie nicht deklarierst (*inferred destroy method*). Um das zu vermeiden: `@Bean(destroyMethod = "")`. Und **Prototypes** bekommen gar nichts.
@describe: DoorController, markiert, führt beim Schließen des Context seine drei Destroy-Callbacks aus.

## @step:recap — Zusammenfassung
- **Rezepte**: `BeanDefinition` + `BeanFactoryPostProcessor` (static).
- **Konstruktion**: Konstruktor → Injection → `Aware`.
- **Initialisierung**: BPP before → `@PostConstruct` → `afterPropertiesSet` → `initMethod` → BPP after (hier entstehen Proxies).
- **Zerstörung**: `@PreDestroy` → `destroy` → `destroyMethod` (nicht bei Prototypes).

> [!key-idea]
> Erledige im Konstruktor keine Arbeit, die von anderen Beans abhängt: Dafür gibt es `@PostConstruct`.
@describe: Endansicht der Treppe: LifecycleConfig, CapacityPostProcessor, DoorController mit seiner Clock und LoggingBeanPostProcessor.
