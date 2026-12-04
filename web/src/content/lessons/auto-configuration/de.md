---
title: Auto-Configuration
summary: Jede Box-App kopierte dieselbe Klasse, um die Anzeigetafel einzurichten. Mach daraus eine Auto-Configuration, die Spring Boot selbst entdeckt, die sich je nach Classpath und Properties einschaltet, die zurücktritt, wenn die App ihr eigenes Bean mitbringt, und die du inspizieren, ausschließen und testen kannst.
minutes: 14
level: advanced
recap:
  intent: "Auto-Configurations sind normale `@Configuration`-Klassen, aufgelistet in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, deren Beans nur erzeugt werden, wenn bestimmte Bedingungen erfüllt sind (`@ConditionalOnClass`, `@ConditionalOnMissingBean`, `@ConditionalOnProperty`…). So konfiguriert Boot das Übliche und tritt zurück, sobald du dein eigenes Bean deklarierst."
  pieces:
    - "`@EnableAutoConfiguration` (in `@SpringBootApplication` enthalten)"
    - "`@AutoConfiguration` (mit `before`/`after` für die Reihenfolge) und die Datei `AutoConfiguration.imports`"
    - "`@ConditionalOnClass` / `@ConditionalOnMissingClass`, `@ConditionalOnBean` / `@ConditionalOnMissingBean`"
    - "`@ConditionalOnProperty(prefix, name, havingValue, matchIfMissing)`, `@ConditionalOnWebApplication`, `@ConditionalOnResource`"
    - "`exclude` / `excludeName` an `@SpringBootApplication`, `spring.autoconfigure.exclude`"
    - "`debug=true` / `--debug` → Condition Evaluation Report; Endpoint `conditions` von Actuator"
    - "`ApplicationContextRunner`, `WebApplicationContextRunner`, `FilteredClassLoader` zum Testen"
  remember:
    - "Die Auto-Configuration wird **nach** deiner Konfiguration verarbeitet: So weiß `@ConditionalOnMissingBean`, ob du das Bean schon deklariert hast"
    - "*Back-off*: Definierst du ein eigenes Bean dieses Typs, wird das automatisch konfigurierte nicht erzeugt"
    - "`@ConditionalOnClass` schaut auf den Classpath: Ein Starter hinzugefügt schaltet Auto-Configurations ein, entfernt schaltet sie ab"
    - "Seit Boot 2.7/3.0 werden Auto-Configurations in `AutoConfiguration.imports` registriert; vorher in `spring.factories`"
    - "Der Condition Report (`debug=true`) listet *Positive matches*, *Negative matches*, Ausschlüsse und unbedingte Klassen"
    - "Ein eigener Starter hat meist ein Modul `…-autoconfigure` mit dem Code und ein leeres `…-starter`, das es samt Abhängigkeiten mitbringt"
  traps:
    - "Auto-Configuration-Klassen dürfen **nicht** in einem Package liegen, das dein `@ComponentScan` abdeckt: Sie würden als normale Konfiguration geladen und die Reihenfolge ignorieren"
    - "`@ConditionalOnBean` hängt von der Auswertungsreihenfolge ab: Ordne Auto-Configurations mit `after`/`@AutoConfigureAfter`"
    - "In einer Klasse mit verschachtelten Klassen werden die verschachtelten vor den `@Bean`s der äußeren verarbeitet: Ein `@ConditionalOnBean` an einer verschachtelten sieht diese Beans nicht"
    - "`@EnableWebMvc` oder eine eigene `DataSource` schalten (per *Back-off*) ganze Teile der Auto-Configuration ab"
  related:
    - boot-intro
    - boot-properties
    - java-config
