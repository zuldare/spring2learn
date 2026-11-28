---
title: Spring MVC
summary: El horario del box se servía con un servlet que enrutaba, convertía y escribía el JSON a mano. Mira cómo el DispatcherServlet recibe cada petición, encuentra el controlador, enlaza los parámetros y decide entre una vista o el cuerpo de la respuesta.
minutes: 14
level: intermediate
recap:
  intent: "Spring MVC implementa el patrón Front Controller: un único servlet, el `DispatcherServlet`, recibe todas las peticiones, pregunta a los `HandlerMapping` qué método de controlador las atiende, enlaza los parámetros, lo invoca y convierte el resultado en una vista (con un `ViewResolver`) o en el cuerpo de la respuesta (con un `HttpMessageConverter`)."
  pieces:
    - "`DispatcherServlet`: el front controller; Spring Boot lo registra mapeado a `/`"
    - "`HandlerMapping` (URL → método), `HandlerAdapter` (invoca el método), `ViewResolver` (nombre → vista)"
    - "`@Controller` (devuelve nombres de vista) y `@RestController` (= `@Controller` + `@ResponseBody`)"
    - "`@RequestMapping` en clase y método; atajos `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `@PatchMapping`"
    - "Parámetros: `@RequestParam`, `@PathVariable`, `@RequestHeader`, `@CookieValue`, `@RequestBody`, `Model`"
    - "`ResponseStatusException`, `redirect:` y `forward:` como valores de retorno"
  remember:
    - "Flujo: petición → `DispatcherServlet` → `HandlerMapping` → `HandlerAdapter` → controlador → `ViewResolver`/`HttpMessageConverter` → respuesta"
    - "Un `String` devuelto por un `@Controller` es un **nombre lógico de vista**; con `@ResponseBody` es el cuerpo"
    - "`@RequestParam` es **obligatorio por defecto**; `required = false` o `defaultValue` lo hacen opcional (`defaultValue` implica `required = false`)"
    - "Spring convierte texto a tipos (`\"2\"` → `long`); si no puede, responde 400"
    - "`@RequestMapping` en la clase pone un prefijo a todos los métodos"
    - "Spring Boot arranca un Tomcat embebido, registra el `DispatcherServlet` y configura Jackson, recursos estáticos y resolvedores de vistas"
  traps:
    - "Falta un `@RequestParam` obligatorio → 400 (`MissingServletRequestParameterException`), no 500"
    - "Un tipo que no se puede convertir (`/classes/two` para un `long`) → 400 (`MethodArgumentTypeMismatchException`)"
    - "En un `@Controller`, olvidar `@ResponseBody` hace que Spring busque una **vista** con ese nombre"
    - "`@PathVariable` sin nombre necesita que el parámetro se llame como la variable de la URL (y compilar con `-parameters`)"
  related:
    - rest-controllers
    - boot-test
    - security-architecture
quiz:
  - q: ¿Qué patrón implementa el DispatcherServlet?
    options:
      - Front Controller; un único punto de entrada que delega cada petición en el controlador adecuado
      - Singleton; solo puede haber uno por JVM
      - Proxy; envuelve a cada controlador
      - Observer; publica eventos por cada petición
    answer: 0
    explain: Todas las peticiones llegan al DispatcherServlet, que consulta los HandlerMapping, invoca el handler a través de un HandlerAdapter y resuelve la vista o escribe la respuesta. Tus controladores no ven el servlet.
  - q: Un método de un @Controller (sin @ResponseBody) devuelve el String "schedule". ¿Qué hace Spring?
    options:
      - Escribe el texto "schedule" en el cuerpo de la respuesta
      - Lo trata como el nombre lógico de una vista y usa un ViewResolver para encontrarla (por ejemplo templates/schedule.html)
      - Redirige a /schedule
      - Lanza un error porque falta @ResponseBody
    answer: 1
    explain: En un @Controller, un String es un nombre de vista. Para escribirlo en el cuerpo necesitas @ResponseBody o un @RestController. Para redirigir, el prefijo redirect:.
  - q: "`@GetMapping(\"/week\") public String week(@RequestParam int weekNumber)`. Llega GET /week sin parámetros. ¿Qué responde?"
    options:
      - 200 con weekNumber = 0
      - 400 Bad Request
      - 404 Not Found
      - 500 Internal Server Error
    answer: 1
    explain: "@RequestParam es obligatorio por defecto. Si falta, Spring lanza MissingServletRequestParameterException, que se traduce a un 400. Para hacerlo opcional, required = false (con un tipo que admita null) o defaultValue."
  - q: ¿Cuál es la diferencia entre @Controller y @RestController?
    options:
      - "@RestController solo admite GET"
      - "@Controller no se puede usar con Spring Boot"
      - Ninguna
      - "@RestController es @Controller + @ResponseBody: el valor de retorno de cada método va al cuerpo de la respuesta"
    answer: 3
    explain: Con @RestController no hay resolución de vistas; los objetos devueltos se convierten (normalmente a JSON con Jackson) mediante un HttpMessageConverter.
  - q: ¿Qué hace Spring Boot por ti en una aplicación con spring-boot-starter-webmvc?
    options:
      - Nada; tienes que declarar el DispatcherServlet en web.xml
      - Arranca un servidor embebido (Tomcat por defecto), registra el DispatcherServlet en "/" y configura los conversores de mensajes y los resolvedores de vistas
      - Genera los controladores a partir de las entidades
      - Despliega la aplicación en un servidor externo
    answer: 1
    explain: Es autoconfiguración. Puedes cambiar el servidor (Jetty, Undertow), el puerto (server.port) o la ruta del servlet (spring.mvc.servlet.path) con propiedades.
  - q: ¿Qué anotación enlaza el 2 de la URL /schedule/classes/2 con el parámetro long id?
    options:
      - "@RequestParam"
      - "@RequestBody"
      - "@PathVariable"
      - "@RequestHeader"
    answer: 2
    explain: "@PathVariable lee las variables de plantilla de la URL ({id}). @RequestParam lee parámetros de consulta o de formulario (?coach=…), @RequestHeader las cabeceras y @RequestBody el cuerpo."
