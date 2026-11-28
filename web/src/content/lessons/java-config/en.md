---
title: Java configuration
summary: Two services use the box's price list and there must be only one. See how a @Configuration class guarantees it with a CGLIB proxy, what changes in lite mode, and how @Import splits the configuration.
minutes: 12
level: beginner
recap:
  intent: A `@Configuration` class is a bean factory written in Java. Each `@Bean` method is a recipe; Spring calls it once and keeps the result. So that calls between `@Bean` methods respect the singleton, Spring replaces your class with a CGLIB subclass.
  pieces:
    - "`@Configuration`: marks the class as a source of definitions; `proxyBeanMethods = true` by default"
    - "`@Bean`: the method returns the bean; the name is the method name unless `@Bean(name = …)`"
    - "Parameters of a `@Bean` method: Spring resolves them as dependencies"
    - "`@Import({A.class, B.class})`: composes several configuration classes"
    - "`@Configuration(proxyBeanMethods = false)`: *lite* mode, no CGLIB subclass"
    - "`AnnotationConfigApplicationContext(BoxConfig.class)`: starts from one or more configuration classes"
  remember:
    - "In a regular `@Configuration` class, calling `priceList()` from another `@Bean` method returns the container's singleton, not a new object"
    - "A generated subclass (`PricingConfig$$SpringCGLIB$$0`) that intercepts the `@Bean` methods makes that happen"
    - "In lite mode (or with `@Bean` inside a `@Component`) a call between methods is a Java call: it creates another object"
    - "Asking for the dependency as a **parameter** of the `@Bean` method works the same in both modes"
    - "`@Bean(name = {\"boxClock\", \"clock\"})`: the first is the name, the rest are aliases"
    - "`@Import` also accepts `@Component` classes, `ImportSelector` and `ImportBeanDefinitionRegistrar`"
  traps:
    - "A `@Configuration` class can't be `final` (CGLIB needs to subclass it): it fails with `BeanDefinitionParsingException`"
    - "`@Bean` methods can't be `private` or `final` either if you want the proxy to intercept them"
    - "Two beans with the same name: plain Spring lets the last one win silently; Spring Boot fails at startup with `BeanDefinitionOverrideException`"
    - "A `static` `@Bean` method doesn't go through the proxy (it's used for `BeanFactoryPostProcessor`, see the lifecycle lesson)"
  related:
    - ioc-container
    - component-scan
    - bean-lifecycle
quiz:
  - q: "In a class annotated only with @Configuration, membershipService() and dropInService() call priceList(). How many PriceList objects are in the container?"
    options:
      - Three, one per call plus the bean
      - Two, one per service
      - One; the CGLIB proxy returns the singleton on every call
      - None; calls between @Bean methods are not allowed
    answer: 2
    explain: Spring generates a CGLIB subclass of the @Configuration class. When a @Bean method calls another one, the subclass intercepts the call and returns the bean already in the container.
  - q: What changes with @Configuration(proxyBeanMethods = false)?
    options:
      - The beans become prototype-scoped
      - The class isn't wrapped by CGLIB; a call to another @Bean method creates a new object
      - Spring stops registering the @Bean methods
      - Only the bean names change
    answer: 1
    explain: In lite mode there is no proxy. @Bean methods still register beans, but calling one from another is plain Java. That's why in lite mode dependencies are requested as parameters. Spring Boot uses this mode in its auto-configurations because it starts faster.
  - q: What happens when a context starts with a `final` class annotated with @Configuration?
    options:
      - It switches to lite mode automatically
      - It fails with BeanDefinitionParsingException, because CGLIB can't create the subclass
      - It starts, but its beans are prototypes
      - It starts fine; final doesn't affect Spring
    answer: 1
    explain: Spring validates @Configuration classes with proxyBeanMethods = true and rejects final ones with the message "@Configuration class … may not be final". With proxyBeanMethods = false it would be allowed.
  - q: "What is the name of the bean from this method? `@Bean(name = {\"boxClock\", \"clock\"}) public Clock systemClock()`"
    options:
      - boxClock, with the alias clock; systemClock doesn't exist as a name
      - systemClock, with aliases boxClock and clock
      - clock, because the last one wins
      - Clock, after the type
    answer: 0
    explain: The first value of name is the bean name and the rest are aliases. Once you give an explicit name, the method name is no longer used.
  - q: Two configuration classes define a bean called greeting. What happens in a Spring Boot application with the default settings?
    options:
      - The first one registered wins
      - The last one wins, silently
      - Startup fails with BeanDefinitionOverrideException
      - Spring renames the second one to greeting#1
    answer: 2
    explain: Spring Framework allows overriding definitions (the last one wins), but Spring Boot disables it by default (spring.main.allow-bean-definition-overriding=false) so a repeated name doesn't go unnoticed.
  - q: What does @Import(PricingConfig.class) on BoxConfig do?
    options:
      - Copies PricingConfig's code into BoxConfig at compile time
      - Makes PricingConfig extend BoxConfig
      - Only works if PricingConfig is in the same package
      - Also registers PricingConfig's definitions when BoxConfig is loaded
    answer: 3
    explain: With @Import you compose the configuration. You start with a single entry class and Spring also processes the imported ones, without relying on package scanning.
