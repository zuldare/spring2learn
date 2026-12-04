---
title: REST-Controller
summary: Die alte Buchungs-API antwortete auf alles mit 200 und versteckte die Fehler im Body. Baue sie als REST neu, mit @RestController, @RequestBody, ResponseEntity und den richtigen Statuscodes, validiere die Eingaben und bündle die Fehlerbehandlung in einem @RestControllerAdvice.
minutes: 15
level: intermediate
recap:
  intent: "Eine REST-API stellt Ressourcen unter URLs bereit und nutzt HTTP-Verben und Statuscodes mit ihrer Bedeutung. In Spring empfängt ein `@RestController` den Body mit `@RequestBody` (konvertiert von einem `HttpMessageConverter`), gibt Objekte oder eine `ResponseEntity` zurück und überlässt Fehler `@ExceptionHandler` und `@RestControllerAdvice`."
  pieces:
    - "`@RestController`, `@RequestMapping(produces, consumes)`, `@GetMapping`/`@PostMapping`/`@PutMapping`/`@PatchMapping`/`@DeleteMapping`"
    - "`@RequestBody` + `HttpMessageConverter` (Jackson): JSON ↔ Objekte"
    - "`ResponseEntity<T>`: Status, Header und Body (`created(uri)`, `ok()`, `noContent()`, `notFound()`)"
    - "`@ResponseStatus` an einer Methode oder an einer Exception-Klasse"
    - "`@Valid` + Bean Validation (`@NotBlank`, `@Size`…) → `MethodArgumentNotValidException`"
    - "`@ExceptionHandler`, `@RestControllerAdvice`, `ProblemDetail` (RFC 9457)"
  remember:
    - "Verben: GET liest (sicher und idempotent), POST erzeugt (weder sicher noch idempotent), PUT ersetzt (idempotent), PATCH ändert teilweise, DELETE löscht (idempotent)"
    - "Codes: 200 OK, 201 Created (+ `Location`-Header), 204 No Content, 400, 401, 403, 404, 405, 406, 409, 415, 500"
    - "`@RequestBody` verlangt einen Body; mit `@Valid` führen Validierungsfehler zu 400"
    - "`produces` wird mit `Accept` abgeglichen (kein Treffer → 406); `consumes` mit `Content-Type` (kein Treffer → 415)"
    - "Ein `@ExceptionHandler` in einem Controller gilt nur für diesen Controller; in einem `@RestControllerAdvice` für alle"
    - "`ServletUriComponentsBuilder.fromCurrentRequest()` baut die URI für `Location`"
  traps:
    - "Ohne `@Valid` (oder `@Validated`) werden die Validierungsannotationen des DTO **nicht geprüft**"
    - "Eine `void`-Methode ohne `@ResponseStatus` antwortet mit 200, nicht 204"
    - "`@ResponseStatus` an einer Exception greift nur, wenn kein `@ExceptionHandler` sie vorher behandelt"
    - "PUT sollte die ganze Ressource senden; für Teiländerungen PATCH"
  related:
    - spring-mvc
    - rest-client
    - boot-test
quiz:
  - q: Was sollte ein POST zurückgeben, der erfolgreich eine Buchung anlegt?
    options:
      - 200 OK ohne Header
      - 201 Created, mit dem Location-Header, der auf die neue Ressource zeigt
      - 204 No Content
      - 302 Found
    answer: 1
    explain: 201 sagt, dass eine Ressource erzeugt wurde, und Location, wo sie liegt. In Spring ResponseEntity.created(uri).body(resource).
  - q: Ein DTO hat @NotBlank an athlete, aber der Controller-Parameter ist `@RequestBody BookingRequest request`, ohne @Valid. Ein leerer athlete kommt an. Was passiert?
    options:
      - 400 Bad Request
      - Er wird normal verarbeitet; ohne @Valid (oder @Validated) läuft keine Validierung
      - 500 Internal Server Error
      - Spring lehnt den Body mit 415 ab
    answer: 1
    explain: Bean-Validation-Annotationen deklarieren nur Regeln. Du brauchst @Valid am Parameter, damit Spring sie prüft; schlagen sie fehl, wirft es MethodArgumentNotValidException, die zu 400 wird.
  - q: Der Client schickt Accept application/xml und die Methode produziert nur JSON. Mit welchem Code antwortet Spring?
    options:
      - "400"
      - "404"
      - 406 Not Acceptable
      - 415 Unsupported Media Type
    answer: 2
    explain: 406 bedeutet "Ich kann nicht liefern, was du in Accept verlangst". 415 ist das Gegenteil, "Ich verstehe den Content-Type des Bodys nicht, den du mir schickst".
  - q: Wo würdest du einen @ExceptionHandler platzieren, damit er BookingNotFoundException für alle Controller in 404 übersetzt?
    options:
      - In einer @RestControllerAdvice-Klasse
      - In jedem Controller
      - In der Exception selbst, als statische Methode
      - In application.properties
    answer: 0
    explain: Ein @ExceptionHandler in einem Controller gilt nur für diesen Controller. @ControllerAdvice/@RestControllerAdvice wendet ihn auf alle an (oder auf die, die du mit basePackages oder assignableTypes filterst).
  - q: Welches dieser HTTP-Verben ist NICHT idempotent?
    options:
      - GET
      - PUT
      - DELETE
      - POST
    answer: 3
    explain: Ein wiederholtes PUT oder DELETE hinterlässt den Server so, als hättest du es einmal getan. Ein wiederholtes POST erzeugt eine weitere Ressource. GET ist außerdem sicher (es ändert nichts).
  - q: Was bewirkt @ResponseStatus(HttpStatus.CONFLICT) an einer Exception-Klasse?
    options:
      - Es verhindert, dass die Exception geworfen wird
      - Verlässt die Exception einen Handler und behandelt sie niemand, antwortet Spring mit 409
      - Es zwingt dich, sie zu fangen
      - Es ist reine Dokumentation
    answer: 1
    explain: ResponseStatusExceptionResolver liest die Annotation und setzt den Code. Es ist der kürzeste Weg, eine fachliche Exception auf einen HTTP-Status abzubilden, auch wenn ein @ExceptionHandler mehr Kontrolle über den Body gibt.
