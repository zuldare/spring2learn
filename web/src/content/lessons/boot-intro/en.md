---
title: "Spring Boot: starters and startup"
summary: Starting the box app by hand meant creating the context, Tomcat and the DispatcherServlet in main. See what Spring Boot does for you, with @SpringBootApplication, SpringApplication.run, starters, runners, startup events and the executable jar.
minutes: 13
level: beginner
recap:
  intent: "Spring Boot is opinionated Spring: *starters* bring coherent dependencies, auto-configuration creates the usual beans based on what's on the classpath and `SpringApplication.run` starts the context and the embedded server from a `main`. The result is packaged as an executable jar."
  pieces:
    - "`@SpringBootApplication` = `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan`"
    - "`SpringApplication.run(App.class, args)` → `ConfigurableApplicationContext`"
    - "`SpringApplicationBuilder`, `setWebApplicationType(...)`, `spring.main.*`"
    - "Starters: `spring-boot-starter-webmvc`, `-data-jpa`, `-security`, `-actuator`, `-test`…"
    - "`spring-boot-starter-parent` (or the `spring-boot-dependencies` BOM) and `spring-boot-maven-plugin`"
    - "`CommandLineRunner`, `ApplicationRunner`, `ApplicationReadyEvent`"
  remember:
    - "`@SpringBootConfiguration` is a `@Configuration`; that's why the main class can declare `@Bean`s"
    - "`@ComponentScan` starts at the main class's package: put it in the root package"
    - "`SpringApplication` picks the context type from the classpath: servlet (Spring MVC), reactive (WebFlux) or none"
    - "A starter is a code-less dependency grouping others; the *parent*/BOM pins their versions, so you write no `<version>`"
    - "Runners run once the context is ready, before `ApplicationReadyEvent`; their order is set with `@Order`"
    - "`CommandLineRunner` gets `String... args`; `ApplicationRunner`, already-parsed `ApplicationArguments` (`--box=norte`)"
    - "`spring-boot-maven-plugin` repackages an **executable jar** (*fat jar*) with the dependencies in `BOOT-INF/lib`: `java -jar app.jar`"
  traps:
    - "If the main class is in a subpackage, components in sibling packages are **not** scanned"
    - "Spring Boot isn't a different framework: it's still Spring (same container, same annotations)"
    - "Adding `@EnableWebMvc` to your configuration **turns off** Boot's Spring MVC auto-configuration"
    - "To deploy as a WAR to an external server you need to extend `SpringBootServletInitializer`"
  related:
    - auto-configuration
    - boot-properties
    - component-scan
quiz:
  - q: Which three annotations does @SpringBootApplication combine?
    options:
      - "@Configuration, @EnableWebMvc and @ComponentScan"
      - "@SpringBootConfiguration, @EnableAutoConfiguration and @ComponentScan"
      - "@SpringBootConfiguration, @EnableTransactionManagement and @EnableAutoConfiguration"
      - "@Component, @Bean and @Import"
    answer: 1
    explain: "@SpringBootConfiguration (a specialization of @Configuration), @EnableAutoConfiguration (turns on auto-configuration) and @ComponentScan (from the class's package)."
  - q: What is a Spring Boot starter?
    options:
      - A dependency grouping a coherent set of dependencies for a feature (for instance web, JPA or security)
      - A class that starts the application
      - A mandatory Maven plugin
      - An operating system startup script
    answer: 0
    explain: Starters have almost no code; they're dependency descriptors. With spring-boot-starter-webmvc you get Spring MVC, Jackson and embedded Tomcat, and their versions are pinned by Spring Boot's parent or BOM.
  - q: When does a CommandLineRunner bean run?
    options:
      - Before the context is created
      - Only when run from the command line without arguments
      - After the context has been refreshed, during SpringApplication.run and before ApplicationReadyEvent
      - When the application shuts down
    answer: 2
    explain: SpringApplication.run creates and refreshes the context (starting the server), calls the CommandLineRunners and ApplicationRunners in @Order order and then publishes ApplicationReadyEvent.
  - q: The @SpringBootApplication class lives in com.box.app and a @Service lives in com.box.billing. What happens?
    options:
      - It's registered anyway; Spring Boot scans the whole classpath
      - It's not registered, because scanning starts at com.box.app and only goes down its subpackages
      - It's registered only if it has @Primary
      - The application doesn't compile
    answer: 1
    explain: "@ComponentScan with no attributes uses the annotated class's package. That's why the main class should sit in the root package (com.box), or use scanBasePackages."
  - q: What does spring-boot-maven-plugin produce when packaging?
    options:
      - A plain jar without dependencies
      - Always a WAR
      - A mandatory Docker image
      - An executable jar with the dependencies inside (BOOT-INF/lib), started with java -jar
    answer: 3
    explain: The repackage goal creates a fat jar with its own launcher (JarLauncher) that loads your classes and the nested dependencies and calls your main. It can also build OCI images with build-image, but that's optional.
  - q: With spring-boot-starter-webmvc on the classpath, how do you start the application without a web server (for instance, for a batch job)?
    options:
      - "SpringApplicationBuilder(...).web(WebApplicationType.NONE), or spring.main.web-application-type=none"
      - You can't; with the starter Tomcat always starts
      - By removing @SpringBootApplication
      - By always setting server.port=-1
    answer: 0
    explain: SpringApplication deduces the type from the classpath, but you can force it. With NONE a plain ApplicationContext is created, without an embedded server.
