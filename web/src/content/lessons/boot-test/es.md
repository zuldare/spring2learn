---
title: Tests con Spring Boot
summary: Para probar una regla del controlador de membresías se arrancaba la aplicación entera, con la pasarela del banco real incluida. Elige el test adecuado, con @SpringBootTest o con los slices como @WebMvcTest, sustituye beans con @MockitoBean y prueba con MockMvc o con un servidor real.
minutes: 15
level: intermediate
recap:
  intent: "Spring Boot añade sobre el TestContext dos herramientas: `@SpringBootTest` carga la aplicación completa (buscando tu `@SpringBootApplication`), y los *test slices* (`@WebMvcTest`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`…) cargan solo una capa. `@MockitoBean` sustituye un bean del contexto por un mock de Mockito."
  pieces:
    - "`@SpringBootTest(webEnvironment = MOCK | RANDOM_PORT | DEFINED_PORT | NONE)`"
    - "`@AutoConfigureMockMvc` + `MockMvc`; `TestRestTemplate`/`RestTestClient` + `@LocalServerPort` para un servidor real"
    - "Slices: `@WebMvcTest(Controlador.class)`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`"
    - "`@MockitoBean` y `@MockitoSpyBean` (Spring Framework 6.2+); antes `@MockBean`/`@SpyBean`"
    - "`@TestConfiguration`: beans extra para tests, que el escaneo no recoge"
    - "`spring-boot-starter-test`: JUnit 5, AssertJ, Hamcrest, Mockito, JSONassert, JsonPath, Spring Test"
  remember:
    - "`@SpringBootTest` busca hacia arriba la clase con `@SpringBootConfiguration` y arranca el contexto completo con autoconfiguración"
    - "El `webEnvironment` por defecto es `MOCK`: contexto web pero **sin servidor**; se prueba con `MockMvc`"
    - "`RANDOM_PORT` arranca un servidor real en un puerto libre; lo lees con `@LocalServerPort`"
    - "`@WebMvcTest` carga controladores, `@ControllerAdvice`, conversores, filtros y `MockMvc`, pero **no** `@Service` ni `@Repository`"
    - "`@MockitoBean` añade o reemplaza un bean por un mock; se reinicia después de cada test"
    - "Los slices y `@SpringBootTest` también se cachean; cada `@MockitoBean` distinto cambia la clave de la caché"
  traps:
    - "En un `@WebMvcTest`, si el controlador necesita un servicio y no lo mockeas, el contexto **no arranca** (`NoSuchBeanDefinitionException`)"
    - "`@MockBean` está obsoleto desde Boot 3.4 y eliminado en Boot 4: el equivalente es `@MockitoBean` (paquete `org.springframework.test.context.bean.override.mockito`)"
    - "Con `MockMvc` no hay servidor ni red: las pruebas de puertos, TLS o filtros del contenedor necesitan `RANDOM_PORT`"
    - "Un test `@SpringBootTest` con `RANDOM_PORT` y `@Transactional` **no** deshace lo que hace el servidor (corre en otro hilo)"
    - "Una clase `@TestConfiguration` anidada se detecta sola; una de nivel superior hay que importarla con `@Import`"
  related:
    - spring-test
    - spring-mvc
    - spring-data-jpa
