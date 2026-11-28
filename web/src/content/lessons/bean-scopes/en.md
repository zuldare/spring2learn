---
title: Bean scopes
summary: The box leaderboard is one for everybody, but each athlete needs their own timer. Choose each bean's scope, find out why a prototype inside a singleton freezes and how ObjectProvider, @Lookup and scoped proxies fix it.
minutes: 13
level: intermediate
recap:
  intent: The scope says how many instances of a bean the container creates and how long they live. Singleton (the default) is one per container; prototype, a new one each time it's requested; request and session, one per HTTP request or session.
  pieces:
    - "`@Scope(\"singleton\" | \"prototype\" | \"request\" | \"session\" | \"application\")` or the constants in `ConfigurableBeanFactory` and `WebApplicationContext`"
    - "`@RequestScope`, `@SessionScope`, `@ApplicationScope`: shortcuts that already set `proxyMode = TARGET_CLASS`"
    - "`ObjectProvider<T>` (or `jakarta.inject.Provider<T>`): asks the container for the bean on every use"
    - "`@Lookup`: Spring overrides a method so it returns a fresh bean"
    - "`@Lazy`: delays the creation of a singleton until it's used"
  remember:
    - "Singleton = one instance **per container** (not per JVM, like the GoF Singleton pattern)"
    - Singletons are created when the context starts; prototypes, when requested
    - A singleton with mutable state must be thread-safe; ideally it has no state at all
    - "The container doesn't manage the end of a prototype: it calls neither `@PreDestroy` nor `destroy-method`"
    - "request, session and application only exist in a web context"
    - "To put a short-lived bean into a long-lived one, inject a **proxy** (`proxyMode`) or an `ObjectProvider`"
  traps:
    - "Injecting a prototype into a singleton through the constructor creates it **only once**: the singleton always uses the same one"
    - "`@Scope(\"request\")` without `proxyMode` injected into a singleton fails at startup: there's no active request"
    - "Closing the context doesn't destroy prototypes"
    - "`@Lazy` on the class only delays creation; if a non-lazy bean injects it, it's still created at startup (unless the injection point is `@Lazy` too)"
  related:
    - ioc-container
    - bean-lifecycle
    - aop-concepts
quiz:
  - q: What is the default scope of a Spring bean and what does it mean?
    options:
      - prototype; a new instance for each injection
      - singleton; one instance per Spring container
      - singleton; one instance per JVM
      - request; one instance per HTTP request
    answer: 1
    explain: Spring's singleton is one instance per ApplicationContext. If you start two contexts in the same JVM, each has its own, unlike the GoF Singleton pattern.
  - q: CoachBoard (singleton) receives a WodTimer (prototype) through its constructor. How many WodTimer objects will CoachBoard use over the application's lifetime?
    options:
      - One; it was injected when the singleton was created and is never requested again
      - One per call to its methods
      - None; a prototype can't be injected into a singleton
      - One per thread
    answer: 0
    explain: Injection happens only once, when the singleton is created. To get a new one each time you have to ask the container again, with ObjectProvider, Provider, @Lookup or a scoped proxy.
  - q: You close the context with close(). Which beans get their @PreDestroy method called?
    options:
      - All beans, whatever their scope
      - Only prototypes
      - Only singletons (and beans of scopes that manage their destruction)
      - None; @PreDestroy is only called when the JVM stops
    answer: 2
    explain: The container creates prototypes, configures them and hands them to the client, and from then on forgets about them. Cleaning them up is the job of whoever requested them.
  - q: A TraceController singleton injects a @Scope("request") bean without proxyMode. What happens when the web application starts?
    options:
      - It works; Spring creates the request bean at startup
      - Spring automatically switches the scope to singleton
      - null is injected until the first request arrives
      - It fails, because when the singleton is created there's no active request to take the bean from
    answer: 3
    explain: Without a proxy, Spring tries to resolve the request bean at startup and there's no request in progress (it throws an exception along the lines of "Scope 'request' is not active"). With proxyMode = TARGET_CLASS, or with @RequestScope, a proxy is injected that looks up the current request's bean on every call.
  - q: What does @Lookup do on an abstract method `protected abstract WodTimer newTimer()`?
    options:
      - Looks for the WodTimer bean on the classpath at compile time
      - Spring generates a subclass that implements the method so it returns the container's WodTimer bean on every call
      - Marks the method as optional
      - Turns the class into a prototype
    answer: 1
    explain: It's "method injection". Spring overrides the method with CGLIB and each call does getBean(WodTimer.class); if the bean is a prototype, you get a new one each time.
  - q: LazyReport carries @Lazy and nobody injects it. When is it created?
    options:
      - The first time someone asks the container for it
      - When the context starts, like every singleton
      - Never; @Lazy beans must be created by hand
      - Every time it's requested, because @Lazy implies prototype
    answer: 0
    explain: "@Lazy doesn't change the scope, only when the singleton is created. Careful: if a non-lazy bean injects it, it's created at startup to satisfy that dependency, unless the injection point is also @Lazy (then a lazy proxy is injected)."
---
## @step:singleton — One leaderboard for everybody
`Leaderboard` stores each athlete's best time. There must be **just one**, shared by the whole box. That's the default behaviour: **singleton**.

- One instance **per container**, created at startup.
- Every bean that injects it gets the same one.
- Every request (and every thread) uses it at the same time.

> [!warning]
> If a singleton has changing state, it must be **thread-safe**. That's why `Leaderboard` uses a `ConcurrentHashMap`. Ideally a service doesn't keep per-request state in its fields at all.
@describe: The athlete sends record() to Leaderboard, highlighted inside the context: a single shared leaderboard.

