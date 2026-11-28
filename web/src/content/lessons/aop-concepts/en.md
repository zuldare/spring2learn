---
title: "AOP: concepts and pointcuts"
summary: The audit line was copied into every method of every box service. Move it to an aspect, learn the AOP vocabulary the exam asks about, how to read pointcut expressions, and why a JDK proxy isn't the same as a CGLIB one.
minutes: 15
level: intermediate
recap:
  intent: Aspect-oriented programming separates cross-cutting concerns (auditing, security, transactions, metrics) from business code. An aspect says what to do (advice) and where (pointcut); Spring AOP applies it at runtime by wrapping beans in proxies.
  pieces:
    - "`@Aspect` + `@Component`: the class holding advice (without `@Component` the scan doesn't find it)"
    - "`@EnableAspectJAutoProxy`: enables aspects in plain Spring; Spring Boot does it on its own"
    - "`@Pointcut(\"expression\")` on an empty method: a reusable named pointcut"
    - "Designators: `execution`, `within`, `@annotation`, `args`, `bean`, `this`, `target`, `@within`"
    - "`JoinPoint`: gives access to `getSignature()`, `getArgs()`, `getTarget()`, `getThis()`"
  remember:
    - "Vocabulary: **join point** (an execution point, in Spring always a method execution), **pointcut** (expression choosing join points), **advice** (the code that runs), **aspect** (pointcut + advice), **target** (real object), **proxy** (wrapper), **weaving** (applying aspects)"
    - "Spring AOP weaves at **runtime** with proxies; full AspectJ can weave at compile or load time"
    - "`execution([modifiers] returnType [type.]method(params) [throws])`: `*` = anything in one segment; `..` = any number of parameters or subpackages"
    - "Pointcuts are combined with `&&`, `||` and `!`"
    - "With an interface, plain Spring creates a **JDK proxy** (implements the interfaces); without one, **CGLIB** (subclass). Spring Boot always uses CGLIB by default"
  traps:
    - "Internal calls (`this.method()`) don't go through the proxy: the advice doesn't run"
    - "`private` or `final` methods (and `final` classes with CGLIB) can't be intercepted"
    - "With a JDK proxy the bean isn't of the concrete class: `getBean(MembershipService.class)` fails; ask for it by interface"
    - "`@Aspect` isn't a stereotype: without `@Component` (or a `@Bean`) the aspect doesn't exist"
    - "Spring AOP only intercepts Spring beans; an object created with `new` has no proxy"
  related:
    - aop-advice
    - bean-lifecycle
    - transactions
quiz:
  - q: In AOP terminology, what is a pointcut?
    options:
      - The code that runs before or after the method
      - An expression that selects the join points where an advice applies
      - The real object behind the proxy
      - The process of applying aspects
    answer: 1
    explain: The advice is the what (the code), the pointcut is the where (the expression), the aspect brings them together and weaving is the process of applying them. In Spring AOP, join points are always method executions.
  - q: "Which methods does execution(* com.box.service.*.*(..)) select?"
    options:
      - Any method, with any return type and any parameters, of any class in the com.box.service package (no subpackages)
      - Only parameterless methods in com.box.service
      - Any method in com.box.service and all its subpackages
      - Only methods returning void
    answer: 0
    explain: The first * is the return type; service.* is any class in the package; the next * is any method and (..) any number of parameters. Including subpackages would require service..*.*(..).
  - q: bookBoth() calls this.book() twice. A @Before applies to all public methods of the service. How many times does the advice run when the controller calls bookBoth()?
    options:
      - Three, once per method
      - Once, only for bookBoth(); calls through this don't go through the proxy
      - Never
      - Twice, only for the book() calls
    answer: 1
    explain: The controller talks to the proxy, which runs the advice and delegates to the real object. Inside the real object, this.book() is a plain Java call that doesn't go back through the proxy.
  - q: In a Spring application without Boot and with @EnableAspectJAutoProxy, MembershipService implements the Renewals interface and an aspect intercepts it. What happens with getBean(MembershipService.class)?
    options:
      - It returns the proxy, because it's a subclass of MembershipService
      - It returns the real object without a proxy
      - It returns null
      - It throws NoSuchBeanDefinitionException; the JDK proxy implements Renewals but isn't a MembershipService
    answer: 3
    explain: By default (proxyTargetClass = false), if the bean implements an interface Spring creates a JDK dynamic proxy, which only implements those interfaces. With proxyTargetClass = true, or in Spring Boot, CGLIB is used and it would work.
  - q: Which statement about Spring AOP is FALSE?
    options:
      - It weaves aspects at runtime using proxies
      - It only intercepts method executions of Spring beans
      - It can intercept field access and constructor execution
      - It uses AspectJ pointcut syntax
    answer: 2
    explain: Intercepting fields or constructors requires full AspectJ (compile-time or load-time weaving). Spring AOP uses AspectJ's syntax and annotations, but only for method executions through a proxy.
  - q: A class is annotated with @Aspect but not with @Component, and no @Bean registers it. What happens?
    options:
      - Spring detects it anyway when scanning
      - The aspect isn't applied, because it isn't a bean
      - Startup fails
      - It only applies to beans in the same package
    answer: 1
    explain: "@Aspect is processed by the auto-proxy creator, but only on existing beans. @Aspect isn't meta-annotated with @Component, so the scan ignores it."