quiz:
  - q: Wo sucht Spring Boot 3/4 nach Kandidaten für Auto-Configuration-Klassen?
    options:
      - In jeder mit @Configuration annotierten Klasse auf dem Classpath
      - In den Dateien META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports jedes Jars
      - In application.properties
      - Im Package der Hauptklasse
    answer: 1
    explain: Jedes Jar mit Auto-Configuration listet seine Klassen, eine pro Zeile, in dieser Datei. Boot 2.x nutzte den Schlüssel EnableAutoConfiguration in META-INF/spring.factories, was dafür nicht mehr unterstützt wird.
  - q: Eine Auto-Configuration deklariert @Bean @ConditionalOnMissingBean Scoreboard scoreboard(). Deine Anwendung definiert ein eigenes Scoreboard-Bean. Was passiert?
    options:
      - Die Auto-Configuration tritt zurück, und nur dein Bean existiert
      - Es gibt zwei Scoreboard-Beans, und der Start schlägt fehl
      - Das automatisch konfigurierte ersetzt deins
      - Spring Boot verlangt, dass du mit @Primary wählst
    answer: 0
    explain: Die Auto-Configuration wird nach der Konfiguration des Benutzers ausgewertet, also sieht @ConditionalOnMissingBean dein Bean und erzeugt kein eigenes. Mit diesem Mechanismus passt du in Boot alles an, indem du ein Bean deklarierst.
  - q: Was bewirkt @ConditionalOnClass(name = "org.springframework.jdbc.core.JdbcTemplate")?
    options:
      - Es erzeugt ein JdbcTemplate
      - Es verlangt, dass ein JdbcTemplate-Bean existiert
      - Es aktiviert die Konfiguration nur, wenn diese Klasse auf dem Classpath liegt
      - Es schlägt fehl, wenn die Klasse nicht existiert
    answer: 2
    explain: Mit Klassenbedingungen reagiert die Auto-Configuration auf Abhängigkeiten. Den Namen als Text (name) zu verwenden vermeidet Ladefehler, wenn die Klasse fehlt.
  - q: Wie siehst du, warum eine Auto-Configuration angewendet wurde oder nicht?
    options:
      - Das kann man nicht wissen
      - Durch einen Blick in die pom.xml
      - Mit @EnableAutoConfiguration(verbose = true)
      - Durch einen Start mit debug=true (oder --debug), der den Condition Evaluation Report ausgibt; oder mit dem Endpoint conditions von Actuator
    answer: 3
    explain: Der ConditionEvaluationReport hält das Ergebnis jeder Bedingung fest (positive und negative Treffer, Ausschlüsse). debug=true schreibt ihn beim Start ins Log.
  - q: Wie deaktivierst du eine bestimmte Auto-Configuration?
    options:
      - Indem du ihr Jar löschst
      - Mit @SpringBootApplication(exclude = X.class) oder der Property spring.autoconfigure.exclude
      - Mit @Profile("none")
      - Gar nicht
    answer: 1
    explain: Neben exclude gibt es excludeName (per Name, praktisch, wenn die Klasse nicht auf dem Classpath liegt). Mit der Property geht es pro Umgebung, ohne Code anzufassen.
  - q: Wofür ist ApplicationContextRunner da?
    options:
      - Um Auto-Configurations zu testen, indem kleine Kontexte mit verschiedenen Properties, Benutzerkonfigurationen oder gefiltertem Classpath gestartet werden
      - Um die Anwendung in Produktion auszuführen
      - Um CommandLineRunner auszuführen
      - Um die Startzeit zu messen
    answer: 0
    explain: Jedes run() erzeugt einen isolierten, schnellen Kontext. Mit withPropertyValues, withUserConfiguration oder withClassLoader(new FilteredClassLoader(...)) testest du jeden Zweig der Bedingungen.
---
## @step:problem — Dieselbe Klasse in jede App kopiert
Die Anzeigetafel der Box (`Scoreboard`) wird von mehreren Anwendungen genutzt. Jede hat `CopyPastedScoreboardConfig` kopiert:

- Sie erzeugt die Tafel **immer**, mit fest codiertem Titel.
- Sie erzeugt **immer** den Web-Controller, auch in Apps ohne Web-Schicht.
- Will eine App ihre eigene Tafel, muss sie die kopierte Klasse löschen oder ändern.

> [!problem]
> Eine Bibliothek sollte sich mit sinnvollen Standardwerten **selbst konfigurieren**, sich an die Anwendung **anpassen** und **zurücktreten**, wenn die Anwendung etwas anderes will. Genau das macht Spring Boot mit Tomcat, Jackson oder der `DataSource`.
@describe: Die rot hervorgehobene CopyPastedScoreboardConfig erzeugt immer ConsoleScoreboard und ScoreboardController.

