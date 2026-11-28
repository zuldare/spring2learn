---
title: Actuator
summary: The box status page said "OK" even when the rowers were broken. Add Actuator, decide which endpoints to expose, write a health indicator that really checks the equipment, publish info and metrics with Micrometer and create your own endpoint.
minutes: 13
level: intermediate
recap:
  intent: "Spring Boot Actuator adds operational endpoints to your application (health, info, metrics, configuration, beans, logs…). They're turned on with `spring-boot-starter-actuator`, published over HTTP or JMX according to the exposure settings and extended with your own `HealthIndicator`s, `InfoContributor`s, Micrometer metrics and `@Endpoint`s."
  pieces:
    - "`spring-boot-starter-actuator`; base path `/actuator`"
    - "Endpoints: `health`, `info`, `metrics`, `env`, `beans`, `conditions`, `configprops`, `loggers`, `mappings`, `threaddump`, `heapdump`, `prometheus`, `shutdown`"
    - "`management.endpoints.web.exposure.include` / `exclude`; `management.endpoint.<id>.enabled`"
    - "`HealthIndicator`, `Health.up()/down()`, `Status` (`UP`, `DOWN`, `OUT_OF_SERVICE`, `UNKNOWN`); `management.endpoint.health.show-details`"
    - "`InfoContributor`, `info.*` properties with `management.info.env.enabled=true`"
    - "Micrometer: `MeterRegistry`, `Counter`, `Timer`, `Gauge`, tags"
    - "`@Endpoint(id = …)` + `@ReadOperation` (GET), `@WriteOperation` (POST), `@DeleteOperation` (DELETE)"
  remember:
    - "Over HTTP only `health` is exposed by default; the rest must be included with `management.endpoints.web.exposure.include`"
    - "Exposed and enabled are different things: an endpoint can be enabled and not exposed (it answers 404 over HTTP)"
    - "Health aggregates every `HealthIndicator`: if one is `DOWN`, the total is `DOWN` and the HTTP response is **503**"
    - "The health component name comes from the bean without the `HealthIndicator` suffix: `equipmentHealthIndicator` → `equipment`"
    - "`/actuator/metrics` lists the names; `/actuator/metrics/{name}?tag=key:value` filters by tag"
    - "There are health groups for Kubernetes: `/actuator/health/liveness` and `/actuator/health/readiness`"
  traps:
    - "Exposing everything (`include=*`) in production without security leaks sensitive information (`env`, `heapdump`…)"
    - "`shutdown` is disabled by default: it must be enabled **and** exposed"
    - "Since Boot 2.6, `info.*` properties don't appear in `/actuator/info` unless you set `management.info.env.enabled`"
    - "Health details aren't shown by default (`show-details=never`); `when-authorized` shows them only to authorized users"
  related:
    - boot-properties
    - auto-configuration
    - security-authorization
