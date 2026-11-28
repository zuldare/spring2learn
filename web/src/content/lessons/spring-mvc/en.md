---
title: Spring MVC
summary: The box schedule was served by a servlet that routed, converted and wrote JSON by hand. See how the DispatcherServlet receives every request, finds the controller, binds the parameters and chooses between a view and the response body.
minutes: 14
level: intermediate
recap:
  intent: "Spring MVC implements the Front Controller pattern: a single servlet, the `DispatcherServlet`, receives every request, asks the `HandlerMapping`s which controller method handles it, binds the parameters, invokes it and turns the result into a view (with a `ViewResolver`) or the response body (with an `HttpMessageConverter`)."
  pieces:
    - "`DispatcherServlet`: the front controller; Spring Boot registers it mapped to `/`"
    - "`HandlerMapping` (URL → method), `HandlerAdapter` (invokes the method), `ViewResolver` (name → view)"
    - "`@Controller` (returns view names) and `@RestController` (= `@Controller` + `@ResponseBody`)"
    - "`@RequestMapping` on class and method; shortcuts `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `@PatchMapping`"
    - "Parameters: `@RequestParam`, `@PathVariable`, `@RequestHeader`, `@CookieValue`, `@RequestBody`, `Model`"
    - "`ResponseStatusException`, `redirect:` and `forward:` as return values"
  remember:
    - "Flow: request → `DispatcherServlet` → `HandlerMapping` → `HandlerAdapter` → controller → `ViewResolver`/`HttpMessageConverter` → response"
    - "A `String` returned by a `@Controller` is a **logical view name**; with `@ResponseBody` it's the body"
    - "`@RequestParam` is **required by default**; `required = false` or `defaultValue` make it optional (`defaultValue` implies `required = false`)"
    - "Spring converts text to types (`\"2\"` → `long`); if it can't, it answers 400"
    - "`@RequestMapping` on the class adds a prefix to every method"
    - "Spring Boot starts an embedded Tomcat, registers the `DispatcherServlet` and configures Jackson, static resources and view resolvers"
  traps:
    - "A missing required `@RequestParam` → 400 (`MissingServletRequestParameterException`), not 500"
    - "A type that can't be converted (`/classes/two` for a `long`) → 400 (`MethodArgumentTypeMismatchException`)"
    - "In a `@Controller`, forgetting `@ResponseBody` makes Spring look for a **view** with that name"
    - "An unnamed `@PathVariable` needs the parameter to be named like the URL variable (and compiling with `-parameters`)"
  related:
    - rest-controllers
    - boot-test
    - security-architecture
quiz:
  - q: Which pattern does the DispatcherServlet implement?
    options:
      - Front Controller; a single entry point that delegates each request to the right controller
      - Singleton; there can only be one per JVM
      - Proxy; it wraps each controller
      - Observer; it publishes events for each request
    answer: 0
    explain: Every request reaches the DispatcherServlet, which consults the HandlerMappings, invokes the handler through a HandlerAdapter and resolves the view or writes the response. Your controllers never see the servlet.
  - q: A method of a @Controller (without @ResponseBody) returns the String "schedule". What does Spring do?
    options:
      - Writes the text "schedule" to the response body
      - Treats it as a logical view name and uses a ViewResolver to find it (for instance templates/schedule.html)
      - Redirects to /schedule
      - Throws an error because @ResponseBody is missing
    answer: 1
    explain: "In a @Controller, a String is a view name. To write it to the body you need @ResponseBody or a @RestController. To redirect, the redirect: prefix."
  - q: "`@GetMapping(\"/week\") public String week(@RequestParam int weekNumber)`. GET /week arrives with no parameters. What's the response?"
    options:
      - 200 with weekNumber = 0
      - 400 Bad Request
      - 404 Not Found
      - 500 Internal Server Error
    answer: 1
    explain: "@RequestParam is required by default. If it's missing, Spring throws MissingServletRequestParameterException, translated into a 400. To make it optional, required = false (with a nullable type) or defaultValue."
  - q: What's the difference between @Controller and @RestController?
    options:
      - "@RestController only supports GET"
      - "@Controller can't be used with Spring Boot"
      - None
      - "@RestController is @Controller + @ResponseBody: each method's return value goes to the response body"
    answer: 3
    explain: With @RestController there's no view resolution; returned objects are converted (usually to JSON with Jackson) by an HttpMessageConverter.
  - q: What does Spring Boot do for you in an application with spring-boot-starter-webmvc?
    options:
      - Nothing; you must declare the DispatcherServlet in web.xml
      - It starts an embedded server (Tomcat by default), registers the DispatcherServlet on "/" and configures message converters and view resolvers
      - It generates controllers from the entities
      - It deploys the application to an external server
    answer: 1
    explain: It's auto-configuration. You can change the server (Jetty, Undertow), the port (server.port) or the servlet path (spring.mvc.servlet.path) with properties.
  - q: Which annotation binds the 2 in the URL /schedule/classes/2 to the long id parameter?
    options:
      - "@RequestParam"
      - "@RequestBody"
      - "@PathVariable"
      - "@RequestHeader"
    answer: 2
    explain: "@PathVariable reads URL template variables ({id}). @RequestParam reads query or form parameters (?coach=…), @RequestHeader headers and @RequestBody the body."
