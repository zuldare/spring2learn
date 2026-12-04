---
title: Properties, Profile und SpEL
summary: Name und Kapazität der Box standen im Code. Verschiebe sie in eine Properties-Datei, lies sie mit @Value und dem Environment, berechne Werte mit SpEL und tausche Implementierungen pro Umgebung mit @Profile.
minutes: 14
level: intermediate
recap:
  intent: Konfiguration, die sich zwischen Umgebungen ändert, lebt außerhalb des Codes. Springs `Environment` kombiniert mehrere Property-Quellen (Dateien, Umgebungsvariablen, System-Properties) und weiß, welche Profile aktiv sind; `@Value` injiziert ihre Werte und `@Profile` entscheidet, welche Beans existieren.
  pieces:
    - "`@PropertySource(\"classpath:box.properties\")`: fügt dem `Environment` eine Datei hinzu"
    - "`Environment`: `getProperty(key)`, `getProperty(key, default)`, `getProperty(key, Type)`, `getRequiredProperty(key)`, `getActiveProfiles()`"
    - "`@Value(\"${key:default}\")`: Property-Platzhalter; `@Value(\"#{expression}\")`: SpEL"
    - "`PropertySourcesPlaceholderConfigurer`: löst `${…}` strikt auf; wird mit einer **static** `@Bean` deklariert"
    - "`@Profile(\"prod\")`, `@Profile({\"dev\", \"default\"})`, `@Profile(\"!prod\")`, `@Profile(\"dev & cloud\")`"
    - "Profile aktivieren: `spring.profiles.active`, `env.setActiveProfiles()`, `@ActiveProfiles` in Tests"
  remember:
    - "`${…}` liest eine Property; `#{…}` wertet einen SpEL-Ausdruck aus; sie lassen sich verschachteln: `#{${box.capacity} * 2}`"
    - "In SpEL referenziert man eine Bean per Name: `#{coachRoster.size()}`; eine Klasse mit `T(java.lang.Math)`"
    - "Nützliche SpEL-Variablen: `systemProperties`, `systemEnvironment`; Elvis-Operator `?:` und Safe Navigation `?.`"
    - "In reinem Spring schlagen System-Properties (`-D`) Umgebungsvariablen, und diese schlagen `@PropertySource`"
    - "Ist kein Profil aktiv, wird das Profil `default` aktiviert"
    - "Profile werden **vor** dem Refresh des Context aktiviert; spätere Änderungen haben keine Wirkung"
  traps:
    - "Ohne `PropertySourcesPlaceholderConfigurer` bleibt ein fehlendes `${key}` als wörtlicher Text stehen; mit ihm (und in Spring Boot) scheitert der Start"
    - "Die `@Bean` des `PropertySourcesPlaceholderConfigurer` muss `static` sein; sonst wird sie zu spät erzeugt und die `@Value`s dieser Klasse werden nicht aufgelöst"
    - "In reinem Spring trennt `@Value(\"${list}\") List<String>` nicht an Kommas (du bekommst ein Element); nutze `String[]`, SpEL `.split(',')` oder Spring Boot"
    - "`getProperty` liefert `null` für einen fehlenden Schlüssel; `getRequiredProperty` wirft `IllegalStateException`"
    - "Eine Bean ohne `@Profile` existiert immer, egal welches Profil aktiv ist"
  related:
    - component-scan
    - bean-lifecycle
    - boot-properties
