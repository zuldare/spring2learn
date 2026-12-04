---
title: "Spring Boot: Starter und Anwendungsstart"
summary: Die Box-App von Hand zu starten hieß, Kontext, Tomcat und DispatcherServlet in main zu erzeugen. Sieh dir an, was Spring Boot dir abnimmt, mit @SpringBootApplication, SpringApplication.run, Startern, Runnern, Startup-Events und dem ausführbaren Jar.
minutes: 13
level: beginner
recap:
  intent: "Spring Boot ist Spring mit Meinung (opinionated): *Starter* bringen stimmige Abhängigkeiten mit, die Auto-Configuration erzeugt die üblichen Beans je nachdem, was auf dem Classpath liegt, und `SpringApplication.run` startet Kontext und Embedded Server aus einer `main`. Das Ergebnis wird als ausführbares Jar gepackt."
  pieces:
    - "`@SpringBootApplication` = `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan`"
    - "`SpringApplication.run(App.class, args)` → `ConfigurableApplicationContext`"
    - "`SpringApplicationBuilder`, `setWebApplicationType(...)`, `spring.main.*`"
    - "Starter: `spring-boot-starter-webmvc`, `-data-jpa`, `-security`, `-actuator`, `-test`…"
    - "`spring-boot-starter-parent` (oder die BOM `spring-boot-dependencies`) und `spring-boot-maven-plugin`"
    - "`CommandLineRunner`, `ApplicationRunner`, `ApplicationReadyEvent`"
  remember:
    - "`@SpringBootConfiguration` ist eine `@Configuration`; deshalb kann die Hauptklasse `@Bean`s deklarieren"
    - "`@ComponentScan` beginnt im Package der Hauptklasse: Leg sie ins Root-Package"
    - "`SpringApplication` wählt den Kontexttyp anhand des Classpaths: Servlet (Spring MVC), reaktiv (WebFlux) oder keiner"
    - "Ein Starter ist eine Abhängigkeit ohne Code, die andere bündelt; Parent/BOM legen ihre Versionen fest, also schreibst du kein `<version>`"
    - "Runner laufen, sobald der Kontext bereit ist, vor `ApplicationReadyEvent`; ihre Reihenfolge legst du mit `@Order` fest"
    - "`CommandLineRunner` bekommt `String... args`; `ApplicationRunner` bereits geparste `ApplicationArguments` (`--box=norte`)"
    - "`spring-boot-maven-plugin` packt ein **ausführbares Jar** (*Fat Jar*) neu, mit den Abhängigkeiten in `BOOT-INF/lib`: `java -jar app.jar`"
  traps:
    - "Liegt die Hauptklasse in einem Subpackage, werden Komponenten in Geschwister-Packages **nicht** gescannt"
    - "Spring Boot ist kein anderes Framework: Es ist weiterhin Spring (derselbe Container, dieselben Annotationen)"
    - "`@EnableWebMvc` in deiner Konfiguration **schaltet** die Spring-MVC-Auto-Configuration von Boot **ab**"
    - "Um als WAR auf einen externen Server zu deployen, musst du `SpringBootServletInitializer` erweitern"
  related:
    - auto-configuration
    - boot-properties
    - component-scan
