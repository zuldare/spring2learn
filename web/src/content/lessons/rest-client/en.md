---
title: Calling REST APIs
summary: The box needs the WOD of the day from an external service, and the first version opened HTTP connections by hand. Learn RestTemplate, which is what the exam asks about, and RestClient, its fluent successor, how they handle HTTP errors and how to test them without a network using MockRestServiceServer.
minutes: 13
level: intermediate
recap:
  intent: "`RestTemplate` and `RestClient` are Spring's synchronous HTTP clients: they build the request, convert objects to and from JSON with the same `HttpMessageConverter`s as Spring MVC and turn 4xx/5xx statuses into exceptions. `RestTemplate` has one named method per operation; `RestClient` (Spring 6.1+) a fluent API."
  pieces:
    - "`RestTemplate`: `getForObject`, `getForEntity`, `postForObject`, `postForEntity`, `postForLocation`, `put`, `delete`, `exchange`, `execute`"
    - "`RestClient`: `get()/post()/put()/delete()` → `.uri(...)` → `.retrieve()` → `.body(T)` / `.toEntity(T)` / `.toBodilessEntity()`"
    - "`ParameterizedTypeReference<List<Wod>>`: generic types in the response"
    - "`HttpClientErrorException` (4xx), `HttpServerErrorException` (5xx), both `RestClientResponseException`"
    - "`RestTemplateBuilder` and `RestClient.Builder`: built by Spring Boot, already configured"
    - "`@RestClientTest` + `MockRestServiceServer`: test the client without a network"
  remember:
    - "`getForObject` returns only the body; `getForEntity`, a `ResponseEntity` with status and headers"
    - "`postForLocation` returns the `Location` header (a `URI`)"
    - "`exchange` is the general method: verb, `HttpEntity` (body and headers) and response type"
    - "Template variables (`/wods/{name}`) are filled from the extra arguments or a `Map`"
    - "`RestTemplate` is in **maintenance mode**: it isn't removed, but the new options are `RestClient` (synchronous) or `WebClient` (reactive)"
    - "Inject Spring Boot's **builder**, don't call `new RestTemplate()`: that way you inherit converters, timeouts and customizations"
  traps:
    - "With `RestTemplate`, a 404 throws `HttpClientErrorException.NotFound`; it doesn't return `null`"
    - "For `List<Wod>` you need `ParameterizedTypeReference` (or a `Wod[]` array); `List.class` loses the generic type"
    - "`RestTemplate`'s `put` and `delete` return `void`; to read the response use `exchange`"
    - "With `rootUri`/`baseUrl`, `MockRestServiceServer` expectations use the relative path"
  related:
    - rest-controllers
    - boot-test
    - auto-configuration
