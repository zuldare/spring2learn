---
title: REST-APIs aufrufen
summary: Die Box braucht das WOD des Tages von einem externen Service, und die erste Version öffnete HTTP-Verbindungen von Hand. Lerne RestTemplate, nach dem die Prüfung fragt, und RestClient, seinen Fluent-Nachfolger, wie sie mit HTTP-Fehlern umgehen und wie du sie mit MockRestServiceServer ohne Netzwerk testest.
minutes: 13
level: intermediate
recap:
  intent: "`RestTemplate` und `RestClient` sind die synchronen HTTP-Clients von Spring: Sie bauen die Anfrage, konvertieren Objekte von und nach JSON mit denselben `HttpMessageConverter`s wie Spring MVC und machen aus 4xx/5xx-Status Exceptions. `RestTemplate` hat eine benannte Methode pro Operation; `RestClient` (Spring 6.1+) eine Fluent API."
  pieces:
    - "`RestTemplate`: `getForObject`, `getForEntity`, `postForObject`, `postForEntity`, `postForLocation`, `put`, `delete`, `exchange`, `execute`"
    - "`RestClient`: `get()/post()/put()/delete()` → `.uri(...)` → `.retrieve()` → `.body(T)` / `.toEntity(T)` / `.toBodilessEntity()`"
    - "`ParameterizedTypeReference<List<Wod>>`: generische Typen in der Antwort"
    - "`HttpClientErrorException` (4xx), `HttpServerErrorException` (5xx), beide `RestClientResponseException`"
    - "`RestTemplateBuilder` und `RestClient.Builder`: von Spring Boot erzeugt und bereits konfiguriert"
    - "`@RestClientTest` + `MockRestServiceServer`: den Client ohne Netzwerk testen"
  remember:
    - "`getForObject` gibt nur den Body zurück; `getForEntity` eine `ResponseEntity` mit Status und Headern"
    - "`postForLocation` gibt den `Location`-Header zurück (eine `URI`)"
    - "`exchange` ist die allgemeine Methode: Verb, `HttpEntity` (Body und Header) und Antworttyp"
    - "Template-Variablen (`/wods/{name}`) werden aus den zusätzlichen Argumenten oder einer `Map` befüllt"
    - "`RestTemplate` ist im **Wartungsmodus**: Es wird nicht entfernt, aber die neuen Optionen sind `RestClient` (synchron) oder `WebClient` (reaktiv)"
    - "Injiziere den **Builder** von Spring Boot, ruf nicht `new RestTemplate()` auf: So erbst du Converter, Timeouts und Anpassungen"
  traps:
    - "Mit `RestTemplate` wirft ein 404 `HttpClientErrorException.NotFound`; es gibt nicht `null` zurück"
    - "Für `List<Wod>` brauchst du `ParameterizedTypeReference` (oder ein Array `Wod[]`); `List.class` verliert den generischen Typ"
    - "`put` und `delete` von `RestTemplate` geben `void` zurück; um die Antwort zu lesen, nutze `exchange`"
    - "Mit `rootUri`/`baseUrl` nutzen die Erwartungen von `MockRestServiceServer` den relativen Pfad"
  related:
    - rest-controllers
    - boot-test
    - auto-configuration
quiz:
  - q: Welche RestTemplate-Methode liefert dir neben dem Body auch Statuscode und Header?
    options:
      - getForObject
      - getForEntity
      - headForHeaders
      - postForLocation
    answer: 1
    explain: Die …ForEntity-Methoden geben eine ResponseEntity<T> mit Status, Headern und Body zurück. Die …ForObject-Methoden geben nur den konvertierten Body zurück.
  - q: "rest.getForObject(\"/wods/{name}\", Wod.class, \"Nope\") bekommt ein 404. Was passiert?"
    options:
      - Es gibt null zurück
      - Es gibt ein leeres Wod zurück
      - Es wirft HttpClientErrorException (genauer HttpClientErrorException.NotFound)
      - Es wirft HttpServerErrorException
    answer: 2
    explain: Der DefaultResponseErrorHandler von RestTemplate macht aus 4xx HttpClientErrorException und aus 5xx HttpServerErrorException. Mit einem eigenen ResponseErrorHandler kannst du das ändern.
  - q: Du willst eine List<Wod> empfangen. Was nutzt du mit RestTemplate?
    options:
      - getForObject(url, List.class)
      - exchange(url, HttpMethod.GET, null, new ParameterizedTypeReference<List<Wod>>() {})
      - getForObject(url, List<Wod>.class)
      - Das ist nicht möglich
    answer: 1
    explain: Wegen Type Erasure weiß List.class nicht, dass die Elemente Wod sind, und Jackson würde Maps erzeugen. ParameterizedTypeReference behält den vollständigen generischen Typ. Ein Wod[] anzufordern funktioniert auch.
  - q: Was gibt postForLocation zurück?
    options:
      - Den Response-Body
      - Den Statuscode
      - Nichts (void)
      - Die URI aus dem Location-Header
    answer: 3
    explain: Es ist die Methode für ein POST, das eine Ressource anlegt und mit 201 und Location antwortet. Für den Body postForObject; für alles postForEntity.
  - q: Welche Aussage über RestClient ist richtig?
    options:
      - Er ist reaktiv und gibt Mono/Flux zurück
      - Er ist ein synchroner Client mit Fluent API (Spring 6.1+), der dieselbe Infrastruktur wie RestTemplate nutzt
      - Er ersetzt MockMvc in Tests
      - Er funktioniert nur mit XML
    answer: 1
    explain: RestClient ist der synchrone Nachfolger von RestTemplate. WebClient ist der reaktive. Beide teilen sich Converter und den Fluent-Stil.
  - q: Was macht @RestClientTest(WodClient.class)?
    options:
      - Startet nur, was der Client braucht (Jackson, Builder), und richtet einen MockRestServiceServer ein, der anstelle des echten Service antwortet
      - Startet die gesamte Anwendung mit einem echten Server
      - Generiert den Client aus einem Interface
      - Schickt Anfragen im Testmodus an den echten Service
    answer: 0
    explain: Es ist ein Test-Slice für REST-Clients. MockRestServiceServer fängt die Anfragen ab, prüft, ob es die erwarteten sind, und gibt die vorbereiteten Antworten zurück, ohne Netzwerk.
