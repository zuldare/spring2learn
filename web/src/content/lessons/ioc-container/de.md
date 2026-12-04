---
title: Der IoC-Container
summary: Der Buchungsservice der Box baute seine Teile selbst mit new. Gib ihm seine Abhängigkeiten über den Konstruktor, lass den ApplicationContext sie erzeugen und verdrahten, und lerne, was die Prüfung dazu fragt.
minutes: 12
level: beginner
recap:
  intent: Deine Klassen erzeugen ihre Abhängigkeiten nicht, sie bekommen sie. Der Spring-Container (der ApplicationContext) liest die Konfiguration, erzeugt die Beans und injiziert sie ineinander. Das ist Inversion of Control (IoC), und ihre konkrete Form ist Dependency Injection (DI).
  pieces:
    - "`ApplicationContext`: der Container; erweitert `BeanFactory` um Events, i18n, Ressourcen und die *eager* Erzeugung von Singletons"
    - "`AnnotationConfigApplicationContext`: die Implementierung, die von `@Configuration`-Klassen ausgeht"
    - "`@Configuration` + `@Bean`: ein Rezept pro Bean; der Bean-Name ist der Methodenname"
    - "`getBean(Class)`, `getBean(String)`, `getBean(String, Class)`: Beans von Hand nachschlagen (im eigenen Code fast nie)"
    - "Bean: jedes Objekt, dessen Lebenszyklus der Container verwaltet"
  remember:
    - IoC ist das Prinzip (jemand anderes steuert die Erzeugung); DI ist die Technik (Abhängigkeiten kommen über Konstruktor, Setter oder Feld herein)
    - Der Standard-Scope ist singleton, eine Instanz pro Container, erzeugt beim Start
    - Constructor Injection ist die empfohlene; sie erlaubt `final`-Felder und Tests ohne Spring
    - Hat eine Klasse nur einen Konstruktor, nutzt Spring ihn ohne `@Autowired`
    - Der Container wird mit `close()` (oder try-with-resources) beendet, was die Destroy-Callbacks aufruft
    - In Spring Boot erzeugst du den Context nicht selbst, das macht `SpringApplication.run()`
  traps:
    - "`getBean(Notifier.class)` mit zwei Beans dieses Typs wirft `NoUniqueBeanDefinitionException`; es liefert nicht die erste"
    - "Ein nicht existierender Name wirft `NoSuchBeanDefinitionException`; es kommt nie `null` zurück"
    - "Ein Zyklus zwischen Konstruktoren (A braucht B und B braucht A) scheitert beim Start mit `BeanCurrentlyInCreationException`"
    - "`BeanFactory` erzeugt Singletons lazy; `ApplicationContext` beim Start"
  related:
    - java-config
    - component-scan
    - bean-scopes