---
## @step:problem — Building everything in main
Before Spring Boot, starting the box's web app was plumbing work in `main`:

1. Create an `AnnotationConfigWebApplicationContext` and register the configuration, with `@EnableWebMvc`, Jackson, `DataSource`, transactions… all declared by hand.
2. Create a **Tomcat**, set the port and the connector.
3. Register the **`DispatcherServlet`** and map it to `/`.
4. Start and wait.

And on top of that, pick and align the versions of dozens of dependencies by hand.

> [!problem]
> Almost every Spring application needs the same pieces, configured almost the same way. Repeating it in every project is wasted time and a source of bugs.
@describe: The java -jar command calls ManualBootstrap, highlighted in red, which creates Tomcat and the DispatcherServlet by hand.

## @step:annotation — @SpringBootApplication
With Spring Boot, the main class carries an annotation that is the sum of three:

- **`@SpringBootConfiguration`**: it's a `@Configuration` (you can declare `@Bean`s in it) and marks the class `@SpringBootTest` will look for.
- **`@EnableAutoConfiguration`**: turns on **auto-configuration** (next lesson).
- **`@ComponentScan`**: scans **from this class's package** downwards.

The test checks it with `AnnotatedElementUtils`: the class has all three (and `@Configuration`, through `@SpringBootConfiguration`).

> [!exam]
> Put the main class in the **root package**. If it's in `com.box.app`, a `@Service` in `com.box.billing` isn't found.
@describe: SpringApplication receives the class annotated with @SpringBootApplication, highlighted, as the primary configuration source.

## @step:run — SpringApplication.run
`SpringApplication.run(BoxApplication.class, args)` does the whole startup:

1. Prepares the `Environment` (properties, profiles, arguments).
2. Picks the **context type** from the classpath: with Spring MVC, a servlet web one; with WebFlux, a reactive one; with nothing web, a plain one.
3. Creates and **refreshes** the context: scanning, auto-configuration and beans. If it's web, it starts the **embedded server**.
4. Runs the **runners** and publishes `ApplicationReadyEvent`.
5. **Returns** the `ConfigurableApplicationContext`.

The test starts the app with `server.port=0` (a free port) and checks the context is a `WebServerApplicationContext` with a real port.
@describe: The command calls run(args) on SpringApplication; auto-configuration kicks in and starts the embedded Tomcat. SpringApplication and Tomcat are highlighted.

## @step:starters — Starters and the parent
Where do Tomcat, Jackson or Hibernate come from? From the **starters**: **code-less** dependencies grouping everything a feature needs.

```xml
<parent>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-parent</artifactId>
  <version>4.0.9</version>
</parent>
<dependencies>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc</artifactId> <!-- no <version> -->
  </dependency>
</dependencies>
```

