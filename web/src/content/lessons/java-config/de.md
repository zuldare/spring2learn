---
title: Java-Konfiguration
summary: Zwei Services nutzen die Preisliste der Box, und es darf nur eine geben. Sieh dir an, wie eine @Configuration-Klasse das mit einem CGLIB-Proxy garantiert, was sich im Lite-Modus ändert und wie @Import die Konfiguration aufteilt.
minutes: 12
level: beginner
recap:
  intent: Eine `@Configuration`-Klasse ist eine in Java geschriebene Bean-Fabrik. Jede `@Bean`-Methode ist ein Rezept; Spring ruft sie einmal auf und behält das Ergebnis. Damit Aufrufe zwischen `@Bean`-Methoden den Singleton respektieren, ersetzt Spring deine Klasse durch eine CGLIB-Unterklasse.
  pieces:
    - "`@Configuration`: markiert die Klasse als Quelle von Definitionen; standardmäßig `proxyBeanMethods = true`"
    - "`@Bean`: die Methode liefert die Bean; der Name ist der Methodenname, außer bei `@Bean(name = …)`"
    - "Parameter einer `@Bean`-Methode: Spring löst sie als Abhängigkeiten auf"
    - "`@Import({A.class, B.class})`: setzt mehrere Konfigurationsklassen zusammen"
    - "`@Configuration(proxyBeanMethods = false)`: *Lite*-Modus, keine CGLIB-Unterklasse"
    - "`AnnotationConfigApplicationContext(BoxConfig.class)`: startet von einer oder mehreren Konfigurationsklassen"
  remember:
    - "In einer normalen `@Configuration`-Klasse liefert der Aufruf von `priceList()` aus einer anderen `@Bean`-Methode den Singleton des Containers, kein neues Objekt"
    - "Dafür sorgt eine generierte Unterklasse (`PricingConfig$$SpringCGLIB$$0`), die die `@Bean`-Methoden abfängt"
    - "Im Lite-Modus (oder mit `@Bean` in einer `@Component`) ist ein Aufruf zwischen Methoden ein Java-Aufruf: er erzeugt ein weiteres Objekt"
    - "Die Abhängigkeit als **Parameter** der `@Bean`-Methode anzufordern funktioniert in beiden Modi gleich"
    - "`@Bean(name = {\"boxClock\", \"clock\"})`: der erste ist der Name, der Rest sind Aliase"
    - "`@Import` akzeptiert auch `@Component`-Klassen, `ImportSelector` und `ImportBeanDefinitionRegistrar`"
  traps:
    - "Eine `@Configuration`-Klasse darf nicht `final` sein (CGLIB muss sie ableiten): es scheitert mit `BeanDefinitionParsingException`"
    - "Auch `@Bean`-Methoden dürfen nicht `private` oder `final` sein, wenn der Proxy sie abfangen soll"
    - "Zwei Beans mit demselben Namen: reines Spring lässt stillschweigend die letzte gewinnen; Spring Boot scheitert beim Start mit `BeanDefinitionOverrideException`"
    - "Eine `static` `@Bean`-Methode läuft nicht über den Proxy (sie dient für `BeanFactoryPostProcessor`, siehe die Lektion zum Lebenszyklus)"
  related:
    - ioc-container
    - component-scan
    - bean-lifecycle
