---
title: Component scanning
summary: Every payment method in the box meant adding a @Bean by hand. Annotate the classes, let Spring find them, and learn to choose among several candidates with @Primary, @Qualifier, lists, maps and optional dependencies.
minutes: 13
level: beginner
recap:
  intent: With `@ComponentScan`, Spring walks the packages you tell it and registers as a bean every class annotated with `@Component` (or a stereotype). Then it injects by type and, when there are several candidates, breaks the tie with `@Primary`, `@Qualifier` or the parameter name.
  pieces:
    - "`@Component` and its stereotypes: `@Service`, `@Repository`, `@Controller`/`@RestController`, `@Configuration`"
    - "`@ComponentScan(basePackages, basePackageClasses, includeFilters, excludeFilters)`"
    - "`@Autowired`: on a constructor (optional with a single one), setter or field; `required = false`"
    - "`@Primary`: the default candidate; `@Qualifier(\"name\")`: a specific candidate"
    - "`List<T>`, `Map<String, T>`, `Optional<T>`, `ObjectProvider<T>`: inject many or none"
  remember:
    - Without `basePackages`, the package of the annotated class and all its subpackages are scanned
    - "The default name is the class name with a lower-case first letter: `CardPayment` → `cardPayment`"
    - "Resolution order: by type → `@Primary` → `@Qualifier` → parameter or field name"
    - "`Map<String, T>` uses each bean's name as the key"
    - "`@Repository` adds translation of persistence exceptions into `DataAccessException`"
    - "`@SpringBootApplication` includes `@ComponentScan` on the main class's package"
  traps:
    - "Two candidates with no `@Primary` or `@Qualifier` break startup: `UnsatisfiedDependencyException` caused by `NoUniqueBeanDefinitionException`"
    - "A class outside the scanned packages isn't a bean even with `@Component`"
    - "`@Qualifier` beats `@Primary`: if you ask for a specific one, you get that one"
    - "A missing mandatory dependency throws `NoSuchBeanDefinitionException` at startup; use `Optional`, `required = false` or `ObjectProvider` if it's optional"
  related:
    - ioc-container
    - java-config
    - properties-profiles
quiz:
  - q: "AppConfig lives in com.box and carries @ComponentScan with no attributes. Which packages are scanned?"
    options:
      - Only com.box, without subpackages
      - com.box and all its subpackages
      - The whole classpath
      - None; basePackages is required
    answer: 1
    explain: Without basePackages or basePackageClasses, Spring uses the annotated class's package and goes down through all its subpackages. That's why the @SpringBootApplication class usually sits in the root package.
  - q: CashPayment and BizumPayment implement PaymentMethod, neither is @Primary, and a constructor asks for `PaymentMethod method`. What happens?
    options:
      - Spring injects the one registered first
      - Spring injects null
      - The context doesn't start; the cause is NoUniqueBeanDefinitionException
      - Spring injects a proxy that delegates to both
    answer: 2
    explain: Injecting by type needs one candidate. With two, Spring looks for @Primary, then @Qualifier, and finally a bean whose name matches the parameter. Here the parameter is called method and no bean has that name, so it fails.
  - q: CardPayment is @Primary. A parameter is annotated with @Qualifier("cashPayment"). What does it get?
    options:
      - CardPayment, because @Primary always wins
      - CashPayment; @Qualifier is more specific than @Primary
      - An error due to a conflict between @Primary and @Qualifier
      - A list with both
    answer: 1
    explain: "@Primary is the default when nothing else is requested. @Qualifier asks for a specific bean and takes precedence."
  - q: What does a `Map<String, PaymentMethod>` injected by Spring contain?
    options:
      - The PaymentMethod beans, keyed by each bean's name
      - The PaymentMethod beans, keyed by their class name
      - Only the @Primary bean, under the key "primary"
      - Nothing; Spring can't inject maps
    answer: 0
    explain: With List<T> you get all the beans of that type (ordered by @Order if they have it) and with Map<String, T>, the same beans indexed by bean name. It's the basis of many strategies selectable at runtime.
  - q: Which of these annotations is NOT meta-annotated with @Component?
    options:
      - "@Service"
      - "@Repository"
      - "@Configuration"
      - "@Bean"
    answer: 3
    explain: "@Service, @Repository, @Controller and @Configuration are stereotypes of @Component and are picked up by the scan. @Bean goes on methods, not classes, and has nothing to do with scanning."
  - q: You want to inject a LoyaltyProgram that may not exist. Which option does NOT work?
    options:
      - An Optional<LoyaltyProgram> parameter
      - "@Autowired(required = false) on a setter"
      - An ObjectProvider<LoyaltyProgram> parameter
      - A plain LoyaltyProgram parameter; Spring passes null if there is no bean
    answer: 3
    explain: A plain dependency is mandatory. Without a bean, startup fails with NoSuchBeanDefinitionException (wrapped in UnsatisfiedDependencyException). For optional ones there are Optional, required = false, ObjectProvider or @Nullable.