- `spring-boot-starter-webmvc` brings Spring MVC, Jackson and embedded Tomcat; `-data-jpa`, Hibernate and Spring Data; `-security`, `-actuator`, `-test`…
- The **parent** (or importing the `spring-boot-dependencies` BOM) pins compatible versions of everything: that's why you write no `<version>`. It also configures the compiler, resources and Boot's plugin.

> [!spring]
> In Spring Boot 4 the servlet web starter is called `spring-boot-starter-webmvc`; in earlier versions, `spring-boot-starter-web`. Same idea.
@describe: The pom's starters, outside the context and highlighted, put the jars on the classpath; auto-configuration sees them and acts.

## @step:runners — Code at startup: runners
To do something at startup (load data, check something, launch a process), declare a bean of type:

- **`CommandLineRunner`**: gets the arguments as they are, `String... args`.
- **`ApplicationRunner`**: gets already-parsed **`ApplicationArguments`**: `args.getOptionValues("box")` for `--box=norte`.

They run once the context **is ready** (every bean created, server started), inside `run()`, in **`@Order`** order. The test checks it: `seed: 2 args` and then `open: box=[norte]`.
@describe: SpringApplication calls run(args) on the runners, highlighted, once the context is ready.

## @step:events — Startup events
During startup, `SpringApplication` publishes events. The most useful ones:

- **`ApplicationStartedEvent`**: context refreshed, **before** the runners.
- **`ApplicationReadyEvent`**: **after** the runners. The application is ready for traffic.
- **`ApplicationFailedEvent`**: startup failed.

`StartupHooks` listens for `ApplicationReadyEvent` with `@EventListener` and records `ready`, which appears in the log **after** both runners.

> [!exam]
> Order to remember: context refreshed → `ApplicationStartedEvent` → runners → `ApplicationReadyEvent`.
@describe: SpringApplication publishes ApplicationReadyEvent, highlighted, after running the runners.

## @step:customize — Customizing startup
`SpringApplication` can be tuned before starting, with **`SpringApplicationBuilder`** or with `spring.main.*` properties:

- `.web(WebApplicationType.NONE)`: no server even with Spring MVC on the classpath (handy for batch jobs or tools).
- `.properties(...)`, `.profiles(...)`, banner (`spring.main.banner-mode=off`), lazy startup (`spring.main.lazy-initialization`)…

The second test starts the same application without a server: the context is **not** a `WebServerApplicationContext`.
@describe: The command asks SpringApplication, highlighted, for web(NONE): the application starts without Tomcat.

## @step:jar — The executable jar
`spring-boot-maven-plugin` (goal `repackage`) turns the plain jar into an **executable jar** (*fat jar*):

```text
box.jar
├── META-INF/MANIFEST.MF     Main-Class: org.springframework.boot.loader.launch.JarLauncher
├── BOOT-INF/classes/        your classes and resources
└── BOOT-INF/lib/            every dependency, as nested jars
```

`java -jar box.jar` starts Spring Boot's **`JarLauncher`**, which builds a classpath from the nested jars and calls your `main`. No application server needed: Tomcat is inside.

> [!exam]
> To deploy as a **WAR** to an external Tomcat, package as `war` and extend `SpringBootServletInitializer`. The plugin can also build container images with `spring-boot:build-image`.
@describe: java -jar box.jar, highlighted, starts the JarLauncher, which calls main, which calls SpringApplication.

## @step:recap — Recap
- **`@SpringBootApplication`** = `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan` (from the root package).
- **`SpringApplication.run`**: environment → context type → refresh (and server) → runners → `ApplicationReadyEvent`.
- **Starters** + **parent/BOM**: coherent dependencies, no versions.
- **`CommandLineRunner`/`ApplicationRunner`** with `@Order`; startup **events**.
- **Fat jar** with `spring-boot-maven-plugin`: `java -jar`.

> [!key-idea]
> Spring Boot doesn't replace Spring: it configures it for you with sensible defaults you can change.
@describe: Final view: the command, SpringApplication, the main class, auto-configuration and Tomcat in a row; the starters above and the runners and the ready event below.