## @step:imports — Wie Boot Auto-Configurations findet
`@SpringBootApplication` enthält **`@EnableAutoConfiguration`**, das:

1. Aus **jedem Jar** auf dem Classpath die Datei `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` liest.
2. Jede Zeile ist eine Kandidatenklasse. Dieses Modul bringt seine eigene mit:

```text
com.spring2learn.box.autoconfig.scoreboard.ScoreboardAutoConfiguration
```

3. Ihre Bedingungen auswertet und die Beans registriert, die sie erfüllen, **nach** deiner eigenen Konfiguration.

Die Klasse trägt **`@AutoConfiguration`** (eine `@Configuration` ohne CGLIB-Proxies, mit `before`/`after`, um sie relativ zu anderen einzuordnen).

> [!exam]
> In Boot 2.x stand die Liste in `META-INF/spring.factories`, unter dem Schlüssel `EnableAutoConfiguration`. Seit Boot 3 funktioniert nur die `.imports`-Datei. Und die Auto-Configuration darf **nicht** in einem Package liegen, das die Anwendung scannt (deshalb lebt die App in `…autoconfig.app`).
@describe: @EnableAutoConfiguration liest die Datei AutoConfiguration.imports, die auf ScoreboardAutoConfiguration verweist; beide sind hervorgehoben.

## @step:conditions — Bedingte Beans
Eine Auto-Configuration ist eine `@Configuration`, deren Teile **Bedingungen** tragen:

- An der **Klasse**: `@ConditionalOnProperty(prefix = "box.scoreboard", name = "enabled", havingValue = "true", matchIfMissing = true)`. Aktiv, außer du setzt `box.scoreboard.enabled=false`.
- Am **`@Bean`**: `@ConditionalOnMissingBean`. Nur, wenn es noch kein `Scoreboard` gibt.

Die meistgefragte Familie von Bedingungen: `@ConditionalOnClass` / `@ConditionalOnMissingClass`, `@ConditionalOnBean` / `@ConditionalOnMissingBean`, `@ConditionalOnProperty`, `@ConditionalOnWebApplication` / `@ConditionalOnNotWebApplication` und `@ConditionalOnResource`. Alle bauen auf `@Conditional` aus dem Spring Framework auf.
@describe: ScoreboardAutoConfiguration lässt die hervorgehobenen Bedingungen auswerten; da sie erfüllt sind, wird ConsoleScoreboard erzeugt.

## @step:back-off — Back-off: Dein Bean gewinnt
Deklariert die Anwendung ein **eigenes** `Scoreboard` (hier `tvScoreboard`), sieht `@ConditionalOnMissingBean` es, und die Auto-Configuration **erzeugt kein eigenes**. Es bleibt ein einziges Bean: deins.

Das funktioniert, weil Auto-Configurations **nach** der Konfiguration des Benutzers verarbeitet werden.

> [!key-idea]
> Das ist die goldene Regel von Spring Boot: Um etwas automatisch Konfiguriertes zu ändern, **deklariere dein eigenes Bean**. Deine `DataSource`, dein `ObjectMapper` oder deine `SecurityFilterChain` lassen Boot zurücktreten.
@describe: Dein eigenes, hervorgehobenes Scoreboard erreicht die Bedingungen: Da schon eines existiert, erzeugt die Auto-Configuration kein eigenes.

## @step:classpath — Auf den Classpath reagieren
Optionale Teile schalten sich je nach **Classpath** und **Anwendungstyp** ein:

- `ScoreboardWebConfiguration` braucht `@ConditionalOnWebApplication` **und** `@ConditionalOnClass(name = "…DispatcherServlet")`: Der Controller erscheint nur in Web-Apps mit Spring MVC.
- `JdbcScoreboardConfiguration` verlangt `JdbcTemplate`, das **nicht** in diesem Modul liegt: Sie wird nicht erzeugt.

Ganz Boot funktioniert so: `spring-boot-starter-data-jpa` hinzuzufügen legt Hibernate auf den Classpath, und seine Auto-Configurations schalten sich ein; entfernst du ihn, schalten sie sich ab.

