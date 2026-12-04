---
title: Spring MVC
summary: Den Kursplan der Box lieferte ein Servlet, das von Hand routete, konvertierte und JSON schrieb. Sieh dir an, wie das DispatcherServlet jede Anfrage empfängt, den Controller findet, die Parameter bindet und zwischen einer View und dem Response-Body wählt.
minutes: 14
level: intermediate
recap:
  intent: "Spring MVC setzt das Front-Controller-Pattern um: Ein einziges Servlet, das `DispatcherServlet`, empfängt jede Anfrage, fragt die `HandlerMapping`s, welche Controller-Methode sie behandelt, bindet die Parameter, ruft sie auf und macht aus dem Ergebnis eine View (mit einem `ViewResolver`) oder den Response-Body (mit einem `HttpMessageConverter`)."
  pieces:
    - "`DispatcherServlet`: der Front Controller; Spring Boot registriert es auf `/`"
    - "`HandlerMapping` (URL → Methode), `HandlerAdapter` (ruft die Methode auf), `ViewResolver` (Name → View)"
    - "`@Controller` (gibt View-Namen zurück) und `@RestController` (= `@Controller` + `@ResponseBody`)"
    - "`@RequestMapping` an Klasse und Methode; Abkürzungen `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `@PatchMapping`"
    - "Parameter: `@RequestParam`, `@PathVariable`, `@RequestHeader`, `@CookieValue`, `@RequestBody`, `Model`"
    - "`ResponseStatusException`, `redirect:` und `forward:` als Rückgabewerte"
  remember:
    - "Ablauf: Anfrage → `DispatcherServlet` → `HandlerMapping` → `HandlerAdapter` → Controller → `ViewResolver`/`HttpMessageConverter` → Antwort"
    - "Ein von einem `@Controller` zurückgegebener `String` ist ein **logischer View-Name**; mit `@ResponseBody` ist er der Body"
    - "`@RequestParam` ist **standardmäßig Pflicht**; `required = false` oder `defaultValue` machen ihn optional (`defaultValue` impliziert `required = false`)"
    - "Spring konvertiert Text in Typen (`\"2\"` → `long`); gelingt das nicht, antwortet es mit 400"
    - "`@RequestMapping` an der Klasse setzt ein Präfix vor jede Methode"
    - "Spring Boot startet einen eingebetteten Tomcat, registriert das `DispatcherServlet` und konfiguriert Jackson, statische Ressourcen und View-Resolver"
  traps:
    - "Ein fehlender Pflicht-`@RequestParam` → 400 (`MissingServletRequestParameterException`), nicht 500"
    - "Ein nicht konvertierbarer Typ (`/classes/two` für einen `long`) → 400 (`MethodArgumentTypeMismatchException`)"
    - "Vergisst du in einem `@Controller` das `@ResponseBody`, sucht Spring eine **View** mit diesem Namen"
    - "Ein `@PathVariable` ohne Namen verlangt, dass der Parameter wie die URL-Variable heißt (und mit `-parameters` kompiliert wird)"
  related:
    - rest-controllers
    - boot-test
    - security-architecture
quiz:
  - q: Welches Pattern setzt das DispatcherServlet um?
    options:
      - Front Controller; ein einziger Einstiegspunkt, der jede Anfrage an den passenden Controller delegiert
      - Singleton; es kann nur eines pro JVM geben
      - Proxy; es umhüllt jeden Controller
      - Observer; es veröffentlicht Events für jede Anfrage
    answer: 0
    explain: Jede Anfrage erreicht das DispatcherServlet, das die HandlerMappings befragt, den Handler über einen HandlerAdapter aufruft und die View auflöst oder die Antwort schreibt. Deine Controller sehen das Servlet nie.
  - q: Eine Methode eines @Controller (ohne @ResponseBody) gibt den String "schedule" zurück. Was macht Spring?
    options:
      - Schreibt den Text "schedule" in den Response-Body
      - Behandelt ihn als logischen View-Namen und sucht ihn mit einem ViewResolver (zum Beispiel templates/schedule.html)
      - Leitet auf /schedule um
      - Wirft einen Fehler, weil @ResponseBody fehlt
    answer: 1
    explain: "In einem @Controller ist ein String ein View-Name. Um ihn in den Body zu schreiben, brauchst du @ResponseBody oder einen @RestController. Zum Umleiten das Präfix redirect:."
  - q: "`@GetMapping(\"/week\") public String week(@RequestParam int weekNumber)`. GET /week kommt ohne Parameter an. Wie lautet die Antwort?"
    options:
      - 200 mit weekNumber = 0
      - 400 Bad Request
      - 404 Not Found
      - 500 Internal Server Error
    answer: 1
    explain: "@RequestParam ist standardmäßig Pflicht. Fehlt er, wirft Spring MissingServletRequestParameterException, die zu einem 400 wird. Optional machst du ihn mit required = false (und einem nullable Typ) oder defaultValue."
  - q: Was ist der Unterschied zwischen @Controller und @RestController?
    options:
      - "@RestController unterstützt nur GET"
      - "@Controller kann nicht mit Spring Boot genutzt werden"
      - Keiner
      - "@RestController ist @Controller + @ResponseBody: Der Rückgabewert jeder Methode geht in den Response-Body"
    answer: 3
    explain: Mit @RestController gibt es keine View-Auflösung; zurückgegebene Objekte werden von einem HttpMessageConverter konvertiert (meist mit Jackson zu JSON).
  - q: Was erledigt Spring Boot für dich in einer Anwendung mit spring-boot-starter-webmvc?
    options:
      - Nichts; du musst das DispatcherServlet in der web.xml deklarieren
      - Es startet einen eingebetteten Server (standardmäßig Tomcat), registriert das DispatcherServlet auf "/" und konfiguriert Message-Converter und View-Resolver
      - Es generiert Controller aus den Entities
      - Es deployt die Anwendung auf einen externen Server
    answer: 1
    explain: Das ist Auto-Configuration. Server (Jetty, Undertow), Port (server.port) oder Servlet-Pfad (spring.mvc.servlet.path) kannst du über Properties ändern.
  - q: Welche Annotation bindet die 2 in der URL /schedule/classes/2 an den Parameter long id?
    options:
      - "@RequestParam"
      - "@RequestBody"
      - "@PathVariable"
      - "@RequestHeader"
    answer: 2
    explain: "@PathVariable liest Variablen aus dem URL-Template ({id}). @RequestParam liest Query- oder Formularparameter (?coach=…), @RequestHeader Header und @RequestBody den Body."