quiz:
  - q: Welche drei Annotationen vereint @SpringBootApplication?
    options:
      - "@Configuration, @EnableWebMvc und @ComponentScan"
      - "@SpringBootConfiguration, @EnableAutoConfiguration und @ComponentScan"
      - "@SpringBootConfiguration, @EnableTransactionManagement und @EnableAutoConfiguration"
      - "@Component, @Bean und @Import"
    answer: 1
    explain: "@SpringBootConfiguration (eine Spezialisierung von @Configuration), @EnableAutoConfiguration (schaltet die Auto-Configuration ein) und @ComponentScan (ab dem Package der Klasse)."
  - q: Was ist ein Spring Boot Starter?
    options:
      - Eine Abhängigkeit, die eine stimmige Menge von Abhängigkeiten für ein Feature bündelt (etwa Web, JPA oder Security)
      - Eine Klasse, die die Anwendung startet
      - Ein verpflichtendes Maven-Plugin
      - Ein Startskript des Betriebssystems
    answer: 0
    explain: Starter enthalten fast keinen Code; sie sind Abhängigkeits-Deskriptoren. Mit spring-boot-starter-webmvc bekommst du Spring MVC, Jackson und Embedded Tomcat, und ihre Versionen legt Parent oder BOM von Spring Boot fest.
  - q: Wann läuft ein CommandLineRunner-Bean?
    options:
      - Bevor der Kontext erzeugt wird
      - Nur beim Start über die Kommandozeile ohne Argumente
      - Nachdem der Kontext refresht wurde, während SpringApplication.run und vor ApplicationReadyEvent
      - Beim Herunterfahren der Anwendung
    answer: 2
    explain: SpringApplication.run erzeugt und refresht den Kontext (und startet den Server), ruft die CommandLineRunner und ApplicationRunner in @Order-Reihenfolge auf und veröffentlicht dann ApplicationReadyEvent.
  - q: Die @SpringBootApplication-Klasse liegt in com.box.app und ein @Service in com.box.billing. Was passiert?
    options:
      - Er wird trotzdem registriert; Spring Boot scannt den ganzen Classpath
      - Er wird nicht registriert, weil das Scanning bei com.box.app beginnt und nur dessen Subpackages durchsucht
      - Er wird nur registriert, wenn er @Primary hat
      - Die Anwendung kompiliert nicht
    answer: 1
    explain: "@ComponentScan ohne Attribute nutzt das Package der annotierten Klasse. Deshalb sollte die Hauptklasse im Root-Package (com.box) liegen, oder du nutzt scanBasePackages."
  - q: Was erzeugt spring-boot-maven-plugin beim Packen?
    options:
      - Ein normales Jar ohne Abhängigkeiten
      - Immer ein WAR
      - Zwingend ein Docker-Image
      - Ein ausführbares Jar mit den Abhängigkeiten darin (BOOT-INF/lib), gestartet mit java -jar
    answer: 3
    explain: Das Goal repackage erzeugt ein Fat Jar mit eigenem Launcher (JarLauncher), der deine Klassen und die verschachtelten Abhängigkeiten lädt und deine main aufruft. Mit build-image kann es auch OCI-Images bauen, das ist aber optional.
  - q: Mit spring-boot-starter-webmvc auf dem Classpath, wie startest du die Anwendung ohne Webserver (etwa für einen Batch-Job)?
    options:
      - "SpringApplicationBuilder(...).web(WebApplicationType.NONE) oder spring.main.web-application-type=none"
      - Gar nicht; mit dem Starter startet Tomcat immer
      - Indem du @SpringBootApplication entfernst
      - Indem du immer server.port=-1 setzt
    answer: 0
    explain: SpringApplication leitet den Typ aus dem Classpath ab, aber du kannst ihn erzwingen. Mit NONE wird ein normaler ApplicationContext erzeugt, ohne Embedded Server.
---
## @step:problem — Alles in main zusammenbauen
Vor Spring Boot war der Start der Box-Web-App Klempnerarbeit in `main`:

1. Einen `AnnotationConfigWebApplicationContext` erzeugen und die Konfiguration registrieren, mit `@EnableWebMvc`, Jackson, `DataSource`, Transaktionen… alles von Hand deklariert.
2. Einen **Tomcat** erzeugen, Port und Connector setzen.
3. Das **`DispatcherServlet`** registrieren und auf `/` mappen.
4. Starten und warten.

Und obendrein die Versionen von Dutzenden Abhängigkeiten von Hand auswählen und abstimmen.

> [!problem]
> Fast jede Spring-Anwendung braucht dieselben Teile, fast gleich konfiguriert. Das in jedem Projekt zu wiederholen kostet Zeit und erzeugt Fehler.
@describe: Der Befehl java -jar ruft den rot hervorgehobenen ManualBootstrap auf, der Tomcat und das DispatcherServlet von Hand erzeugt.

