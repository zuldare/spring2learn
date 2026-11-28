---
title: Auto-configuration
summary: Every box app copied the same class to set up the scoreboard. Turn it into an auto-configuration that Spring Boot discovers on its own, that switches on according to the classpath and properties, that steps aside if the app brings its own bean, and that you can inspect, exclude and test.
minutes: 14
level: advanced
recap:
  intent: "Auto-configurations are ordinary `@Configuration` classes, listed in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, whose beans are only created if some conditions hold (`@ConditionalOnClass`, `@ConditionalOnMissingBean`, `@ConditionalOnProperty`…). That's how Boot configures the usual things and steps aside as soon as you declare your own."
  pieces:
    - "`@EnableAutoConfiguration` (inside `@SpringBootApplication`)"
    - "`@AutoConfiguration` (with `before`/`after` for ordering) and the `AutoConfiguration.imports` file"
    - "`@ConditionalOnClass` / `@ConditionalOnMissingClass`, `@ConditionalOnBean` / `@ConditionalOnMissingBean`"
    - "`@ConditionalOnProperty(prefix, name, havingValue, matchIfMissing)`, `@ConditionalOnWebApplication`, `@ConditionalOnResource`"
    - "`exclude` / `excludeName` on `@SpringBootApplication`, `spring.autoconfigure.exclude`"
    - "`debug=true` / `--debug` → condition evaluation report; Actuator's `conditions` endpoint"
    - "`ApplicationContextRunner`, `WebApplicationContextRunner`, `FilteredClassLoader` for testing"
  remember:
    - "Auto-configuration is processed **after** your configuration: that's how `@ConditionalOnMissingBean` knows whether you already declared the bean"
    - "*Back-off*: if you define your own bean of the type, the auto-configured one isn't created"
    - "`@ConditionalOnClass` looks at the classpath: adding a starter turns auto-configurations on; removing it, off"
    - "Since Boot 2.7/3.0 auto-configurations are registered in `AutoConfiguration.imports`; before, in `spring.factories`"
    - "The condition report (`debug=true`) lists *positive matches*, *negative matches*, exclusions and unconditional classes"
    - "A custom starter usually has an `…-autoconfigure` module with the code and an empty `…-starter` that brings it with its dependencies"
  traps:
    - "Auto-configuration classes must **not** sit in a package your `@ComponentScan` covers: they'd load as regular configuration, ignoring the ordering"
    - "`@ConditionalOnBean` depends on evaluation order: in auto-configurations, order them with `after`/`@AutoConfigureAfter`"
    - "In a class with nested classes, the nested ones are processed before the outer class's `@Bean`s: a `@ConditionalOnBean` on a nested one doesn't see those beans"
    - "`@EnableWebMvc` or your own `DataSource` switch off (by *back-off*) whole parts of auto-configuration"
  related:
    - boot-intro
    - boot-properties
    - java-config
quiz:
  - q: Where does Spring Boot 3/4 look for candidate auto-configuration classes?
    options:
      - In every class annotated with @Configuration on the classpath
      - In the META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports files of each jar
      - In application.properties
      - In the main class's package
    answer: 1
    explain: Each jar with auto-configuration lists its classes, one per line, in that file. Boot 2.x used the EnableAutoConfiguration key in META-INF/spring.factories, which is no longer supported for this.
  - q: An auto-configuration declares @Bean @ConditionalOnMissingBean Scoreboard scoreboard(). Your application defines its own Scoreboard bean. What happens?
    options:
      - The auto-configuration backs off and only your bean exists
      - There are two Scoreboard beans and startup fails
      - The auto-configured one replaces yours
      - Spring Boot asks you to choose with @Primary
    answer: 0
    explain: Auto-configuration is evaluated after the user's configuration, so @ConditionalOnMissingBean sees your bean and doesn't create its own. It's the mechanism that lets you customize anything in Boot by declaring a bean.
  - q: What does @ConditionalOnClass(name = "org.springframework.jdbc.core.JdbcTemplate") do?
    options:
      - Creates a JdbcTemplate
      - Requires a JdbcTemplate bean to exist
      - Activates the configuration only if that class is on the classpath
      - Fails if the class doesn't exist
    answer: 2
    explain: Class conditions let auto-configuration react to dependencies. Using the name as text (name) avoids loading errors when the class is missing.
  - q: How do you see why an auto-configuration was applied or not?
    options:
      - You can't know
      - Looking at pom.xml
      - With @EnableAutoConfiguration(verbose = true)
      - Starting with debug=true (or --debug), which prints the condition evaluation report; or with Actuator's conditions endpoint
    answer: 3
    explain: The ConditionEvaluationReport records the outcome of every condition (positive and negative matches, exclusions). debug=true writes it to the log at startup.
  - q: How do you disable one specific auto-configuration?
    options:
      - By deleting its jar
      - With @SpringBootApplication(exclude = X.class) or the spring.autoconfigure.exclude property
      - With @Profile("none")
      - You can't
    answer: 1
    explain: Besides exclude there's excludeName (by name, handy if the class isn't on the classpath). The property lets you do it per environment without touching code.
  - q: What is ApplicationContextRunner for?
    options:
      - Testing auto-configurations by starting small contexts with different properties, user configurations or a filtered classpath
      - Running the application in production
      - Running CommandLineRunners
      - Measuring startup time
    answer: 0
    explain: Each run() creates an isolated, fast context. With withPropertyValues, withUserConfiguration or withClassLoader(new FilteredClassLoader(...)) you test each branch of the conditions.