quiz:
  - q: "In einer nur mit @Configuration annotierten Klasse rufen membershipService() und dropInService() priceList() auf. Wie viele PriceList-Objekte gibt es im Container?"
    options:
      - Drei, eines pro Aufruf plus die Bean
      - Zwei, eines pro Service
      - Eines; der CGLIB-Proxy liefert bei jedem Aufruf den Singleton
      - Keines; Aufrufe zwischen @Bean-Methoden sind nicht erlaubt
    answer: 2
    explain: Spring generiert eine CGLIB-Unterklasse der @Configuration-Klasse. Ruft eine @Bean-Methode eine andere auf, fängt die Unterklasse den Aufruf ab und liefert die Bean, die schon im Container ist.
  - q: Was ändert sich mit @Configuration(proxyBeanMethods = false)?
    options:
      - Die Beans bekommen den Scope prototype
      - Die Klasse wird nicht von CGLIB umhüllt; ein Aufruf einer anderen @Bean-Methode erzeugt ein neues Objekt
      - Spring registriert die @Bean-Methoden nicht mehr
      - Nur die Bean-Namen ändern sich
    answer: 1
    explain: Im Lite-Modus gibt es keinen Proxy. @Bean-Methoden registrieren weiterhin Beans, aber eine aus einer anderen aufzurufen ist reines Java. Deshalb fordert man Abhängigkeiten im Lite-Modus als Parameter an. Spring Boot nutzt diesen Modus in seinen Auto-Configurations, weil er schneller startet.
  - q: Was passiert, wenn ein Context mit einer `final`-Klasse startet, die mit @Configuration annotiert ist?
    options:
      - Er wechselt automatisch in den Lite-Modus
      - Er scheitert mit BeanDefinitionParsingException, weil CGLIB die Unterklasse nicht erzeugen kann
      - Er startet, aber ihre Beans sind Prototypes
      - Er startet normal; final hat keinen Einfluss auf Spring
    answer: 1
    explain: Spring validiert @Configuration-Klassen mit proxyBeanMethods = true und lehnt final-Klassen mit der Meldung "@Configuration class … may not be final" ab. Mit proxyBeanMethods = false wäre es erlaubt.
  - q: "Wie heißt die Bean aus dieser Methode? `@Bean(name = {\"boxClock\", \"clock\"}) public Clock systemClock()`"
    options:
      - boxClock, mit dem Alias clock; systemClock existiert als Name nicht
      - systemClock, mit den Aliasen boxClock und clock
      - clock, weil der letzte gewinnt
      - Clock, nach dem Typ
    answer: 0
    explain: Der erste Wert von name ist der Bean-Name, der Rest sind Aliase. Sobald du einen expliziten Namen vergibst, wird der Methodenname nicht mehr verwendet.
  - q: Zwei Konfigurationsklassen definieren eine Bean namens greeting. Was passiert in einer Spring-Boot-Anwendung mit den Standardeinstellungen?
    options:
      - Die zuerst registrierte gewinnt
      - Die letzte gewinnt, stillschweigend
      - Der Start scheitert mit BeanDefinitionOverrideException
      - Spring benennt die zweite in greeting#1 um
    answer: 2
    explain: Spring Framework erlaubt das Überschreiben von Definitionen (die letzte gewinnt), aber Spring Boot deaktiviert es standardmäßig (spring.main.allow-bean-definition-overriding=false), damit ein doppelter Name nicht unbemerkt bleibt.
  - q: Was macht @Import(PricingConfig.class) auf BoxConfig?
    options:
      - Kopiert den Code von PricingConfig zur Compile-Zeit in BoxConfig
      - Lässt PricingConfig von BoxConfig erben
      - Funktioniert nur, wenn PricingConfig im selben Package liegt
      - Registriert beim Laden von BoxConfig auch die Definitionen von PricingConfig
    answer: 3
    explain: Mit @Import setzt du die Konfiguration zusammen. Du startest mit einer einzigen Einstiegsklasse und Spring verarbeitet auch die importierten, ohne sich auf Package-Scanning zu verlassen.
---
## @step:bean-method — Ein Rezept pro Bean
Die Preisliste der Box (`PriceList`) ist aufwendig zu bauen: Im echten Leben käme sie aus einer Datei oder der Datenbank. In der vorigen Lektion hast du gesehen, dass eine `@Configuration`-Klasse die Beans beschreibt. Schau dir jetzt jedes Teil in Ruhe an:

- `@Configuration` markiert die Klasse als Quelle von Bean-Definitionen.
- Jede `@Bean`-Methode ist ein **Rezept**: Spring ruft sie auf, und was sie zurückgibt, wird zur Bean.
- Der **Name** der Bean ist der Methodenname (`priceList`), ihr **Typ** der Rückgabetyp.

