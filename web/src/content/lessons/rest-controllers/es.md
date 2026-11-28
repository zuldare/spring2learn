---
title: APIs REST
summary: La API vieja de reservas respondía 200 a todo y escondía los errores en el cuerpo. Rehazla en REST con @RestController, @RequestBody, ResponseEntity y los códigos de estado correctos, valida la entrada y centraliza los errores en un @RestControllerAdvice.
minutes: 15
level: intermediate
recap:
  intent: "Una API REST expone recursos en URLs y usa los verbos y códigos de estado de HTTP con su significado. En Spring, un `@RestController` recibe el cuerpo con `@RequestBody` (convertido por un `HttpMessageConverter`), devuelve objetos o un `ResponseEntity` y deja los errores a `@ExceptionHandler` y `@RestControllerAdvice`."
  pieces:
    - "`@RestController`, `@RequestMapping(produces, consumes)`, `@GetMapping`/`@PostMapping`/`@PutMapping`/`@PatchMapping`/`@DeleteMapping`"
    - "`@RequestBody` + `HttpMessageConverter` (Jackson): JSON ↔ objetos"
    - "`ResponseEntity<T>`: estado, cabeceras y cuerpo (`created(uri)`, `ok()`, `noContent()`, `notFound()`)"
    - "`@ResponseStatus` en un método o en una clase de excepción"
    - "`@Valid` + Bean Validation (`@NotBlank`, `@Size`…) → `MethodArgumentNotValidException`"
    - "`@ExceptionHandler`, `@RestControllerAdvice`, `ProblemDetail` (RFC 9457)"
  remember:
    - "Verbos: GET lee (seguro e idempotente), POST crea (ni seguro ni idempotente), PUT sustituye (idempotente), PATCH modifica en parte, DELETE borra (idempotente)"
    - "Códigos: 200 OK, 201 Created (+ cabecera `Location`), 204 No Content, 400, 401, 403, 404, 405, 406, 409, 415, 500"
    - "`@RequestBody` exige un cuerpo; con `@Valid`, los errores de validación dan 400"
    - "`produces` se compara con `Accept` (si no casa → 406); `consumes`, con `Content-Type` (si no casa → 415)"
    - "Un `@ExceptionHandler` dentro de un controlador solo vale para ese controlador; en un `@RestControllerAdvice`, para todos"
    - "`ServletUriComponentsBuilder.fromCurrentRequest()` construye la URI para `Location`"
  traps:
    - "Sin `@Valid` (o `@Validated`), las anotaciones de validación del DTO **no se comprueban**"
    - "Un método `void` sin `@ResponseStatus` responde 200, no 204"
    - "`@ResponseStatus` en una excepción solo se aplica si nadie la gestiona antes con un `@ExceptionHandler`"
    - "PUT debería enviar el recurso completo; para cambios parciales, PATCH"
  related:
    - spring-mvc
    - rest-client
    - boot-test
quiz:
  - q: ¿Qué debería responder un POST que crea una reserva correctamente?
    options:
      - 200 OK sin cabeceras
      - 201 Created, con la cabecera Location apuntando al nuevo recurso
      - 204 No Content
      - 302 Found
    answer: 1
    explain: 201 indica que se ha creado un recurso, y Location dice dónde está. En Spring, ResponseEntity.created(uri).body(recurso).
  - q: Un DTO tiene @NotBlank en athlete, pero el parámetro del controlador es `@RequestBody BookingRequest request`, sin @Valid. Llega un athlete vacío. ¿Qué pasa?
    options:
      - 400 Bad Request
      - Se procesa normalmente; sin @Valid (o @Validated) la validación no se ejecuta
      - 500 Internal Server Error
      - Spring rechaza el cuerpo con 415
    answer: 1
    explain: Las anotaciones de Bean Validation solo declaran reglas. Hace falta @Valid en el parámetro para que Spring las compruebe; si fallan, lanza MethodArgumentNotValidException, que se traduce a 400.
  - q: El cliente envía Accept application/xml y el método solo produce JSON. ¿Qué código responde Spring?
    options:
      - "400"
      - "404"
      - 406 Not Acceptable
      - 415 Unsupported Media Type
    answer: 2
    explain: 406 significa «no puedo producir lo que pides en Accept». 415 es lo contrario, «no entiendo el Content-Type del cuerpo que me envías».
  - q: ¿Dónde pondrías un @ExceptionHandler para que traduzca BookingNotFoundException a 404 en todos los controladores?
    options:
      - En una clase @RestControllerAdvice
      - En cada controlador
      - En la propia excepción, como método estático
      - En application.properties
    answer: 0
    explain: Un @ExceptionHandler en un controlador solo cubre ese controlador. @ControllerAdvice/@RestControllerAdvice lo aplica a todos (o a los que filtres con basePackages o assignableTypes).
  - q: ¿Cuál de estos verbos HTTP NO es idempotente?
    options:
      - GET
      - PUT
      - DELETE
      - POST
    answer: 3
    explain: Repetir un PUT o un DELETE deja el servidor igual que hacerlo una vez. Repetir un POST crea otro recurso. GET, además de idempotente, es seguro (no cambia nada).
  - q: ¿Qué hace @ResponseStatus(HttpStatus.CONFLICT) sobre una clase de excepción?
    options:
      - Impide que la excepción se lance
      - Si la excepción sale de un handler y nadie la gestiona, Spring responde 409
      - Obliga a capturarla
      - Solo sirve para documentar
    answer: 1
    explain: ResponseStatusExceptionResolver lee la anotación y fija el código. Es la forma más corta de mapear una excepción de negocio a un estado HTTP, aunque un @ExceptionHandler da más control sobre el cuerpo.
