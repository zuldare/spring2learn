---
title: The IoC container
summary: The box's booking service built its own parts with new. Hand it its dependencies through the constructor, let the ApplicationContext create and wire them, and learn what the exam asks about all of it.
minutes: 12
level: beginner
recap:
  intent: Your classes don't create their dependencies, they receive them. The Spring container (the ApplicationContext) reads the configuration, creates the beans and injects them into each other. That is inversion of control (IoC), and its concrete form, dependency injection (DI).
  pieces:
    - "`ApplicationContext`: the container; extends `BeanFactory` and adds events, i18n, resources and *eager* singleton creation"
    - "`AnnotationConfigApplicationContext`: the implementation that starts from `@Configuration` classes"
    - "`@Configuration` + `@Bean`: one recipe per bean; the bean name is the method name"
    - "`getBean(Class)`, `getBean(String)`, `getBean(String, Class)`: looking beans up by hand (almost never in your own code)"
    - "Bean: any object whose lifecycle the container manages"
  remember:
    - IoC is the principle (someone else controls creation); DI is the technique (dependencies come in through constructor, setter or field)
    - The default scope is singleton, one instance per container, created at startup
    - Constructor injection is the recommended one; it allows `final` fields and tests without Spring
    - If a class has a single constructor, Spring uses it without `@Autowired`
    - The container is shut down with `close()` (or try-with-resources), which calls the destroy callbacks
    - In Spring Boot you don't create the context, `SpringApplication.run()` does
  traps:
    - "`getBean(Notifier.class)` with two beans of that type throws `NoUniqueBeanDefinitionException`; it does not return the first one"
    - "A name that doesn't exist throws `NoSuchBeanDefinitionException`; it never returns `null`"
    - "A cycle between constructors (A needs B and B needs A) fails at startup with `BeanCurrentlyInCreationException`"
    - "`BeanFactory` creates singletons lazily; `ApplicationContext`, at startup"
  related:
    - java-config
    - component-scan
    - bean-scopes
quiz:
  - q: What best describes inversion of control (IoC)?
    options:
      - Classes call Spring to ask for each dependency when they need it
      - The control of creating and wiring objects moves from your code to an external container
      - Spring reverses the order in which a bean's methods run
      - A technique to avoid inheritance by using interfaces
    answer: 1
    explain: With IoC your code no longer decides which objects it creates and how they are connected; the container does. Dependency injection is the concrete way to do it. Asking Spring for things by hand (getBean) is exactly the opposite, the *service locator* pattern.
  - q: A context holds two beans of type Notifier, emailNotifier and smsNotifier. What does context.getBean(Notifier.class) do?
    options:
      - Returns the first one registered
      - Returns null
      - Throws NoUniqueBeanDefinitionException
      - Returns a list with both
    answer: 2
    explain: A lookup by type needs a single candidate (or one marked @Primary). With two, Spring doesn't guess and throws NoUniqueBeanDefinitionException. To get all of them there is getBeansOfType(Notifier.class).
  - q: What is the name of the bean defined by this method? `@Bean public Notifier notifier() { … }` inside BoxConfig
    options:
      - notifier
      - Notifier
      - boxConfig.notifier
      - emailNotifier, after the class it returns
    answer: 0
    explain: By default, the name of a @Bean bean is the method name. You can change it with @Bean("otherName") or @Bean(name = {"a", "b"}), which also gives aliases.
  - q: Which is a real difference between BeanFactory and ApplicationContext?
    options:
      - BeanFactory only works with XML and ApplicationContext only with annotations
      - ApplicationContext creates singletons at startup and adds events, i18n messages and resource access; BeanFactory is the minimal core and creates beans when asked
      - BeanFactory is newer and replaces ApplicationContext
      - There is no difference; they are two names for the same interface
    answer: 1
    explain: ApplicationContext extends BeanFactory. What it adds (eager singleton creation, event publishing, MessageSource, ResourceLoader, automatic BeanPostProcessor registration) is why in practice you always use an ApplicationContext.
  - q: Why is constructor injection recommended over field injection (@Autowired on the attribute)?
    options:
      - Because field injection doesn't work with singleton beans
      - Because it is the only one Spring Boot supports
      - Because dependencies become explicit, can be final, and you can instantiate the class in a test without Spring
      - Because it is faster at runtime
    answer: 2
    explain: With a constructor, the class can't be created without its dependencies, the fields are immutable and a unit test just does new BookingService(fake1, fake2). Field injection hides the dependencies and forces reflection or Spring in tests.
  - q: Coach has a constructor taking a Schedule and Schedule one taking a Coach, both @Component. What happens at startup?
    options:
      - Spring first creates an empty one and injects the other later
      - The context doesn't start; the root cause is BeanCurrentlyInCreationException
      - It starts, but the second bean receives null
      - Spring creates two instances of each to break the cycle
    answer: 1
    explain: With constructor injection there is no way to create either of them first. Spring detects it and fails. Redesigning to remove the cycle is the right fix; @Lazy on one of the parameters or setter injection are patches.