quiz:
  - q: ¿Qué carga @WebMvcTest(MembershipController.class)?
    options:
      - Toda la aplicación, servicios y repositorios incluidos
      - Ese controlador y la infraestructura de Spring MVC (advice, conversores, filtros, MockMvc), pero no servicios ni repositorios
      - Solo los repositorios
      - Un Tomcat real
    answer: 1
    explain: Es un test slice de la capa web. Las dependencias del controlador (servicios) hay que darlas como @MockitoBean o importarlas; si faltan, el contexto no arranca.
  - q: ¿Cuál es el webEnvironment por defecto de @SpringBootTest?
    options:
      - RANDOM_PORT
      - DEFINED_PORT
      - MOCK, un contexto web sin servidor real
      - NONE
    answer: 2
    explain: Con MOCK (el valor por defecto) se crea un WebApplicationContext con un entorno de servlet simulado. Para probar con HTTP real hace falta RANDOM_PORT o DEFINED_PORT.
  - q: ¿Qué hace @MockitoBean PaymentGateway payments en una clase @SpringBootTest?
    options:
      - Crea un mock que solo existe en la clase de test
      - Desactiva el PaymentGateway
      - Crea un espía del bean real
      - Registra un mock de Mockito como bean del contexto, sustituyendo al PaymentGateway existente, de forma que los beans que lo usan reciben el mock
    answer: 3
    explain: A diferencia de Mockito.mock(), @MockitoBean actúa sobre el contexto de Spring. Para un espía que envuelve el bean real está @MockitoSpyBean.
  - q: En Spring Boot 4, ¿qué anotación sustituye a @MockBean?
    options:
      - "@Mock"
      - "@MockitoBean"
      - "@InjectMocks"
      - "@TestBean"
    answer: 1
    explain: "@MockBean y @SpyBean se declararon obsoletos en Spring Boot 3.4 y se eliminaron en Boot 4. Sus sustitutos, @MockitoBean y @MockitoSpyBean, viven en Spring Framework (spring-test). @TestBean existe también, pero sustituye el bean por el que devuelve un método de fábrica, no por un mock. En exámenes basados en Boot 2–3 verás todavía @MockBean."
  - q: Quieres probar la API con peticiones HTTP reales sobre el servidor embebido. ¿Qué configuras?
    options:
      - "@SpringBootTest(webEnvironment = RANDOM_PORT) con TestRestTemplate (o RestTestClient) y @LocalServerPort"
      - "@WebMvcTest"
      - "@DataJpaTest"
      - "@SpringBootTest con MockMvc"
    answer: 0
    explain: RANDOM_PORT arranca el servidor en un puerto libre. TestRestTemplate ya apunta a localhost:{puerto}, así que usas rutas relativas.
  - q: ¿Para qué sirve @TestConfiguration?
    options:
      - Para sustituir application.properties en los tests
      - Para declarar beans adicionales (o que sustituyen a otros) solo para tests, sin que el escaneo de componentes la recoja en la aplicación
      - Para marcar una clase como test de integración
      - Para desactivar la autoconfiguración
    answer: 1
    explain: Una @TestConfiguration anidada en el test se aplica sola; una de nivel superior se trae con @Import. Para sustituir un bean del mismo tipo, @Primary o un @Bean con el mismo nombre (si se permite la sobrescritura).
---
## @step:problem — Toda la aplicación para probar una cosa
`EverythingTest` quiere comprobar la renovación de una membresía. Para ello arranca **la aplicación entera** con `@SpringBootTest`… incluida `BankPaymentGateway`, que intenta hablar con el banco y falla.

Dos problemas:

- El test depende de un **sistema externo**: falla sin red, o peor, cobra de verdad.
- Para comprobar una regla del controlador arranca todo, también lo que no necesita.

> [!problem]
> Un buen test controla sus dependencias externas y carga solo lo que prueba.
@describe: JUnit llama a renew("Ana") en MembershipService, que llama a charge() en la pasarela real del banco, resaltada en rojo, y falla.

## @step:spring-boot-test — @SpringBootTest + MockMvc
`@SpringBootTest` es el test de integración «completo» de Spring Boot:

- Busca hacia arriba, desde el paquete del test, la clase con `@SpringBootConfiguration` (tu `@SpringBootApplication`).
- Arranca el contexto **con autoconfiguración**, como en producción.
- `webEnvironment = MOCK` (el valor por defecto): contexto web, pero **sin servidor real**.

Con **`@AutoConfigureMockMvc`** tienes un `MockMvc` para lanzar peticiones contra el `DispatcherServlet` sin red: `mvc.perform(post(...)).andExpect(status().isOk())`.
@describe: Dentro del contexto de test, JUnit lanza perform(post) con MockMvc; el contexto y MockMvc están resaltados.

## @step:mockito-bean — @MockitoBean: sustituir un bean
Para no llamar al banco, **`@MockitoBean PaymentGateway payments`**:

- Crea un mock de Mockito y lo **registra como bean**, sustituyendo a `BankPaymentGateway`.
- `MembershipService`, real, recibe el mock.
- `given(payments.charge(eq("Ana"), any())).willReturn(true)` prepara la respuesta.
- El mock se **reinicia** después de cada test.

> [!exam]
> `@MockBean` (Spring Boot) está **obsoleto desde Boot 3.4 y eliminado en Boot 4**. Su sustituto es `@MockitoBean`, que vive en Spring Framework (`org.springframework.test.context.bean.override.mockito`). Para espiar un bean real, `@MockitoSpyBean`. Si tu examen es de la versión anterior, verás `@MockBean`: la idea es la misma.
@describe: La petición recorre MockMvc, el controlador y el servicio reales hasta el gateway, que ahora es un @MockitoBean, resaltado, que responde true.

## @step:web-slice — @WebMvcTest: solo la capa web
Muchas veces solo quieres probar el **controlador**: rutas, parámetros, JSON, códigos de estado. **`@WebMvcTest(MembershipController.class)`** carga solo la capa web:

- Ese controlador, los `@ControllerAdvice`, los conversores (Jackson), los filtros y un `MockMvc`.
- **No** carga `@Service`, `@Repository` ni `@Component` normales.