---
## @step:problem — Ein Servlet, das alles macht
Der Kursplan der Box begann mit einem einfachen `HttpServlet`. Um `GET /classes/2` zu bedienen, macht `ClassesServlet` Folgendes:

- Es **routet** von Hand anhand von `getPathInfo()`,
- **konvertiert** den Text `"2"` von Hand in einen `long`,
- wählt den **Fehlercode** von Hand,
- und schreibt das **JSON** durch Verketten von Strings.

> [!problem]
> Jede neue URL ist ein weiteres Servlet oder weitere `if`s auf den Pfad, und jede wiederholt Parsen, Validieren und Serialisieren. Nichts davon ist Logik der Box.
@describe: Der Browser schickt GET /classes/2 an den eingebetteten Tomcat, der doGet() auf ClassesServlet aufruft, rot hervorgehoben.

## @step:front-controller — DispatcherServlet: der Front Controller
Spring MVC registriert **ein einziges Servlet**, das `DispatcherServlet`, das **jede** Anfrage empfängt (das *Front-Controller*-Pattern). Für jede einzelne:

1. Es fragt die **`HandlerMapping`s**, welche Methode diese URL und HTTP-Methode behandelt. `RequestMappingHandlerMapping` kennt deine `@GetMapping`s.
2. Ein **`HandlerAdapter`** ruft diese Methode auf: Er bindet die Parameter und konvertiert die Typen.
3. Mit dem Ergebnis findet entweder ein **`ViewResolver`** die View und rendert sie, oder ein **`HttpMessageConverter`** schreibt den Body (JSON).
4. Geht etwas schief, machen die **`HandlerExceptionResolver`s** aus der Exception eine Antwort.

Der Test holt das `DispatcherServlet` aus dem Kontext, prüft, dass das Mapping `/schedule/classes/{id}` kennt und dass der `ViewResolver` `"schedule"` auflösen kann.
@describe: Jede Anfrage kommt über das DispatcherServlet herein, hervorgehoben, das das ebenfalls hervorgehobene HandlerMapping fragt, wer /schedule behandelt. ViewResolver und Template warten darunter.

## @step:controller — Ein @Controller mit seiner View
`ScheduleController` ist ein **`@Controller`**:

- `@RequestMapping("/schedule")` an der Klasse legt das **Präfix** fest.
- `@GetMapping` (ohne Pfad) behandelt `GET /schedule`. Es ist eine Abkürzung für `@RequestMapping(method = GET)`.
- Er erhält ein **`Model`**, fügt die Daten hinzu (`day`, `classes`) und gibt **`"schedule"`** zurück: einen **logischen View-Namen**, nicht den Antworttext.

> [!key-idea]
> Der Controller weiß nichts von Servlets oder HTML: Er erhält bereits konvertierte Daten, ruft den Service auf und sagt, welche View er will.
@describe: Das DispatcherServlet reicht die Anfrage an ScheduleController weiter, hervorgehoben, der den Service nach den Kursen am Montag fragt.

## @step:params — Die Anfrage an die Parameter binden
Der `HandlerAdapter` füllt die Methodenparameter aus der Anfrage:

- **`@PathVariable long id`**: das `{id}` der URL, in `long` konvertiert.
- **`@RequestParam(required = false) String coach`**: `?coach=…`, optional. Ohne `required = false` **wäre er Pflicht**.
- **`@RequestParam(defaultValue = "mon")`**: mit Standardwert (was `required = false` impliziert).
- **`@RequestHeader("X-Box")`**: ein HTTP-Header. Außerdem gibt es `@CookieValue`, `@RequestBody` (den Body) und Objekte wie `HttpServletRequest`, `Principal` oder `Locale`.