---
## @step:problem — A service that does it all itself
In the box, `BookingController` takes an athlete's booking and calls `NewingBookingService`. To do its job the service needs two collaborators: a repository that keeps track of the spots and a notifier that sends the confirmation e-mail.

The service creates them itself, with `new`, in its own fields.

> [!problem]
> The service decides not only **what** it does (booking) but also **what with**: a 12-spot `InMemorySpotRepository` and an `EmailNotifier`. That second decision isn't its job.
@describe: The athlete sends POST booking to BookingController, which calls book() on NewingBookingService, highlighted in red. The service is wired straight to InMemorySpotRepository and EmailNotifier.

## @step:smell — Tied to its parts
That `new` has consequences:

- **You can't test it** without a real database (or whatever is behind the repository). There is no way to slip in a test double.
- **You can't switch** the notifier to SMS without editing and recompiling the service.
- **Every service** that needs a repository creates its own, so there are several copies with different state.

> [!warning]
> The coupling isn't in the `import`, it's in the `new`. Whoever calls `new` on a concrete class is tied to it for good.
@describe: The diagram is unchanged. InMemorySpotRepository and EmailNotifier are highlighted: the service creates them with new and they can't be replaced.

## @step:injection — Be handed your parts: dependency injection
Turn it around. `BookingService` declares what it needs in its **constructor**, and it declares it with interfaces: `SpotRepository` and `Notifier`. It no longer knows which implementation it gets, nor does it care.

This is **dependency injection (DI)**: dependencies come in from outside. It comes in three flavours:

- **Constructor** (the recommended one): mandatory dependencies, `final` fields, a complete object from the first moment.
- **Setter**: for optional or changing dependencies.
- **Field** (`@Autowired` on the attribute): convenient, but it hides the dependencies and makes tests harder.

> [!key-idea]
> **Inversion of control (IoC)** is the principle: your class stops controlling the creation of its collaborators. DI is the technique that makes it possible.
@describe: BookingService appears, highlighted with the SpotRepository and Notifier interfaces that are injected into it. InMemorySpotRepository implements SpotRepository and EmailNotifier implements Notifier.

## @step:container — Someone has to call new: the ApplicationContext
If the service no longer calls `new`, somebody has to. That somebody is the Spring **IoC container**, the `ApplicationContext`.

You give it a **configuration** (here, the `BoxConfig` class with one `@Bean` method per object) and it:

1. Reads the bean definitions.
2. Creates each bean in the order its dependencies require.
3. Injects them into each other: it sees that `bookingService(...)` asks for a `SpotRepository` and a `Notifier` and passes in the two beans it already has.

A **bean** is just that: an object whose lifecycle the container manages.

> [!spring]
> In a test or an app without Boot you create the context yourself: `new AnnotationConfigApplicationContext(BoxConfig.class)`. In Spring Boot `SpringApplication.run()` creates it, but it is the same container.
@describe: The ApplicationContext platform appears with BoxConfig, both highlighted. A @Bean packet travels from BoxConfig to BookingService: the configuration tells the container how to create it.

