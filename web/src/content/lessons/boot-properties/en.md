---
title: Boot properties
summary: The box configuration was spread across dozens of @Value annotations with the prefix repeated and no validation. Group it into a record with @ConfigurationProperties, learn where Boot looks for properties and in which order, how profiles and relaxed binding work, and how to validate at startup.
minutes: 14
level: intermediate
recap:
  intent: "Spring Boot loads properties from many sources (`application.properties`/`.yml` files, profile-specific files, environment variables, system properties, arguments…) in a fixed precedence order, and `@ConfigurationProperties` pours them into an object with types, defaults and validation."
  pieces:
    - "`application.properties` / `application.yml` in `classpath:/`, `classpath:/config/`, `./` and `./config/`"
    - "`application-{profile}.yml` + `spring.profiles.active`; YAML documents with `spring.config.activate.on-profile`"
    - "`@ConfigurationProperties(prefix = \"box\")` on a class or a *record*"
    - "`@ConfigurationPropertiesScan` or `@EnableConfigurationProperties(BoxProperties.class)`"
    - "`@Validated` + Bean Validation; `@DefaultValue` for defaults in constructors"
    - "`spring.config.import`, `spring-boot-configuration-processor` (metadata for the IDE)"
  remember:
    - "Precedence (highest to lowest, summarised): test properties → command-line arguments → `SPRING_APPLICATION_JSON` → system properties (`-D`) → environment variables → config files → `@PropertySource` → default properties"
    - "Among files: profile-specific ones beat general ones, and those outside the jar beat those inside"
    - "*Relaxed binding*: `box.max-athletes`, `box.maxAthletes`, `box.max_athletes` and the variable `BOX_MAXATHLETES` reach the same field; the canonical form is *kebab-case*"
    - "`@ConfigurationProperties` converts types: `Duration` (`60m`, `PT45M`), `DataSize`, lists, maps and nested objects"
    - "A *record* or a single constructor binds through the constructor (immutable); a class with setters, through setters"
    - "With `@Validated`, an invalid value **prevents the application from starting**"
  traps:
    - "A `@ConfigurationProperties` class isn't a bean by itself: you need `@ConfigurationPropertiesScan`, `@EnableConfigurationProperties` or `@Component`"
    - "Relaxed binding doesn't apply to `@Value`, which needs the exact name (in its canonical kebab-case form)"
    - "If the same directory has `application.properties` and `application.yml`, the `.properties` one wins"
    - "`@ConfigurationProperties` doesn't support SpEL; `@Value` does"
  related:
    - properties-profiles
    - auto-configuration
    - actuator
quiz:
  - q: The property box.max-athletes is 12 in application.yml, 20 in application-prod.yml, and you start with the prod profile and --box.max-athletes=40. Which value is used?
    options:
      - "12"
      - "20"
      - "40"
      - It fails because of duplicate values
    answer: 2
    explain: Command-line arguments have higher priority than any config file. Without the argument, application-prod.yml (20) would beat application.yml (12).
  - q: What's the advantage of @ConfigurationProperties over @Value?
    options:
      - It supports SpEL expressions
      - It groups properties under a prefix into an object with types, relaxed binding, nested objects and validation
      - It's faster at runtime
      - It works without Spring Boot
    answer: 1
    explain: "@Value injects loose values, with SpEL but without validation or relaxed binding. @ConfigurationProperties is the recommended way for structured configuration in Boot."
  - q: You have a BoxProperties record annotated with @ConfigurationProperties("box"). What's missing for it to exist as a bean?
    options:
      - Nothing; the annotation already registers it
      - "@ConfigurationPropertiesScan, @EnableConfigurationProperties(BoxProperties.class) or @Component"
      - "@Bean on each field"
      - "@Value on the constructor"
    answer: 1
    explain: "@ConfigurationProperties only describes how to bind. To register it you scan property classes, enable them explicitly or, for setter-based classes, mark them @Component."
  - q: Which of these does NOT reach the maxAthletes field of @ConfigurationProperties("box") through relaxed binding?
    options:
      - box.max-athletes
      - box.maxAthletes
      - The environment variable BOX_MAXATHLETES
      - box.athletes.max
    answer: 3
    explain: Relaxed binding accepts kebab-case, camelCase, underscores and the upper-case form of environment variables, but it doesn't change the structure of the name. box.athletes.max would be a different nested property.
  - q: BoxProperties carries @Validated and @Min(1) on maxAthletes. You start with box.max-athletes=0. What happens?
    options:
      - It starts with the value 0
      - It starts with the default value
      - The application doesn't start and the error names the property and the broken constraint
      - Validation is ignored because it's a record
    answer: 2
    explain: "@ConfigurationProperties validation happens at binding time, during startup. Failing at startup is much better than finding the wrong value in production."
  - q: When is application-prod.yml loaded?
    options:
      - Always, after application.yml
      - Only when the prod profile is active, and its values take precedence over application.yml
      - Only if imported with @PropertySource
      - Never; profile-specific files are deprecated
    answer: 1
    explain: Boot loads application.yml and, for each active profile, application-{profile}.yml, which has higher priority. A YAML file can also hold several documents separated by --- with spring.config.activate.on-profile.
---
## @step:problem — One @Value per property
`ValueBasedSettings` reads the box configuration with one `@Value` per property:

- The `box.` prefix is repeated on every line, and a typo only shows up at startup (or worse, stays unresolved).
- `class-duration` arrives as a `String` and has to be converted by hand.
- Nobody checks that `max-athletes` makes sense.

> [!problem]
> A module's configuration is **one object**: it should be read in one go, with its types and its rules.
@describe: The Environment fills ValueBasedSettings, highlighted in red, with one @Value per property.

