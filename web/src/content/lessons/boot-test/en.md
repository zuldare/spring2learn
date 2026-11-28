---
title: Testing with Spring Boot
summary: To test one rule of the membership controller, the whole application was started, real bank gateway included. Pick the right test, @SpringBootTest or slices like @WebMvcTest, replace beans with @MockitoBean and test with MockMvc or a real server.
minutes: 15
level: intermediate
recap:
  intent: "Spring Boot adds two tools on top of the TestContext: `@SpringBootTest` loads the whole application (finding your `@SpringBootApplication`), and *test slices* (`@WebMvcTest`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`…) load just one layer. `@MockitoBean` replaces a context bean with a Mockito mock."
  pieces:
    - "`@SpringBootTest(webEnvironment = MOCK | RANDOM_PORT | DEFINED_PORT | NONE)`"
    - "`@AutoConfigureMockMvc` + `MockMvc`; `TestRestTemplate`/`RestTestClient` + `@LocalServerPort` for a real server"
    - "Slices: `@WebMvcTest(Controller.class)`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`"
    - "`@MockitoBean` and `@MockitoSpyBean` (Spring Framework 6.2+); formerly `@MockBean`/`@SpyBean`"
    - "`@TestConfiguration`: extra beans for tests, not picked up by scanning"
    - "`spring-boot-starter-test`: JUnit 5, AssertJ, Hamcrest, Mockito, JSONassert, JsonPath, Spring Test"
  remember:
    - "`@SpringBootTest` searches upwards for the `@SpringBootConfiguration` class and starts the full context with auto-configuration"
    - "The default `webEnvironment` is `MOCK`: a web context but **no server**; you test with `MockMvc`"
    - "`RANDOM_PORT` starts a real server on a free port; you read it with `@LocalServerPort`"
    - "`@WebMvcTest` loads controllers, `@ControllerAdvice`, converters, filters and `MockMvc`, but **not** `@Service` or `@Repository`"
    - "`@MockitoBean` adds or replaces a bean with a mock; it's reset after each test"
    - "Slices and `@SpringBootTest` are cached too; each different `@MockitoBean` changes the cache key"
  traps:
    - "In a `@WebMvcTest`, if the controller needs a service and you don't mock it, the context **doesn't start** (`NoSuchBeanDefinitionException`)"
    - "`@MockBean` is deprecated since Boot 3.4 and removed in Boot 4: the equivalent is `@MockitoBean` (package `org.springframework.test.context.bean.override.mockito`)"
    - "With `MockMvc` there's no server or network: testing ports, TLS or container filters needs `RANDOM_PORT`"
    - "A `@SpringBootTest` with `RANDOM_PORT` and `@Transactional` does **not** roll back what the server does (it runs on another thread)"
    - "A nested `@TestConfiguration` is detected on its own; a top-level one must be imported with `@Import`"
  related:
    - spring-test
    - spring-mvc
    - spring-data-jpa
