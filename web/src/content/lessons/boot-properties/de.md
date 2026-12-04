---
title: Properties in Boot
summary: Die Box-Konfiguration war über Dutzende @Value-Annotationen verteilt, mit wiederholtem Präfix und ohne Validierung. Fasse sie mit @ConfigurationProperties in einem Record zusammen, lerne, wo und in welcher Reihenfolge Boot nach Properties sucht, wie Profile und Relaxed Binding funktionieren und wie du beim Start validierst.
minutes: 14
level: intermediate
recap:
  intent: "Spring Boot lädt Properties aus vielen Quellen (Dateien `application.properties`/`.yml`, profilspezifische Dateien, Umgebungsvariablen, System-Properties, Argumente…) in einer festen Rangfolge, und `@ConfigurationProperties` gießt sie in ein Objekt mit Typen, Standardwerten und Validierung."
  pieces:
    - "`application.properties` / `application.yml` in `classpath:/`, `classpath:/config/`, `./` und `./config/`"
    - "`application-{profile}.yml` + `spring.profiles.active`; YAML-Dokumente mit `spring.config.activate.on-profile`"
    - "`@ConfigurationProperties(prefix = \"box\")` an einer Klasse oder einem *Record*"
    - "`@ConfigurationPropertiesScan` oder `@EnableConfigurationProperties(BoxProperties.class)`"
    - "`@Validated` + Bean Validation; `@DefaultValue` für Standardwerte in Konstruktoren"
    - "`spring.config.import`, `spring-boot-configuration-processor` (Metadaten für die IDE)"
  remember:
    - "Rangfolge (höchste bis niedrigste, zusammengefasst): Test-Properties → Kommandozeilenargumente → `SPRING_APPLICATION_JSON` → System-Properties (`-D`) → Umgebungsvariablen → Konfigurationsdateien → `@PropertySource` → Default-Properties"
    - "Unter den Dateien: Profilspezifische schlagen allgemeine, und die außerhalb des Jars schlagen die darin"
    - "*Relaxed Binding*: `box.max-athletes`, `box.maxAthletes`, `box.max_athletes` und die Variable `BOX_MAXATHLETES` landen im selben Feld; die kanonische Form ist *kebab-case*"
    - "`@ConfigurationProperties` konvertiert Typen: `Duration` (`60m`, `PT45M`), `DataSize`, Listen, Maps und verschachtelte Objekte"
    - "Ein *Record* oder ein einzelner Konstruktor bindet über den Konstruktor (unveränderlich); eine Klasse mit Settern über die Setter"
    - "Mit `@Validated` **verhindert** ein ungültiger Wert **den Start der Anwendung**"
  traps:
    - "Eine `@ConfigurationProperties`-Klasse ist nicht von selbst ein Bean: Du brauchst `@ConfigurationPropertiesScan`, `@EnableConfigurationProperties` oder `@Component`"
    - "Relaxed Binding gilt nicht für `@Value`, das den exakten Namen braucht (in seiner kanonischen kebab-case-Form)"
    - "Liegen im selben Verzeichnis `application.properties` und `application.yml`, gewinnt die `.properties`"
    - "`@ConfigurationProperties` unterstützt kein SpEL; `@Value` schon"
  related:
    - properties-profiles
    - auto-configuration
    - actuator
