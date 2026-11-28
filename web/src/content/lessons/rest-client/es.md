---
title: Consumir APIs REST
summary: El box necesita el WOD del día de un servicio externo y la versión inicial abría conexiones HTTP a mano. Aprende RestTemplate, que es lo que pregunta el examen, y RestClient, su sucesor fluido, cómo tratan los errores HTTP y cómo se prueban sin red con MockRestServiceServer.
minutes: 13
level: intermediate
recap:
  intent: "`RestTemplate` y `RestClient` son los clientes HTTP síncronos de Spring: construyen la petición, convierten objetos a JSON y viceversa con los mismos `HttpMessageConverter` de Spring MVC y traducen los estados 4xx/5xx en excepciones. `RestTemplate` usa métodos con nombre por operación; `RestClient` (Spring 6.1+) una API fluida."
  pieces:
    - "`RestTemplate`: `getForObject`, `getForEntity`, `postForObject`, `postForEntity`, `postForLocation`, `put`, `delete`, `exchange`, `execute`"
    - "`RestClient`: `get()/post()/put()/delete()` → `.uri(...)` → `.retrieve()` → `.body(T)` / `.toEntity(T)` / `.toBodilessEntity()`"
    - "`ParameterizedTypeReference<List<Wod>>`: tipos genéricos en la respuesta"
    - "`HttpClientErrorException` (4xx), `HttpServerErrorException` (5xx), ambas `RestClientResponseException`"
    - "`RestTemplateBuilder` y `RestClient.Builder`: los construye Spring Boot ya configurados"
    - "`@RestClientTest` + `MockRestServiceServer`: probar el cliente sin red"
  remember:
    - "`getForObject` devuelve solo el cuerpo; `getForEntity`, un `ResponseEntity` con estado y cabeceras"
    - "`postForLocation` devuelve la cabecera `Location` (una `URI`)"
    - "`exchange` es el método general: verbo, `HttpEntity` (cuerpo y cabeceras) y tipo de respuesta"
    - "Las variables de plantilla (`/wods/{name}`) se rellenan con los argumentos extra o un `Map`"
    - "`RestTemplate` está en **modo mantenimiento**: no se elimina, pero lo nuevo es `RestClient` (síncrono) o `WebClient` (reactivo)"
    - "Inyecta el **builder** de Spring Boot, no hagas `new RestTemplate()`: así heredas conversores, *timeouts* y personalizaciones"
  traps:
    - "Con `RestTemplate`, un 404 lanza `HttpClientErrorException.NotFound`; no devuelve `null`"
    - "Para `List<Wod>` hace falta `ParameterizedTypeReference` (o un array `Wod[]`); `List.class` pierde el tipo genérico"
    - "`put` y `delete` de `RestTemplate` devuelven `void`; para leer la respuesta usa `exchange`"
    - "Con `rootUri`/`baseUrl`, las expectativas de `MockRestServiceServer` usan la ruta relativa"
  related:
    - rest-controllers
    - boot-test
    - auto-configuration
quiz:
  - q: ¿Qué método de RestTemplate te da el código de estado y las cabeceras además del cuerpo?
    options:
      - getForObject
      - getForEntity
      - headForHeaders
      - postForLocation
    answer: 1
    explain: Los métodos …ForEntity devuelven un ResponseEntity<T> con estado, cabeceras y cuerpo. Los …ForObject devuelven solo el cuerpo convertido.
  - q: "rest.getForObject(\"/wods/{name}\", Wod.class, \"Nope\") recibe un 404. ¿Qué pasa?"
    options:
      - Devuelve null
      - Devuelve un Wod vacío
      - Lanza HttpClientErrorException (en concreto HttpClientErrorException.NotFound)
      - Lanza HttpServerErrorException
    answer: 2
    explain: El DefaultResponseErrorHandler de RestTemplate convierte los 4xx en HttpClientErrorException y los 5xx en HttpServerErrorException. Se puede cambiar con un ResponseErrorHandler propio.
  - q: Quieres recibir una List<Wod>. ¿Qué usas con RestTemplate?
    options:
      - getForObject(url, List.class)
      - exchange(url, HttpMethod.GET, null, new ParameterizedTypeReference<List<Wod>>() {})
      - getForObject(url, List<Wod>.class)
      - No se puede
    answer: 1
    explain: Por el borrado de tipos, List.class no sabe que los elementos son Wod y Jackson crearía mapas. ParameterizedTypeReference conserva el tipo genérico completo. También vale pedir un Wod[].
  - q: ¿Qué devuelve postForLocation?
    options:
      - El cuerpo de la respuesta
      - El código de estado
      - Nada (void)
      - La URI de la cabecera Location
    answer: 3
    explain: Es el método pensado para un POST que crea un recurso y responde 201 con Location. Para el cuerpo, postForObject; para todo, postForEntity.
  - q: ¿Qué afirmación sobre RestClient es correcta?
    options:
      - Es reactivo y devuelve Mono/Flux
      - Es un cliente síncrono con API fluida (Spring 6.1+), que usa la misma infraestructura que RestTemplate
      - Sustituye a MockMvc en los tests
      - Solo funciona con XML
    answer: 1
    explain: RestClient es el sucesor síncrono de RestTemplate. WebClient es el reactivo. Los dos comparten conversores y el estilo fluido.
  - q: ¿Qué hace @RestClientTest(WodClient.class)?
    options:
      - Arranca solo lo necesario para el cliente (Jackson, builders) y configura un MockRestServiceServer que responde en lugar del servicio real
      - Arranca toda la aplicación con un servidor real
      - Genera el cliente a partir de una interfaz
      - Envía peticiones al servicio real en modo de prueba
    answer: 0
    explain: Es un test slice para clientes REST. MockRestServiceServer intercepta las peticiones, comprueba que son las esperadas y devuelve las respuestas preparadas, sin red.