quiz:
  - q: Was ist der Unterschied zwischen @Value("${box.capacity}") und @Value("#{box.capacity}")?
    options:
      - Keiner, sie sind Synonyme
      - "${…} liest die Property box.capacity aus dem Environment; #{…} wertet SpEL aus, wo box.capacity die Property capacity einer Bean namens box wäre"
      - "${…} ist SpEL und #{…} liest Properties"
      - "#{…} funktioniert nur in XML-Dateien"
    answer: 1
    explain: "${…}-Platzhalter werden gegen die Property-Quellen aufgelöst. #{…} ist die Spring Expression Language, die Beans lesen, Methoden aufrufen, rechnen, T(Class) nutzen und, wenn du willst, ein ${…} enthalten kann."
  - q: "Du hast @Value(\"${box.capacity:10}\"). Was wird injiziert, wenn box.capacity=12 in der Datei steht?"
    options:
      - "10"
      - "12"
      - "\"12:10\""
      - Es scheitert, weil es zwei Werte gibt
    answer: 1
    explain: Was nach dem Doppelpunkt kommt, ist der Standardwert, der nur genutzt wird, wenn die Property in keiner Quelle existiert.
  - q: Ein Spring-Context (ohne Boot) deklariert keinen PropertySourcesPlaceholderConfigurer, und eine Bean hat @Value("${box.owner}"), das nicht existiert. Was passiert?
    options:
      - Der Start scheitert mit "Could not resolve placeholder"
      - Es wird null injiziert
      - Es wird der wörtliche Text "${box.owner}" injiziert
      - Es wird ein leerer String injiziert
    answer: 2
    explain: Ohne den Configurer nutzt Spring einen Standard-Resolver, der nachsichtig ist und den Platzhalter unaufgelöst lässt. Mit PropertySourcesPlaceholderConfigurer (den Spring Boot selbst registriert) ist er strikt und der Start scheitert. Deshalb empfiehlt es sich immer, ihn zu deklarieren.
  - q: Warum muss die @Bean-Methode, die einen PropertySourcesPlaceholderConfigurer liefert, static sein?
    options:
      - Weil statische Beans schneller sind
      - Weil er ein BeanFactoryPostProcessor ist und vor den anderen Beans erzeugt werden muss, ohne seine Konfigurationsklasse zu instanziieren
      - Weil es nur einen pro JVM geben darf
      - Muss sie nicht; das ist nur eine Konvention
    answer: 1
    explain: BeanFactoryPostProcessors wirken auf die Definitionen, bevor normale Beans erzeugt werden. Ist die Methode nicht static, muss Spring zuerst die @Configuration-Klasse erzeugen, um sie aufzurufen, und die eigenen @Values dieser Klasse bleiben unverarbeitet (Spring loggt eine Warnung).
  - q: Kein Profil ist aktiv. Welche Bean wird erzeugt, @Profile({"dev", "default"}) ConsoleMailer oder @Profile("prod") SmtpMailer?
    options:
      - Beide
      - Keine
      - ConsoleMailer, weil ohne aktive Profile das Profil default aktiviert wird
      - SmtpMailer, weil prod das Standardprofil ist
    answer: 2
    explain: Aktivierst du kein Profil, aktiviert Spring das Profil namens default (konfigurierbar mit spring.profiles.default). Deshalb funktioniert @Profile("default") für die Standardimplementierung.
  - q: Welcher Profil-Ausdruck aktiviert eine Bean in allen Umgebungen außer Produktion?
    options:
      - "@Profile(\"!prod\")"
      - "@Profile(\"not-prod\")"
      - "@Profile(\"-prod\")"
      - "@Profile(\"prod=false\")"
    answer: 0
    explain: Profil-Ausdrücke unterstützen ! (nicht), & (und) und | (oder), mit Klammern zum Kombinieren, zum Beispiel @Profile("dev & (cloud | local)").
---
## @step:problem — Fest verdrahtete Werte
`HardcodedSettings` liefert Name, Kapazität und Tarife der Box, **im Code festgeschrieben**.

Eröffnest du morgen eine zweite Box mit Kapazität 20 oder willst im Test eine kleine Kapazität, musst du **Code ändern und neu kompilieren**. Dasselbe gilt für Umgebungsabhängiges: In der Entwicklung sollen E-Mails auf die Konsole gehen, nicht über SMTP.

> [!problem]
> Der Code sollte in jeder Umgebung derselbe sein. Was sich ändert (Werte und manche Teile), muss außerhalb leben.
@describe: Im Context ist nur HardcodedSettings, rot markiert: Die Werte stehen im Code.

