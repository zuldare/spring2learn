---
title: REST controllers
summary: The old booking API answered 200 to everything and hid the errors in the body. Rebuild it as REST with @RestController, @RequestBody, ResponseEntity and the right status codes, validate the input and centralise errors in a @RestControllerAdvice.
minutes: 15
level: intermediate
recap:
  intent: "A REST API exposes resources at URLs and uses HTTP verbs and status codes with their meaning. In Spring, a `@RestController` receives the body with `@RequestBody` (converted by an `HttpMessageConverter`), returns objects or a `ResponseEntity` and leaves errors to `@ExceptionHandler` and `@RestControllerAdvice`."
  pieces:
    - "`@RestController`, `@RequestMapping(produces, consumes)`, `@GetMapping`/`@PostMapping`/`@PutMapping`/`@PatchMapping`/`@DeleteMapping`"
    - "`@RequestBody` + `HttpMessageConverter` (Jackson): JSON ↔ objects"
    - "`ResponseEntity<T>`: status, headers and body (`created(uri)`, `ok()`, `noContent()`, `notFound()`)"
    - "`@ResponseStatus` on a method or on an exception class"
    - "`@Valid` + Bean Validation (`@NotBlank`, `@Size`…) → `MethodArgumentNotValidException`"
    - "`@ExceptionHandler`, `@RestControllerAdvice`, `ProblemDetail` (RFC 9457)"
  remember:
    - "Verbs: GET reads (safe and idempotent), POST creates (neither safe nor idempotent), PUT replaces (idempotent), PATCH partially modifies, DELETE removes (idempotent)"
    - "Codes: 200 OK, 201 Created (+ `Location` header), 204 No Content, 400, 401, 403, 404, 405, 406, 409, 415, 500"
    - "`@RequestBody` requires a body; with `@Valid`, validation errors give 400"
    - "`produces` is matched against `Accept` (no match → 406); `consumes`, against `Content-Type` (no match → 415)"
    - "An `@ExceptionHandler` inside a controller only covers that controller; in a `@RestControllerAdvice`, all of them"
    - "`ServletUriComponentsBuilder.fromCurrentRequest()` builds the URI for `Location`"
  traps:
    - "Without `@Valid` (or `@Validated`), the DTO's validation annotations are **not checked**"
    - "A `void` method without `@ResponseStatus` answers 200, not 204"
    - "`@ResponseStatus` on an exception only applies if no `@ExceptionHandler` handles it first"
    - "PUT should send the whole resource; for partial changes, PATCH"
  related:
    - spring-mvc
    - rest-client
    - boot-test
quiz:
  - q: What should a POST that successfully creates a booking return?
    options:
      - 200 OK with no headers
      - 201 Created, with the Location header pointing to the new resource
      - 204 No Content
      - 302 Found
    answer: 1
    explain: 201 says a resource was created, and Location says where it is. In Spring, ResponseEntity.created(uri).body(resource).
  - q: A DTO has @NotBlank on athlete, but the controller parameter is `@RequestBody BookingRequest request`, without @Valid. An empty athlete arrives. What happens?
    options:
      - 400 Bad Request
      - It's processed normally; without @Valid (or @Validated) validation doesn't run
      - 500 Internal Server Error
      - Spring rejects the body with 415
    answer: 1
    explain: Bean Validation annotations only declare rules. You need @Valid on the parameter for Spring to check them; if they fail, it throws MethodArgumentNotValidException, translated to 400.
  - q: The client sends Accept application/xml and the method only produces JSON. What code does Spring answer?
    options:
      - "400"
      - "404"
      - 406 Not Acceptable
      - 415 Unsupported Media Type
    answer: 2
    explain: 406 means "I can't produce what you ask for in Accept". 415 is the opposite, "I don't understand the Content-Type of the body you send me".
  - q: Where would you put an @ExceptionHandler so it translates BookingNotFoundException into 404 for every controller?
    options:
      - In a @RestControllerAdvice class
      - In each controller
      - In the exception itself, as a static method
      - In application.properties
    answer: 0
    explain: An @ExceptionHandler in a controller only covers that controller. @ControllerAdvice/@RestControllerAdvice applies it to all of them (or to those you filter with basePackages or assignableTypes).
  - q: Which of these HTTP verbs is NOT idempotent?
    options:
      - GET
      - PUT
      - DELETE
      - POST
    answer: 3
    explain: Repeating a PUT or a DELETE leaves the server as doing it once. Repeating a POST creates another resource. GET, besides being idempotent, is safe (it changes nothing).
  - q: What does @ResponseStatus(HttpStatus.CONFLICT) on an exception class do?
    options:
      - Prevents the exception from being thrown
      - If the exception leaves a handler and nobody handles it, Spring answers 409
      - Forces you to catch it
      - It's documentation only
    answer: 1
    explain: ResponseStatusExceptionResolver reads the annotation and sets the code. It's the shortest way to map a business exception to an HTTP status, although an @ExceptionHandler gives more control over the body.
