---
title: Properties, profiles and SpEL
summary: The box name and capacity were written in the code. Move them to a properties file, read them with @Value and the Environment, compute values with SpEL and switch implementations per environment with @Profile.
minutes: 14
level: intermediate
recap:
  intent: Configuration that changes between environments lives outside the code. Spring's `Environment` combines several property sources (files, environment variables, system properties) and knows which profiles are active; `@Value` injects their values and `@Profile` decides which beans exist.
  pieces:
    - "`@PropertySource(\"classpath:box.properties\")`: adds a file to the `Environment`"
    - "`Environment`: `getProperty(key)`, `getProperty(key, default)`, `getProperty(key, Type)`, `getRequiredProperty(key)`, `getActiveProfiles()`"
    - "`@Value(\"${key:default}\")`: property placeholder; `@Value(\"#{expression}\")`: SpEL"
    - "`PropertySourcesPlaceholderConfigurer`: resolves `${…}` strictly; declared with a **static** `@Bean`"
    - "`@Profile(\"prod\")`, `@Profile({\"dev\", \"default\"})`, `@Profile(\"!prod\")`, `@Profile(\"dev & cloud\")`"
    - "Activating profiles: `spring.profiles.active`, `env.setActiveProfiles()`, `@ActiveProfiles` in tests"
  remember:
    - "`${…}` reads a property; `#{…}` evaluates a SpEL expression; they can be nested: `#{${box.capacity} * 2}`"
    - "In SpEL a bean is referenced by name: `#{coachRoster.size()}`; a class with `T(java.lang.Math)`"
    - "Handy SpEL variables: `systemProperties`, `systemEnvironment`; Elvis operator `?:` and safe navigation `?.`"
    - "In plain Spring, system properties (`-D`) beat environment variables, which beat `@PropertySource`"
    - "When no profile is active, the `default` profile is activated"
    - "Profiles are activated **before** refreshing the context; changing them afterwards has no effect"
  traps:
    - "Without `PropertySourcesPlaceholderConfigurer`, a missing `${key}` stays as literal text; with it (and in Spring Boot), startup fails"
    - "The `PropertySourcesPlaceholderConfigurer` `@Bean` must be `static`; otherwise it's created late and that class's `@Value`s aren't resolved"
    - "In plain Spring, `@Value(\"${list}\") List<String>` doesn't split on commas (you get one element); use `String[]`, SpEL `.split(',')` or Spring Boot"
    - "`getProperty` returns `null` for a missing key; `getRequiredProperty` throws `IllegalStateException`"
    - "A bean without `@Profile` always exists, whatever profile is active"
  related:
    - component-scan
    - bean-lifecycle
    - boot-properties