quiz:
  - q: Die Property box.max-athletes ist 12 in application.yml, 20 in application-prod.yml, und du startest mit dem Profil prod und --box.max-athletes=40. Welcher Wert gilt?
    options:
      - "12"
      - "20"
      - "40"
      - Es schlägt wegen doppelter Werte fehl
    answer: 2
    explain: Kommandozeilenargumente haben höhere Priorität als jede Konfigurationsdatei. Ohne das Argument würde application-prod.yml (20) application.yml (12) schlagen.
  - q: Was ist der Vorteil von @ConfigurationProperties gegenüber @Value?
    options:
      - Es unterstützt SpEL-Ausdrücke
      - Es fasst Properties unter einem Präfix in einem Objekt zusammen, mit Typen, Relaxed Binding, verschachtelten Objekten und Validierung
      - Es ist zur Laufzeit schneller
      - Es funktioniert ohne Spring Boot
    answer: 1
    explain: "@Value injiziert einzelne Werte, mit SpEL, aber ohne Validierung oder Relaxed Binding. @ConfigurationProperties ist in Boot der empfohlene Weg für strukturierte Konfiguration."
  - q: Du hast einen Record BoxProperties, annotiert mit @ConfigurationProperties("box"). Was fehlt, damit er als Bean existiert?
    options:
      - Nichts; die Annotation registriert ihn bereits
      - "@ConfigurationPropertiesScan, @EnableConfigurationProperties(BoxProperties.class) oder @Component"
      - "@Bean an jedem Feld"
      - "@Value am Konstruktor"
    answer: 1
    explain: "@ConfigurationProperties beschreibt nur, wie gebunden wird. Um ihn zu registrieren, scannst du Properties-Klassen, aktivierst sie explizit oder markierst Setter-basierte Klassen mit @Component."
  - q: Welche dieser Varianten erreicht das Feld maxAthletes von @ConfigurationProperties("box") NICHT per Relaxed Binding?
    options:
      - box.max-athletes
      - box.maxAthletes
      - Die Umgebungsvariable BOX_MAXATHLETES
      - box.athletes.max
    answer: 3
    explain: Relaxed Binding akzeptiert kebab-case, camelCase, Unterstriche und die Großschreibung von Umgebungsvariablen, ändert aber nicht die Struktur des Namens. box.athletes.max wäre eine andere, verschachtelte Property.
  - q: BoxProperties trägt @Validated und @Min(1) an maxAthletes. Du startest mit box.max-athletes=0. Was passiert?
    options:
      - Es startet mit dem Wert 0
      - Es startet mit dem Standardwert
      - Die Anwendung startet nicht, und der Fehler nennt die Property und die verletzte Bedingung
      - Die Validierung wird ignoriert, weil es ein Record ist
    answer: 2
    explain: "Die Validierung von @ConfigurationProperties passiert beim Binden, während des Starts. Beim Start zu scheitern ist viel besser, als den falschen Wert in Produktion zu entdecken."
  - q: Wann wird application-prod.yml geladen?
    options:
      - Immer, nach application.yml
      - Nur wenn das Profil prod aktiv ist, und seine Werte haben Vorrang vor application.yml
      - Nur wenn sie mit @PropertySource importiert wird
      - Nie; profilspezifische Dateien sind deprecated
    answer: 1
    explain: Boot lädt application.yml und für jedes aktive Profil application-{profile}.yml, die höhere Priorität hat. Eine YAML-Datei kann auch mehrere, durch --- getrennte Dokumente mit spring.config.activate.on-profile enthalten.
---
## @step:problem — Ein @Value pro Property
`ValueBasedSettings` liest die Box-Konfiguration mit einem `@Value` pro Property:

- Das Präfix `box.` wiederholt sich in jeder Zeile, und ein Tippfehler fällt erst beim Start auf (oder schlimmer, bleibt unaufgelöst).
- `class-duration` kommt als `String` an und muss von Hand konvertiert werden.
- Niemand prüft, ob `max-athletes` sinnvoll ist.

> [!problem]
> Die Konfiguration eines Moduls ist **ein Objekt**: Sie sollte in einem Zug gelesen werden, mit ihren Typen und ihren Regeln.
@describe: Das Environment füllt das rot hervorgehobene ValueBasedSettings mit einem @Value pro Property.

## @step:files — application.yml und wo Boot sie sucht
Spring Boot lädt die Dateien **`application.properties`** oder **`application.yml`** von selbst. Es sucht in `classpath:/`, `classpath:/config/`, im aktuellen Verzeichnis und in `./config/` (die außerhalb des Jars haben höhere Priorität).

```yaml
box:
  name: CrossFit Norte
  max-athletes: 12
  class-duration: 60m
  plans: [monthly, ten-pack, drop-in]
  address:
    city: Madrid
```

YAML erlaubt Hierarchien und Listen, ohne Präfixe zu wiederholen. Um weitere Dateien einzubinden: `spring.config.import=optional:file:./secrets.yml`.

> [!warning]
> Liegen am selben Ort eine `application.properties` und eine `application.yml` mit demselben Schlüssel, gewinnt die `.properties`.
@describe: Die Datei application.yml, außerhalb des Kontexts und zusammen mit dem Environment hervorgehoben, wird beim Start geladen.

## @step:configuration-properties — @ConfigurationProperties
`BoxProperties` ist ein **Record**, annotiert mit `@ConfigurationProperties(prefix = "box")`. Der **`Binder`** von Boot nimmt jede Property `box.*` und gießt sie **per Name** hinein:

- `box.name` → `name`, `box.max-athletes` → `maxAthletes`…
- Als Record bindet er **über den Konstruktor**: ein unveränderliches Objekt. Eine Klasse mit *Settern* funktioniert auch.
- Er wird mit **`@ConfigurationPropertiesScan`** an der Anwendung (oder `@EnableConfigurationProperties(BoxProperties.class)`) als Bean registriert und wie jedes andere injiziert: `BoxInfoService(BoxProperties box)`.

> [!exam]
> `@ConfigurationProperties` **allein** erzeugt kein Bean. Und anders als `@Value` unterstützt es kein SpEL.
@describe: Das Environment übergibt box.* an den Binder, der die BoxProperties erzeugt; beide sind hervorgehoben.

## @step:types — Typen, Listen und verschachtelte Objekte
Der `Binder` konvertiert den Text in den Typ jedes Felds:

- `int maxAthletes` ← `"12"`.
- `Duration classDuration` ← `"60m"` (auch `PT45M`, `30s`, `2h`). Mit **`@DefaultValue("60m")`**, falls die Property fehlt.
- `List<String> plans` ← eine YAML-Liste (oder `"a,b,c"`).
- `Address address` ← `box.address.*`: ein **verschachteltes** Objekt. Mit `@Valid` werden auch seine Felder validiert.