---
## @step:problem — Un servlet que lo hace todo
El horario del box empezó con un `HttpServlet` puro. Para servir `GET /classes/2`, `ClassesServlet`:

- **enruta** a mano mirando `getPathInfo()`,
- **convierte** el texto `"2"` a `long` a mano,
- decide el **código de error** a mano,
- y escribe el **JSON** concatenando cadenas.

> [!problem]
> Cada URL nueva es otro servlet o más `if` sobre la ruta, y cada uno repite el parseo, la validación y la serialización. Nada de eso es lógica del box.
@describe: El navegador envía GET /classes/2 al Tomcat embebido, que llama a doGet() en ClassesServlet, resaltado en rojo.

## @step:front-controller — DispatcherServlet: el front controller
Spring MVC registra **un único servlet**, el `DispatcherServlet`, que recibe **todas** las peticiones (patrón *Front Controller*). Para cada una:

1. Pregunta a los **`HandlerMapping`** qué método atiende esa URL y método HTTP. `RequestMappingHandlerMapping` lo sabe por tus `@GetMapping`.
2. Un **`HandlerAdapter`** invoca ese método: enlaza los parámetros y convierte los tipos.
3. Con el resultado, o un **`ViewResolver`** encuentra la vista y la renderiza, o un **`HttpMessageConverter`** escribe el cuerpo (JSON).
4. Si algo falla, los **`HandlerExceptionResolver`** traducen la excepción a una respuesta.

El test pide al contexto el `DispatcherServlet`, comprueba que el mapeo conoce `/schedule/classes/{id}` y que el `ViewResolver` sabe resolver `"schedule"`.
@describe: Toda petición entra por el DispatcherServlet, resaltado, que pregunta al HandlerMapping, también resaltado, quién atiende /schedule. Debajo esperan el ViewResolver y la plantilla.

## @step:controller — Un @Controller con su vista
`ScheduleController` es un **`@Controller`**:

- `@RequestMapping("/schedule")` en la clase pone el **prefijo**.
- `@GetMapping` (sin ruta) atiende `GET /schedule`. Es un atajo de `@RequestMapping(method = GET)`.
- Recibe un **`Model`**, le añade los datos (`day`, `classes`) y devuelve **`"schedule"`**: un **nombre lógico de vista**, no el texto de la respuesta.

> [!key-idea]
> El controlador no sabe nada de servlets ni de HTML: recibe datos ya convertidos, llama al servicio y dice qué vista quiere.
@describe: El DispatcherServlet pasa la petición a ScheduleController, resaltado, que pide al servicio las clases del lunes.

## @step:params — Enlazar la petición con los parámetros
El `HandlerAdapter` rellena los parámetros del método a partir de la petición:

- **`@PathVariable long id`**: el `{id}` de la URL, convertido a `long`.
- **`@RequestParam(required = false) String coach`**: `?coach=…`, opcional. Sin `required = false`, **sería obligatorio**.
- **`@RequestParam(defaultValue = "mon")`**: con valor por defecto (que implica `required = false`).
- **`@RequestHeader("X-Box")`**: una cabecera HTTP. Hay también `@CookieValue`, `@RequestBody` (el cuerpo) y objetos como `HttpServletRequest`, `Principal` o `Locale`.