quiz:
  - q: Was beschreibt Inversion of Control (IoC) am besten?
    options:
      - Klassen rufen Spring auf, um jede Abhängigkeit anzufordern, wenn sie sie brauchen
      - Die Kontrolle über das Erzeugen und Verdrahten von Objekten wandert von deinem Code zu einem externen Container
      - Spring kehrt die Reihenfolge um, in der die Methoden einer Bean laufen
      - Eine Technik, um Vererbung durch Interfaces zu vermeiden
    answer: 1
    explain: Mit IoC entscheidet nicht mehr dein Code, welche Objekte er erzeugt und wie sie verbunden sind, sondern der Container. Dependency Injection ist der konkrete Weg dorthin. Spring von Hand nach Dingen zu fragen (getBean) ist genau das Gegenteil, das *Service-Locator*-Muster.
  - q: Ein Context enthält zwei Beans vom Typ Notifier, emailNotifier und smsNotifier. Was macht context.getBean(Notifier.class)?
    options:
      - Liefert die zuerst registrierte
      - Liefert null
      - Wirft NoUniqueBeanDefinitionException
      - Liefert eine Liste mit beiden
    answer: 2
    explain: Ein Lookup nach Typ braucht genau einen Kandidaten (oder einen mit @Primary). Bei zweien rät Spring nicht und wirft NoUniqueBeanDefinitionException. Um alle zu bekommen, gibt es getBeansOfType(Notifier.class).
  - q: "Wie heißt die Bean, die diese Methode definiert? `@Bean public Notifier notifier() { … }` in BoxConfig"
    options:
      - notifier
      - Notifier
      - boxConfig.notifier
      - emailNotifier, nach der zurückgegebenen Klasse
    answer: 0
    explain: Standardmäßig ist der Name einer @Bean-Bean der Methodenname. Du kannst ihn mit @Bean("otherName") oder @Bean(name = {"a", "b"}) ändern, was auch Aliase vergibt.
  - q: Was ist ein echter Unterschied zwischen BeanFactory und ApplicationContext?
    options:
      - BeanFactory funktioniert nur mit XML und ApplicationContext nur mit Annotationen
      - ApplicationContext erzeugt Singletons beim Start und bietet Events, i18n-Nachrichten und Ressourcenzugriff; BeanFactory ist der minimale Kern und erzeugt Beans auf Anfrage
      - BeanFactory ist neuer und ersetzt ApplicationContext
      - Es gibt keinen Unterschied; es sind zwei Namen für dasselbe Interface
    answer: 1
    explain: ApplicationContext erweitert BeanFactory. Was es hinzufügt (eager Erzeugung der Singletons, Event-Publishing, MessageSource, ResourceLoader, automatische Registrierung von BeanPostProcessors), ist der Grund, warum du in der Praxis immer einen ApplicationContext nutzt.
  - q: Warum wird Constructor Injection gegenüber Field Injection (@Autowired am Attribut) empfohlen?
    options:
      - Weil Field Injection mit Singleton-Beans nicht funktioniert
      - Weil es die einzige ist, die Spring Boot unterstützt
      - Weil die Abhängigkeiten explizit werden, final sein können und du die Klasse im Test ohne Spring instanziieren kannst
      - Weil sie zur Laufzeit schneller ist
    answer: 2
    explain: Mit Konstruktor lässt sich die Klasse nicht ohne ihre Abhängigkeiten erzeugen, die Felder sind unveränderlich und ein Unit-Test macht einfach new BookingService(fake1, fake2). Field Injection versteckt die Abhängigkeiten und erzwingt Reflection oder Spring im Test.
  - q: Coach hat einen Konstruktor mit einem Schedule und Schedule einen mit einem Coach, beide @Component. Was passiert beim Start?
    options:
      - Spring erzeugt zuerst eine leere und injiziert die andere später
      - Der Context startet nicht; die eigentliche Ursache ist BeanCurrentlyInCreationException
      - Er startet, aber die zweite Bean bekommt null
      - Spring erzeugt von jeder zwei Instanzen, um den Zyklus zu brechen
    answer: 1
    explain: Mit Constructor Injection lässt sich keine der beiden zuerst erzeugen. Spring erkennt das und scheitert. Die richtige Lösung ist ein Redesign ohne Zyklus; @Lazy an einem der Parameter oder Setter Injection sind Notlösungen.
---
## @step:problem — Ein Service, der alles selbst macht
In der Box nimmt `BookingController` die Buchung eines Athleten entgegen und ruft `NewingBookingService` auf. Für seine Arbeit braucht der Service zwei Mitarbeiter: ein Repository, das die Plätze verwaltet, und einen Notifier, der die Bestätigungs-E-Mail verschickt.

Der Service erzeugt sie selbst, mit `new`, in seinen eigenen Feldern.

> [!problem]
> Der Service entscheidet nicht nur, **was** er tut (buchen), sondern auch, **womit**: ein `InMemorySpotRepository` mit 12 Plätzen und ein `EmailNotifier`. Diese zweite Entscheidung ist nicht seine Aufgabe.
@describe: Der Athlet schickt POST booking an BookingController, der book() auf dem rot markierten NewingBookingService aufruft. Der Service ist direkt mit InMemorySpotRepository und EmailNotifier verdrahtet.

## @step:smell — An seine Teile gekettet
Dieses `new` hat Folgen:

- **Du kannst ihn nicht testen** ohne echte Datenbank (oder was auch immer hinter dem Repository steckt). Es gibt keinen Weg, ein Test-Double unterzuschieben.
- **Du kannst den Notifier nicht** auf SMS umstellen, ohne den Service zu ändern und neu zu kompilieren.
- **Jeder Service**, der ein Repository braucht, erzeugt sein eigenes, also gibt es mehrere Kopien mit unterschiedlichem Zustand.