## @step:property-source — Eine Datei und das Environment
Die Werte wandern nach `box.properties`, und `@PropertySource("classpath:box.properties")` fügt die Datei dem **`Environment`** hinzu.

Das `Environment` ist die Spring-Komponente, die zwei Dinge weiß:

- **Properties**: eine geordnete Liste von *Property Sources*. Bei der Suche nach einem Schlüssel gewinnt die erste Quelle, die ihn hat.
- **Profile**: welche aktiv sind und welches das Standardprofil ist.

Du kannst es wie jede Bean injizieren und `getProperty("box.name")` fragen, mit Standardwert oder unter Angabe eines Typs: `getProperty("box.capacity", Integer.class)`.
@describe: Außerhalb des Context erscheint die Datei box.properties und schickt @PropertySource an das Environment; beide sind markiert. BoxSettings steht daneben.

## @step:value — @Value und ${…}-Platzhalter
Normalerweise fragst du das `Environment` nicht von Hand; du injizierst den Wert direkt mit **`@Value`**:

- `@Value("${box.name}")`: ein **Property-Platzhalter**. Spring ersetzt ihn durch den Wert.
- `@Value("${box.capacity:10}")`: Was nach dem Doppelpunkt kommt, ist der **Standardwert**, falls der Schlüssel nicht existiert.
- Spring **konvertiert** den Text in den Parametertyp: `"12"` wird zu einem `int`.

`@Value` funktioniert an Konstruktorparametern (wie hier), Feldern und Settern.

> [!key-idea]
> `${…}` = „such mir diese Property“. Es berechnet nichts, es ersetzt nur.
@describe: Das Environment, mit der Datei verbunden, injiziert ${box.name} in das markierte BoxSettings.

## @step:spel — SpEL: Ausdrücke mit #{…}
Wenn du **rechnen** musst, nutzt du die *Spring Expression Language* mit `#{…}`:

- `#{${box.capacity} * 2}`: ein Platzhalter in einem Ausdruck. Zuerst wird `${…}` aufgelöst, dann rechnet SpEL: 24.
- `#{coachRoster.size() * 6}`: ruft eine Methode **einer anderen Bean** auf, per Name.
- `#{systemProperties['box.tz'] ?: 'Europe/Madrid'}`: liest eine System-Property, mit dem **Elvis-Operator** als Plan B.
- `#{'${box.plans}'.split(',')}`: trennt die kommagetrennte Liste.

Weitere SpEL-Elemente, die in der Prüfung vorkommen: `T(java.lang.Math).max(a, b)` für Klassen und statische Methoden, `systemEnvironment['HOME']`, Safe Navigation `bean?.field` sowie logische und Vergleichsoperatoren.
@describe: coachRoster, markiert zusammen mit BoxSettings, injiziert ihm das Ergebnis von #{coachRoster.size()}.

## @step:precedence — Wer gewinnt? Die Reihenfolge der Quellen
Derselbe Schlüssel kann an mehreren Stellen stehen. In einer Standard-Spring-Anwendung (`StandardEnvironment`) ist die Suchreihenfolge:

1. **System-Properties der JVM** (`-Dbox.name=…`).
2. **Umgebungsvariablen** des Betriebssystems.
3. Mit **`@PropertySource`** hinzugefügte Dateien, in der Reihenfolge der Deklaration.

Der Test startet mit `-Dbox.name=CrossFit Sur`, und das schlägt die Datei. Außerdem zeigt er, dass `getRequiredProperty` bei fehlendem Schlüssel `IllegalStateException` wirft, während `getProperty` `null` liefern würde.

> [!exam]
> In Spring Boot ist die Liste der Quellen viel länger (Kommandozeilenargumente, `application.properties`, Profile …). Das siehst du in der Lektion zu Boot-Properties.
@describe: Die System-Property -Dbox.name erscheint und schickt CrossFit Sur an das Environment, beide markiert: Sie schlägt die Datei.

## @step:placeholder-trap — Falle: das ${…}, das es nicht gibt
Was, wenn ein `@Value("${box.owner}")` einen Schlüssel verlangt, den niemand definiert? Das kommt darauf an:

- **Ohne** `PropertySourcesPlaceholderConfigurer` nutzt Spring einen nachsichtigen Resolver, und die Bean bekommt den wörtlichen Text `"${box.owner}"`. Der Fehler bleibt unbemerkt.
- **Mit** ihm ist die Auflösung **strikt** und der Start scheitert: "Could not resolve placeholder 'box.owner'".

Deshalb deklariert `PropsConfig` ihn mit einer **static** `@Bean`-Methode. Er ist ein `BeanFactoryPostProcessor`: Er muss vor den anderen Beans existieren, und weil er `static` ist, muss Spring nicht erst die Konfigurationsklasse erzeugen.

> [!exam]
> Spring Boot registriert diesen Configurer automatisch, in Boot verhindert ein unaufgelöster Platzhalter also **immer** den Start (außer er hat einen Standardwert).
@describe: PlaceholderConfigurer, gelb markiert, schickt resolve ${…} an BoxSettings: Mit ihm lässt ein Platzhalter ohne Wert den Start scheitern.

## @step:profiles — @Profile: Beans pro Umgebung
Nicht nur Werte ändern sich zwischen Umgebungen; manchmal ändert sich **das Teil selbst**. In der Entwicklung gehen E-Mails auf die Konsole, in Produktion über SMTP.

- `@Profile({"dev", "default"}) ConsoleMailer`: existiert, wenn `dev` aktiv ist … oder wenn **kein Profil aktiv ist** (dann wird das Profil `default` aktiviert).
- `@Profile("prod") SmtpMailer`: nur in Produktion.
- `@Profile("!prod") AuditMailListener`: überall **außer** in Produktion. Es gibt auch `&` und `|`.

Eine Bean **ohne** `@Profile` wird immer erzeugt. `@Profile` funktioniert an `@Component`-Klassen, an `@Configuration`-Klassen (wirkt auf alle ihre `@Bean`s) und an `@Bean`-Methoden.
@describe: WelcomeService und die beiden Mailer erscheinen, ConsoleMailer und SmtpMailer, markiert. Ohne aktives Profil kommt das Paket default von ConsoleMailer.

## @step:activate — Ein Profil aktivieren
Wege, Profile zu aktivieren:

- Die Property `spring.profiles.active=prod` (als `-D`, als Umgebungsvariable `SPRING_PROFILES_ACTIVE` oder, in Boot, in `application.properties`).
- Im Code: `ctx.getEnvironment().setActiveProfiles("prod")` **vor** `register()` und `refresh()`.
- In Tests: `@ActiveProfiles("prod")`.

Mit aktivem `prod` bekommt `WelcomeService` den `SmtpMailer`; `ConsoleMailer` und `AuditMailListener` existieren nicht.

> [!exam]
> Das Profil nach dem Refresh des Context zu aktivieren ändert nichts: Die Beans sind schon erzeugt. Und Vorsicht: Sobald du irgendein Profil aktivierst, ist `default` **nicht mehr** aktiv.
@describe: Nur SmtpMailer bleibt, markiert zusammen mit WelcomeService, der das Paket prod bekommt.

## @step:recap — Zusammenfassung
- **Quellen** → `Environment` → `@Value("${…}")`. Standardwert mit `:`.
- **SpEL** mit `#{…}`: Arithmetik, Beans per Name, `T(...)`, `systemProperties`, Elvis.
- **Reihenfolge** in reinem Spring: `-D` > Umgebungsvariablen > `@PropertySource`.
- **`PropertySourcesPlaceholderConfigurer`** (`static @Bean`) macht `${…}` strikt; Boot bringt ihn von Haus aus mit.
- **`@Profile`** entscheidet, welche Beans existieren; ohne aktive Profile gilt `default`.

> [!key-idea]
> Dasselbe Artefakt in jeder Umgebung; Properties und Profile entscheiden, was sich ändert.
@describe: Endansicht: Die Datei und die System-Property speisen das Environment, das BoxSettings und WelcomeService versorgt; darunter die beiden Mailer pro Profil.