---
## @step:problem — Alles ist ein 200
Die alte API (`NaiveBookingController`) hat zwei schlechte Angewohnheiten:

- **Verben in der URL**: `/legacy/getBooking/2`, `/legacy/cancelBooking/2`…
- **Immer 200**: Existiert die Buchung nicht, antwortet sie mit `200 OK` und `{"ok": false, "error": "not found"}`.

Ein HTTP-Client, ein Cache oder ein *Gateway* sieht ein 200 und denkt, alles sei gut gegangen. Jeder Client muss den Body lesen, um zu wissen, ob es einen Fehler gab.

> [!problem]
> HTTP hat bereits Verben für Aktionen und Codes für Ergebnisse. Nutzt du sie nicht, muss jeder Client deine Konventionen lernen.
@describe: Der Client schickt GET /getBooking/2 und NaiveBookingController, rot hervorgehoben, gibt ein 200 zurück, das not found sagt.

## @step:resource — Ressourcen und Verben mit @RestController
Bei REST benennen URLs **Ressourcen**, und **HTTP-Verben** sagen, was mit ihnen geschehen soll:

| Anfrage | Bedeutung |
|---|---|
| `GET /api/bookings` | die Sammlung |
| `GET /api/bookings/1` | eine Buchung |
| `POST /api/bookings` | eine anlegen |
| `PUT /api/bookings/1` | sie vollständig ersetzen |
| `DELETE /api/bookings/1` | sie löschen |

`BookingController` ist ein **`@RestController`** (`@Controller` + `@ResponseBody`). `@RequestMapping(path = "/api/bookings", produces = "application/json")` legt das Präfix fest und dass **jede** Antwort JSON ist.
@describe: Der Client schickt GET /api/bookings/1; das DispatcherServlet ruft one(1) auf BookingController auf, hervorgehoben.

## @step:request-body — @RequestBody: JSON zu Objekt
Zum Anlegen schickt der Client das JSON im **Body**. `@RequestBody BookingRequest request` bittet das `DispatcherServlet`, es zu konvertieren:

- Ein **`HttpMessageConverter`** wird anhand des `Content-Type` gewählt. Bei `application/json` macht Jackson aus dem JSON den *Record* `BookingRequest`.
- `consumes = "application/json"` schränkt ein, was die Methode akzeptiert.
- `@Valid` verlangt außerdem, dass die Constraints des DTO **validiert** werden (siehst du im Validierungsschritt).

> [!key-idea]
> Derselbe Mechanismus funktioniert auch umgekehrt: Das Objekt, das du zurückgibst, wird vom selben `HttpMessageConverter` in JSON umgewandelt.
@describe: Ein POST mit JSON erreicht das DispatcherServlet, das den Body an den Jackson-Converter übergibt, hervorgehoben, um daraus einen Record zu machen.

## @step:created — ResponseEntity: 201 und Location
Beim Anlegen ist die richtige Antwort **`201 Created`** mit einem **`Location`**-Header, der auf die neue Ressource zeigt. Nur das Objekt zurückzugeben, ergäbe ein 200.

Mit **`ResponseEntity<T>`** kontrollierst du Status, Header und Body:

- `ResponseEntity.created(location).body(created)` → 201 + `Location` + JSON.
- Weitere Formen: `ok(body)`, `noContent().build()`, `notFound().build()`, `status(HttpStatus.ACCEPTED).header(...).body(...)`.

`ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")` baut `http://…/api/bookings/1` aus der aktuellen Anfrage.
@describe: BookingController speichert die Buchung mit add() in BookingStore, beide hervorgehoben, und die 201-Antwort mit Location geht zurück an den Client.

## @step:status — @ResponseStatus: Codes ohne ResponseEntity
Brauchst du keine Header, setzt `@ResponseStatus` den Code:

- An der **Methode**: `@DeleteMapping` + `@ResponseStatus(NO_CONTENT)` → **204** ohne Body. Ohne die Annotation antwortet eine `void`-Methode mit **200**.
- An der **Exception**: `ClassFullException` trägt `@ResponseStatus(CONFLICT)`; verlässt sie einen Handler und behandelt sie niemand, lautet die Antwort **409**.

Zu den Verben: **PUT** ersetzt die ganze Ressource und ist **idempotent** (eine Wiederholung ändert nichts weiter). **PATCH** ändert einen Teil. **POST** ist nicht idempotent: Eine Wiederholung erzeugt eine weitere Ressource.

> [!exam]
> Tabelle zum Auswendiglernen: GET (sicher, idempotent), PUT und DELETE (idempotent), POST und PATCH (im Allgemeinen keins von beiden).
@describe: BookingController, hervorgehoben, gibt beim Stornieren 204 und bei vollem Kurs 409 zurück.

## @step:validation — @Valid und Bean Validation
`BookingRequest` deklariert Regeln mit Bean Validation: `@NotBlank` und `@Size(max = 80)` an `athlete`, `@NotBlank` an `wod`.

Mit **`@Valid`** am Parameter prüft Spring sie, **bevor** die Methode aufgerufen wird. Schlägt eine fehl, wirft es `MethodArgumentNotValidException` und die Antwort ist **400**. Der Test schickt einen leeren `athlete` und prüft das 400 und das Detail zum Feld.

> [!exam]
> Ohne `@Valid` (oder `@Validated`) **bewirken** die Annotationen des DTO **nichts**. Außerdem brauchst du eine Bean-Validation-Implementierung im Classpath: `spring-boot-starter-validation` bringt Hibernate Validator mit.
@describe: Das DispatcherServlet bittet Bean Validation, hervorgehoben, den Body zu validieren; @Valid schlägt fehl und die Anfrage erreicht den Controller nie.

## @step:advice — @RestControllerAdvice: Fehler an einem Ort
Um die Fehlerbehandlung nicht in jedem Controller zu wiederholen:

- **`@ExceptionHandler(BookingNotFoundException.class)`** macht aus einer Exception eine Antwort. In einem Controller gilt er nur für diesen Controller.
- In einer **`@RestControllerAdvice`**-Klasse (`@ControllerAdvice` + `@ResponseBody`) gelten die Handler für **alle** Controller.
- **`ProblemDetail`** ist das Standardformat für Fehler (RFC 9457, `application/problem+json`): `status`, `title`, `detail` und beliebige zusätzliche Properties (hier `fields` mit den Validierungsfehlern).

> [!spring]
> Mit `spring.mvc.problemdetails.enabled=true` nutzt Spring Boot `ProblemDetail` auch für die eigenen Exceptions von Spring MVC (400, 405, 415…).
@describe: Eine BookingNotFoundException wandert vom DispatcherServlet zu ApiErrors, dem hervorgehobenen Advice, der daraus ein 404 mit ProblemDetail macht.

## @step:negotiation — Content Negotiation: 406, 415 und 405
Das `DispatcherServlet` vergleicht die Anfrage mit dem, was die Methode deklariert:

- Den **`Content-Type`** des Bodys mit `consumes`. Ein POST mit `text/plain` → **415 Unsupported Media Type**.
- **`Accept`** mit `produces` (und den verfügbaren Convertern). Bittest du eine reine JSON-API um `application/xml` → **406 Not Acceptable**.
- Der Pfad existiert, aber nicht für dieses Verb (`DELETE /api/bookings`) → **405 Method Not Allowed**.

> [!exam]
> Verwechsle 406 und 415 nicht: **415** heißt "Ich verstehe nicht, was du mir **schickst**"; **406** "Ich kann dir nicht **geben**, was du verlangst".
@describe: DispatcherServlet und Converter, hervorgehoben, geben dem Client 415, 406 oder 405 zurück, wenn die Anfrage nicht zum Deklarierten passt.

## @step:recap — Zusammenfassung
- **REST**: Ressourcen in URLs, HTTP-Verben für Aktionen, Codes für Ergebnisse.
- **`@RestController`** + `@RequestBody` (Jackson) für JSON rein und raus.
- **`ResponseEntity`** für Status und Header (201 + `Location`); **`@ResponseStatus`** für feste Codes (204, 409).
- **`@Valid`** + Bean Validation → 400.
- **`@RestControllerAdvice`** + `@ExceptionHandler` + `ProblemDetail` für einheitliche Fehler.
- **415 / 406 / 405** ergeben sich von selbst aus `consumes`, `produces` und den Verben.

> [!key-idea]
> Ein guter HTTP-Client sollte deine API verstehen, ohne den Body zu lesen: Der Statuscode sagt ihm schon, was passiert ist.
@describe: Endansicht: Client, DispatcherServlet, BookingController und BookingStore oben; Converter, Validierung und Advice darunter.