quiz:
  - q: Which RestTemplate method gives you the status code and headers besides the body?
    options:
      - getForObject
      - getForEntity
      - headForHeaders
      - postForLocation
    answer: 1
    explain: The …ForEntity methods return a ResponseEntity<T> with status, headers and body. The …ForObject ones return only the converted body.
  - q: "rest.getForObject(\"/wods/{name}\", Wod.class, \"Nope\") gets a 404. What happens?"
    options:
      - It returns null
      - It returns an empty Wod
      - It throws HttpClientErrorException (specifically HttpClientErrorException.NotFound)
      - It throws HttpServerErrorException
    answer: 2
    explain: RestTemplate's DefaultResponseErrorHandler turns 4xx into HttpClientErrorException and 5xx into HttpServerErrorException. You can change it with your own ResponseErrorHandler.
  - q: You want to receive a List<Wod>. What do you use with RestTemplate?
    options:
      - getForObject(url, List.class)
      - exchange(url, HttpMethod.GET, null, new ParameterizedTypeReference<List<Wod>>() {})
      - getForObject(url, List<Wod>.class)
      - It's not possible
    answer: 1
    explain: Because of type erasure, List.class doesn't know the elements are Wod and Jackson would create maps. ParameterizedTypeReference keeps the full generic type. Asking for a Wod[] works too.
  - q: What does postForLocation return?
    options:
      - The response body
      - The status code
      - Nothing (void)
      - The URI from the Location header
    answer: 3
    explain: It's the method meant for a POST that creates a resource and answers 201 with Location. For the body, postForObject; for everything, postForEntity.
  - q: Which statement about RestClient is correct?
    options:
      - It's reactive and returns Mono/Flux
      - It's a synchronous client with a fluent API (Spring 6.1+), using the same infrastructure as RestTemplate
      - It replaces MockMvc in tests
      - It only works with XML
    answer: 1
    explain: RestClient is RestTemplate's synchronous successor. WebClient is the reactive one. Both share converters and the fluent style.
  - q: What does @RestClientTest(WodClient.class) do?
    options:
      - Starts only what the client needs (Jackson, builders) and sets up a MockRestServiceServer that answers instead of the real service
      - Starts the whole application with a real server
      - Generates the client from an interface
      - Sends requests to the real service in test mode
    answer: 0
    explain: It's a test slice for REST clients. MockRestServiceServer intercepts the requests, checks they're the expected ones and returns the prepared responses, without a network.
---
## @step:problem — HTTP by hand
The box shows the WOD of the day on its screen, and it comes from an external service, the *whiteboard*. The first version uses `HttpURLConnection`:

- it opens the connection and sets the method and headers by hand,
- it checks the status code by hand,
- it reads the *stream*… and ends up with a JSON `String` that still has to be converted.

> [!problem]
> The same plumbing code on every call, no conversion to objects and HTTP errors handled any old way.
@describe: WodController calls todayAsJson() on UrlConnectionWodClient, highlighted in red, which opens the connection to the Whiteboard API, outside the context.

## @step:rest-template — RestTemplate: reading
`RestTemplate` is Spring's classic HTTP client (and the one on the exam). It applies the *template* pattern: connection, converters and errors are its job; you ask for the resource.

- **`getForObject("/wods/today", Wod.class)`**: does a GET and turns the JSON into a `Wod` with Jackson's `HttpMessageConverter`.
- **`getForEntity(...)`**: the same but with a `ResponseEntity<Wod>` (status, headers and body).
- Template variables: `getForObject("/wods/{name}", Wod.class, name)`.

The client is built with the **`RestTemplateBuilder`** Spring Boot provides, already configured with the converters; `rootUri(...)` sets the base URL.
@describe: LegacyWodClient, with RestTemplate, sends GET /wods/today to the Whiteboard API and the converter, highlighted, turns the JSON into a Wod.

## @step:write — RestTemplate: writing and exchange
For the other verbs:

- **`postForObject`** (response body), **`postForEntity`** (everything) and **`postForLocation`** (just the `Location` header).
- **`put(url, body, vars)`** and **`delete(url, vars)`**, which return `void`.
- **`exchange(url, method, HttpEntity, type)`**: the general method, with custom headers and any verb.

For generic types like `List<Wod>` you need **`ParameterizedTypeReference`**: `List.class` loses the element type because of Java's type erasure.
@describe: LegacyWodClient, highlighted, sends POST, PUT and DELETE to the Whiteboard API.

## @step:errors — HTTP errors as exceptions
By default, `RestTemplate`'s `ResponseErrorHandler` turns error statuses into exceptions:

- **4xx** → `HttpClientErrorException` (with subclasses: `NotFound`, `BadRequest`, `Unauthorized`…).
- **5xx** → `HttpServerErrorException`.
- Both extend `RestClientResponseException`, which gives access to the status and the body.

The test answers 404 and 500 with `MockRestServiceServer` and checks both exceptions.

> [!exam]
> A 404 does **not** return `null`: it throws an exception. If you want different behaviour, register your own `ResponseErrorHandler` on the builder.
@describe: The status handlers, highlighted, receive a 404 and turn it into an exception.