---
## @step:problem — HTTP von Hand
Die Box zeigt das WOD des Tages auf ihrem Bildschirm, und es kommt von einem externen Service, dem *Whiteboard*. Die erste Version nutzt `HttpURLConnection`:

- Sie öffnet die Verbindung und setzt Methode und Header von Hand,
- prüft den Statuscode von Hand,
- liest den *Stream*… und hat am Ende einen JSON-`String`, der noch konvertiert werden muss.

> [!problem]
> Derselbe Infrastruktur-Code bei jedem Aufruf, keine Konvertierung in Objekte und HTTP-Fehler irgendwie behandelt.
@describe: WodController ruft todayAsJson() auf UrlConnectionWodClient auf, rot hervorgehoben, das die Verbindung zur Whiteboard API außerhalb des Kontexts öffnet.

## @step:rest-template — RestTemplate: lesen
`RestTemplate` ist der klassische HTTP-Client von Spring (und der aus der Prüfung). Er wendet das *Template*-Pattern an: Verbindung, Converter und Fehler sind seine Aufgabe; du forderst die Ressource an.

- **`getForObject("/wods/today", Wod.class)`**: macht ein GET und wandelt das JSON mit dem `HttpMessageConverter` von Jackson in ein `Wod` um.
- **`getForEntity(...)`**: dasselbe, aber mit einer `ResponseEntity<Wod>` (Status, Header und Body).
- Template-Variablen: `getForObject("/wods/{name}", Wod.class, name)`.

Der Client wird mit dem **`RestTemplateBuilder`** gebaut, den Spring Boot bereitstellt, bereits mit den Convertern konfiguriert; `rootUri(...)` legt die Basis-URL fest.
@describe: LegacyWodClient schickt mit RestTemplate GET /wods/today an die Whiteboard API, und der Converter, hervorgehoben, wandelt das JSON in ein Wod um.

## @step:write — RestTemplate: schreiben und exchange
Für die anderen Verben:

- **`postForObject`** (Response-Body), **`postForEntity`** (alles) und **`postForLocation`** (nur der `Location`-Header).
- **`put(url, body, vars)`** und **`delete(url, vars)`**, die `void` zurückgeben.
- **`exchange(url, method, HttpEntity, type)`**: die allgemeine Methode, mit eigenen Headern und beliebigem Verb.

Für generische Typen wie `List<Wod>` brauchst du **`ParameterizedTypeReference`**: `List.class` verliert wegen der Type Erasure von Java den Elementtyp.
@describe: LegacyWodClient, hervorgehoben, schickt POST, PUT und DELETE an die Whiteboard API.

## @step:errors — HTTP-Fehler als Exceptions
Standardmäßig macht der `ResponseErrorHandler` von `RestTemplate` aus Fehlerstatus Exceptions:

- **4xx** → `HttpClientErrorException` (mit Unterklassen: `NotFound`, `BadRequest`, `Unauthorized`…).
- **5xx** → `HttpServerErrorException`.
- Beide erweitern `RestClientResponseException`, die Zugriff auf Status und Body gibt.

Der Test antwortet mit `MockRestServiceServer` mit 404 und 500 und prüft beide Exceptions.

> [!exam]
> Ein 404 gibt **nicht** `null` zurück: Es wirft eine Exception. Willst du ein anderes Verhalten, registriere deinen eigenen `ResponseErrorHandler` am Builder.
@describe: Die Status-Handler, hervorgehoben, erhalten ein 404 und machen daraus eine Exception.