Es mucho más rápido que `@SpringBootTest`. Hay un *slice* para cada capa: `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`…
@describe: Solo están MockMvc y MembershipController, resaltados, en el contexto de test; JUnit lanza GET /api/memberships/Ana.

## @step:mock-service — En un slice, las dependencias son mocks
`MembershipController` necesita un `MembershipService`, pero el slice web no lo carga. Si no haces nada, el contexto **no arranca**: `NoSuchBeanDefinitionException`.

Por eso el test declara **`@MockitoBean MembershipService memberships`** y le dice qué devolver en cada caso: una membresía, un `Optional.empty()` para el 404 o una excepción para el 402. Con `verify(memberships).renew("Leo")` comprueba que el controlador llamó al servicio.

> [!exam]
> «Mi `@WebMvcTest` no arranca» casi siempre significa que falta un `@MockitoBean` para una dependencia del controlador.
@describe: El controlador llama al @MockitoBean del servicio, resaltado, que responde lo preparado con given(...).willReturn(...).

## @step:real-server — Un servidor de verdad: RANDOM_PORT
Para probar con **HTTP real** (filtros del contenedor, serialización completa, el puerto…):

- `@SpringBootTest(webEnvironment = RANDOM_PORT)` arranca el **Tomcat embebido** en un puerto libre (`DEFINED_PORT` usa `server.port`).
- `@LocalServerPort int port` te da el puerto elegido.
- **`TestRestTemplate`** (con `@AutoConfigureTestRestTemplate` en Boot 4) ya apunta a `http://localhost:{port}`, así que usas rutas relativas. En Boot 4 también tienes `RestTestClient`.

> [!warning]
> Con un servidor real, la petición se atiende en **otro hilo**. Un `@Transactional` en el test no envuelve lo que hace el servidor, así que no habrá rollback automático.
@describe: JUnit usa TestRestTemplate, resaltado, que envía la petición por HTTP al puerto del servidor embebido y llega al controlador.

## @step:test-configuration — @TestConfiguration: beans solo para tests
En `RealServerTest` el banco no es un mock sino un **fake** escrito a mano: aprueba cobros de menos de 100 €. Se declara en una clase **`@TestConfiguration`**:

- Añade beans al contexto del test (aquí con `@Primary`, para ganar a `BankPaymentGateway`).
- El escaneo de componentes de la aplicación **no** la recoge, así que no contamina otros tests ni la app.
- Anidada y `static`, se aplica sola; si es de nivel superior, la traes con `@Import`.
@describe: El servicio llama al banco falso de la @TestConfiguration, resaltado, que gana a la pasarela real gracias a @Primary.

## @step:slices — Otros slices: @JsonTest y compañía
Cada capa tiene su *slice*, que carga solo lo suyo:

| Slice | Carga |
|---|---|
| `@WebMvcTest` | controladores, advice, conversores, `MockMvc` |
| `@DataJpaTest` | entidades, repositorios, BD embebida, rollback |
| `@JdbcTest` | `DataSource`, `JdbcTemplate`, scripts, rollback |
| `@JsonTest` | Jackson configurado por Boot, `JacksonTester` |
| `@RestClientTest` | clientes REST y `MockRestServiceServer` |

`MembershipJsonTest` usa `@JsonTest` y un **`JacksonTester`** para comprobar que la fecha sale como `"2026-12-28"` y que el JSON vuelve a convertirse en el mismo objeto.

> [!spring]
> `spring-boot-starter-test` trae JUnit 5, AssertJ, Hamcrest, Mockito, JSONassert, JsonPath y Spring Test: todo lo que usan estos ejemplos.
@describe: JUnit usa JacksonTester, resaltado, para escribir y leer JSON en un contexto que solo contiene lo necesario para Jackson.

## @step:recap — Resumen
- **`@SpringBootTest`**: aplicación completa; `MOCK` (por defecto, con `MockMvc`) o `RANDOM_PORT` (servidor real, `TestRestTemplate`, `@LocalServerPort`).
- **Slices** (`@WebMvcTest`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`): una capa, más rápidos.
- **`@MockitoBean`** sustituye beans por mocks (antes `@MockBean`); **`@MockitoSpyBean`** los espía.
- **`@TestConfiguration`**: beans propios de los tests.
- Si un slice no arranca, falta un mock de alguna dependencia.

> [!key-idea]
> Elige el test más pequeño que pruebe lo que quieres: unitario, slice o `@SpringBootTest`, en ese orden.
@describe: Vista final: MockMvc, el controlador y el servicio reales y el gateway sustituido por un mock dentro del contexto de test.