---
## @step:bean-method — One recipe per bean
The box's price list (`PriceList`) is expensive to build: in real life it would come from a file or the database. In the previous lesson you saw that a `@Configuration` class describes the beans. Now look at each piece calmly:

- `@Configuration` marks the class as a source of bean definitions.
- Each `@Bean` method is a **recipe**: Spring calls it and whatever it returns becomes a bean.
- The bean's **name** is the method name (`priceList`) and its **type**, the return type.

> [!key-idea]
> Java configuration is ordinary code: you can use `if`, read properties or call constructors with whatever you want. In exchange, the compiler warns you about type errors.
@describe: PricingConfig and PriceList appear in the context, highlighted. A new PriceList() packet travels from the configuration to the bean.

## @step:inter-bean — One PriceList or two?
Both services need the list. The most direct way is for their `@Bean` methods to **call** `priceList()`.

But wait: in Java, calling a method that does `new PriceList()` twice creates **two objects**. If that were the case, the membership and the drop-in would have different lists, and a price update would only reach one of them.

> [!problem]
> If every call to `priceList()` created a new list, the "singleton" wouldn't be one.
@describe: MembershipService and DropInService appear. PricingConfig, highlighted, sends priceList() to each of the two services.

## @step:cglib — The CGLIB proxy of @Configuration
Spring solves it like this: at startup it does **not** use your `PricingConfig` class as is. It generates a CGLIB subclass (`PricingConfig$$SpringCGLIB$$0`) that overrides every `@Bean` method:

1. If the bean already exists in the container, it returns it.
2. If not, it calls your original method, stores the result and returns it.

So `priceList()` **always returns the same object** and both services share the list. The test proves it with `isSameAs` and by looking at the class name.

> [!spring]
> It's the same proxy mechanism you'll see in AOP and `@Transactional`: Spring stands in front of your methods without you changing a line.
@describe: In place of PricingConfig there is its CGLIB proxy, highlighted together with PriceList. The same packets travel from PriceList to each service: both get the same object.

## @step:lite — Lite mode: no proxy
With `@Configuration(proxyBeanMethods = false)` you tell Spring **not** to generate the subclass. That's **lite mode**:

- It starts a bit faster and uses less memory (Spring Boot uses it in all its auto-configurations).
- But a call between `@Bean` methods is plain Java again: `membershipService()` gets a **brand-new copy** of `PriceList` that isn't even a bean.

The safe way, in any mode, is to ask for the dependency as a **parameter** of the method: `dropInService(PriceList priceList)`. Spring resolves the parameter with the container's bean.