## @step:rest-client — RestClient: the fluent API
Since Spring 6.1, **`RestClient`** is `RestTemplate`'s synchronous successor, with a fluent API:

`rest.get().uri("/wods/today").accept(JSON).retrieve().body(Wod.class)`

- `retrieve()` sends the request; then you choose what you want: `body(T)`, `toEntity(T)` (with status and headers) or `toBodilessEntity()`.
- `post().contentType(JSON).body(wod)` turns the object into JSON.
- Same converters, same errors (`RestClientResponseException`) and `ParameterizedTypeReference` for generics.

> [!spring]
> `RestTemplate` is in **maintenance mode**: it still works, but the new options are `RestClient` (synchronous) or `WebClient` (reactive). For the exam, master `RestTemplate`'s methods.
@describe: WodController calls today() on WodClient, with RestClient and highlighted, which sends get().retrieve() to the Whiteboard API.

## @step:on-status — onStatus: your own exceptions
With `RestClient` you can decide what to do with each status without touching the global handler:

`.retrieve().onStatus(status -> status.isSameCodeAs(NOT_FOUND), (req, res) -> { throw new WodNotFoundException(name); })`

That way the rest of the application sees a domain exception (`WodNotFoundException`) instead of a generic HTTP exception.
@describe: WodClient sends onStatus(404) to the status handlers, both highlighted, to throw its own exception.

## @step:builder — Spring Boot's builders
Look at the constructors: the clients **don't call `new RestTemplate()` or `RestClient.create()`**; they receive a **builder** from Spring Boot:

- `RestClient.Builder` and `RestTemplateBuilder` come already configured with the `HttpMessageConverter`s (Jackson…) and with whatever the application's `RestClientCustomizer`/`RestTemplateCustomizer` beans add (timeouts, headers, metrics).
- The `RestClient.Builder` is a **prototype**-scoped bean: each client gets a copy and can change its `baseUrl` without affecting the others.

> [!warning]
> A hand-made `new RestTemplate()` has none of Boot's customizations or Actuator metrics, and `@RestClientTest` does **not** intercept it.
@describe: The context, WodClient and the converters, highlighted: the builder arrives already configured by Spring Boot.

## @step:testing — Testing without a network: MockRestServiceServer
**`@RestClientTest(WodClient.class)`** is a *test slice* that starts only the client, Jackson and the builders, and sets up a **`MockRestServiceServer`** that intercepts the requests:

1. `server.expect(requestTo(...))` declares the expected request (and, with `andExpect(method(POST))`, `content().json(...)`…, how).
2. `.andRespond(withSuccess(json, APPLICATION_JSON))` prepares the response (also `withCreatedEntity`, `withResourceNotFound`, `withServerError`…).
3. `server.verify()` checks every expected request was made.

> [!exam]
> `MockRestServiceServer` tests the **client** (your code calls another service). `MockMvc` tests the **server** (someone calls your controllers). Don't mix them up.
@describe: In the test context, MockRestServiceServer, highlighted, takes the Whiteboard API's place and answers WodClient's expected request.

## @step:recap — Recap
- **`RestTemplate`**: `getForObject`/`getForEntity`, `postForObject`/`postForEntity`/`postForLocation`, `put`, `delete`, `exchange`.
- **`RestClient`**: `get().uri().retrieve().body()`, `onStatus` for custom errors.
- **Errors**: 4xx → `HttpClientErrorException`, 5xx → `HttpServerErrorException`.
- **Generics**: `ParameterizedTypeReference`.
- Spring Boot's **builders**, never `new`; **`@RestClientTest` + `MockRestServiceServer`** to test.

> [!key-idea]
> Spring's REST clients reuse Spring MVC's pieces (converters, `ResponseEntity`) but from the other side of the connection.
@describe: Final view: WodController and WodClient in the context, the Whiteboard API outside, and below them the converters and the status handlers.