## @step:request — A booking, with everything wired
Now follow the request. The athlete sends `POST /api/bookings?athlete=Ana&wod=Fran`, the controller calls `book()` and the service uses its two injected dependencies: `takeSpot()` on the repository and `send()` on the notifier.

The test asks the context for beans in two ways:

- **By type**: `getBean(BookingService.class)`.
- **By name and type**: `getBean("notifier", Notifier.class)`. The name of a `@Bean` bean is its method name.

And it checks something important: asking for the bean twice returns **the same instance**. The default scope is **singleton**: one object per container, created at startup.

> [!warning]
> `getBean()` is fine in tests and bootstrap code. In your business logic it isn't: asking the container for things by hand is the *service locator* pattern, the opposite of injection.
@describe: Packets travel along the chain: POST booking from the athlete to the controller, book() to the highlighted service, and from the service takeSpot() towards SpotRepository and send() towards Notifier.

## @step:plain-test — The reward: tests without Spring
Because `BookingService` receives its dependencies, a unit test needs no container. You pass two **doubles** written as lambdas (both interfaces have a single method):

- a fake repository that says 0 spots are left;
- a notifier that records whom it told.

The test is plain Java: `new BookingService(fake, recorder)`, and it runs in milliseconds.

> [!key-idea]
> If testing a class requires starting Spring, that class is probably creating or hiding its dependencies. Constructor DI makes a class easy to test by design.
@describe: Without the Spring context: BookingService with its two interfaces and, in place of the real implementations, two highlighted test doubles, wod -> 0 and recorder.

## @step:lookup — When the lookup fails
Back to the container. If you add a second notifier, `smsNotifier`, there are now **two beans of type `Notifier`**. What does `getBean(Notifier.class)` return?

Nothing: it throws `NoUniqueBeanDefinitionException`. Spring doesn't choose for you. And if you ask for a name that doesn't exist, `getBean("coach")`, it throws `NoSuchBeanDefinitionException`. **It never returns `null`.**

On the difference between the two container interfaces:

- `BeanFactory` is the core: it creates beans when asked (lazily).
- `ApplicationContext` extends it and creates singletons **at startup** (so errors surface early), publishes events, resolves i18n messages and loads resources.

> [!exam]
> Classic question: "what happens with two beans of the same type?". When looking up or injecting by type, `NoUniqueBeanDefinitionException`, unless one is `@Primary` or you disambiguate with `@Qualifier` or by name. You'll see it in the component scanning lesson.
@describe: The context shows a third block, smsNotifier, which also implements Notifier. Notifier, EmailNotifier and smsNotifier are highlighted: two candidates for the same type.

## @step:cycle — Trap: circular dependencies
`Coach` needs a `Schedule` in its constructor and `Schedule` needs a `Coach` in its own. To create the first you need the second, and for the second, the first.

Spring detects it at startup and the context **never comes up**: the root cause is `BeanCurrentlyInCreationException`.

> [!exam]
> With constructor injection, a cycle is a startup error. With setter or field injection Spring can break it (create one, then the other, then inject), which is why it sometimes "works". Spring Boot forbids cycles by default since 2.6 (`spring.main.allow-circular-references=false`). The right answer is almost always to redesign.
@describe: Only Coach and Schedule are left in the context, both in red, with arrows going from one to the other in both directions: a cycle that prevents creating either of them.

## @step:recap — Recap
You started with a service that called `new` on everything and ended with a container that assembles it:

- **IoC**: the container controls creation; **DI**: dependencies come in through the constructor (best), a setter or a field.
- **ApplicationContext** reads the configuration, creates the beans at startup and wires them.
- **Singleton by default**: one instance per container.
- **Lookup by type** needs a unique candidate; looking up something that doesn't exist throws, never returns `null`.
- **Cycles between constructors** break startup.

> [!key-idea]
> Every time you write a Spring class whose constructor takes interfaces, you are letting the container do the dirty work for you.
@describe: Final view: the athlete, the controller and BookingService inside the ApplicationContext, with BoxConfig, the SpotRepository and Notifier interfaces and their implementations.
