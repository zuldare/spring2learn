---
title: "AOP: advice types"
summary: A payment at the box has a before, an after when it works, an after when it fails and a "whatever happens". Each moment has its advice. Learn the five of them, the order they run in, what each one can do and how to order several aspects.
minutes: 14
level: intermediate
recap:
  intent: "An advice is an aspect's code, and its type decides when it runs relative to the method: before (`@Before`), after a normal return (`@AfterReturning`), after a throw (`@AfterThrowing`), always (`@After`) or wrapping it (`@Around`). Only `@Around` controls whether the method runs and what it returns."
  pieces:
    - "`@Before`: before; can only prevent the call by throwing an exception"
    - "`@AfterReturning(pointcut = …, returning = \"r\")`: after a normal return; sees the result"
    - "`@AfterThrowing(pointcut = …, throwing = \"ex\")`: after a throw; sees the exception but doesn't stop it"
    - "`@After`: always, like a `finally`"
    - "`@Around` + `ProceedingJoinPoint.proceed()`: wraps the call, can change arguments, result and exceptions"
    - "`@Order(n)` (or `Ordered`) on the aspect class: precedence between aspects"
  remember:
    - "Inside one aspect precedence is `@Around` → `@Before` → `@After` → `@AfterReturning` → `@AfterThrowing`, but `@After` runs **after** `@AfterReturning`/`@AfterThrowing` (`finally` semantics)"
    - "Lower `@Order` value = higher precedence = first on the way in and last on the way out"
    - "`@Around` must return `Object` and **return the result of `proceed()`**"
    - "`@Around` can call `proceed()` zero, one or several times (retries) and with other arguments: `proceed(args)`"
    - "Advice parameters are bound by name with `args(...)`, `returning`, `throwing`, `@annotation(param)`"
    - "A `JoinPoint` can be the first parameter of any advice; `ProceedingJoinPoint`, only in `@Around`"
  traps:
    - "If an `@Around` doesn't return what `proceed()` gives, the caller gets `null` (or an error if the type is primitive)"
    - "If an `@Around` doesn't call `proceed()`, the real method never runs"
    - "`@AfterThrowing` doesn't swallow the exception: it keeps propagating; recovering requires `@Around`"
    - "The parameter type of `@AfterThrowing`/`@AfterReturning` filters: if it doesn't match, the advice doesn't run"
    - "If a `@Before` throws, neither the method nor that aspect's `@After*` advice runs"
  related:
    - aop-concepts
    - transactions
    - tx-propagation
quiz:
  - q: Which advice type can prevent the method from running without throwing an exception and return another value instead?
    options:
      - "@Before"
      - "@AfterReturning"
      - "@Around"
      - "@After"
    answer: 2
    explain: Only @Around decides whether to call proceed(). It can skip it and return something else (a cached value, for instance). @Before can only prevent it by throwing an exception.
  - q: "An @Around calls `pjp.proceed();` but ends with `return null;`. The intercepted method returns a String. What does the caller get?"
    options:
      - The original String, Spring recovers it on its own
      - "null"
      - A compile-time error
      - An empty string
    answer: 1
    explain: The @Around is what returns the value to the caller. If it doesn't return proceed()'s result, that result is lost. With a primitive type, returning null causes a runtime exception.
  - q: The method throws CardDeclinedException and there's an @AfterThrowing(throwing = "ex") with a CardDeclinedException parameter. What happens to the exception?
    options:
      - The advice catches it and the caller gets null
      - The advice doesn't run, because the exception has already been thrown
      - Spring wraps it in an AopInvocationException
      - The advice runs and the exception keeps propagating to the caller
    answer: 3
    explain: "@AfterThrowing is for reacting (logging, alerting, translating by throwing another one), not for recovering. To swallow it or return a default value you need @Around."
  - q: Within one aspect there are @Around, @Before, @AfterReturning and @After on the same method, which completes normally. In what order do they run?
    options:
      - "@Before → @Around → method → @After → @AfterReturning"
      - "@Around (in) → @Before → method → @AfterReturning → @After → @Around (out)"
      - "@Around (in) → @Before → method → @After → @AfterReturning → @Around (out)"
      - The order is undefined within an aspect
    answer: 1
    explain: Since Spring 5.2.7 the order within an aspect is fixed. @After behaves like a finally, so it runs after @AfterReturning (or @AfterThrowing). The example test checks this exact order.
  - q: OuterAspect has @Order(1) and PaymentAspect @Order(2), and both have an @Around on charge(). Which runs first on the way in?
    options:
      - OuterAspect, because the lower value has higher precedence and wraps the other
      - PaymentAspect, because the higher value wins
      - Whichever was registered first as a bean
      - Both at once, on different threads
    answer: 0
    explain: Higher precedence means more outer. The @Order(1) one goes in first and comes out last, like the layers of an onion.
  - q: In which advice can you declare a ProceedingJoinPoint parameter?
    options:
      - In any of them
      - Only in @Around
      - Only in @Before and @After
      - In none; only JoinPoint exists
    answer: 1
    explain: ProceedingJoinPoint adds proceed(), which only makes sense when the advice wraps the call. The other advice types can take a plain JoinPoint to look at the signature, arguments or target object.
---
## @step:problem — Four moments around a payment
Charging at the box has several things around the logic:

- **Before**: check the amount is positive.
- **If it works**: record the receipt sent.
- **If it fails**: raise an alert.
- **Whatever happens**: mark the operation as finished.

`ManualPaymentService` does it with an `if`, a `try`, a `catch` and a `finally` in the method itself. And it would have to be repeated in every payment method.

> [!problem]
> Each "moment" of the `try/catch/finally` is a cross-cutting concern. AOP has an advice type for each one.
@describe: The athlete sends POST payment to PaymentController, which calls charge() on ManualPaymentService, highlighted in red.