quiz:
  - q: What does @WebMvcTest(MembershipController.class) load?
    options:
      - The whole application, services and repositories included
      - That controller and the Spring MVC infrastructure (advice, converters, filters, MockMvc), but no services or repositories
      - Only the repositories
      - A real Tomcat
    answer: 1
    explain: It's a web-layer test slice. The controller's dependencies (services) must be provided as @MockitoBean or imported; if they're missing, the context doesn't start.
  - q: What is @SpringBootTest's default webEnvironment?
    options:
      - RANDOM_PORT
      - DEFINED_PORT
      - MOCK, a web context without a real server
      - NONE
    answer: 2
    explain: With MOCK (the default) a WebApplicationContext with a mock servlet environment is created. To test over real HTTP you need RANDOM_PORT or DEFINED_PORT.
  - q: What does @MockitoBean PaymentGateway payments do in a @SpringBootTest class?
    options:
      - Creates a mock that only exists in the test class
      - Disables the PaymentGateway
      - Creates a spy of the real bean
      - Registers a Mockito mock as a context bean, replacing the existing PaymentGateway, so the beans using it get the mock
    answer: 3
    explain: Unlike Mockito.mock(), @MockitoBean acts on the Spring context. For a spy wrapping the real bean there's @MockitoSpyBean.
  - q: In Spring Boot 4, which annotation replaces @MockBean?
    options:
      - "@Mock"
      - "@MockitoBean"
      - "@InjectMocks"
      - "@TestBean"
    answer: 1
    explain: "@MockBean and @SpyBean were deprecated in Spring Boot 3.4 and removed in Boot 4. Their replacements, @MockitoBean and @MockitoSpyBean, live in Spring Framework (spring-test). @TestBean exists too, but it replaces the bean with one returned by a factory method, not with a mock. In exams based on Boot 2–3 you'll still see @MockBean."
  - q: You want to test the API with real HTTP requests against the embedded server. What do you set up?
    options:
      - "@SpringBootTest(webEnvironment = RANDOM_PORT) with TestRestTemplate (or RestTestClient) and @LocalServerPort"
      - "@WebMvcTest"
      - "@DataJpaTest"
      - "@SpringBootTest with MockMvc"
    answer: 0
    explain: RANDOM_PORT starts the server on a free port. TestRestTemplate already points at localhost:{port}, so you use relative paths.
  - q: What is @TestConfiguration for?
    options:
      - Replacing application.properties in tests
      - Declaring extra beans (or ones replacing others) only for tests, without the application's component scan picking it up
      - Marking a class as an integration test
      - Disabling auto-configuration
    answer: 1
    explain: A @TestConfiguration nested in the test applies on its own; a top-level one is brought in with @Import. To replace a bean of the same type, @Primary or a @Bean with the same name (if overriding is allowed).
---
## @step:problem — The whole application to test one thing
`EverythingTest` wants to check a membership renewal. To do it, it starts **the whole application** with `@SpringBootTest`… including `BankPaymentGateway`, which tries to talk to the bank and fails.

Two problems:

- The test depends on an **external system**: it fails without a network, or worse, really charges.
- To check one controller rule it starts everything, including what it doesn't need.

> [!problem]
> A good test controls its external dependencies and loads only what it tests.
@describe: JUnit calls renew("Ana") on MembershipService, which calls charge() on the real bank gateway, highlighted in red, and fails.

## @step:spring-boot-test — @SpringBootTest + MockMvc
`@SpringBootTest` is Spring Boot's "full" integration test:

- It searches upwards, from the test's package, for the class with `@SpringBootConfiguration` (your `@SpringBootApplication`).
- It starts the context **with auto-configuration**, as in production.
- `webEnvironment = MOCK` (the default): a web context, but **no real server**.

With **`@AutoConfigureMockMvc`** you get a `MockMvc` to fire requests at the `DispatcherServlet` without a network: `mvc.perform(post(...)).andExpect(status().isOk())`.
@describe: Inside the test context, JUnit fires perform(post) with MockMvc; the context and MockMvc are highlighted.

## @step:mockito-bean — @MockitoBean: replacing a bean
To avoid calling the bank, **`@MockitoBean PaymentGateway payments`**:

- Creates a Mockito mock and **registers it as a bean**, replacing `BankPaymentGateway`.
- The real `MembershipService` receives the mock.
- `given(payments.charge(eq("Ana"), any())).willReturn(true)` prepares the answer.
- The mock is **reset** after each test.

> [!exam]
> `@MockBean` (Spring Boot) is **deprecated since Boot 3.4 and removed in Boot 4**. Its replacement is `@MockitoBean`, which lives in Spring Framework (`org.springframework.test.context.bean.override.mockito`). To spy on a real bean, `@MockitoSpyBean`. If your exam is the older version, you'll see `@MockBean`: the idea is the same.
@describe: The request goes through the real MockMvc, controller and service up to the gateway, which is now a @MockitoBean, highlighted, answering true.

## @step:web-slice — @WebMvcTest: only the web layer
Often you only want to test the **controller**: routes, parameters, JSON, status codes. **`@WebMvcTest(MembershipController.class)`** loads only the web layer:

- That controller, the `@ControllerAdvice`s, the converters (Jackson), the filters and a `MockMvc`.
- It does **not** load `@Service`, `@Repository` or regular `@Component` classes.