> [!exam]
> `@RequestParam` liest Query-Parameter (`?a=1`) **und** Formularparameter (`application/x-www-form-urlencoded`). `@PathVariable` liest den Pfad.
@describe: Das DispatcherServlet übergibt ScheduleController, beide hervorgehoben, die bereits konvertierten Werte id=2 und X-Box=Sur.

## @step:view — Die View: ViewResolver und Template
Mit dem Namen `"schedule"` sucht ein **`ViewResolver`** die View. Mit Thymeleaf im Classpath konfiguriert Spring Boot einen, der Präfix und Suffix ergänzt: `classpath:/templates/` + `schedule` + `.html`.

Das Template erhält das **Model** und erzeugt das HTML. Der Test prüft mit `MockMvc` die drei Dinge getrennt: `view().name("schedule")`, `model().attribute("classes", hasSize(2))` und das resultierende HTML.

> [!spring]
> Besondere Rückgabewerte: `"redirect:/schedule?day=mon"` schickt ein 302 und `"forward:/other"` leitet serverintern weiter. Du kannst auch ein `ModelAndView` zurückgeben.
@describe: Das DispatcherServlet übergibt "schedule" an den ViewResolver, der schedule.html mit dem Model rendert; beide sind hervorgehoben.

## @step:response-body — @ResponseBody: keine View, direkt in den Body
`byId()` steht im selben `@Controller`, trägt aber **`@ResponseBody`**: Die zurückgegebene `WodClass` ist **keine** View, sie wird in den **Body** geschrieben.

Dafür wählt ein **`HttpMessageConverter`** das Format anhand des Typs und des `Accept`-Headers. Mit Jackson im Classpath (Spring Boot bringt es mit) kommt JSON heraus.

Sind alle Methoden einer Klasse so, nimm **`@RestController`** = `@Controller` + `@ResponseBody` an allen. Das ist die nächste Lektion.
@describe: An der Stelle des ViewResolvers erscheint der HttpMessageConverter, hervorgehoben, der die WodClass erhält und in JSON umwandelt.

## @step:errors — Binding-Fehler: 400, nicht 500
Passt die Anfrage nicht zur Methode, antwortet Spring mit dem richtigen Code, ohne dass du etwas schreibst:

- Ein Pflicht-`@RequestParam` fehlt → **400** (`MissingServletRequestParameterException`).
- `/classes/two` für einen `long` → **400** (`MethodArgumentTypeMismatchException`).
- Du wirfst `ResponseStatusException(NOT_FOUND)` → **404**.
- Keine Route passt → **404**; die Route existiert, aber nicht für diese HTTP-Methode → **405**.

> [!exam]
> Ein fehlender Pflichtparameter ist ein Fehler des **Clients** (400). Eine typische Frage, um alle zu erwischen, die 500 antworten.
@describe: Das DispatcherServlet, hervorgehoben, gibt Tomcat 400 und 404 zurück, wenn die Anfrage nicht passt.

## @step:boot — Was Spring Boot einrichtet
Mit `spring-boot-starter-webmvc` macht Spring Boot Folgendes:

- Es startet einen **eingebetteten Tomcat** (Port `server.port`, standardmäßig 8080) in deinem `main`. Kein WAR, kein externer Server.
- Es registriert das **`DispatcherServlet`** auf `/`.
- Es konfiguriert **Jackson** und die `HttpMessageConverter`s, **statische Ressourcen** (`/static`, `/public`…), die `ViewResolver`s der gefundenen Template-Technologie und eine Standard-Fehlerseite.

`DispatcherTest` startet die Anwendung mit `webEnvironment = RANDOM_PORT`, also mit einem echten Tomcat auf einem freien Port.

> [!exam]
> Du kannst auf Jetty oder Undertow wechseln, indem du `spring-boot-starter-tomcat` ausschließt und den anderen hinzufügst. Alles Auto-Konfigurierte lässt sich ersetzen, indem du deine eigene Bean deklarierst.
@describe: Der eingebettete Tomcat und das DispatcherServlet, hervorgehoben: die beiden Bauteile, die Spring Boot startet und registriert.

## @step:recap — Zusammenfassung
- **Front Controller**: `DispatcherServlet` → `HandlerMapping` → `HandlerAdapter` → Controller → `ViewResolver` oder `HttpMessageConverter`.
- **`@Controller`** gibt View-Namen zurück; **`@ResponseBody`**/**`@RestController`** den Body.
- **`@RequestMapping`** (und Abkürzungen) zum Routen; **`@RequestParam`**, **`@PathVariable`**, **`@RequestHeader`** zum Binden.
- **Binding-Fehler** → 400; `ResponseStatusException` für den Rest.
- **Spring Boot**: eingebetteter Tomcat, `DispatcherServlet` auf `/`, Jackson, Templates.

> [!key-idea]
> Du schreibst Methoden mit Ein- und Ausgabedaten; um HTTP kümmert sich Spring MVC.
@describe: Endansicht: Browser, eingebetteter Tomcat, DispatcherServlet, Controller und Service in einer Reihe; darunter HandlerMapping, ViewResolver und das Template.