quiz:
  - q: What's the difference between @Value("${box.capacity}") and @Value("#{box.capacity}")?
    options:
      - None, they're synonyms
      - "${…} reads the box.capacity property from the Environment; #{…} evaluates SpEL, where box.capacity would be the capacity property of a bean called box"
      - "${…} is SpEL and #{…} reads properties"
      - "#{…} only works in XML files"
    answer: 1
    explain: "${…} placeholders are resolved against the property sources. #{…} is the Spring Expression Language, which can read beans, call methods, do arithmetic, use T(Class) and, if you want, contain a ${…} inside."
  - q: "You have @Value(\"${box.capacity:10}\"). What is injected if box.capacity=12 is in the file?"
    options:
      - "10"
      - "12"
      - "\"12:10\""
      - It fails, because there are two values
    answer: 1
    explain: What comes after the colon is the default value, used only if the property doesn't exist in any source.
  - q: A Spring context (without Boot) doesn't declare PropertySourcesPlaceholderConfigurer and a bean has @Value("${box.owner}"), which doesn't exist. What happens?
    options:
      - Startup fails with "Could not resolve placeholder"
      - null is injected
      - The literal text "${box.owner}" is injected
      - An empty string is injected
    answer: 2
    explain: Without the configurer, Spring uses a default resolver that is lenient and leaves the placeholder unresolved. With PropertySourcesPlaceholderConfigurer (which Spring Boot registers on its own) it's strict and startup fails. That's why declaring it is always recommended.
  - q: Why must the @Bean method returning a PropertySourcesPlaceholderConfigurer be static?
    options:
      - Because static beans are faster
      - Because it's a BeanFactoryPostProcessor and must be created before the other beans, without instantiating its configuration class
      - Because there can only be one per JVM
      - It doesn't have to; it's just a convention
    answer: 1
    explain: BeanFactoryPostProcessors act on the definitions before regular beans are created. If the method isn't static, Spring has to create the @Configuration class first to call it, and that class's own @Values stay unprocessed (Spring logs a warning).
  - q: No profile is active. Which bean is created, @Profile({"dev", "default"}) ConsoleMailer or @Profile("prod") SmtpMailer?
    options:
      - Both
      - Neither
      - ConsoleMailer, because with no active profiles the default profile is activated
      - SmtpMailer, because prod is the default profile
    answer: 2
    explain: If you activate no profile, Spring activates the profile called default (configurable with spring.profiles.default). That's why @Profile("default") works for the out-of-the-box implementation.
  - q: Which profile expression enables a bean in every environment except production?
    options:
      - "@Profile(\"!prod\")"
      - "@Profile(\"not-prod\")"
      - "@Profile(\"-prod\")"
      - "@Profile(\"prod=false\")"
    answer: 0
    explain: Profile expressions support ! (not), & (and) and | (or), with parentheses to combine them, for example @Profile("dev & (cloud | local)").
---
## @step:problem — Hard-wired values
`HardcodedSettings` returns the box name, capacity and plans **written in the code**.

If tomorrow you open a second box with capacity 20, or want a small capacity in tests, you have to **change code and recompile**. Same for environment-dependent things: in development e-mails should go to the console, not through SMTP.

> [!problem]
> The code should be the same in every environment. What changes (values and some parts) has to live outside.
@describe: Only HardcodedSettings is in the context, highlighted in red: the values are written in the code.

## @step:property-source — A file and the Environment
The values move to `box.properties`, and `@PropertySource("classpath:box.properties")` adds it to the **`Environment`**.

The `Environment` is the Spring component that knows two things:

- **Properties**: an ordered list of *property sources*. When looking up a key, the first source that has it wins.
- **Profiles**: which ones are active and which is the default profile.

You can inject it like any bean and ask it `getProperty("box.name")`, with a default value or asking for a type: `getProperty("box.capacity", Integer.class)`.
@describe: Outside the context the box.properties file appears and sends @PropertySource to the Environment; both are highlighted. BoxSettings is next to them.

## @step:value — @Value and ${…} placeholders
Usually you don't ask the `Environment` by hand; you inject the value directly with **`@Value`**:

- `@Value("${box.name}")`: a **property placeholder**. Spring replaces it with the value.
- `@Value("${box.capacity:10}")`: what comes after the colon is the **default value** if the key doesn't exist.
- Spring **converts** the text to the parameter type: `"12"` becomes an `int`.

`@Value` works on constructor parameters (as here), fields and setters.

> [!key-idea]
> `${…}` = "look up this property for me". It doesn't compute anything: it only substitutes.
@describe: The Environment, connected to the file, injects ${box.name} into BoxSettings, highlighted.

## @step:spel — SpEL: expressions with #{…}
When you need to **compute**, you use the *Spring Expression Language* with `#{…}`:

- `#{${box.capacity} * 2}`: a placeholder inside an expression. `${…}` is resolved first and then SpEL does the arithmetic: 24.
- `#{coachRoster.size() * 6}`: calls a method on **another bean**, by name.
- `#{systemProperties['box.tz'] ?: 'Europe/Madrid'}`: reads a system property with the **Elvis operator** as plan B.
- `#{'${box.plans}'.split(',')}`: splits the comma-separated list.

More SpEL pieces that show up on the exam: `T(java.lang.Math).max(a, b)` for classes and static methods, `systemEnvironment['HOME']`, safe navigation `bean?.field` and logical and comparison operators.
@describe: coachRoster, highlighted together with BoxSettings, injects the result of #{coachRoster.size()} into it.