---
## @step:problem — The same class copied into every app
The box scoreboard (`Scoreboard`) is used by several applications. Each one copied `CopyPastedScoreboardConfig`:

- It **always** creates the scoreboard, with a hard-coded title.
- It **always** creates the web controller, even in apps without a web layer.
- If an app wants its own scoreboard, it has to delete or edit the copied class.

> [!problem]
> A library should **configure itself** with sensible defaults, **adapt** to what's in the application and **step aside** when the application wants something else. That's what Spring Boot does with Tomcat, Jackson or the `DataSource`.
@describe: CopyPastedScoreboardConfig, highlighted in red, always creates ConsoleScoreboard and ScoreboardController.

## @step:imports — How Boot finds auto-configurations
`@SpringBootApplication` includes **`@EnableAutoConfiguration`**, which:

1. Reads, from **every jar** on the classpath, the file `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
2. Each line is a candidate class. This module brings its own:

```text
com.spring2learn.box.autoconfig.scoreboard.ScoreboardAutoConfiguration
```

3. Evaluates their conditions and registers the beans that pass, **after** your own configuration.

The class carries **`@AutoConfiguration`** (a `@Configuration` without CGLIB proxies, with `before`/`after` to order it relative to others).

> [!exam]
> In Boot 2.x the list lived in `META-INF/spring.factories`, under the `EnableAutoConfiguration` key. Since Boot 3 only the `.imports` file works. And the auto-configuration must **not** sit in a package the application scans (that's why the app lives in `…autoconfig.app`).
@describe: @EnableAutoConfiguration reads the AutoConfiguration.imports file, which points to ScoreboardAutoConfiguration; both are highlighted.

## @step:conditions — Conditional beans
An auto-configuration is a `@Configuration` whose parts carry **conditions**:

- On the **class**: `@ConditionalOnProperty(prefix = "box.scoreboard", name = "enabled", havingValue = "true", matchIfMissing = true)`. On unless you set `box.scoreboard.enabled=false`.
- On the **`@Bean`**: `@ConditionalOnMissingBean`. Only if there's no `Scoreboard` yet.

The most asked family of conditions: `@ConditionalOnClass` / `@ConditionalOnMissingClass`, `@ConditionalOnBean` / `@ConditionalOnMissingBean`, `@ConditionalOnProperty`, `@ConditionalOnWebApplication` / `@ConditionalOnNotWebApplication` and `@ConditionalOnResource`. All are built on Spring Framework's `@Conditional`.
@describe: ScoreboardAutoConfiguration asks for the conditions, highlighted, to be evaluated; since they hold, ConsoleScoreboard is created.

## @step:back-off — Back-off: your bean wins
If the application declares its **own** `Scoreboard` (here, `tvScoreboard`), `@ConditionalOnMissingBean` sees it and the auto-configuration **doesn't create its own**. A single bean remains: yours.

It works because auto-configurations are processed **after** the user's configuration.

> [!key-idea]
> This is Spring Boot's golden rule: to change something auto-configured, **declare your own bean**. Your `DataSource`, your `ObjectMapper` or your `SecurityFilterChain` make Boot step aside.
@describe: Your own Scoreboard, highlighted, reaches the conditions: since one already exists, the auto-configuration doesn't create its own.

## @step:classpath — Reacting to the classpath
Optional parts switch on according to the **classpath** and the **application type**:

- `ScoreboardWebConfiguration` needs `@ConditionalOnWebApplication` **and** `@ConditionalOnClass(name = "…DispatcherServlet")`: the controller only appears in web apps with Spring MVC.
- `JdbcScoreboardConfiguration` asks for `JdbcTemplate`, which is **not** in this module: it isn't created.

All of Boot works this way: adding `spring-boot-starter-data-jpa` puts Hibernate on the classpath and its auto-configurations switch on; removing it switches them off.

> [!warning]
> Use `name = "…"` (text) in `@ConditionalOnClass` when the class may be missing: a `.class` reference to an absent class can break loading the configuration.
@describe: The classpath, highlighted, says DispatcherServlet is there but JdbcTemplate isn't: ScoreboardController is created and JdbcScoreboard is skipped.

## @step:runner — Testing auto-configurations: ApplicationContextRunner
To test each branch without starting the whole application, **`ApplicationContextRunner`** creates small, fast contexts:

- `.withConfiguration(AutoConfigurations.of(ScoreboardAutoConfiguration.class))`: the auto-configuration under test.
- `.withPropertyValues(...)`, `.withUserConfiguration(...)`: properties and user beans.
- `.withClassLoader(new FilteredClassLoader(DispatcherServlet.class))`: pretends a class is missing.
- `WebApplicationContextRunner` for a web context.

`assertThat(ctx).hasSingleBean(...)` / `doesNotHaveBean(...)` check the outcome.
@describe: ScoreboardAutoConfiguration and the conditions, highlighted, are evaluated in a small context for each test case.

## @step:report — The condition evaluation report
Why don't I have a `DataSource`? Why was this bean created? Start with **`debug=true`** (or `--debug`) and Boot prints the **condition evaluation report**:

- *Positive matches*: auto-configurations applied and why.
- *Negative matches*: those discarded and which condition failed.
- *Exclusions* and *Unconditional classes*.

The test reads that same report (`ConditionEvaluationReport`) and checks that `ScoreboardAutoConfiguration#scoreboard` was applied and that there's no `DataSource` (no JDBC on the classpath). With Actuator, the **`/actuator/conditions`** endpoint gives the same as JSON.
@describe: ScoreboardAutoConfiguration sends the condition report, highlighted, its positive and negative matches.