## @step:annotation — @SpringBootApplication
Mit Spring Boot trägt die Hauptklasse eine Annotation, die drei in sich vereint:

- **`@SpringBootConfiguration`**: Sie ist eine `@Configuration` (du kannst darin `@Bean`s deklarieren) und markiert die Klasse, nach der `@SpringBootTest` sucht.
- **`@EnableAutoConfiguration`**: schaltet die **Auto-Configuration** ein (nächste Lektion).
- **`@ComponentScan`**: scannt **ab dem Package dieser Klasse** abwärts.

Der Test prüft das mit `AnnotatedElementUtils`: Die Klasse hat alle drei (und `@Configuration`, über `@SpringBootConfiguration`).

> [!exam]
> Leg die Hauptklasse ins **Root-Package**. Liegt sie in `com.box.app`, wird ein `@Service` in `com.box.billing` nicht gefunden.
@describe: SpringApplication erhält die hervorgehobene, mit @SpringBootApplication annotierte Klasse als primäre Konfigurationsquelle.

## @step:run — SpringApplication.run
`SpringApplication.run(BoxApplication.class, args)` erledigt den ganzen Start:

1. Bereitet das `Environment` vor (Properties, Profile, Argumente).
2. Wählt den **Kontexttyp** anhand des Classpaths: mit Spring MVC einen Servlet-Web-Kontext, mit WebFlux einen reaktiven, ohne Web-Bibliothek einen normalen.
3. Erzeugt und **refresht** den Kontext: Scanning, Auto-Configuration und Beans. Ist er Web, startet er den **Embedded Server**.
4. Führt die **Runner** aus und veröffentlicht `ApplicationReadyEvent`.
5. **Gibt** den `ConfigurableApplicationContext` **zurück**.

Der Test startet die App mit `server.port=0` (freier Port) und prüft, dass der Kontext ein `WebServerApplicationContext` mit echtem Port ist.
@describe: Der Befehl ruft run(args) auf SpringApplication auf; die Auto-Configuration greift und startet den Embedded Tomcat. SpringApplication und Tomcat sind hervorgehoben.

## @step:starters — Starter und der Parent
Woher kommen Tomcat, Jackson oder Hibernate? Aus den **Startern**: Abhängigkeiten **ohne Code**, die alles bündeln, was ein Feature braucht.

```xml
<parent>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-parent</artifactId>
  <version>4.0.9</version>
</parent>
<dependencies>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc</artifactId> <!-- ohne <version> -->
  </dependency>
</dependencies>
```

- `spring-boot-starter-webmvc` bringt Spring MVC, Jackson und Embedded Tomcat; `-data-jpa` Hibernate und Spring Data; `-security`, `-actuator`, `-test`…
- Der **Parent** (oder der Import der BOM `spring-boot-dependencies`) legt kompatible Versionen von allem fest: Deshalb schreibst du kein `<version>`. Außerdem konfiguriert er Compiler, Ressourcen und das Boot-Plugin.

> [!spring]
> In Spring Boot 4 heißt der Servlet-Web-Starter `spring-boot-starter-webmvc`; in früheren Versionen `spring-boot-starter-web`. Gleiche Idee.
@describe: Die Starter aus der pom, außerhalb des Kontexts und hervorgehoben, legen die Jars auf den Classpath; die Auto-Configuration sieht sie und handelt.

## @step:runners — Code beim Start: Runner
Um beim Start etwas zu tun (Daten laden, etwas prüfen, einen Prozess anstoßen), deklarierst du ein Bean vom Typ:

- **`CommandLineRunner`**: bekommt die Argumente unverändert, `String... args`.
- **`ApplicationRunner`**: bekommt bereits geparste **`ApplicationArguments`**: `args.getOptionValues("box")` für `--box=norte`.