---
## @step:problem — Todo es un 200
La API vieja (`NaiveBookingController`) tiene dos vicios:

- **Verbos en la URL**: `/legacy/getBooking/2`, `/legacy/cancelBooking/2`…
- **Siempre 200**: si la reserva no existe responde `200 OK` con `{"ok": false, "error": "not found"}`.

Un cliente HTTP, una caché o un *gateway* ven un 200 y creen que todo fue bien. Cada cliente tiene que leer el cuerpo para saber si hubo error.

> [!problem]
> HTTP ya tiene verbos para las acciones y códigos para los resultados. Si no los usas, cada cliente tiene que aprender tus convenciones.
@describe: El cliente envía GET /getBooking/2 y NaiveBookingController, resaltado en rojo, le devuelve un 200 que dice not found.

## @step:resource — Recursos y verbos con @RestController
En REST, las URLs nombran **recursos** y los **verbos HTTP** dicen qué hacer con ellos:

| Petición | Significado |
|---|---|
| `GET /api/bookings` | la colección |
| `GET /api/bookings/1` | una reserva |
| `POST /api/bookings` | crear una |
| `PUT /api/bookings/1` | sustituirla entera |
| `DELETE /api/bookings/1` | borrarla |

`BookingController` es un **`@RestController`** (`@Controller` + `@ResponseBody`). `@RequestMapping(path = "/api/bookings", produces = "application/json")` fija el prefijo y que **todas** las respuestas son JSON.
@describe: El cliente envía GET /api/bookings/1; el DispatcherServlet llama a one(1) en BookingController, resaltado.

## @step:request-body — @RequestBody: JSON a objeto
Para crear, el cliente envía el JSON en el **cuerpo**. `@RequestBody BookingRequest request` le pide al `DispatcherServlet` que lo convierta:

- Un **`HttpMessageConverter`** elige según el `Content-Type`. Con `application/json`, Jackson convierte el JSON en el *record* `BookingRequest`.
- `consumes = "application/json"` restringe lo que el método acepta.
- `@Valid` pide que, además, se **validen** las restricciones del DTO (lo verás en el paso de validación).

> [!key-idea]
> El mismo mecanismo funciona al revés: el objeto que devuelves se convierte a JSON con el mismo `HttpMessageConverter`.
@describe: Un POST con JSON llega al DispatcherServlet, que pasa el cuerpo al conversor de Jackson, resaltado, para convertirlo en un record.

## @step:created — ResponseEntity: 201 y Location
Al crear, la respuesta correcta es **`201 Created`** con una cabecera **`Location`** que apunta al recurso nuevo. Devolver solo el objeto daría un 200.

**`ResponseEntity<T>`** te deja controlar el estado, las cabeceras y el cuerpo:

- `ResponseEntity.created(location).body(created)` → 201 + `Location` + JSON.
- Otras formas: `ok(body)`, `noContent().build()`, `notFound().build()`, `status(HttpStatus.ACCEPTED).header(...).body(...)`.

`ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")` construye `http://…/api/bookings/1` a partir de la petición actual.
@describe: BookingController guarda la reserva con add() en BookingStore, los dos resaltados, y la respuesta 201 con Location vuelve al cliente.

