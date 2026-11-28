---
title: Bean lifecycle
summary: The box door controller tried to open in its constructor, before it had a clock. Walk through the phases every bean goes through, from recipe to destruction, and the exact callback order the exam asks about.
minutes: 14
level: intermediate
recap:
  intent: "Spring creates every bean in a fixed order: first it adjusts the recipes (BeanFactoryPostProcessor), then it instantiates, injects, calls the Aware interfaces, passes the bean through the BeanPostProcessors before and after initializing it and, on shutdown, destroys it. Knowing what happens in each phase tells you where to put things."
  pieces:
    - "`BeanFactoryPostProcessor`: modifies **definitions** before beans are created (e.g. `PropertySourcesPlaceholderConfigurer`)"
    - "`BeanPostProcessor`: `postProcessBeforeInitialization` and `postProcessAfterInitialization`, for **every** bean"
    - "Initialization: `@PostConstruct` → `InitializingBean.afterPropertiesSet()` → `@Bean(initMethod)`"
    - "Destruction: `@PreDestroy` → `DisposableBean.destroy()` → `@Bean(destroyMethod)`"
    - "`Aware` interfaces: `BeanNameAware`, `BeanFactoryAware`, `ApplicationContextAware`"
  remember:
    - "Full order: definitions → BFPP → constructor → injection → Aware → BPP before → init (`@PostConstruct`, `afterPropertiesSet`, `initMethod`) → BPP after → ready → destruction (`@PreDestroy`, `destroy`, `destroyMethod`)"
    - "In the constructor there's no setter or field injection yet: startup work goes in `@PostConstruct`"
    - "`@PostConstruct` is run by a BeanPostProcessor (`CommonAnnotationBeanPostProcessor`); `@Autowired`, by another (`AutowiredAnnotationBeanPostProcessor`)"
    - "AOP and `@Transactional` proxies are created in `postProcessAfterInitialization`: the context keeps the proxy, not your object"
    - "`@Bean` methods returning BFPPs (and preferably BPPs) are declared `static`"
    - "`@PostConstruct` and `@PreDestroy` come from Jakarta (`jakarta.annotation`), not from Spring"
  traps:
    - "A BFPP works with definitions, not instances: if it calls `getBean()` it creates beans too early and they skip the BPPs"
    - "Prototypes don't get destruction callbacks"
    - "With `@Bean`, a public `close()` or `shutdown()` method is used as an **inferred** destroy method even if you don't declare it"
    - "Calling startup logic from the constructor with setter dependencies gives a `NullPointerException`"
  related:
    - java-config
    - bean-scopes
    - aop-concepts