> [!key-idea]
> Java-Konfiguration ist ganz normaler Code: Du kannst `if` verwenden, Properties lesen oder Konstruktoren mit beliebigen Argumenten aufrufen. Dafür warnt dich der Compiler vor Typfehlern.
@describe: PricingConfig und PriceList erscheinen im Context, markiert. Ein Paket new PriceList() wandert von der Konfiguration zur Bean.

## @step:inter-bean — Eine PriceList oder zwei?
Beide Services brauchen die Liste. Der direkteste Weg ist, dass ihre `@Bean`-Methoden `priceList()` **aufrufen**.

Aber Moment: In Java erzeugt ein zweimaliger Aufruf einer Methode, die `new PriceList()` macht, **zwei Objekte**. Dann hätten Mitgliedschaft und Drop-in unterschiedliche Listen, und eine Preisänderung käme nur bei einer an.

> [!problem]
> Wenn jeder Aufruf von `priceList()` eine neue Liste erzeugen würde, wäre der „Singleton“ keiner.
@describe: MembershipService und DropInService erscheinen. PricingConfig, markiert, schickt priceList() an jeden der beiden Services.

## @step:cglib — Der CGLIB-Proxy von @Configuration
Spring löst das so: Beim Start nutzt es deine Klasse `PricingConfig` **nicht** so, wie sie ist. Es generiert eine CGLIB-Unterklasse (`PricingConfig$$SpringCGLIB$$0`), die jede `@Bean`-Methode überschreibt:

1. Existiert die Bean schon im Container, liefert sie sie.
2. Wenn nicht, ruft sie deine Originalmethode auf, speichert das Ergebnis und liefert es.

So liefert `priceList()` **immer dasselbe Objekt** und beide Services teilen sich die Liste. Der Test beweist es mit `isSameAs` und mit einem Blick auf den Klassennamen.

> [!spring]
> Es ist derselbe Proxy-Mechanismus, den du bei AOP und `@Transactional` sehen wirst: Spring stellt sich vor deine Methoden, ohne dass du eine Zeile änderst.
@describe: Statt PricingConfig steht dort sein CGLIB-Proxy, markiert zusammen mit PriceList. Von PriceList wandern dieselben Pakete zu jedem Service: Beide bekommen dasselbe Objekt.

## @step:lite — Lite-Modus: kein Proxy
Mit `@Configuration(proxyBeanMethods = false)` sagst du Spring, dass es die Unterklasse **nicht** generieren soll. Das ist der **Lite-Modus**:

- Er startet etwas schneller und braucht weniger Speicher (Spring Boot nutzt ihn in all seinen Auto-Configurations).
- Aber ein Aufruf zwischen `@Bean`-Methoden ist wieder reines Java: `membershipService()` bekommt eine **brandneue Kopie** von `PriceList`, die nicht einmal eine Bean ist.

Der sichere Weg, in jedem Modus, ist, die Abhängigkeit als **Parameter** der Methode anzufordern: `dropInService(PriceList priceList)`. Spring löst den Parameter mit der Bean des Containers auf.

> [!exam]
> `@Bean`-Methoden in einer `@Component`-Klasse (oder ganz ohne Klassenannotation) laufen ebenfalls im Lite-Modus. Zeigt die Prüfung Aufrufe zwischen `@Bean`-Methoden in einer `@Component`, lautet die Antwort „es werden verschiedene Objekte erzeugt“.
@describe: Jetzt steht dort LitePricingConfig, markiert. Neben der Bean PriceList erscheint eine ebenfalls markierte Kopie, die zu MembershipService geht; DropInService bekommt die echte Bean.

## @step:import — Konfiguration mit @Import aufteilen
Eine einzige Konfigurationsklasse für die ganze Box würde ausufern. Üblich ist, sie nach Themen aufzuteilen und zusammenzusetzen:

- `PricingConfig` mit Preisen und Abrechnungs-Services.
- `ClockConfig` mit der Uhr der Box.
- `BoxConfig`, der Einstiegspunkt, mit `@Import({PricingConfig.class, ClockConfig.class})`.

Du startest den Container mit `BoxConfig`, und Spring verarbeitet auch die importierten Klassen. Das hängt nicht vom Package-Scanning ab: Die Zusammensetzung ist explizit.