---
## @step:problem — One @Bean per class
The box takes card, cash and Bizum. With what you know, each payment method is a `@Bean` method in a configuration class, `ManualPaymentConfig`.

It works, but each new payment method means **touching two places**: writing the class and remembering to register it. And the configuration class keeps growing with methods that only call `new`.

> [!problem]
> When the `@Bean` adds nothing (it just calls the constructor), it's ceremony. Ideally the class itself would say "I'm a bean".
@describe: ManualPaymentConfig, highlighted in red, creates the three payment beans with @Bean: cardPayment, cashPayment and bizum.

## @step:scan — @Component + @ComponentScan
Turn it around: annotate each class with `@Component` and ask Spring to look for them with `@ComponentScan`.

- `basePackages` says where to look. If you leave it out, **the annotated class's package and all its subpackages** are scanned.
- `excludeFilters` / `includeFilters` refine the search by annotation, type, regular expression, AspectJ or a custom filter. Here `LegacyPayment` has `@Component` but a filter leaves it out.
- The bean name is the class name with a lower-case first letter (`cardPayment`), unless you give one: `@Component("bizum")`.

> [!spring]
> `@SpringBootApplication` already includes `@ComponentScan` on its own package. That's why the main class goes in the root package: everything under it is detected automatically.
@describe: View of the context: BoxScanConfig, highlighted, finds cardPayment and leaves out LegacyPayment, in red. Below are CheckoutService, MembershipRepository, the PaymentMethod interface and the three payment methods.

## @step:stereotypes — Stereotypes: @Service, @Repository, @Controller
`@Component` has "surnames" that tell the layer:

- `@Service` for business logic (`CheckoutService`).
- `@Repository` for data access (`MembershipRepository`). It also enables **exception translation**: driver or JPA exceptions are turned into Spring's `DataAccessException` hierarchy.
- `@Controller` / `@RestController` for the web.
- `@Configuration` is a `@Component` too, which is why scanning finds configuration classes.

> [!exam]
> For scanning all four are the same as `@Component`. The only "functional" difference the exam asks about is `@Repository`'s exception translation (done by a `PersistenceExceptionTranslationPostProcessor`).
@describe: MembershipRepository and CheckoutService are highlighted. A @Repository packet travels from BoxScanConfig to the repository.

## @step:ambiguous — Two candidates, no winner
`Receipts` asks for **one** `PaymentMethod` in its constructor, but the context has two: cash and Bizum. Spring resolves dependencies **by type**, and here type isn't enough.

The context doesn't start: `UnsatisfiedDependencyException`, with root cause `NoUniqueBeanDefinitionException`.

Before giving up, Spring tries in this order:

1. Is there a single candidate of that type? Done.
2. Is one of them `@Primary`?
3. Does the injection point carry `@Qualifier`?
4. Is there a bean with the same name as the parameter or field?

> [!exam]
> Step 4 is easy to forget: `ByParameterName(PaymentMethod cashPayment)` works because the parameter is named like a bean (Spring Boot compiles with `-parameters`, so the name is available).
@describe: Receipts, in red, asks the interface for a PaymentMethod; cashPayment and bizum, also highlighted, are two candidates for the same slot.