## @step:status — @ResponseStatus: códigos sin ResponseEntity
Cuando no necesitas cabeceras, `@ResponseStatus` fija el código:

- En el **método**: `@DeleteMapping` + `@ResponseStatus(NO_CONTENT)` → **204** sin cuerpo. Sin la anotación, un método `void` responde **200**.
- En la **excepción**: `ClassFullException` lleva `@ResponseStatus(CONFLICT)`; si sale de un handler y nadie la gestiona, la respuesta es **409**.

Sobre los verbos: **PUT** sustituye el recurso entero y es **idempotente** (repetirlo no cambia nada más). **PATCH** cambia una parte. **POST** no es idempotente: repetirlo crea otro recurso.

> [!exam]
> Tabla para memorizar: GET (seguro, idempotente), PUT y DELETE (idempotentes), POST y PATCH (en general, ni lo uno ni lo otro).
@describe: BookingController, resaltado, devuelve 204 al cancelar y 409 cuando la clase está llena.

## @step:validation — @Valid y Bean Validation
`BookingRequest` declara reglas con Bean Validation: `@NotBlank` y `@Size(max = 80)` en `athlete`, `@NotBlank` en `wod`.

Con **`@Valid`** en el parámetro, Spring las comprueba **antes** de llamar al método. Si alguna falla, lanza `MethodArgumentNotValidException` y la respuesta es **400**. El test envía un `athlete` vacío y comprueba el 400 y el detalle del campo.

> [!exam]
> Sin `@Valid` (o `@Validated`), las anotaciones del DTO **no hacen nada**. Hace falta además una implementación de Bean Validation en el classpath: `spring-boot-starter-validation` trae Hibernate Validator.
@describe: El DispatcherServlet pide a Bean Validation, resaltado, que valide el cuerpo; @Valid falla y la petición no llega al controlador.

## @step:advice — @RestControllerAdvice: errores en un sitio
Para no repetir la gestión de errores en cada controlador:

- **`@ExceptionHandler(BookingNotFoundException.class)`** convierte una excepción en una respuesta. Dentro de un controlador, vale solo para él.
- En una clase **`@RestControllerAdvice`** (`@ControllerAdvice` + `@ResponseBody`), los handlers valen para **todos** los controladores.
- **`ProblemDetail`** es el formato estándar de errores (RFC 9457, `application/problem+json`): `status`, `title`, `detail` y las propiedades que añadas (aquí, `fields` con los errores de validación).

> [!spring]
> Con `spring.mvc.problemdetails.enabled=true`, Spring Boot usa `ProblemDetail` también para las excepciones propias de Spring MVC (400, 405, 415…).
@describe: Una BookingNotFoundException viaja del DispatcherServlet a ApiErrors, el advice resaltado, que la convierte en un 404 con ProblemDetail.

## @step:negotiation — Negociación de contenido: 406, 415 y 405
El `DispatcherServlet` compara la petición con lo que declara el método:

- **`Content-Type`** del cuerpo frente a `consumes`. Un POST con `text/plain` → **415 Unsupported Media Type**.
- **`Accept`** frente a `produces` (y los conversores disponibles). Pedir `application/xml` a una API solo JSON → **406 Not Acceptable**.
- La ruta existe pero no con ese verbo (`DELETE /api/bookings`) → **405 Method Not Allowed**.

> [!exam]
> No confundas 406 y 415: **415** es «no entiendo lo que me **mandas**»; **406**, «no puedo **darte** lo que pides».
@describe: El DispatcherServlet y el conversor, resaltados, devuelven al cliente 415, 406 o 405 cuando la petición no encaja con lo declarado.

## @step:recap — Resumen
- **REST**: recursos en las URLs, verbos HTTP para las acciones, códigos para los resultados.
- **`@RestController`** + `@RequestBody` (Jackson) para entrar y salir en JSON.
- **`ResponseEntity`** para estado y cabeceras (201 + `Location`); **`@ResponseStatus`** para códigos fijos (204, 409).
- **`@Valid`** + Bean Validation → 400.
- **`@RestControllerAdvice`** + `@ExceptionHandler` + `ProblemDetail` para errores uniformes.
- **415 / 406 / 405** salen solos de `consumes`, `produces` y los verbos.

> [!key-idea]
> Un buen cliente HTTP debería entender tu API sin leer el cuerpo: el código de estado ya le dice qué pasó.
@describe: Vista final: el cliente, el DispatcherServlet, BookingController y BookingStore arriba; el conversor, la validación y el advice debajo.