It's much faster than `@SpringBootTest`. There's a *slice* for each layer: `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`…
@describe: Only MockMvc and MembershipController, highlighted, are in the test context; JUnit fires GET /api/memberships/Ana.

## @step:mock-service — In a slice, dependencies are mocks
`MembershipController` needs a `MembershipService`, but the web slice doesn't load it. If you do nothing, the context **doesn't start**: `NoSuchBeanDefinitionException`.

That's why the test declares **`@MockitoBean MembershipService memberships`** and tells it what to return in each case: a membership, an `Optional.empty()` for the 404 or an exception for the 402. With `verify(memberships).renew("Leo")` it checks the controller called the service.

> [!exam]
> "My `@WebMvcTest` doesn't start" almost always means a `@MockitoBean` is missing for one of the controller's dependencies.
@describe: The controller calls the service's @MockitoBean, highlighted, which answers what was prepared with given(...).willReturn(...).

## @step:real-server — A real server: RANDOM_PORT
To test with **real HTTP** (container filters, full serialization, the port…):

- `@SpringBootTest(webEnvironment = RANDOM_PORT)` starts the **embedded Tomcat** on a free port (`DEFINED_PORT` uses `server.port`).
- `@LocalServerPort int port` gives you the chosen port.
- **`TestRestTemplate`** (with `@AutoConfigureTestRestTemplate` in Boot 4) already points at `http://localhost:{port}`, so you use relative paths. In Boot 4 you also have `RestTestClient`.

> [!warning]
> With a real server, the request is handled on **another thread**. A `@Transactional` on the test doesn't wrap what the server does, so there's no automatic rollback.
@describe: JUnit uses TestRestTemplate, highlighted, which sends the request over HTTP to the embedded server's port and reaches the controller.

## @step:test-configuration — @TestConfiguration: beans for tests only
In `RealServerTest` the bank isn't a mock but a hand-written **fake**: it approves charges under €100. It's declared in a **`@TestConfiguration`** class:

- It adds beans to the test context (here with `@Primary`, to win over `BankPaymentGateway`).
- The application's component scan does **not** pick it up, so it doesn't pollute other tests or the app.
- Nested and `static`, it applies on its own; if it's top-level, bring it in with `@Import`.
@describe: The service calls the @TestConfiguration's fake bank, highlighted, which wins over the real gateway thanks to @Primary.

## @step:slices — Other slices: @JsonTest and friends
Each layer has its *slice*, loading only its own pieces:

| Slice | Loads |
|---|---|
| `@WebMvcTest` | controllers, advice, converters, `MockMvc` |
| `@DataJpaTest` | entities, repositories, embedded DB, rollback |
| `@JdbcTest` | `DataSource`, `JdbcTemplate`, scripts, rollback |
| `@JsonTest` | Jackson as configured by Boot, `JacksonTester` |
| `@RestClientTest` | REST clients and `MockRestServiceServer` |

`MembershipJsonTest` uses `@JsonTest` and a **`JacksonTester`** to check the date comes out as `"2026-12-28"` and the JSON turns back into the same object.

> [!spring]
> `spring-boot-starter-test` brings JUnit 5, AssertJ, Hamcrest, Mockito, JSONassert, JsonPath and Spring Test: everything these examples use.
@describe: JUnit uses JacksonTester, highlighted, to write and read JSON in a context holding only what Jackson needs.

## @step:recap — Recap
- **`@SpringBootTest`**: full application; `MOCK` (default, with `MockMvc`) or `RANDOM_PORT` (real server, `TestRestTemplate`, `@LocalServerPort`).
- **Slices** (`@WebMvcTest`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`): one layer, faster.
- **`@MockitoBean`** replaces beans with mocks (formerly `@MockBean`); **`@MockitoSpyBean`** spies on them.
- **`@TestConfiguration`**: test-only beans.
- If a slice doesn't start, a mock for some dependency is missing.

> [!key-idea]
> Pick the smallest test that checks what you want: unit, slice or `@SpringBootTest`, in that order.
@describe: Final view: the real MockMvc, controller and service, and the gateway replaced by a mock inside the test context.