---
## @step:problem — The same line in every method
Auditing: the box wants to record every operation of its services (who booked, who cancelled, who renewed). The first version adds an `audit.add(...)` line **at the start of every method**.

It works, but that line is repeated in `book`, in `cancel`, in `MembershipService`, in `PaymentService`… and it's mixed with the business logic.

> [!problem]
> Auditing is a **cross-cutting concern**: it cuts across many classes that have nothing else in common. Like security, transactions or metrics.
@describe: The athlete sends POST booking to the controller, which calls book() on LoggingBookingService, highlighted in red: auditing is mixed with business logic.

## @step:vocabulary — The AOP vocabulary
AOP moves that code somewhere else. Before any code, the vocabulary (it shows up on the exam almost word for word):

- **Join point**: a point in execution where you can step in. In Spring AOP, always **a method execution**.
- **Pointcut**: an expression that **chooses** join points ("every public method of the services").
- **Advice**: the **code** that runs at those points, and when (before, after, around).
- **Aspect**: the module bringing pointcuts and advice together.
- **Target**: the real object, `BookingService`, which now only has business logic.
- **Proxy**: the object Spring puts in front of the target to run the advice.
- **Weaving**: the process of applying aspects. Spring does it **at runtime, with proxies**.

> [!key-idea]
> Advice = what and when. Pointcut = where. Aspect = both together.
@describe: Inside the context, the controller, the BookingService proxy and the BookingService target; below, AuditAspect. The proxy and the aspect are highlighted.

## @step:aspect — An aspect with @Aspect
`AuditAspect` is an ordinary class with two annotations:

- **`@Aspect`**: it holds advice.
- **`@Component`**: it must be a bean. `@Aspect` is **not** a stereotype, so without `@Component` (or a `@Bean`) the scan doesn't register it.

Its `audit(JoinPoint jp)` method carries **`@Before(...)`**: it will run before every method matching the pointcut. The `JoinPoint` tells it which method (`getSignature()`) and with which arguments (`getArgs()`).

> [!spring]
> In plain Spring you need **`@EnableAspectJAutoProxy`** on a configuration class. Spring Boot turns it on by itself as soon as it finds AspectJ on the classpath (here, `spring-boot-starter-aspectj`).
@describe: AuditAspect, highlighted, sends add() to AuditLog. Above, the controller, proxy and BookingService flow.

## @step:pointcuts — Named pointcuts
You can write the expression inside `@Before`, but it's better to **name** it with `@Pointcut` on an empty method and reuse it:

- `serviceLayer()`: `execution(public * com.spring2learn.box.aop.service.*Service.*(..))`.
- `tracked()`: `@annotation(com.spring2learn.box.aop.Tracked)`, any method with that annotation.
- `serviceCallFor(athlete)`: combines with `&&` and **binds** the first argument with `args(athlete, ..)`.