## @step:exclude — Excluding an auto-configuration
If you don't want an auto-configuration:

- `@SpringBootApplication(exclude = ScoreboardAutoConfiguration.class)`, or `excludeName = "…"` if the class may not be on the classpath.
- The **`spring.autoconfigure.exclude=…`** property, which lets you do it per environment without touching code (what the test uses).

> [!exam]
> Excluding is more drastic than *back-off*: with exclude **nothing** from that auto-configuration is created. If you only want to replace a bean, declare yours.
@describe: The spring.autoconfigure.exclude property reaches ScoreboardAutoConfiguration, highlighted, and the application starts without it.

## @step:recap — Recap
- **`@EnableAutoConfiguration`** loads the classes from `AutoConfiguration.imports`, **after** your configuration.
- **Conditions**: `OnClass`, `OnMissingBean`, `OnProperty`, `OnWebApplication`…
- **Back-off**: your bean wins; it's the normal way to customize Boot.
- **`debug=true`** → condition report; **`exclude`** / `spring.autoconfigure.exclude` to remove them.
- **`ApplicationContextRunner`** + `FilteredClassLoader` to test them.
- A **custom starter** = an `-autoconfigure` module + a `-starter` module with the dependencies.

> [!key-idea]
> Auto-configuration isn't magic: it's ordinary `@Configuration` with conditions, and you can always ask why it was applied.
@describe: Final view: discovery on top, the conditions in the middle fed by the classpath and your beans, and the resulting beans at the bottom.