Sie laufen, sobald der Kontext **bereit ist** (alle Beans erzeugt, Server gestartet), innerhalb von `run()`, in **`@Order`**-Reihenfolge. Der Test prüft es: `seed: 2 args` und danach `open: box=[norte]`.
@describe: SpringApplication ruft run(args) auf den hervorgehobenen Runnern auf, sobald der Kontext bereit ist.

## @step:events — Startup-Events
Während des Starts veröffentlicht `SpringApplication` Events. Die nützlichsten:

- **`ApplicationStartedEvent`**: Kontext refresht, **vor** den Runnern.
- **`ApplicationReadyEvent`**: **nach** den Runnern. Die Anwendung ist bereit für Traffic.
- **`ApplicationFailedEvent`**: Der Start ist fehlgeschlagen.

`StartupHooks` hört mit `@EventListener` auf `ApplicationReadyEvent` und notiert `ready`, was im Log **nach** beiden Runnern erscheint.

> [!exam]
> Reihenfolge zum Merken: Kontext refresht → `ApplicationStartedEvent` → Runner → `ApplicationReadyEvent`.
@describe: SpringApplication veröffentlicht das hervorgehobene ApplicationReadyEvent, nachdem die Runner gelaufen sind.

## @step:customize — Den Start anpassen
`SpringApplication` lässt sich vor dem Start anpassen, mit **`SpringApplicationBuilder`** oder mit `spring.main.*`-Properties:

- `.web(WebApplicationType.NONE)`: kein Server, selbst mit Spring MVC auf dem Classpath (praktisch für Batch-Jobs oder Tools).
- `.properties(...)`, `.profiles(...)`, Banner (`spring.main.banner-mode=off`), verzögerter Start (`spring.main.lazy-initialization`)…

Der zweite Test startet dieselbe Anwendung ohne Server: Der Kontext ist **kein** `WebServerApplicationContext`.
@describe: Der Befehl verlangt von der hervorgehobenen SpringApplication web(NONE): Die Anwendung startet ohne Tomcat.

## @step:jar — Das ausführbare Jar
`spring-boot-maven-plugin` (Goal `repackage`) macht aus dem normalen Jar ein **ausführbares Jar** (*Fat Jar*):

```text
box.jar
├── META-INF/MANIFEST.MF     Main-Class: org.springframework.boot.loader.launch.JarLauncher
├── BOOT-INF/classes/        deine Klassen und Ressourcen
└── BOOT-INF/lib/            alle Abhängigkeiten, als verschachtelte Jars
```

`java -jar box.jar` startet den **`JarLauncher`** von Spring Boot, der aus den verschachtelten Jars einen Classpath baut und deine `main` aufruft. Kein Applikationsserver nötig: Tomcat steckt drin.

> [!exam]
> Um als **WAR** auf einen externen Tomcat zu deployen, packst du als `war` und erweiterst `SpringBootServletInitializer`. Das Plugin kann mit `spring-boot:build-image` auch Container-Images bauen.
@describe: Das hervorgehobene java -jar box.jar startet den JarLauncher, der main aufruft, die wiederum SpringApplication aufruft.

## @step:recap — Zusammenfassung
- **`@SpringBootApplication`** = `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan` (ab dem Root-Package).
- **`SpringApplication.run`**: Environment → Kontexttyp → Refresh (und Server) → Runner → `ApplicationReadyEvent`.
- **Starter** + **Parent/BOM**: stimmige Abhängigkeiten, ohne Versionen.
- **`CommandLineRunner`/`ApplicationRunner`** mit `@Order`; Startup-**Events**.
- **Fat Jar** mit `spring-boot-maven-plugin`: `java -jar`.

> [!key-idea]
> Spring Boot ersetzt Spring nicht: Es konfiguriert Spring für dich, mit sinnvollen Standardwerten, die du ändern kannst.
@describe: Gesamtansicht: Befehl, SpringApplication, Hauptklasse, Auto-Configuration und Tomcat in einer Reihe; oben die Starter, unten die Runner und das Ready-Event.