quiz:
  - q: In what order are the initialization methods of a bean that uses all three mechanisms called?
    options:
      - initMethod → afterPropertiesSet → @PostConstruct
      - "@PostConstruct → afterPropertiesSet → initMethod"
      - afterPropertiesSet → @PostConstruct → initMethod
      - The order is undefined
    answer: 1
    explain: First the annotation (processed by a BeanPostProcessor in the "before initialization" phase), then the InitializingBean interface and finally the method declared in @Bean(initMethod). Destruction follows the same pattern, annotation, interface and declared method.
  - q: What sets a BeanFactoryPostProcessor apart from a BeanPostProcessor?
    options:
      - Nothing, one is an alias of the other
      - The BFPP only works in Spring Boot
      - The BPP runs once and the BFPP once per bean
      - The BFPP works on bean definitions before any bean is created; the BPP works on each instance, before and after its initialization
    answer: 3
    explain: A BFPP modifies the "recipes" (properties, scope, ${…} placeholders). A BPP receives each object once created and can modify it or replace it, for example with a proxy.
  - q: In which phase does Spring create the proxy for a bean with @Transactional methods?
    options:
      - In the bean's constructor
      - In a BeanFactoryPostProcessor
      - In a BeanPostProcessor's postProcessAfterInitialization
      - At compile time, with a Maven plugin
    answer: 2
    explain: AOP auto-proxy creators are BeanPostProcessors that, after the bean is initialized, return a proxy in its place. That's why what gets injected is the proxy.
  - q: "A bean receives its Clock through an @Autowired setter and calls LocalTime.now(clock) in its constructor. What happens?"
    options:
      - It works, Spring injects before calling the constructor
      - NullPointerException when the bean is created, because setter injection happens after the constructor
      - Spring detects the problem and reorders the calls
      - The default system clock is used
    answer: 1
    explain: First the bean is instantiated (constructor) and then setters and fields are injected. Logic that needs dependencies goes in @PostConstruct, or the dependencies come in through the constructor.
  - q: Why is it recommended to declare the @Bean method returning a BeanFactoryPostProcessor as static?
    options:
      - So that only one exists per JVM
      - Because static methods are faster
      - So Spring can create it without first instantiating its @Configuration class, which would otherwise be created too early
      - It's mandatory, otherwise it doesn't compile
    answer: 2
    explain: BFPPs run before any regular bean. If the method isn't static, the configuration class must be created too early and loses @Autowired and @Value processing; Spring logs a warning about it.
  - q: You close the context. In what order are the destruction callbacks of a singleton that uses all three called?
    options:
      - "@PreDestroy → DisposableBean.destroy() → destroyMethod"
      - destroyMethod → destroy() → @PreDestroy
      - destroy() → @PreDestroy → destroyMethod
      - Only one of the three is called
    answer: 0
    explain: The same order as initialization, annotation, interface and declared method. And remember that none of them is called for prototypes.
---
## @step:problem — Opening the door before having a clock
The box door controller (`EagerDoor`) has to record what time it opens. It gets the `Clock` through an `@Autowired` **setter** and, in its **constructor**, calls `LocalTime.now(clock)`.

Result: `NullPointerException` at startup. When the constructor runs, Spring **hasn't injected** anything yet: the setter is called afterwards.

> [!problem]
> You need a "the bean now has all its dependencies, initialize yourself" moment. That moment exists, but to use it you have to know the lifecycle phases.
@describe: EagerDoor, in red, receives the Clock too late: the too late packet arrives when the constructor has already failed.

## @step:definitions — Phase 0: recipes and the BeanFactoryPostProcessor
Before creating a single bean, Spring reads the configuration and builds a **`BeanDefinition`** per bean: the recipe (class, scope, dependencies, properties, init and destroy methods).

A **`BeanFactoryPostProcessor`** (BFPP) can **modify the recipes** at that point. `CapacityPostProcessor` changes the `doorController` definition so Spring sets `capacity = 20`.

The most famous BFPP is `PropertySourcesPlaceholderConfigurer`, the one that replaces `${…}`.

> [!exam]
> A BFPP works with **definitions, not objects**. That's why its `@Bean` method must be `static`: it runs before any bean exists, including its own configuration class.
@describe: LifecycleConfig sends a BeanDefinition to CapacityPostProcessor, both highlighted; DoorController isn't created yet.

## @step:build — Phases 1 to 3: instantiate, inject, Aware
With the recipes ready, for each singleton:

1. **Instantiate**: call the constructor (if it has parameters, those dependencies are resolved here).
2. **Inject** the rest: `@Autowired` on setters and fields (`setClock`) and the definition's properties (`setCapacity(20)`, set by the BFPP).
3. Call the **`Aware`** interfaces it implements: `BeanNameAware.setBeanName`, `BeanFactoryAware`, `ApplicationContextAware`…

> [!key-idea]
> After step 3 the object has everything it needs… but it hasn't been **initialized** yet.
@describe: DoorController, highlighted, receives capacity=20 from the post-processor and setClock() from the Clock, also highlighted.

## @step:bpp — Phases 4 and 8: the BeanPostProcessor
A **`BeanPostProcessor`** (BPP) receives **every bean** in the context at two moments:

- `postProcessBeforeInitialization`: just before the init callbacks.
- `postProcessAfterInitialization`: just after.