> [!warning]
> Nutze `name = "…"` (Text) in `@ConditionalOnClass`, wenn die Klasse fehlen kann: Eine `.class`-Referenz auf eine fehlende Klasse kann das Laden der Konfiguration kaputtmachen.
@describe: Der hervorgehobene Classpath meldet, dass DispatcherServlet da ist, JdbcTemplate aber nicht: ScoreboardController wird erzeugt, JdbcScoreboard übersprungen.

## @step:runner — Auto-Configurations testen: ApplicationContextRunner
Um jeden Zweig zu testen, ohne die ganze Anwendung zu starten, erzeugt **`ApplicationContextRunner`** kleine, schnelle Kontexte:

- `.withConfiguration(AutoConfigurations.of(ScoreboardAutoConfiguration.class))`: die getestete Auto-Configuration.
- `.withPropertyValues(...)`, `.withUserConfiguration(...)`: Properties und Benutzer-Beans.
- `.withClassLoader(new FilteredClassLoader(DispatcherServlet.class))`: simuliert, dass eine Klasse fehlt.
- `WebApplicationContextRunner` für einen Web-Kontext.

`assertThat(ctx).hasSingleBean(...)` / `doesNotHaveBean(...)` prüfen das Ergebnis.
@describe: ScoreboardAutoConfiguration und die hervorgehobenen Bedingungen werden für jeden Testfall in einem kleinen Kontext ausgewertet.

## @step:report — Der Condition Evaluation Report
Warum habe ich keine `DataSource`? Warum wurde dieses Bean erzeugt? Starte mit **`debug=true`** (oder `--debug`), und Boot gibt den **Condition Evaluation Report** aus:

- *Positive matches*: angewendete Auto-Configurations und warum.
- *Negative matches*: verworfene und welche Bedingung scheiterte.
- *Exclusions* und *Unconditional classes*.

Der Test liest genau diesen Report (`ConditionEvaluationReport`) und prüft, dass `ScoreboardAutoConfiguration#scoreboard` angewendet wurde und es keine `DataSource` gibt (kein JDBC auf dem Classpath). Mit Actuator liefert der Endpoint **`/actuator/conditions`** dasselbe als JSON.
@describe: ScoreboardAutoConfiguration schickt dem hervorgehobenen Condition Report ihre positiven und negativen Treffer.

## @step:exclude — Eine Auto-Configuration ausschließen
Willst du eine Auto-Configuration nicht:

- `@SpringBootApplication(exclude = ScoreboardAutoConfiguration.class)`, oder `excludeName = "…"`, wenn die Klasse vielleicht nicht auf dem Classpath liegt.
- Die Property **`spring.autoconfigure.exclude=…`**, mit der es pro Umgebung geht, ohne Code anzufassen (das nutzt der Test).

> [!exam]
> Ausschließen ist drastischer als *Back-off*: Mit exclude wird **nichts** aus dieser Auto-Configuration erzeugt. Willst du nur ein Bean ersetzen, deklariere deins.
@describe: Die Property spring.autoconfigure.exclude erreicht die hervorgehobene ScoreboardAutoConfiguration, und die Anwendung startet ohne sie.

## @step:recap — Zusammenfassung
- **`@EnableAutoConfiguration`** lädt die Klassen aus `AutoConfiguration.imports`, **nach** deiner Konfiguration.
- **Bedingungen**: `OnClass`, `OnMissingBean`, `OnProperty`, `OnWebApplication`…
- **Back-off**: Dein Bean gewinnt; das ist der normale Weg, Boot anzupassen.
- **`debug=true`** → Condition Report; **`exclude`** / `spring.autoconfigure.exclude`, um sie zu entfernen.
- **`ApplicationContextRunner`** + `FilteredClassLoader`, um sie zu testen.
- Ein **eigener Starter** = ein Modul `-autoconfigure` + ein Modul `-starter` mit den Abhängigkeiten.

> [!key-idea]
> Auto-Configuration ist keine Magie: Es ist eine normale `@Configuration` mit Bedingungen, und du kannst immer fragen, warum sie angewendet wurde.
@describe: Gesamtansicht: oben die Erkennung, in der Mitte die Bedingungen, gespeist von Classpath und deinen Beans, unten die resultierenden Beans.