## @step:precedence — Who wins? The order of sources
The same key can be in several places. In a standard Spring application (`StandardEnvironment`), the lookup order is:

1. **JVM system properties** (`-Dbox.name=…`).
2. Operating system **environment variables**.
3. Files added with **`@PropertySource`**, in declaration order.

The test starts with `-Dbox.name=CrossFit Sur`, and it beats the file. It also shows that `getRequiredProperty` throws `IllegalStateException` when the key is missing, whereas `getProperty` would return `null`.

> [!exam]
> In Spring Boot the list of sources is much longer (command-line arguments, `application.properties`, profiles…). You'll see it in the Boot properties lesson.
@describe: The -Dbox.name system property appears and sends CrossFit Sur to the Environment, both highlighted: it beats the file.

## @step:placeholder-trap — Trap: the ${…} that doesn't exist
What if a `@Value("${box.owner}")` asks for a key nobody defines? It depends:

- **Without** `PropertySourcesPlaceholderConfigurer`, Spring uses a lenient resolver and the bean gets the literal text `"${box.owner}"`. The mistake goes unnoticed.
- **With** it, resolution is **strict** and startup fails: "Could not resolve placeholder 'box.owner'".

That's why `PropsConfig` declares it with a **static** `@Bean` method. It's a `BeanFactoryPostProcessor`: it must exist before the other beans, and being `static`, Spring doesn't need to create the configuration class first.

> [!exam]
> Spring Boot registers this configurer automatically, so in Boot an unresolved placeholder **always** breaks startup (unless it has a default).
@describe: PlaceholderConfigurer, highlighted in amber, sends resolve ${…} to BoxSettings: with it, a placeholder without a value makes startup fail.

## @step:profiles — @Profile: beans per environment
Values aren't the only thing that changes between environments; sometimes **the part** changes. In development e-mails go to the console and in production, through SMTP.

- `@Profile({"dev", "default"}) ConsoleMailer`: exists if `dev` is active… or if **no profile is active** (then the `default` profile is activated).
- `@Profile("prod") SmtpMailer`: production only.
- `@Profile("!prod") AuditMailListener`: everywhere **except** production. There are also `&` and `|`.

A bean **without** `@Profile` is always created. `@Profile` works on `@Component` classes, on `@Configuration` classes (affecting all their `@Bean`s) and on `@Bean` methods.
@describe: WelcomeService and the two mailers appear, ConsoleMailer and SmtpMailer, highlighted. With no active profile, the default packet comes from ConsoleMailer.

## @step:activate — Activating a profile
Ways to activate profiles:

- The `spring.profiles.active=prod` property (as `-D`, the `SPRING_PROFILES_ACTIVE` environment variable or, in Boot, in `application.properties`).
- In code: `ctx.getEnvironment().setActiveProfiles("prod")` **before** `register()` and `refresh()`.
- In tests: `@ActiveProfiles("prod")`.

With `prod` active, `WelcomeService` gets `SmtpMailer`; `ConsoleMailer` and `AuditMailListener` don't exist.

> [!exam]
> Activating the profile after refreshing the context changes nothing: the beans were already created. And careful: as soon as you activate any profile, `default` is **no longer** active.
@describe: Only SmtpMailer is left, highlighted together with WelcomeService, which receives the prod packet.

## @step:recap — Recap
- **Sources** → `Environment` → `@Value("${…}")`. Default value with `:`.
- **SpEL** with `#{…}`: arithmetic, beans by name, `T(...)`, `systemProperties`, Elvis.
- **Order** in plain Spring: `-D` > environment variables > `@PropertySource`.
- **`PropertySourcesPlaceholderConfigurer`** (`static @Bean`) makes `${…}` strict; Boot brings it out of the box.
- **`@Profile`** decides which beans exist; with no active profiles, `default` applies.

> [!key-idea]
> The same artifact in every environment; properties and profiles decide what changes.
@describe: Final view: the file and the system property feed the Environment, which feeds BoxSettings and WelcomeService; below, the two mailers per profile.