> [!warning]
> Die Kopplung steckt nicht im `import`, sondern im `new`. Wer `new` auf einer konkreten Klasse aufruft, ist für immer an sie gebunden.
@describe: Das Diagramm bleibt gleich. InMemorySpotRepository und EmailNotifier sind markiert: Der Service erzeugt sie mit new, und sie lassen sich nicht ersetzen.

## @step:injection — Lass dir deine Teile geben: Dependency Injection
Dreh es um. `BookingService` deklariert in seinem **Konstruktor**, was er braucht, und zwar mit Interfaces: `SpotRepository` und `Notifier`. Welche Implementierung er bekommt, weiß er nicht mehr, und es ist ihm egal.

Das ist **Dependency Injection (DI)**: Abhängigkeiten kommen von außen. Es gibt sie in drei Varianten:

- **Konstruktor** (die empfohlene): Pflichtabhängigkeiten, `final`-Felder, ein vollständiges Objekt vom ersten Moment an.
- **Setter**: für optionale oder wechselnde Abhängigkeiten.
- **Feld** (`@Autowired` am Attribut): bequem, aber es versteckt die Abhängigkeiten und erschwert Tests.

> [!key-idea]
> **Inversion of Control (IoC)** ist das Prinzip: Deine Klasse kontrolliert nicht mehr die Erzeugung ihrer Mitarbeiter. DI ist die Technik, die das möglich macht.
@describe: BookingService erscheint, markiert zusammen mit den Interfaces SpotRepository und Notifier, die ihm injiziert werden. InMemorySpotRepository implementiert SpotRepository und EmailNotifier implementiert Notifier.

## @step:container — Irgendwer muss new aufrufen: der ApplicationContext
Wenn der Service kein `new` mehr aufruft, muss es jemand anderes tun. Dieser Jemand ist der **IoC-Container** von Spring, der `ApplicationContext`.

Du gibst ihm eine **Konfiguration** (hier die Klasse `BoxConfig` mit einer `@Bean`-Methode pro Objekt), und er:

1. Liest die Bean-Definitionen.
2. Erzeugt jede Bean in der Reihenfolge, die ihre Abhängigkeiten verlangen.
3. Injiziert sie ineinander: Er sieht, dass `bookingService(...)` ein `SpotRepository` und einen `Notifier` verlangt, und übergibt die zwei Beans, die er schon hat.

Eine **Bean** ist genau das: ein Objekt, dessen Lebenszyklus der Container verwaltet.

> [!spring]
> In einem Test oder einer App ohne Boot erzeugst du den Context selbst: `new AnnotationConfigApplicationContext(BoxConfig.class)`. In Spring Boot erzeugt ihn `SpringApplication.run()`, aber es ist derselbe Container.
@describe: Die Plattform ApplicationContext erscheint mit BoxConfig, beide markiert. Ein @Bean-Paket wandert von BoxConfig zu BookingService: Die Konfiguration sagt dem Container, wie er ihn erzeugt.

## @step:request — Eine Buchung, alles verdrahtet
Verfolge jetzt den Request. Der Athlet schickt `POST /api/bookings?athlete=Ana&wod=Fran`, der Controller ruft `book()` auf und der Service nutzt seine zwei injizierten Abhängigkeiten: `takeSpot()` auf dem Repository und `send()` auf dem Notifier.

Der Test fragt den Context auf zwei Arten nach Beans:

- **Nach Typ**: `getBean(BookingService.class)`.
- **Nach Name und Typ**: `getBean("notifier", Notifier.class)`. Der Name einer `@Bean`-Bean ist ihr Methodenname.

Und er prüft etwas Wichtiges: Zweimal nach der Bean zu fragen liefert **dieselbe Instanz**. Der Standard-Scope ist **singleton**: ein Objekt pro Container, erzeugt beim Start.

> [!warning]
> `getBean()` ist in Tests und Bootstrap-Code okay. In deiner Geschäftslogik nicht: Den Container von Hand nach Dingen zu fragen ist das *Service-Locator*-Muster, das Gegenteil von Injection.
@describe: Pakete wandern die Kette entlang: POST booking vom Athleten zum Controller, book() zum markierten Service, und vom Service takeSpot() Richtung SpotRepository und send() Richtung Notifier.

## @step:plain-test — Die Belohnung: Tests ohne Spring
Weil `BookingService` seine Abhängigkeiten bekommt, braucht ein Unit-Test keinen Container. Du übergibst zwei **Doubles**, als Lambdas geschrieben (beide Interfaces haben nur eine Methode):