## @step:before — @Before: before the method
`@Before` runs **before** the real method is called. With `args(athlete, amount)` in the pointcut, Spring passes the arguments **by name** as advice parameters.

What it can and can't do:

- It can read arguments and throw an exception. **Throwing is the only way to prevent the call**.
- It can't change the arguments or the result.

> [!exam]
> If the `@Before` throws, the method doesn't run and neither do that aspect's `@After`, `@AfterReturning` or `@AfterThrowing`: the exception leaves before reaching them. The `aBeforeAdviceThatThrowsStopsTheCall` test proves it.
@describe: The proxy sits in front of PaymentService; below, @Before, highlighted, receives the athlete and amount arguments from the proxy.

## @step:after — @AfterReturning, @AfterThrowing and @After
Three advice types for the way out:

- **`@AfterReturning(returning = "receipt")`**: only if the method **returns normally**. It receives the result but can't replace it (it can mutate it if the object is mutable).
- **`@AfterThrowing(throwing = "ex")`**: only if the method **throws**. The **parameter type filters**: with `CardDeclinedException ex`, other exceptions don't trigger it. The exception **keeps propagating**.
- **`@After`**: **always**, success or failure, like a `finally`. It sees neither the result nor the exception.

> [!warning]
> The name in `returning`/`throwing` must match the method parameter's name. Otherwise startup fails.
@describe: @AfterReturning, @AfterThrowing and @After, highlighted to the right of the proxy. The receipt packet travels from the proxy to @AfterReturning.

## @step:around — @Around: the most powerful
`@Around` **wraps** the call. It receives a `ProceedingJoinPoint` and decides:

- **Whether** to call the method (`pjp.proceed()`), **how many times** and **with which arguments** (`pjp.proceed(newArgs)`).
- **What to return** to the caller: `proceed()`'s result or something else.
- **What to do with exceptions**: let them through, swallow them or change them.

That's why transactions, caching and metrics use it. The example times the call with a `try/finally` around `proceed()`.

> [!exam]
> Two classic mistakes: **not returning** `proceed()`'s result (the caller gets `null`) and **not calling** `proceed()` (the method doesn't run). The rule: use the least powerful advice that does the job; `@Around` only when you really need to wrap.
@describe: @Around, highlighted on the left, receives proceed() from the proxy: it's the advice that decides whether and how the call continues.

## @step:success — A payment that works
`POST /api/payments?athlete=Ana&amount=79`. The test compares the trace with the exact order:

`outer in` → `around in` → `before` → **`target`** → `afterReturning` → `after` → `around out` → `outer out`.

Notice two things:

- Within an aspect, `@Around` goes in before `@Before`.
- `@After` comes **after** `@AfterReturning`. Since Spring 5.2.7, precedence within an aspect is `@Around`, `@Before`, `@After`, `@AfterReturning`, `@AfterThrowing`, but `@After`, being a *finally*, runs last on the way out.
@describe: Packets travel along the chain: POST payment to the controller, charge() to the proxy and from the proxy to the target, and receipt towards @AfterReturning.

## @step:failure — A payment that fails
Zoe's card is blocked and the method throws `CardDeclinedException`:

`outer in` → `around in` → `before` → `target` → **`afterThrowing`** → `after` → `around out` → `outer out`.

There's no `afterReturning`, and the exception **reaches the controller**, which answers 402. `@AfterThrowing` only watched.

> [!key-idea]
> `@AfterThrowing` to react; `@Around` (with `try/catch`) to recover.
@describe: @AfterThrowing and @After, highlighted: the CardDeclined packet travels from the proxy to @AfterThrowing and the exception goes on its way.

## @step:order — Several aspects: @Order
`OuterAspect` also has an `@Around` on `charge()`. With several aspects on the same method, the order is set by **`@Order`** on the aspect class (or by implementing `Ordered`):

- **Lower value = higher precedence** = more outer: it goes in **first** and comes out **last**.
- Without `@Order`, the order between aspects is **undefined**.

> [!exam]
> `@Order` goes on the aspect **class**, not on the advice methods. To order two advices of the same type precisely, put them in separate aspects.
@describe: The outer aspect with @Order(1), highlighted on the left, receives the @Order(1) packet from the proxy: it wraps all the other advice.

## @step:retry — @Around calls proceed() several times
The payment gateway is flaky: the first two calls out of every three time out. `RetryAspect` fixes it without touching `GatewayClient`:

- It calls `proceed()` inside a loop.
- If `TransientGatewayException` is thrown, it tries again, up to 3 times.
- On the third failure, it rethrows the exception.

Whoever calls `send()` gets `ok` and never learns about the two failures. The test checks it by counting 3 real calls.

> [!spring]
> That's what `@Retryable` does (Spring Retry, and since Spring Framework 7 also a core `@Retryable`), with an `@Around` inside.
@describe: In the GatewayClient proxy, RetryAspect, highlighted, calls proceed() three times; the gateway answers timeout, timeout and ok.

## @step:recap — Recap
- **`@Before`**: before; prevents the call only by throwing.
- **`@AfterReturning`**: after a normal return, sees the result. **`@AfterThrowing`**: after a throw, sees the exception and doesn't stop it. **`@After`**: always.
- **`@Around`**: wraps; decides whether, how many times and what to return. Always `return pjp.proceed()`.
- **Order**: within an aspect, `Around` → `Before` → method → `AfterReturning`/`AfterThrowing` → `After`. Between aspects, `@Order` (lower = more outer).

> [!key-idea]
> Pick the weakest advice that solves your problem: it's harder to get wrong.
@describe: Final view: controller, proxy and PaymentService on top; below, the six advices, the incoming ones on the left and the outgoing ones on the right.