Both return an object: it can be the same bean or **another one that replaces it**.

Much of Spring is made of BPPs: `@Autowired` is processed by `AutowiredAnnotationBeanPostProcessor` and `@PostConstruct` by `CommonAnnotationBeanPostProcessor`. Our `LoggingBeanPostProcessor` is `PriorityOrdered` so it runs before the latter and the log shows the classic order.
@describe: LoggingBeanPostProcessor, highlighted, sends before / after to DoorController: it processes it before and after initialization.

## @step:init — Phases 5 to 7: the init callbacks
Between "before" and "after" come the initialization methods, **in this order**:

1. **`@PostConstruct`** (Jakarta annotation). This is where `DoorController` computes `openedAt`: the clock is there.
2. **`InitializingBean.afterPropertiesSet()`** (Spring interface, couples your class to Spring).
3. **`@Bean(initMethod = "openDoors")`** (handy for classes you can't annotate, like a library's).

> [!exam]
> Memorize the pattern: **annotation → interface → declared method**. It's the same for destruction. The recommended option is `@PostConstruct`, which doesn't tie you to Spring.
@describe: DoorController, highlighted, runs its three init callbacks with all its dependencies already injected.

## @step:proxy — After initialization comes the proxy
`postProcessAfterInitialization` can return **another object**. `AuditingPostProcessor` does so for classes annotated with `@Audited`: it creates a proxy with `ProxyFactory` that records every call and returns the proxy.

From then on, the context keeps and hands out **the proxy**, not your `CheckInDesk`. The test checks it with `AopUtils.isCglibProxy`.

> [!spring]
> That's how AOP, `@Transactional`, `@Cacheable` and `@Async` work: a BPP (an *auto-proxy creator*) replaces the bean with a proxy at the end of its initialization.
@describe: AuditingPostProcessor, highlighted, sends getProxy() to CheckInDesk (proxy): the context will keep the proxy instead of the original object.

## @step:order — The full order, verified
The test starts the context, closes it and compares the log with the exact list:

`BFPP` → `constructor` → `injection` → `BeanNameAware` → `BPP before` → `@PostConstruct` → `afterPropertiesSet` → `initMethod` → `BPP after` → (bean in use) → `@PreDestroy` → `destroy()` → `destroyMethod`.

> [!exam]
> It's probably the most asked diagram in Spring Core. If the names confuse you, think of three blocks: **recipes** (BFPP), **construction** (constructor, injection, Aware) and **initialization wrapped by the BPPs**.
@describe: CapacityPostProcessor, DoorController and LoggingBeanPostProcessor highlighted: the three pieces of the full order.

## @step:destroy — On shutdown: destruction
When `close()` is called (or the application stops), Spring destroys singletons in reverse dependency order:

1. **`@PreDestroy`**.
2. **`DisposableBean.destroy()`**.
3. **`@Bean(destroyMethod = "lockDoors")`**.

> [!warning]
> With `@Bean`, if the class has a public `close()` or `shutdown()` method, Spring calls it even if you don't declare it (*inferred destroy method*). To avoid it: `@Bean(destroyMethod = "")`. And **prototypes** get nothing.
@describe: DoorController, highlighted, runs its three destruction callbacks when the context closes.

## @step:recap — Recap
- **Recipes**: `BeanDefinition` + `BeanFactoryPostProcessor` (static).
- **Construction**: constructor → injection → `Aware`.
- **Initialization**: BPP before → `@PostConstruct` → `afterPropertiesSet` → `initMethod` → BPP after (proxies appear here).
- **Destruction**: `@PreDestroy` → `destroy` → `destroyMethod` (not for prototypes).

> [!key-idea]
> Don't do work in the constructor that depends on other beans: that's what `@PostConstruct` is for.
@describe: Final view of the staircase: LifecycleConfig, CapacityPostProcessor, DoorController with its Clock and LoggingBeanPostProcessor.