## @step:primary — @Primary: the default candidate
`CardPayment` carries `@Primary`. From then on, whoever asks for **one** `PaymentMethod` with no further detail gets the card. `CheckoutService` uses it as the default payment method.

`@Primary` also works on a `@Bean` method. There can only be one `@Primary` per type; with two, you're back to ambiguity.

> [!key-idea]
> `@Primary` is decided by **whoever offers** the bean. `@Qualifier`, instead, is decided by **whoever asks** for it.
@describe: cardPayment and CheckoutService are highlighted. A @Primary packet reaches the service from PaymentMethod.

## @step:qualifier — @Qualifier, lists and maps
Look at `CheckoutService`'s constructor, which asks for several things of the same type:

- `PaymentMethod defaultMethod`: the `@Primary` one, the card.
- `@Qualifier("cashPayment") PaymentMethod cash`: a specific one, by name. **`@Qualifier` beats `@Primary`.**
- `List<PaymentMethod> all`: **all** the beans of that type (ordered with `@Order` or `Ordered` if they have it).
- `Map<String, PaymentMethod> byName`: all of them, keyed by **bean name**. So `pay("Leo", "bizum", …)` chooses at runtime.

Since the class has **a single constructor**, `@Autowired` isn't needed. With several constructors, you mark the one Spring should use.

> [!warning]
> `@Autowired` also works on setters and fields. Field injection is convenient but hides dependencies and rules out `final`; on the exam the "recommended" answer is the constructor.
@describe: CheckoutService and PaymentMethod are highlighted. A List · Map packet travels from the interface to the service: it receives every payment method.

## @step:optional — Optional dependencies
`LoyaltyProgram` is an interface nobody implements yet. If `CheckoutService` asked for it as a plain parameter, startup would fail with `NoSuchBeanDefinitionException`.

For things that may be missing you have several options:

- `Optional<LoyaltyProgram>`: arrives empty when there's no bean (what the example uses).
- `@Autowired(required = false)` on a setter or field: it isn't called, or stays `null`.
- `ObjectProvider<LoyaltyProgram>`: you resolve it when needed, with `getIfAvailable()`.
- `@Nullable` on the parameter.

> [!exam]
> On a constructor or method with several parameters, `required` applies **to all of them at once**. To make just one optional, use `Optional`, `@Nullable` or `ObjectProvider` on that parameter.
@describe: The LoyaltyProgram? interface appears, highlighted in amber; an empty packet travels towards CheckoutService because no bean implements it.

## @step:request — A payment, end to end
The athlete pays €15 with Bizum: `POST /api/checkout?athlete=Leo&method=bizum&amount=15`.

`CheckoutService` checks in the repository that Leo is a member, looks up `"bizum"` in the map and calls `charge()`. Without `method`, it would use the default, the `@Primary` card.

The test checks all of it with a context that loads only `BoxScanConfig` and `CheckoutService`: the `@Primary`, the `@Qualifier`, the list of three, the map by name and the empty `Optional`.
@describe: The athlete sends method=bizum to CheckoutService, highlighted, and the charge() call goes back through the PaymentMethod interface to the chosen payment method.

## @step:recap — Recap
- **`@Component`** (or `@Service`, `@Repository`, `@Controller`, `@Configuration`) + **`@ComponentScan`** = beans without writing `@Bean`.
- Scanning starts at the annotated class's package unless told otherwise, and is refined with filters.
- **Resolution**: type → `@Primary` → `@Qualifier` → parameter name. If nothing breaks the tie, startup fails.
- **Many**: `List<T>` and `Map<String, T>`. **None**: `Optional`, `required = false`, `ObjectProvider`.

> [!key-idea]
> Scanning finds the beans; types, `@Primary` and `@Qualifier` decide how they're wired.
@describe: Final view: BoxScanConfig, CheckoutService, MembershipRepository, the PaymentMethod interface and its three implementations inside the context.