> [!exam]
> `@RequestParam` lee parámetros de consulta (`?a=1`) **y** de formularios (`application/x-www-form-urlencoded`). `@PathVariable` lee la ruta.
@describe: El DispatcherServlet entrega a ScheduleController, ambos resaltados, los valores id=2 y X-Box=Sur ya convertidos.

## @step:view — La vista: ViewResolver y plantilla
Con el nombre `"schedule"`, un **`ViewResolver`** busca la vista. Con Thymeleaf en el classpath, Spring Boot configura uno que añade prefijo y sufijo: `classpath:/templates/` + `schedule` + `.html`.

La plantilla recibe el **modelo** y genera el HTML. El test, con `MockMvc`, comprueba las tres cosas por separado: `view().name("schedule")`, `model().attribute("classes", hasSize(2))` y el HTML resultante.

> [!spring]
> Valores de retorno especiales: `"redirect:/schedule?day=mon"` envía un 302 y `"forward:/otra"` reenvía dentro del servidor. También puedes devolver un `ModelAndView`.
@describe: El DispatcherServlet pasa "schedule" al ViewResolver, que renderiza schedule.html con el modelo; los dos están resaltados.

## @step:response-body — @ResponseBody: sin vista, al cuerpo
`byId()` está en el mismo `@Controller` pero lleva **`@ResponseBody`**: el `WodClass` devuelto **no** es una vista, se escribe en el **cuerpo**.

Para escribirlo, un **`HttpMessageConverter`** elige el formato según el tipo y la cabecera `Accept`. Con Jackson en el classpath (Spring Boot lo trae), sale JSON.

Si todos los métodos de una clase son así, usa **`@RestController`** = `@Controller` + `@ResponseBody` en todos. Es lo que verás en la siguiente lección.
@describe: En lugar del ViewResolver aparece el HttpMessageConverter, resaltado, que recibe el WodClass y lo convierte a JSON.

## @step:errors — Errores de enlace: 400, no 500
Cuando la petición no encaja con el método, Spring responde con el código adecuado sin que escribas nada:

- Falta un `@RequestParam` obligatorio → **400** (`MissingServletRequestParameterException`).
- `/classes/two` para un `long` → **400** (`MethodArgumentTypeMismatchException`).
- Lanzas `ResponseStatusException(NOT_FOUND)` → **404**.
- Ninguna ruta casa → **404**; la ruta existe pero no con ese método HTTP → **405**.

> [!exam]
> Un parámetro obligatorio que falta es un error **del cliente** (400). Es una pregunta típica para pillar a quien contesta 500.
@describe: El DispatcherServlet, resaltado, devuelve 400 y 404 al Tomcat cuando la petición no encaja.

## @step:boot — Lo que pone Spring Boot
Con `spring-boot-starter-webmvc`, Spring Boot:

- Arranca un **Tomcat embebido** (puerto `server.port`, 8080 por defecto) dentro de tu `main`. No hay WAR ni servidor externo.
- Registra el **`DispatcherServlet`** mapeado a `/`.
- Configura **Jackson** y los `HttpMessageConverter`, los **recursos estáticos** (`/static`, `/public`…), los `ViewResolver` de la tecnología de plantillas que encuentre y una página de error por defecto.

`DispatcherTest` arranca la aplicación con `webEnvironment = RANDOM_PORT`, es decir, con un Tomcat de verdad en un puerto libre.

> [!exam]
> Puedes cambiar a Jetty o Undertow excluyendo `spring-boot-starter-tomcat` y añadiendo el otro. Todo lo autoconfigurado se puede sustituir declarando tu propio bean.
@describe: El Tomcat embebido y el DispatcherServlet, resaltados: las dos piezas que Spring Boot arranca y registra.

## @step:recap — Resumen
- **Front Controller**: `DispatcherServlet` → `HandlerMapping` → `HandlerAdapter` → controlador → `ViewResolver` o `HttpMessageConverter`.
- **`@Controller`** devuelve nombres de vista; **`@ResponseBody`**/**`@RestController`**, el cuerpo.
- **`@RequestMapping`** (y atajos) para enrutar; **`@RequestParam`**, **`@PathVariable`**, **`@RequestHeader`** para enlazar.
- **Errores de enlace** → 400; `ResponseStatusException` para el resto.
- **Spring Boot**: Tomcat embebido, `DispatcherServlet` en `/`, Jackson, plantillas.

> [!key-idea]
> Tú escribes métodos con datos de entrada y de salida; Spring MVC se encarga de HTTP.
@describe: Vista final: el navegador, el Tomcat embebido, el DispatcherServlet, el controlador y el servicio en fila; debajo, HandlerMapping, ViewResolver y la plantilla.