## @step:files — application.yml and where Boot looks for it
Spring Boot loads the **`application.properties`** or **`application.yml`** files on its own. It looks in `classpath:/`, `classpath:/config/`, the current directory and `./config/` (those outside the jar have higher priority).

```yaml
box:
  name: CrossFit Norte
  max-athletes: 12
  class-duration: 60m
  plans: [monthly, ten-pack, drop-in]
  address:
    city: Madrid
```

YAML allows hierarchies and lists without repeating prefixes. To bring in more files, `spring.config.import=optional:file:./secrets.yml`.

> [!warning]
> If the same location has an `application.properties` and an `application.yml` with the same key, the `.properties` one wins.
@describe: The application.yml file, outside the context and highlighted together with the Environment, is loaded at startup.

## @step:configuration-properties — @ConfigurationProperties
`BoxProperties` is a **record** annotated with `@ConfigurationProperties(prefix = "box")`. Boot's **`Binder`** takes every `box.*` property and pours it into it **by name**:

- `box.name` → `name`, `box.max-athletes` → `maxAthletes`…
- Being a record, it binds **through the constructor**: an immutable object. A class with *setters* works too.
- It's registered as a bean with **`@ConfigurationPropertiesScan`** on the application (or `@EnableConfigurationProperties(BoxProperties.class)`), and injected like any other: `BoxInfoService(BoxProperties box)`.

> [!exam]
> `@ConfigurationProperties` **alone** doesn't create a bean. And, unlike `@Value`, it doesn't support SpEL.
@describe: The Environment passes box.* to the Binder, which creates the BoxProperties; both are highlighted.

## @step:types — Types, lists and nested objects
The `Binder` converts the text to each field's type:

- `int maxAthletes` ← `"12"`.
- `Duration classDuration` ← `"60m"` (also `PT45M`, `30s`, `2h`). With **`@DefaultValue("60m")`**, if the property is missing.
- `List<String> plans` ← a YAML list (or `"a,b,c"`).
- `Address address` ← `box.address.*`: a **nested** object. With `@Valid`, its fields are validated too.

There are converters for `DataSize` (`10MB`), enums, `Map`, and so on. The test checks each one.
@describe: The Binder hands BoxProperties, highlighted, the value "60m" already converted into a Duration.

## @step:relaxed — Relaxed binding
Boot accepts **several spellings** of the same name:

- `box.max-athletes` (*kebab-case*, the canonical form, recommended in files).
- `box.maxAthletes` (*camelCase*), `box.max_athletes`.
- `BOX_MAXATHLETES` as an **environment variable** (upper case, the dot becomes `_`, no dashes).

The test uses `box.maxAthletes=25` and an ISO duration (`PT45M`), and both arrive.

> [!exam]
> Relaxed binding belongs to `@ConfigurationProperties`. With `@Value` you must use the name in its canonical form.
@describe: The Binder, highlighted, receives maxAthletes and binds it as if it were max-athletes.

## @step:profiles — Profile-specific files
With the `prod` profile active, Boot also loads **`application-prod.yml`**, which **wins** over `application.yml`:

- `box.max-athletes` becomes 20.
- The rest (`name`, `address`…) still comes from `application.yml`.

The profile is activated with `spring.profiles.active=prod` (in a file, as `-D`, as the `SPRING_PROFILES_ACTIVE` variable or as an argument) or with `@ActiveProfiles` in tests. In a single YAML you can split documents with `---` and `spring.config.activate.on-profile: prod`.
@describe: application-prod.yml, highlighted, contributes max-athletes 20 to the Environment, beating application.yml.

## @step:precedence — Who wins? The order in Boot
Boot orders its property sources. Summary, from **highest** to lowest priority:

1. Test properties (`@TestPropertySource`, `@SpringBootTest(properties = …)`).
2. **Command-line arguments** (`--box.max-athletes=40`).
3. `SPRING_APPLICATION_JSON`.
4. Java **system properties** (`-D`).
5. **Environment variables**.
6. **Config files**: profile-specific outside the jar > profile-specific inside > general outside > general inside.
7. `@PropertySource`.
8. Default properties (`SpringApplication.setDefaultProperties`).

The test checks it: `-D` (30) beats both YAML files, and the argument (40) beats everything.

> [!exam]
> What's asked most: the **command line** beats almost everything, and **profile** files beat general ones.
@describe: The --box.max-athletes=40 argument, highlighted together with the Environment, beats the YAML files.

## @step:validation — Validating at startup
With **`@Validated`** on the properties class and Bean Validation annotations (`@NotBlank`, `@Min`, `@Max`…), the `Binder` validates while binding. With `box.max-athletes=0` the application **doesn't start**, and the error says which property breaks which rule: `box.maxAthletes`, "must be greater than or equal to 1".

> [!key-idea]
> Failing at startup with a clear message is much better than finding the wrong value in production. To validate nested objects, `@Valid` on the field.
@describe: The Binder asks Bean Validation, highlighted, to check @Min(1); it fails and the application doesn't start.

## @step:recap — Recap
- **Files**: `application.properties`/`.yml` and `application-{profile}.yml`.
- **Order**: tests > command line > `-D` > environment > files (profile > general, outside > inside) > `@PropertySource`.
- **`@ConfigurationProperties(prefix)`** + `@ConfigurationPropertiesScan`: types, lists, nested objects, `@DefaultValue`.
- **Relaxed binding**: `max-athletes` = `maxAthletes` = `BOX_MAXATHLETES`.
- **`@Validated`**: startup fails on invalid values.

> [!key-idea]
> `@Value` for a single value; `@ConfigurationProperties` for a module's configuration.
@describe: Final view: the files and arguments outside, and the Environment, the Binder, BoxProperties with its validation and BoxInfoService inside the context.