Advice refers to them by their full name: `@Before("com.spring2learn.box.aop.aspect.BoxPointcuts.serviceLayer()")`.
@describe: BoxPointcuts, highlighted, sends serviceLayer() to AuditAspect: the aspect uses the named pointcut.

## @step:expressions — Reading an execution expression
The anatomy: `execution(modifiers? return declaring-type?.method(params) throws?)`. Parts marked `?` are optional.

- `*` = anything in **one** segment (a type, a name, a package).
- `..` = **any number**: of parameters in `(..)`, of subpackages in `com.box..*`.
- `(String, String)` requires exactly those parameters; `(String)` doesn't match a two-parameter method.

Other common designators: `within(package..*)` (everything in a package), `@annotation(Annotation)`, `bean(*Service)` (by bean name, Spring only), `args(...)`, `this(Type)` (the proxy) and `target(Type)` (the real object).

> [!exam]
> The test checks each expression with `AspectJExpressionPointcut.matches(...)`. On the exam you'll get expressions like these and be asked whether a given method matches. Watch the return type, the packages (`.*` versus `..*`) and the parameters.
@describe: BoxPointcuts stays highlighted while the code shows which methods match each expression.

## @step:request — The request goes through the proxy
Follow `POST /api/bookings`:

1. The controller calls `book()`… on the **proxy** (that's what Spring injected).
2. The proxy sees that `book` matches `serviceLayer()` and runs the **`@Before`**: the line is recorded.
3. The proxy calls `book()` on the **target**, which returns the booking.

The test confirms the result, the audit line and that the bean is a **CGLIB** proxy: `BookingService` implements no interface, so Spring creates a subclass.
@describe: Packets travel along the chain: POST booking to the controller, book() to the proxy, @Before towards AuditAspect and book() from the proxy to the BookingService target.

## @step:self-invocation — Trap: this skips the proxy
`bookBoth()` calls `this.book()` twice. From the controller, the proxy intercepts `bookBoth()` and the advice runs **once**.

But the two internal calls happen **inside the target**: `this` is the real object, not the proxy, so the advice **doesn't run** for them.

> [!exam]
> It's AOP trap number one (and `@Transactional`'s, `@Cacheable`'s, `@Async`'s…). `private` and `final` methods aren't intercepted either, nor objects created with `new` outside the container.
@describe: The bookBoth() packet goes from the proxy to BookingService, highlighted: the internal book() calls stay inside the target.

## @step:jdk-cglib — JDK proxy or CGLIB proxy
`MembershipService` does implement an interface, `Renewals`. In plain Spring (`proxyTargetClass = false`, the default of `@EnableAspectJAutoProxy`):

- With an interface → **JDK dynamic proxy**: a new object that **implements the same interfaces** but doesn't extend your class.
- Without one → **CGLIB**: a **subclass** of your class.

Consequence: `getBean(MembershipService.class)` **fails** (the proxy isn't a `MembershipService`) and you must ask for it as `Renewals`. Also, the `JoinPoint` reports the interface method (`Renewals.renew`).

> [!exam]
> Spring Boot sets `spring.aop.proxy-target-class=true` by default: **always CGLIB**, interface or not. That's why in Boot you can inject the concrete class (`BootProxyTest` checks it).
@describe: The controller sends renew() to the JDK proxy, highlighted together with the Renewals interface: the proxy and MembershipService implement Renewals, but the proxy isn't a MembershipService.

## @step:recap — Recap
- **AOP** separates cross-cutting concerns: aspect = pointcut (where) + advice (what and when).
- **Spring AOP** = runtime proxies, method executions of beans only.
- **`@Aspect` + `@Component`**, and `@EnableAspectJAutoProxy` outside Boot.
- **`execution(...)`**: `*` one segment, `..` any number.
- **Traps**: `this`, `private`/`final`, and JDK proxy (Spring) versus CGLIB (Boot).

> [!key-idea]
> If something "magic" doesn't happen when your method is called, first ask whether the call went through the proxy.
@describe: Final view: controller, proxy and BookingService on top; AuditAspect with its pointcuts and the AuditLog below.