---
## @step:problem — A servlet that does it all
The box schedule started with a plain `HttpServlet`. To serve `GET /classes/2`, `ClassesServlet`:

- **routes** by hand looking at `getPathInfo()`,
- **converts** the text `"2"` to a `long` by hand,
- picks the **error code** by hand,
- and writes the **JSON** by concatenating strings.

> [!problem]
> Each new URL is another servlet or more `if`s on the path, and each one repeats the parsing, validation and serialization. None of that is box logic.
@describe: The browser sends GET /classes/2 to the embedded Tomcat, which calls doGet() on ClassesServlet, highlighted in red.

## @step:front-controller — DispatcherServlet: the front controller
Spring MVC registers **a single servlet**, the `DispatcherServlet`, which receives **every** request (the *Front Controller* pattern). For each one:

1. It asks the **`HandlerMapping`s** which method handles that URL and HTTP method. `RequestMappingHandlerMapping` knows from your `@GetMapping`s.
2. A **`HandlerAdapter`** invokes that method: it binds the parameters and converts the types.
3. With the result, either a **`ViewResolver`** finds the view and renders it, or an **`HttpMessageConverter`** writes the body (JSON).
4. If something fails, the **`HandlerExceptionResolver`s** turn the exception into a response.

The test asks the context for the `DispatcherServlet`, checks the mapping knows `/schedule/classes/{id}` and that the `ViewResolver` can resolve `"schedule"`.
@describe: Every request comes in through the DispatcherServlet, highlighted, which asks the HandlerMapping, also highlighted, who handles /schedule. The ViewResolver and the template wait below.

## @step:controller — A @Controller with its view
`ScheduleController` is a **`@Controller`**:

- `@RequestMapping("/schedule")` on the class sets the **prefix**.
- `@GetMapping` (no path) handles `GET /schedule`. It's a shortcut for `@RequestMapping(method = GET)`.
- It receives a **`Model`**, adds the data (`day`, `classes`) and returns **`"schedule"`**: a **logical view name**, not the response text.

> [!key-idea]
> The controller knows nothing about servlets or HTML: it receives already-converted data, calls the service and says which view it wants.
@describe: The DispatcherServlet passes the request to ScheduleController, highlighted, which asks the service for Monday's classes.

## @step:params — Binding the request to the parameters
The `HandlerAdapter` fills the method parameters from the request:

- **`@PathVariable long id`**: the `{id}` in the URL, converted to `long`.
- **`@RequestParam(required = false) String coach`**: `?coach=…`, optional. Without `required = false`, **it would be required**.
- **`@RequestParam(defaultValue = "mon")`**: with a default value (which implies `required = false`).
- **`@RequestHeader("X-Box")`**: an HTTP header. There's also `@CookieValue`, `@RequestBody` (the body) and objects like `HttpServletRequest`, `Principal` or `Locale`.