## @step:rest-client — RestClient: die Fluent API
Seit Spring 6.1 ist **`RestClient`** der synchrone Nachfolger von `RestTemplate`, mit einer Fluent API:

`rest.get().uri("/wods/today").accept(JSON).retrieve().body(Wod.class)`

- `retrieve()` schickt die Anfrage; danach wählst du, was du willst: `body(T)`, `toEntity(T)` (mit Status und Headern) oder `toBodilessEntity()`.
- `post().contentType(JSON).body(wod)` wandelt das Objekt in JSON um.
- Dieselben Converter, dieselben Fehler (`RestClientResponseException`) und `ParameterizedTypeReference` für Generics.

> [!spring]
> `RestTemplate` ist im **Wartungsmodus**: Es funktioniert weiter, aber die neuen Optionen sind `RestClient` (synchron) oder `WebClient` (reaktiv). Für die Prüfung solltest du die Methoden von `RestTemplate` beherrschen.
@describe: WodController ruft today() auf WodClient auf, mit RestClient und hervorgehoben, der get().retrieve() an die Whiteboard API schickt.

## @step:on-status — onStatus: eigene Exceptions
Mit `RestClient` kannst du für jeden Status entscheiden, was passiert, ohne den globalen Handler anzufassen:

`.retrieve().onStatus(status -> status.isSameCodeAs(NOT_FOUND), (req, res) -> { throw new WodNotFoundException(name); })`

So sieht der Rest der Anwendung eine Domain-Exception (`WodNotFoundException`) statt einer generischen HTTP-Exception.
@describe: WodClient schickt onStatus(404) an die Status-Handler, beide hervorgehoben, um seine eigene Exception zu werfen.

## @step:builder — Die Builder von Spring Boot
Sieh dir die Konstruktoren an: Die Clients **rufen nicht `new RestTemplate()` oder `RestClient.create()` auf**; sie erhalten einen **Builder** von Spring Boot:

- `RestClient.Builder` und `RestTemplateBuilder` kommen bereits konfiguriert mit den `HttpMessageConverter`s (Jackson…) und mit allem, was die `RestClientCustomizer`/`RestTemplateCustomizer`-Beans der Anwendung hinzufügen (Timeouts, Header, Metriken).
- Der `RestClient.Builder` ist eine Bean mit Scope **prototype**: Jeder Client bekommt eine Kopie und kann seine `baseUrl` ändern, ohne die anderen zu beeinflussen.

> [!warning]
> Ein von Hand erzeugtes `new RestTemplate()` hat weder die Anpassungen von Boot noch die Metriken von Actuator, und `@RestClientTest` fängt es **nicht** ab.
@describe: Der Kontext, WodClient und die Converter, hervorgehoben: Der Builder kommt bereits von Spring Boot konfiguriert an.

## @step:testing — Testen ohne Netzwerk: MockRestServiceServer
**`@RestClientTest(WodClient.class)`** ist ein *Test-Slice*, der nur den Client, Jackson und die Builder startet und einen **`MockRestServiceServer`** einrichtet, der die Anfragen abfängt:

1. `server.expect(requestTo(...))` deklariert die erwartete Anfrage (und mit `andExpect(method(POST))`, `content().json(...)`… wie sie aussieht).
2. `.andRespond(withSuccess(json, APPLICATION_JSON))` bereitet die Antwort vor (auch `withCreatedEntity`, `withResourceNotFound`, `withServerError`…).
3. `server.verify()` prüft, dass jede erwartete Anfrage gestellt wurde.

> [!exam]
> `MockRestServiceServer` testet den **Client** (dein Code ruft einen anderen Service auf). `MockMvc` testet den **Server** (jemand ruft deine Controller auf). Verwechsle sie nicht.
@describe: Im Testkontext nimmt MockRestServiceServer, hervorgehoben, den Platz der Whiteboard API ein und beantwortet die erwartete Anfrage von WodClient.

## @step:recap — Zusammenfassung
- **`RestTemplate`**: `getForObject`/`getForEntity`, `postForObject`/`postForEntity`/`postForLocation`, `put`, `delete`, `exchange`.
- **`RestClient`**: `get().uri().retrieve().body()`, `onStatus` für eigene Fehler.
- **Fehler**: 4xx → `HttpClientErrorException`, 5xx → `HttpServerErrorException`.
- **Generics**: `ParameterizedTypeReference`.
- Die **Builder** von Spring Boot, nie `new`; **`@RestClientTest` + `MockRestServiceServer`** zum Testen.

> [!key-idea]
> Die REST-Clients von Spring nutzen die Bauteile von Spring MVC (Converter, `ResponseEntity`), nur von der anderen Seite der Verbindung.
@describe: Endansicht: WodController und WodClient im Kontext, die Whiteboard API außerhalb und darunter die Converter und die Status-Handler.