---
## @step:problem — Everything is a 200
The old API (`NaiveBookingController`) has two bad habits:

- **Verbs in the URL**: `/legacy/getBooking/2`, `/legacy/cancelBooking/2`…
- **Always 200**: if the booking doesn't exist it answers `200 OK` with `{"ok": false, "error": "not found"}`.

An HTTP client, a cache or a *gateway* sees a 200 and thinks everything went fine. Each client has to read the body to know whether there was an error.

> [!problem]
> HTTP already has verbs for actions and codes for results. If you don't use them, every client has to learn your conventions.
@describe: The client sends GET /getBooking/2 and NaiveBookingController, highlighted in red, returns a 200 that says not found.

## @step:resource — Resources and verbs with @RestController
In REST, URLs name **resources** and **HTTP verbs** say what to do with them:

| Request | Meaning |
|---|---|
| `GET /api/bookings` | the collection |
| `GET /api/bookings/1` | one booking |
| `POST /api/bookings` | create one |
| `PUT /api/bookings/1` | replace it entirely |
| `DELETE /api/bookings/1` | delete it |

`BookingController` is a **`@RestController`** (`@Controller` + `@ResponseBody`). `@RequestMapping(path = "/api/bookings", produces = "application/json")` sets the prefix and that **every** response is JSON.
@describe: The client sends GET /api/bookings/1; the DispatcherServlet calls one(1) on BookingController, highlighted.

## @step:request-body — @RequestBody: JSON to object
To create, the client sends the JSON in the **body**. `@RequestBody BookingRequest request` asks the `DispatcherServlet` to convert it:

- An **`HttpMessageConverter`** is chosen from the `Content-Type`. With `application/json`, Jackson turns the JSON into the `BookingRequest` *record*.
- `consumes = "application/json"` restricts what the method accepts.
- `@Valid` also asks for the DTO's constraints to be **validated** (you'll see it in the validation step).

> [!key-idea]
> The same mechanism works the other way round: the object you return is turned into JSON by the same `HttpMessageConverter`.
@describe: A POST with JSON reaches the DispatcherServlet, which passes the body to the Jackson converter, highlighted, to turn it into a record.

## @step:created — ResponseEntity: 201 and Location
When creating, the right response is **`201 Created`** with a **`Location`** header pointing to the new resource. Returning just the object would give a 200.

**`ResponseEntity<T>`** lets you control the status, headers and body:

- `ResponseEntity.created(location).body(created)` → 201 + `Location` + JSON.
- Other forms: `ok(body)`, `noContent().build()`, `notFound().build()`, `status(HttpStatus.ACCEPTED).header(...).body(...)`.

`ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")` builds `http://…/api/bookings/1` from the current request.
@describe: BookingController stores the booking with add() in BookingStore, both highlighted, and the 201 response with Location goes back to the client.

## @step:status — @ResponseStatus: codes without ResponseEntity
When you don't need headers, `@ResponseStatus` sets the code:

- On the **method**: `@DeleteMapping` + `@ResponseStatus(NO_CONTENT)` → **204** with no body. Without the annotation, a `void` method answers **200**.
- On the **exception**: `ClassFullException` carries `@ResponseStatus(CONFLICT)`; if it leaves a handler and nobody handles it, the response is **409**.

About the verbs: **PUT** replaces the whole resource and is **idempotent** (repeating it changes nothing more). **PATCH** changes a part. **POST** isn't idempotent: repeating it creates another resource.

> [!exam]
> Table to memorise: GET (safe, idempotent), PUT and DELETE (idempotent), POST and PATCH (in general, neither).
@describe: BookingController, highlighted, returns 204 when cancelling and 409 when the class is full.

## @step:validation — @Valid and Bean Validation
`BookingRequest` declares rules with Bean Validation: `@NotBlank` and `@Size(max = 80)` on `athlete`, `@NotBlank` on `wod`.

With **`@Valid`** on the parameter, Spring checks them **before** calling the method. If any fails, it throws `MethodArgumentNotValidException` and the response is **400**. The test sends an empty `athlete` and checks the 400 and the field detail.

> [!exam]
> Without `@Valid` (or `@Validated`), the DTO's annotations **do nothing**. You also need a Bean Validation implementation on the classpath: `spring-boot-starter-validation` brings Hibernate Validator.
@describe: The DispatcherServlet asks Bean Validation, highlighted, to validate the body; @Valid fails and the request never reaches the controller.

## @step:advice — @RestControllerAdvice: errors in one place
To avoid repeating error handling in every controller:

- **`@ExceptionHandler(BookingNotFoundException.class)`** turns an exception into a response. Inside a controller, it only covers that controller.
- In a **`@RestControllerAdvice`** class (`@ControllerAdvice` + `@ResponseBody`), the handlers cover **every** controller.
- **`ProblemDetail`** is the standard error format (RFC 9457, `application/problem+json`): `status`, `title`, `detail` and any properties you add (here, `fields` with the validation errors).

> [!spring]
> With `spring.mvc.problemdetails.enabled=true`, Spring Boot uses `ProblemDetail` for Spring MVC's own exceptions too (400, 405, 415…).
@describe: A BookingNotFoundException travels from the DispatcherServlet to ApiErrors, the highlighted advice, which turns it into a 404 with ProblemDetail.

## @step:negotiation — Content negotiation: 406, 415 and 405
The `DispatcherServlet` compares the request with what the method declares:

- The body's **`Content-Type`** against `consumes`. A POST with `text/plain` → **415 Unsupported Media Type**.
- **`Accept`** against `produces` (and the available converters). Asking a JSON-only API for `application/xml` → **406 Not Acceptable**.
- The path exists but not for that verb (`DELETE /api/bookings`) → **405 Method Not Allowed**.

> [!exam]
> Don't mix up 406 and 415: **415** is "I don't understand what you **send** me"; **406**, "I can't **give** you what you ask for".
@describe: The DispatcherServlet and the converter, highlighted, return 415, 406 or 405 to the client when the request doesn't fit what's declared.

## @step:recap — Recap
- **REST**: resources in URLs, HTTP verbs for actions, codes for results.
- **`@RestController`** + `@RequestBody` (Jackson) for JSON in and out.
- **`ResponseEntity`** for status and headers (201 + `Location`); **`@ResponseStatus`** for fixed codes (204, 409).
- **`@Valid`** + Bean Validation → 400.
- **`@RestControllerAdvice`** + `@ExceptionHandler` + `ProblemDetail` for uniform errors.
- **415 / 406 / 405** come out of `consumes`, `produces` and the verbs on their own.

> [!key-idea]
> A good HTTP client should understand your API without reading the body: the status code already tells it what happened.
@describe: Final view: the client, the DispatcherServlet, BookingController and BookingStore on top; the converter, validation and the advice below.