## @step:prototype — A timer for each athlete
The timer (`WodTimer`) is different: it stores **when one particular athlete started**. If it were a singleton, the second athlete would overwrite the first one's start time.

With `@Scope("prototype")` (or the constant `ConfigurableBeanFactory.SCOPE_PROTOTYPE`), the container creates **a new instance every time** someone asks for it, either with `getBean()` or by injecting it.

> [!key-idea]
> Singleton for shared things without conversational state (services, repositories). Prototype for objects with their own state that must not be shared.
@describe: Three timers, WodTimer #1, #2 and #3, highlighted in amber: each request to the container creates a new one.

## @step:no-destroy — Nobody cleans up prototypes
The test asks for two timers and checks they're different. Then it closes the context… and `@PreDestroy` **isn't called** on either of them.

For a prototype, the container creates the object, configures it (injects dependencies, calls `@PostConstruct`) and hands it to whoever asked. From then on it **keeps no reference**: it can't know when you'll stop using it.

> [!exam]
> "The container doesn't manage the complete lifecycle of a prototype" is almost literally the answer they want. If it holds resources to release, cleanup is the client's job.
@describe: The three timers are still in the context, not highlighted: when the container closes, none of them receives the destroy callback.

## @step:trap — Trap: a prototype inside a singleton
`CoachBoard` is a singleton and receives a `WodTimer` through its constructor. It looks like each athlete will get their own timer, but no:

- Injection happens **once**, when `CoachBoard` is created.
- From then on, `timerForNextAthlete()` **always returns the same** object.

The prototype scope means "a new one every time **the container is asked**", and the singleton only asked once.

> [!exam]
> It's one of the most repeated scope questions. The answer: you have to ask the container again on every use (next step).
@describe: CoachBoard and WodTimer #1, highlighted. An only once packet goes from the timer to the singleton: it was injected a single time.

## @step:provider — ObjectProvider: ask every time
`HeatService` doesn't inject a timer but an **`ObjectProvider<WodTimer>`**: a handle to ask the container for timers whenever it wants.

Each `timers.getObject()` is a miniature `getBean()`, so every athlete gets a new one (#2, #3…). It also has `getIfAvailable()` and `getIfUnique()` for optional dependencies.

> [!spring]
> `jakarta.inject.Provider<T>` does the same with the JSR-330 standard. You'll see both on the exam. The "ugly" alternative would be injecting the `ApplicationContext` and calling `getBean()`, which couples your class to Spring.
@describe: HeatService, highlighted, sends getObject() twice and gets two different timers, WodTimer #2 and #3, also highlighted.

## @step:lookup — @Lookup: method injection
Another way, without Spring's API in your code: declare a method (it can be abstract) returning the type you want and annotate it with **`@Lookup`**.

Spring generates a subclass (CGLIB again) that **implements that method** so it calls `getBean(WodTimer.class)` every time. It's called *method injection*.

> [!warning]
> Since there's a CGLIB subclass, the class can't be `final` and the method can't be `private`. `@Lookup` doesn't work on beans created with `@Bean` (there Spring doesn't control instantiation).
@describe: LookupHeatService, highlighted, sends newTimer() twice and receives WodTimer #2 and WodTimer #3.

## @step:request-scope — request and session: a proxy in front
In a web application there are scopes tied to HTTP: **request** (one per request), **session** (one per session), **application** (one per `ServletContext`).

`RequestTrace` is `@RequestScope`: each request has its own identifier. But `TraceController` is a singleton created at startup, when there's no request. What gets injected into it?

A **proxy**. `@RequestScope` is equivalent to `@Scope(value = "request", proxyMode = ScopedProxyMode.TARGET_CLASS)`. The controller keeps the proxy and, on each call to `id()`, the proxy looks up the `RequestTrace` **of the current request**.

> [!exam]
> With a bare `@Scope("request")`, without `proxyMode`, injecting it into a singleton **fails at startup** ("Scope 'request' is not active"). The `@RequestScope` and `@SessionScope` shortcuts already bring the proxy.
@describe: The athlete sends GET /api/trace to TraceController; the RequestTrace proxy, highlighted, passes id() to request 1's object. Request 2's object waits on the right.

## @step:lazy — @Lazy: create on first use
Singletons are created at startup, so errors show up early. But an expensive bean that's rarely used (a monthly report) can wait: **`@Lazy`** delays its creation until someone asks for it.

- `@Lazy` doesn't change the scope: it's still a singleton.
- If another bean that is **not** lazy injects it, it's created at startup to satisfy the dependency… unless the injection point is also `@Lazy`, in which case Spring injects a lazy proxy.

> [!spring]
> In Spring Boot you can make every bean lazy with `spring.main.lazy-initialization=true`. It starts faster, but configuration errors appear late.
@describe: LazyReport, highlighted in amber, appears in the context next to other beans: it's only created the first time someone asks for it.

## @step:recap — Recap
- **singleton** (default): one per container, created at startup, shared; best without state.
- **prototype**: a new one per request to the container; Spring doesn't destroy it.
- **request / session / application**: web only, and with a **proxy** if injected into something longer-lived.
- **Prototype in a singleton**: it freezes. Fixes: `ObjectProvider`/`Provider`, `@Lookup`, scoped proxy.
- **`@Lazy`**: same scope, created on first use.

> [!key-idea]
> The scope answers one question: how long should this state live and who shares it?
@describe: Final view: CoachBoard, HeatService and TraceController on top, the three timers below and the RequestTrace proxy on the right.