> [!spring]
> Das Beispiel startet Spring Boot so, dass es nur das Package `web` scannt, und holt die Konfiguration mit `@Import(BoxConfig.class)` herein. So bleibt `LitePricingConfig` draußen und kollidiert nicht mit `PricingConfig`.
@describe: Gesamtansicht. BoxConfig, oben markiert, schickt @Import an PricingConfig und ClockConfig. Darunter die Beans PriceList, MembershipService, DropInService und boxClock.

## @step:naming — Namen und Aliase
Standardmäßig ist der Bean-Name der Methodenname. Ändern kannst du ihn mit `@Bean(name = …)`:

- `@Bean("boxClock")` gibt ihr einen anderen Namen.
- `@Bean(name = {"boxClock", "clock"})`: der erste ist der **Name**, der Rest sind **Aliase**. Beide führen zum selben Objekt.
- Sobald du einen expliziten Namen vergibst, **existiert** der Methodenname (`systemClock`) als Name **nicht mehr**.

> [!warning]
> Namen sind wichtig, wenn es mehrere Beans desselben Typs gibt: Lookup oder Injection nach Name ist eine Möglichkeit, sie zu unterscheiden.
@describe: ClockConfig und die Bean boxClock sind markiert. Ein Paket mit den Namen boxClock und clock wandert von der Konfiguration zur Bean.

## @step:overriding — Falle: zwei Beans mit demselben Namen
`FirstConfig` und `SecondConfig` definieren beide eine Bean namens `greeting`. Was passiert?

- Im reinen **Spring Framework** **ersetzt** die zweite Definition die erste ohne Warnung: `greeting` ist `"second"`.
- In **Spring Boot** **scheitert** der Start mit `BeanDefinitionOverrideException`, weil `spring.main.allow-bean-definition-overriding` standardmäßig `false` ist.

> [!exam]
> Typische Fangfrage: Das Verhalten hängt davon ab, ob Spring Boot im Spiel ist. In Boot kannst du das Überschreiben mit dieser Property wieder erlauben, aber Umbenennen ist fast immer besser.
@describe: FirstConfig und SecondConfig, letztere rot, schicken "first" und "second" an dieselbe markierte Bean greeting.

## @step:final-trap — Falle: final und private
Weil Spring deine `@Configuration`-Klasse **ableiten** muss, um den Proxy zu erzeugen:

- Die Klasse **darf nicht `final` sein**: Der Context startet nicht, und die Meldung sagt, die Klasse *may not be final*.
- `@Bean`-Methoden sollten nicht `private` oder `final` sein: Der Proxy kann sie nicht überschreiben.

> [!exam]
> Ist die Klasse `final`, hat aber `proxyBeanMethods = false`, startet sie, weil es keine Unterklasse mehr gibt. Was die Prüfung hören will, ist die Ursache: CGLIB arbeitet mit Vererbung.
@describe: Statt PricingConfig steht dort eine final-Klasse FinalConfig, rot mit Warnung, neben der Bean PriceList, die nie erzeugt wird.

## @step:recap — Zusammenfassung
- **`@Configuration` + `@Bean`**: Rezepte in Java; Bean-Name = Methodenname.
- **CGLIB-Proxy** (Standard): Aufrufe zwischen `@Bean`-Methoden liefern den Singleton.
- **Lite-Modus** (`proxyBeanMethods = false` oder `@Bean` in einer `@Component`): kein Proxy; fordere Abhängigkeiten als Parameter an.
- **`@Import`** setzt die Konfiguration von einem Einstiegspunkt aus zusammen.
- **Fallen**: `final`-Klasse, doppelte Namen (Boot scheitert, Spring überschreibt).

> [!key-idea]
> Wenn eine Spring-Annotation mit deinen Methoden „zaubert“, denk an einen Proxy. Hier ist es CGLIB über deiner Konfigurationsklasse.
@describe: Endansicht: BoxConfig importiert PricingConfig und ClockConfig, die PriceList, MembershipService, DropInService und boxClock im Context erzeugen.