---
## @step:problem — HTTP a mano
El box publica en su pantalla el WOD del día, que viene de un servicio externo, la *whiteboard*. La primera versión usa `HttpURLConnection`:

- abre la conexión y fija el método y las cabeceras a mano,
- comprueba el código de estado a mano,
- lee el *stream*… y se queda con un `String` de JSON que todavía hay que convertir.

> [!problem]
> El mismo código de fontanería en cada llamada, sin conversión a objetos y con los errores HTTP tratados de cualquier manera.
@describe: WodController llama a todayAsJson() en UrlConnectionWodClient, resaltado en rojo, que abre la conexión con la Whiteboard API, fuera del contexto.

## @step:rest-template — RestTemplate: leer
`RestTemplate` es el cliente HTTP clásico de Spring (y el que aparece en el examen). Aplica el patrón *template*: la conexión, los conversores y los errores son suyos; tú pides el recurso.

- **`getForObject("/wods/today", Wod.class)`**: hace un GET y convierte el JSON en un `Wod` con el `HttpMessageConverter` de Jackson.
- **`getForEntity(...)`**: lo mismo pero con un `ResponseEntity<Wod>` (estado, cabeceras y cuerpo).
- Variables de plantilla: `getForObject("/wods/{name}", Wod.class, name)`.

El cliente se construye con el **`RestTemplateBuilder`** que da Spring Boot, ya configurado con los conversores; `rootUri(...)` fija la URL base.
@describe: LegacyWodClient, con RestTemplate, envía GET /wods/today a la Whiteboard API y el conversor, resaltado, transforma el JSON en un Wod.

## @step:write — RestTemplate: escribir y exchange
Para el resto de verbos:

- **`postForObject`** (cuerpo de la respuesta), **`postForEntity`** (todo) y **`postForLocation`** (solo la cabecera `Location`).
- **`put(url, cuerpo, vars)`** y **`delete(url, vars)`**, que devuelven `void`.
- **`exchange(url, método, HttpEntity, tipo)`**: el método general, con cabeceras propias y cualquier verbo.

Para tipos genéricos como `List<Wod>` hace falta **`ParameterizedTypeReference`**: `List.class` pierde el tipo de los elementos por el borrado de tipos de Java.
@describe: LegacyWodClient, resaltado, envía POST, PUT y DELETE a la Whiteboard API.

## @step:errors — Errores HTTP como excepciones
Por defecto, el `ResponseErrorHandler` de `RestTemplate` convierte los estados de error en excepciones:

- **4xx** → `HttpClientErrorException` (con subclases: `NotFound`, `BadRequest`, `Unauthorized`…).
- **5xx** → `HttpServerErrorException`.
- Las dos heredan de `RestClientResponseException`, que da acceso al estado y al cuerpo.

El test responde 404 y 500 con `MockRestServiceServer` y comprueba las dos excepciones.

> [!exam]
> Un 404 **no** devuelve `null`: lanza una excepción. Si quieres otro comportamiento, registra tu propio `ResponseErrorHandler` en el builder.
@describe: Los manejadores de estado, resaltados, reciben un 404 y lo convierten en una excepción.