quiz:
  - q: You add spring-boot-starter-actuator with no other configuration. Which endpoint answers over HTTP?
    options:
      - All of them
      - Only /actuator/health (plus the /actuator page)
      - health and info
      - None until you add @EnableActuator
    answer: 1
    explain: For safety, the default web exposure includes only health. To publish others, management.endpoints.web.exposure.include=health,info,metrics (or * with care).
  - q: A custom HealthIndicator returns Health.down(). What does /actuator/health answer?
    options:
      - 503 Service Unavailable with status DOWN
      - 200 with status DOWN
      - 500 Internal Server Error
      - "404"
    answer: 0
    explain: The aggregated status maps to an HTTP code. DOWN and OUT_OF_SERVICE give 503 by default, so load balancers and orchestrators stop sending traffic to the instance.
  - q: You set info.app.name=box in application.properties, but /actuator/info is empty. What's missing?
    options:
      - Restarting twice
      - A @Bean of type Info
      - management.info.env.enabled=true (and info being exposed)
      - Using YAML instead of properties
    answer: 2
    explain: Since Boot 2.6 the contributor publishing info.* properties is off by default. You can also contribute information with your own InfoContributor or with build-info and git-info.
  - q: What does Counter.builder("box.bookings").tag("wod", wod).register(registry).increment() do?
    options:
      - Writes a log line
      - Creates a new endpoint
      - Stores the booking in the database
      - Registers (or retrieves) a Micrometer counter with that tag and adds one; it shows up under /actuator/metrics/box.bookings
    answer: 3
    explain: Micrometer is Spring Boot's metrics facade. Tags allow filtering (?tag=wod:Fran) and registries (Prometheus, Datadog…) export the same metrics without code changes.
  - q: Which annotations create your own Actuator endpoint with read and write operations?
    options:
      - "@RestController and @GetMapping"
      - "@Endpoint(id = \"boxstatus\") with @ReadOperation and @WriteOperation methods"
      - "@ActuatorEndpoint and @Get"
      - "@Component and @Scheduled"
    answer: 1
    explain: An @Endpoint is technology-agnostic, so it's published over HTTP (GET for @ReadOperation, POST for @WriteOperation, DELETE for @DeleteOperation) and over JMX. Like every endpoint, it must be exposed.
  - q: /actuator/beans answers 404 even though the endpoint exists. Why?
    options:
      - Because it's enabled but not exposed over HTTP
      - Because there are no beans
      - Because it requires Spring Security
      - Because beans only exists in Spring Boot 2
    answer: 0
    explain: Enabling (the endpoint exists) and exposing (it's reachable through a technology) are two separate settings. Without including it in management.endpoints.web.exposure.include, over HTTP it's as if it weren't there.
---
## @step:problem — An "OK" that lies
The load balancer asks `/legacy/status` whether the instance is fine, and `StatusController` always answers `{"status": "OK"}` with a 200.

Even if the rowers break, even if the database doesn't respond, even if memory is about to run out. And there's no way to see metrics, configuration or logs without logging into the machine.

> [!problem]
> An application in production needs to tell how it **really** is, in a format load balancers, orchestrators and monitoring systems understand.
@describe: The load balancer sends GET /legacy/status to StatusController, highlighted in red, which answers OK no matter what.

## @step:endpoints — Spring Boot Actuator
Adding **`spring-boot-starter-actuator`** brings a collection of **operational endpoints** under `/actuator`:

- `health`: the state of the application and its dependencies.
- `info`: arbitrary information (version, build, git…).
- `metrics`: Micrometer metrics (JVM, HTTP, your own metrics).
- `env`, `configprops`, `beans`, `conditions`, `mappings`, `loggers` (even to change levels on the fly), `threaddump`, `heapdump`, `prometheus`, `shutdown`…

`GET /actuator` returns a discovery page with links (`_links`) to the exposed endpoints.
@describe: The load balancer sends GET /actuator to the Actuator entry point, highlighted, from which the health, info and metrics endpoints hang.

## @step:exposure — Enabling and exposing
Two different concepts:

- **Enabled**: the endpoint exists. Almost all are; `shutdown` isn't.
- **Exposed**: it can be reached through a technology (HTTP or JMX). **Over HTTP, only `health` is exposed by default.**

```properties
management.endpoints.web.exposure.include=health,info,metrics,boxstatus
management.endpoint.health.show-details=always
```

That's why, in the test, `/actuator/beans` answers **404**: it exists, but it isn't exposed.

> [!warning]
> `include=*` exposes `env`, `heapdump` or `configprops`, which can reveal secrets. In production, expose only what you need and protect it with Spring Security (`EndpointRequest.toAnyEndpoint()`), or serve Actuator on another port with `management.server.port`.
@describe: Actuator and the health, info and metrics endpoints are highlighted: they're the only ones exposed over HTTP.

## @step:health — A custom health indicator
`/actuator/health` **aggregates** every `HealthIndicator` bean: Boot brings indicators for the database, disk space, Redis… and you add your own.

`EquipmentHealthIndicator` looks at the rowers: with 2 or more working it returns `Health.up()`, otherwise `Health.down()`, always with the `workingRowers` detail.

The component is named after the bean without the suffix: `equipmentHealthIndicator` → **`equipment`**.

> [!spring]
> Possible statuses: `UP`, `DOWN`, `OUT_OF_SERVICE` and `UNKNOWN`. For Kubernetes there are the `liveness` and `readiness` groups (`/actuator/health/readiness`).
@describe: The health endpoint calls health() on EquipmentHealthIndicator, highlighted, which checks how many rowers work.

## @step:health-status — DOWN means 503
With 6 rowers, `/actuator/health` answers **200** with `"status": "UP"` and, since `show-details=always`, the details of each component.

If only 1 rower is left, the indicator turns `DOWN`, the **aggregated status** turns `DOWN` and the HTTP response is **503 Service Unavailable**. The load balancer stops sending traffic to this instance without reading the JSON.

> [!exam]
> `DOWN` and `OUT_OF_SERVICE` → 503; `UP` and `UNKNOWN` → 200. Details are shown according to `show-details`: `never` (default), `when-authorized` or `always`.
@describe: With the rowers broken, the health endpoint, highlighted, returns 503 DOWN to the load balancer.

## @step:info — /actuator/info
`/actuator/info` gathers what the **`InfoContributor`**s provide:

- `BoxInfoContributor` adds a `box` block with the name and opening time.
- The **`info.*`** properties (`info.app.name`, `info.app.version`) appear if you enable `management.info.env.enabled=true`.
- With `spring-boot-maven-plugin` (goal `build-info`) or the git plugin, also the build version and the commit.

> [!exam]
> Since Boot 2.6, `info.*` properties are **not** published unless you enable `management.info.env.enabled`. And `info` isn't exposed over HTTP by default either.
@describe: The info endpoint, highlighted, asks BoxInfoContributor to contribute().

## @step:metrics — Metrics with Micrometer
Actuator uses **Micrometer**, a metrics facade (like SLF4J for logging). Boot already registers JVM, CPU, HTTP, connection pool metrics…, and you add your own through the **`MeterRegistry`**:

- **`Counter`**: counts things (`box.bookings`, with the `wod` tag).
- **`Timer`**: how long something takes and how often (`box.booking.time`).
- **`Gauge`**: a value that goes up and down (free spots, for instance).

`/actuator/metrics/box.bookings?tag=wod:Fran` returns Fran's counter: 2 after two bookings.

> [!spring]
> With `micrometer-registry-prometheus` on the classpath the `prometheus` endpoint appears: the same metrics, in the format Prometheus reads. Your code doesn't change.
@describe: BookingService adds one to box.bookings in the MeterRegistry, both highlighted, and the metrics endpoint queries it filtering by the wod tag.

## @step:custom — Your own endpoint
With **`@Endpoint(id = "boxstatus")`** you create an Actuator endpoint:

- **`@ReadOperation`** → `GET /actuator/boxstatus`.
- **`@WriteOperation`** → `POST`, with the parameters in a JSON body (`{"rowers": 4}`).
- **`@DeleteOperation`** → `DELETE`.

It's technology-agnostic: the same endpoint is published over HTTP and JMX, with the same exposure and security settings as the others.

> [!exam]
> A new `@Endpoint` is **not** exposed over HTTP until you include it in `management.endpoints.web.exposure.include`. For web-only endpoints there's `@WebEndpoint`.
@describe: Actuator sends GET and POST to the custom boxstatus endpoint, highlighted.

## @step:recap — Recap
- **`spring-boot-starter-actuator`** → endpoints under `/actuator`.
- **Enabled ≠ exposed**; over HTTP only `health` by default (`management.endpoints.web.exposure.include`).
- **Health**: custom `HealthIndicator`s, aggregated status, `DOWN` → 503, `show-details`.
- **Info**: `InfoContributor` and `info.*` (with `management.info.env.enabled`).
- **Metrics**: Micrometer (`Counter`, `Timer`, `Gauge`, tags).
- **`@Endpoint`** + `@ReadOperation`/`@WriteOperation`/`@DeleteOperation`.

> [!key-idea]
> Actuator turns your application into something you can operate: it tells how it is, what it's doing and how it's configured.
@describe: Final view: Actuator with its endpoints, the custom endpoint, the health indicator, the info contributor, the MeterRegistry and, below, the rowers and BookingService.