Es gibt Converter für `DataSize` (`10MB`), Enums, `Map` und mehr. Der Test prüft jeden einzelnen.
@describe: Der Binder übergibt den hervorgehobenen BoxProperties den Wert "60m", bereits in eine Duration konvertiert.

## @step:relaxed — Relaxed Binding
Boot akzeptiert **mehrere Schreibweisen** desselben Namens:

- `box.max-athletes` (*kebab-case*, die kanonische Form, empfohlen in Dateien).
- `box.maxAthletes` (*camelCase*), `box.max_athletes`.
- `BOX_MAXATHLETES` als **Umgebungsvariable** (Großbuchstaben, der Punkt wird zu `_`, ohne Bindestriche).

Der Test nutzt `box.maxAthletes=25` und eine ISO-Dauer (`PT45M`), und beides kommt an.

> [!exam]
> Relaxed Binding gehört zu `@ConfigurationProperties`. Bei `@Value` musst du den Namen in seiner kanonischen Form verwenden.
@describe: Der hervorgehobene Binder empfängt maxAthletes und bindet es, als wäre es max-athletes.

## @step:profiles — Profilspezifische Dateien
Mit aktivem Profil `prod` lädt Boot zusätzlich **`application-prod.yml`**, die gegenüber `application.yml` **gewinnt**:

- `box.max-athletes` wird zu 20.
- Der Rest (`name`, `address`…) kommt weiter aus `application.yml`.

Das Profil aktivierst du mit `spring.profiles.active=prod` (in einer Datei, als `-D`, als Variable `SPRING_PROFILES_ACTIVE` oder als Argument) oder in Tests mit `@ActiveProfiles`. In einer einzigen YAML-Datei kannst du Dokumente mit `---` und `spring.config.activate.on-profile: prod` trennen.
@describe: Die hervorgehobene application-prod.yml steuert max-athletes 20 zum Environment bei und schlägt application.yml.

## @step:precedence — Wer gewinnt? Die Reihenfolge in Boot
Boot ordnet seine Property-Quellen. Zusammenfassung, von **höchster** zu niedrigster Priorität:

1. Test-Properties (`@TestPropertySource`, `@SpringBootTest(properties = …)`).
2. **Kommandozeilenargumente** (`--box.max-athletes=40`).
3. `SPRING_APPLICATION_JSON`.
4. Java-**System-Properties** (`-D`).
5. **Umgebungsvariablen**.
6. **Konfigurationsdateien**: profilspezifisch außerhalb des Jars > profilspezifisch darin > allgemein außerhalb > allgemein darin.
7. `@PropertySource`.
8. Default-Properties (`SpringApplication.setDefaultProperties`).

Der Test prüft es: `-D` (30) schlägt beide YAML-Dateien, und das Argument (40) schlägt alles.

> [!exam]
> Am häufigsten gefragt: Die **Kommandozeile** schlägt fast alles, und **Profil**-Dateien schlagen allgemeine.
@describe: Das Argument --box.max-athletes=40, zusammen mit dem Environment hervorgehoben, schlägt die YAML-Dateien.

## @step:validation — Beim Start validieren
Mit **`@Validated`** an der Properties-Klasse und Bean-Validation-Annotationen (`@NotBlank`, `@Min`, `@Max`…) validiert der `Binder` beim Binden. Mit `box.max-athletes=0` **startet** die Anwendung **nicht**, und der Fehler sagt, welche Property welche Regel verletzt: `box.maxAthletes`, "must be greater than or equal to 1".

> [!key-idea]
> Beim Start mit einer klaren Meldung zu scheitern ist viel besser, als den falschen Wert in Produktion zu entdecken. Um verschachtelte Objekte zu validieren: `@Valid` am Feld.
@describe: Der Binder lässt die hervorgehobene Bean Validation @Min(1) prüfen; das scheitert, und die Anwendung startet nicht.

## @step:recap — Zusammenfassung
- **Dateien**: `application.properties`/`.yml` und `application-{profile}.yml`.
- **Reihenfolge**: Tests > Kommandozeile > `-D` > Umgebung > Dateien (Profil > allgemein, außerhalb > innerhalb) > `@PropertySource`.
- **`@ConfigurationProperties(prefix)`** + `@ConfigurationPropertiesScan`: Typen, Listen, verschachtelte Objekte, `@DefaultValue`.
- **Relaxed Binding**: `max-athletes` = `maxAthletes` = `BOX_MAXATHLETES`.
- **`@Validated`**: Der Start scheitert bei ungültigen Werten.

> [!key-idea]
> `@Value` für einen einzelnen Wert; `@ConfigurationProperties` für die Konfiguration eines Moduls.
@describe: Gesamtansicht: außerhalb die Dateien und Argumente, im Kontext das Environment, der Binder, BoxProperties mit seiner Validierung und BoxInfoService.