## @step:rest-client — RestClient: la API fluida
Desde Spring 6.1, **`RestClient`** es el sucesor síncrono de `RestTemplate`, con una API fluida:

`rest.get().uri("/wods/today").accept(JSON).retrieve().body(Wod.class)`

- `retrieve()` envía la petición; después eliges qué quieres: `body(T)`, `toEntity(T)` (con estado y cabeceras) o `toBodilessEntity()`.
- `post().contentType(JSON).body(wod)` convierte el objeto a JSON.
- Los mismos conversores, los mismos errores (`RestClientResponseException`) y `ParameterizedTypeReference` para los genéricos.

> [!spring]
> `RestTemplate` está en **modo mantenimiento**: sigue funcionando, pero lo nuevo es `RestClient` (síncrono) o `WebClient` (reactivo). Para el examen, domina los métodos de `RestTemplate`.
@describe: WodController llama a today() en WodClient, con RestClient y resaltado, que envía get().retrieve() a la Whiteboard API.

## @step:on-status — onStatus: tus propias excepciones
Con `RestClient` puedes decidir qué hacer con cada estado sin tocar el manejador global:

`.retrieve().onStatus(status -> status.isSameCodeAs(NOT_FOUND), (req, res) -> { throw new WodNotFoundException(name); })`

Así el resto de la aplicación ve una excepción del dominio (`WodNotFoundException`) en lugar de una excepción HTTP genérica.
@describe: WodClient envía onStatus(404) a los manejadores de estado, ambos resaltados, para lanzar una excepción propia.

## @step:builder — Los builders de Spring Boot
Fíjate en los constructores: los clientes **no hacen `new RestTemplate()` ni `RestClient.create()`**, sino que reciben un **builder** de Spring Boot:

- `RestClient.Builder` y `RestTemplateBuilder` vienen ya configurados con los `HttpMessageConverter` (Jackson…), y con lo que añadan los `RestClientCustomizer`/`RestTemplateCustomizer` de la aplicación (*timeouts*, cabeceras, métricas).
- El `RestClient.Builder` es un bean de ámbito **prototype**: cada cliente recibe una copia y puede cambiar su `baseUrl` sin afectar a los demás.

> [!warning]
> Un `new RestTemplate()` a mano no tiene las personalizaciones de Boot ni las métricas de Actuator, y **no** lo intercepta `@RestClientTest`.
@describe: El contexto, WodClient y los conversores, resaltados: el builder llega ya configurado desde Spring Boot.

## @step:testing — Probar sin red: MockRestServiceServer
**`@RestClientTest(WodClient.class)`** es un *test slice* que arranca solo el cliente, Jackson y los builders, y configura un **`MockRestServiceServer`** que intercepta las peticiones:

1. `server.expect(requestTo(...))` declara qué petición se espera (y con `andExpect(method(POST))`, `content().json(...)`…, cómo).
2. `.andRespond(withSuccess(json, APPLICATION_JSON))` prepara la respuesta (también `withCreatedEntity`, `withResourceNotFound`, `withServerError`…).
3. `server.verify()` comprueba que se hicieron todas las peticiones esperadas.

> [!exam]
> `MockRestServiceServer` prueba el **cliente** (tu código llama a otro servicio). `MockMvc` prueba el **servidor** (alguien llama a tus controladores). No los confundas.
@describe: En el contexto de test, MockRestServiceServer, resaltado, ocupa el lugar de la Whiteboard API y responde a la petición esperada de WodClient.

## @step:recap — Resumen
- **`RestTemplate`**: `getForObject`/`getForEntity`, `postForObject`/`postForEntity`/`postForLocation`, `put`, `delete`, `exchange`.
- **`RestClient`**: `get().uri().retrieve().body()`, `onStatus` para errores propios.
- **Errores**: 4xx → `HttpClientErrorException`, 5xx → `HttpServerErrorException`.
- **Genéricos**: `ParameterizedTypeReference`.
- **Builders** de Spring Boot, nunca `new`; **`@RestClientTest` + `MockRestServiceServer`** para probar.

> [!key-idea]
> Los clientes REST de Spring reutilizan las piezas de Spring MVC (conversores, `ResponseEntity`) pero desde el otro lado de la conexión.
@describe: Vista final: WodController y WodClient en el contexto, la Whiteboard API fuera, y debajo los conversores y los manejadores de estado.