> [!exam]
> `@RequestParam` reads query parameters (`?a=1`) **and** form parameters (`application/x-www-form-urlencoded`). `@PathVariable` reads the path.
@describe: The DispatcherServlet hands ScheduleController, both highlighted, the values id=2 and X-Box=Sur already converted.

## @step:view — The view: ViewResolver and template
With the name `"schedule"`, a **`ViewResolver`** looks up the view. With Thymeleaf on the classpath, Spring Boot configures one that adds a prefix and suffix: `classpath:/templates/` + `schedule` + `.html`.

The template receives the **model** and generates the HTML. The test, with `MockMvc`, checks the three things separately: `view().name("schedule")`, `model().attribute("classes", hasSize(2))` and the resulting HTML.

> [!spring]
> Special return values: `"redirect:/schedule?day=mon"` sends a 302 and `"forward:/other"` forwards inside the server. You can also return a `ModelAndView`.
@describe: The DispatcherServlet passes "schedule" to the ViewResolver, which renders schedule.html with the model; both are highlighted.

## @step:response-body — @ResponseBody: no view, straight to the body
`byId()` is in the same `@Controller` but carries **`@ResponseBody`**: the returned `WodClass` is **not** a view, it's written to the **body**.

To write it, an **`HttpMessageConverter`** picks the format from the type and the `Accept` header. With Jackson on the classpath (Spring Boot brings it), it comes out as JSON.

If every method in a class is like that, use **`@RestController`** = `@Controller` + `@ResponseBody` on all of them. That's the next lesson.
@describe: In place of the ViewResolver the HttpMessageConverter appears, highlighted, which receives the WodClass and turns it into JSON.

## @step:errors — Binding errors: 400, not 500
When the request doesn't fit the method, Spring answers with the right code without you writing anything:

- A required `@RequestParam` is missing → **400** (`MissingServletRequestParameterException`).
- `/classes/two` for a `long` → **400** (`MethodArgumentTypeMismatchException`).
- You throw `ResponseStatusException(NOT_FOUND)` → **404**.
- No route matches → **404**; the route exists but not for that HTTP method → **405**.

> [!exam]
> A missing required parameter is a **client** error (400). It's a typical question to catch whoever answers 500.
@describe: The DispatcherServlet, highlighted, returns 400 and 404 to Tomcat when the request doesn't fit.

## @step:boot — What Spring Boot sets up
With `spring-boot-starter-webmvc`, Spring Boot:

- Starts an **embedded Tomcat** (port `server.port`, 8080 by default) inside your `main`. No WAR, no external server.
- Registers the **`DispatcherServlet`** mapped to `/`.
- Configures **Jackson** and the `HttpMessageConverter`s, **static resources** (`/static`, `/public`…), the `ViewResolver`s of whatever template technology it finds and a default error page.

`DispatcherTest` starts the application with `webEnvironment = RANDOM_PORT`, that is, with a real Tomcat on a free port.

> [!exam]
> You can switch to Jetty or Undertow by excluding `spring-boot-starter-tomcat` and adding the other one. Everything auto-configured can be replaced by declaring your own bean.
@describe: The embedded Tomcat and the DispatcherServlet, highlighted: the two pieces Spring Boot starts and registers.

## @step:recap — Recap
- **Front Controller**: `DispatcherServlet` → `HandlerMapping` → `HandlerAdapter` → controller → `ViewResolver` or `HttpMessageConverter`.
- **`@Controller`** returns view names; **`@ResponseBody`**/**`@RestController`**, the body.
- **`@RequestMapping`** (and shortcuts) to route; **`@RequestParam`**, **`@PathVariable`**, **`@RequestHeader`** to bind.
- **Binding errors** → 400; `ResponseStatusException` for the rest.
- **Spring Boot**: embedded Tomcat, `DispatcherServlet` on `/`, Jackson, templates.

> [!key-idea]
> You write methods with input and output data; Spring MVC takes care of HTTP.
@describe: Final view: the browser, the embedded Tomcat, the DispatcherServlet, the controller and the service in a row; below, HandlerMapping, ViewResolver and the template.