- ein Fake-Repository, das sagt, dass 0 Plätze übrig sind;
- einen Notifier, der festhält, wen er benachrichtigt hat.

Der Test ist reines Java: `new BookingService(fake, recorder)`, und er läuft in Millisekunden.

> [!key-idea]
> Wenn du zum Testen einer Klasse Spring starten musst, erzeugt oder versteckt diese Klasse wahrscheinlich ihre Abhängigkeiten. DI über den Konstruktor macht eine Klasse von Haus aus testbar.
@describe: Ohne Spring-Context: BookingService mit seinen zwei Interfaces und, statt der echten Implementierungen, zwei markierte Test-Doubles, wod -> 0 und recorder.

## @step:lookup — Wenn der Lookup scheitert
Zurück zum Container. Fügst du einen zweiten Notifier hinzu, `smsNotifier`, gibt es **zwei Beans vom Typ `Notifier`**. Was liefert `getBean(Notifier.class)`?

Nichts: Es wirft `NoUniqueBeanDefinitionException`. Spring wählt nicht für dich. Und fragst du nach einem Namen, den es nicht gibt, `getBean("coach")`, wirft es `NoSuchBeanDefinitionException`. **Es liefert nie `null`.**

Zum Unterschied zwischen den beiden Container-Interfaces:

- `BeanFactory` ist der Kern: Sie erzeugt Beans auf Anfrage (lazy).
- `ApplicationContext` erweitert sie und erzeugt Singletons **beim Start** (Fehler fallen also früh auf), veröffentlicht Events, löst i18n-Nachrichten auf und lädt Ressourcen.

> [!exam]
> Klassische Frage: „Was passiert bei zwei Beans desselben Typs?“ Beim Lookup oder bei der Injection nach Typ `NoUniqueBeanDefinitionException`, es sei denn, eine ist `@Primary` oder du unterscheidest mit `@Qualifier` oder per Name. Das siehst du in der Lektion zum Component Scanning.
@describe: Der Context zeigt einen dritten Block, smsNotifier, der ebenfalls Notifier implementiert. Notifier, EmailNotifier und smsNotifier sind markiert: zwei Kandidaten für denselben Typ.

## @step:cycle — Falle: zirkuläre Abhängigkeiten
`Coach` braucht in seinem Konstruktor einen `Schedule` und `Schedule` in seinem einen `Coach`. Um den ersten zu erzeugen, brauchst du den zweiten, und für den zweiten den ersten.

Spring erkennt das beim Start und der Context **fährt nie hoch**: Die eigentliche Ursache ist `BeanCurrentlyInCreationException`.

> [!exam]
> Mit Constructor Injection ist ein Zyklus ein Startfehler. Mit Setter oder Field Injection kann Spring ihn auflösen (eine erzeugen, dann die andere, dann injizieren), deshalb „funktioniert“ es manchmal. Spring Boot verbietet Zyklen seit 2.6 standardmäßig (`spring.main.allow-circular-references=false`). Die richtige Antwort ist fast immer ein Redesign.
@describe: Im Context bleiben nur Coach und Schedule, beide rot, mit Pfeilen in beide Richtungen: ein Zyklus, der verhindert, dass eine der beiden erzeugt wird.

## @step:recap — Zusammenfassung
Du hast mit einem Service angefangen, der überall `new` aufrief, und mit einem Container aufgehört, der ihn zusammenbaut:

- **IoC**: Der Container steuert die Erzeugung; **DI**: Abhängigkeiten kommen über den Konstruktor (am besten), einen Setter oder ein Feld.
- **ApplicationContext** liest die Konfiguration, erzeugt die Beans beim Start und verdrahtet sie.
- **Standardmäßig singleton**: eine Instanz pro Container.
- **Lookup nach Typ** braucht einen eindeutigen Kandidaten; etwas Nicht-Existierendes nachzuschlagen wirft, liefert nie `null`.
- **Zyklen zwischen Konstruktoren** verhindern den Start.

> [!key-idea]
> Jedes Mal, wenn du eine Spring-Klasse schreibst, deren Konstruktor Interfaces entgegennimmt, lässt du den Container die Drecksarbeit für dich machen.
@describe: Endansicht: der Athlet, der Controller und BookingService im ApplicationContext, mit BoxConfig, den Interfaces SpotRepository und Notifier und ihren Implementierungen.