> [!exam]
> `@Bean` methods inside a `@Component` class (or with no class annotation at all) also run in lite mode. If the exam shows calls between `@Bean` methods in a `@Component`, the answer is "different objects are created".
@describe: Now LitePricingConfig is there, highlighted. Besides the PriceList bean a copy appears, also highlighted, going to MembershipService; DropInService gets the real bean.

## @step:import — Splitting configuration with @Import
A single configuration class for the whole box would grow out of control. The usual thing is to split it by topic and compose it:

- `PricingConfig` with prices and billing services.
- `ClockConfig` with the box clock.
- `BoxConfig`, the entry point, with `@Import({PricingConfig.class, ClockConfig.class})`.

You start the container with `BoxConfig` and Spring also processes the imported classes. It doesn't depend on package scanning: the composition is explicit.

> [!spring]
> The example starts Spring Boot scanning only the `web` package and brings in the configuration with `@Import(BoxConfig.class)`. That keeps `LitePricingConfig` out, so it doesn't clash with `PricingConfig`.
@describe: Full view. BoxConfig, highlighted at the top, sends @Import to PricingConfig and ClockConfig. Below, the PriceList, MembershipService, DropInService and boxClock beans.

## @step:naming — Names and aliases
By default the bean name is the method name. You change it with `@Bean(name = …)`:

- `@Bean("boxClock")` gives it another name.
- `@Bean(name = {"boxClock", "clock"})`: the first is the **name** and the rest are **aliases**. Both lead to the same object.
- As soon as you give an explicit name, the method name (`systemClock`) **no longer exists** as a name.

> [!warning]
> Names matter when there are several beans of the same type: looking up or injecting by name is one way to disambiguate.
@describe: ClockConfig and the boxClock bean are highlighted. A packet with the names boxClock and clock travels from the configuration to the bean.

## @step:overriding — Trap: two beans with the same name
`FirstConfig` and `SecondConfig` both define a bean called `greeting`. What happens?

- In plain **Spring Framework**, the second definition **replaces** the first without warning: `greeting` is `"second"`.
- In **Spring Boot**, startup **fails** with `BeanDefinitionOverrideException`, because `spring.main.allow-bean-definition-overriding` is `false` by default.

> [!exam]
> Typical trick question: the behaviour depends on whether Spring Boot is involved. In Boot you can re-enable overriding with that property, but renaming is almost always better.
@describe: FirstConfig and SecondConfig, the latter in red, send "first" and "second" to the same greeting bean, highlighted.

## @step:final-trap — Trap: final and private
Because Spring needs to **subclass** your `@Configuration` class to create the proxy:

- The class **can't be `final`**: the context doesn't start and the message says the class *may not be final*.
- `@Bean` methods shouldn't be `private` or `final`: the proxy can't override them.

> [!exam]
> If the class is `final` but has `proxyBeanMethods = false`, it does start, because there's no subclass any more. What the exam wants to hear is the cause: CGLIB works by inheritance.
@describe: In place of PricingConfig there is a final FinalConfig class, in red with a warning, next to the PriceList bean that never gets created.

## @step:recap — Recap
- **`@Configuration` + `@Bean`**: recipes in Java; bean name = method name.
- **CGLIB proxy** (default): calls between `@Bean` methods return the singleton.
- **Lite mode** (`proxyBeanMethods = false` or `@Bean` in a `@Component`): no proxy; ask for dependencies as parameters.
- **`@Import`** composes the configuration from one entry point.
- **Traps**: `final` class, repeated names (Boot fails, Spring overrides).

> [!key-idea]
> When a Spring annotation "does magic" with your methods, think of a proxy. Here it's CGLIB over your configuration class.
@describe: Final view: BoxConfig imports PricingConfig and ClockConfig, which create PriceList, MembershipService, DropInService and boxClock inside the context.
