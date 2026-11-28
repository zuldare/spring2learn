---
title: Component scanning
summary: Cada forma de pago del box obligaba a añadir un @Bean a mano. Anota las clases, deja que Spring las encuentre y aprende a elegir entre varios candidatos con @Primary, @Qualifier, listas, mapas y dependencias opcionales.
minutes: 13
level: beginner
recap:
  intent: Con `@ComponentScan`, Spring recorre los paquetes que le digas y registra como bean cada clase anotada con `@Component` (o un estereotipo). Después inyecta por tipo y, si hay varios candidatos, desempata con `@Primary`, `@Qualifier` o el nombre del parámetro.
  pieces:
    - "`@Component` y sus estereotipos: `@Service`, `@Repository`, `@Controller`/`@RestController`, `@Configuration`"
    - "`@ComponentScan(basePackages, basePackageClasses, includeFilters, excludeFilters)`"
    - "`@Autowired`: en constructor (opcional si hay uno solo), setter o campo; `required = false`"
    - "`@Primary`: candidato por defecto; `@Qualifier(\"nombre\")`: candidato concreto"
    - "`List<T>`, `Map<String, T>`, `Optional<T>`, `ObjectProvider<T>`: inyectar varios o ninguno"
  remember:
    - Sin `basePackages`, se escanea el paquete de la clase anotada y todos sus subpaquetes
    - "El nombre por defecto es el de la clase con la primera letra en minúscula: `CardPayment` → `cardPayment`"
    - "Orden de resolución: por tipo → `@Primary` → `@Qualifier` → nombre del parámetro o campo"
    - "`Map<String, T>` usa como clave el nombre de cada bean"
    - "`@Repository` añade traducción de excepciones de persistencia a `DataAccessException`"
    - "`@SpringBootApplication` incluye `@ComponentScan` sobre el paquete de la clase principal"
  traps:
    - "Dos candidatos sin `@Primary` ni `@Qualifier` hacen fallar el arranque: `UnsatisfiedDependencyException` con causa `NoUniqueBeanDefinitionException`"
    - "Una clase fuera de los paquetes escaneados no es un bean aunque lleve `@Component`"
    - "`@Qualifier` gana a `@Primary`: si pides uno concreto, recibes ese"
    - "Una dependencia obligatoria que no existe lanza `NoSuchBeanDefinitionException` al arrancar; usa `Optional`, `required = false` u `ObjectProvider` si es opcional"
  related:
    - ioc-container
    - java-config
    - properties-profiles
quiz:
  - q: "AppConfig está en com.box y lleva @ComponentScan sin atributos. ¿Qué paquetes se escanean?"
    options:
      - Solo com.box, sin subpaquetes
      - com.box y todos sus subpaquetes
      - Todo el classpath
      - Ninguno; hay que indicar basePackages
    answer: 1
    explain: Sin basePackages ni basePackageClasses, Spring usa el paquete de la clase anotada y baja por todos sus subpaquetes. Por eso la clase de @SpringBootApplication suele ir en el paquete raíz.
  - q: CashPayment y BizumPayment implementan PaymentMethod, ninguno es @Primary, y un constructor pide `PaymentMethod method`. ¿Qué pasa?
    options:
      - Spring inyecta el que se registró primero
      - Spring inyecta null
      - El contexto no arranca; la causa es NoUniqueBeanDefinitionException
      - Spring inyecta un proxy que delega en los dos
    answer: 2
    explain: Inyectar por tipo exige un candidato. Con dos, Spring busca @Primary, luego @Qualifier y por último un bean cuyo nombre coincida con el del parámetro. Aquí el parámetro se llama method y no hay bean con ese nombre, así que falla.
  - q: CardPayment es @Primary. Un parámetro está anotado con @Qualifier("cashPayment"). ¿Qué recibe?
    options:
      - CardPayment, porque @Primary siempre gana
      - CashPayment; @Qualifier es más específico que @Primary
      - Un error por conflicto entre @Primary y @Qualifier
      - Una lista con los dos
    answer: 1
    explain: "@Primary es el valor por defecto cuando no se pide nada más. @Qualifier pide un bean concreto y tiene preferencia."
  - q: ¿Qué contiene un `Map<String, PaymentMethod>` inyectado por Spring?
    options:
      - Los beans de tipo PaymentMethod, con el nombre de cada bean como clave
      - Los beans de tipo PaymentMethod, con el nombre de su clase como clave
      - Solo el bean @Primary, con la clave "primary"
      - Nada; Spring no sabe inyectar mapas
    answer: 0
    explain: Con List<T> recibes todos los beans de ese tipo (ordenados por @Order si lo tienen) y con Map<String, T>, los mismos indexados por nombre de bean. Es la base de muchas estrategias seleccionables en tiempo de ejecución.
  - q: ¿Cuál de estas anotaciones NO está meta-anotada con @Component?
    options:
      - "@Service"
      - "@Repository"
      - "@Configuration"
      - "@Bean"
    answer: 3
    explain: "@Service, @Repository, @Controller y @Configuration son estereotipos de @Component y los detecta el escaneo. @Bean va en métodos, no en clases, y no tiene nada que ver con el escaneo."
  - q: Quieres inyectar un LoyaltyProgram que puede no existir. ¿Qué opción NO sirve?
    options:
      - Un parámetro Optional<LoyaltyProgram>
      - "@Autowired(required = false) en un setter"
      - Un parámetro ObjectProvider<LoyaltyProgram>
      - Un parámetro LoyaltyProgram normal; Spring pone null si no hay bean
    answer: 3
    explain: Una dependencia normal es obligatoria. Si no hay bean, el arranque falla con NoSuchBeanDefinitionException (envuelta en UnsatisfiedDependencyException). Para opcionales están Optional, required = false, ObjectProvider o @Nullable.
---
## @step:problem — Un @Bean por cada clase
El box acepta tarjeta, efectivo y Bizum. Con lo que sabes, cada forma de pago es un método `@Bean` en una clase de configuración, `ManualPaymentConfig`.

Funciona, pero cada forma de pago nueva obliga a **tocar dos sitios**: crear la clase y acordarte de registrarla. Y la clase de configuración no para de crecer con métodos que solo hacen `new`.

> [!problem]
> Cuando el `@Bean` no aporta nada (solo llama al constructor), es ceremonia. Lo ideal es que la propia clase diga «soy un bean».
@describe: ManualPaymentConfig, resaltado en rojo, crea con @Bean los tres beans de pago: cardPayment, cashPayment y bizum.

## @step:scan — @Component + @ComponentScan
Dale la vuelta: anota cada clase con `@Component` y pide a Spring que las busque con `@ComponentScan`.

- `basePackages` dice dónde buscar. Si no lo pones, se escanea **el paquete de la clase anotada y todos sus subpaquetes**.
- `excludeFilters` / `includeFilters` afinan la búsqueda por anotación, tipo, expresión regular, AspectJ o un filtro propio. Aquí `LegacyPayment` lleva `@Component` pero un filtro la deja fuera.
- El nombre del bean es el de la clase con la primera letra en minúscula (`cardPayment`), salvo que lo des tú: `@Component("bizum")`.

> [!spring]
> `@SpringBootApplication` ya incluye `@ComponentScan` sobre su propio paquete. Por eso la clase principal va en el paquete raíz: todo lo que cuelga de él se detecta solo.
@describe: Vista del contexto: BoxScanConfig, resaltado, encuentra cardPayment y deja fuera LegacyPayment, en rojo. Debajo están CheckoutService, MembershipRepository, la interfaz PaymentMethod y las tres formas de pago.

## @step:stereotypes — Estereotipos: @Service, @Repository, @Controller
`@Component` tiene «apellidos» que indican la capa:

- `@Service` para la lógica de negocio (`CheckoutService`).
- `@Repository` para el acceso a datos (`MembershipRepository`). Además activa la **traducción de excepciones**: las excepciones del driver o de JPA se convierten en la jerarquía `DataAccessException` de Spring.
- `@Controller` / `@RestController` para la web.
- `@Configuration` también es un `@Component`, por eso el escaneo encuentra las clases de configuración.

> [!exam]
> Para el escaneo los cuatro son iguales que `@Component`. La única diferencia «funcional» que pregunta el examen es la traducción de excepciones de `@Repository` (la hace un `PersistenceExceptionTranslationPostProcessor`).
@describe: MembershipRepository y CheckoutService están resaltados. Un paquete @Repository viaja de BoxScanConfig al repositorio.

## @step:ambiguous — Dos candidatos, ningún ganador
`Receipts` pide en su constructor **un** `PaymentMethod`, pero en el contexto hay dos: efectivo y Bizum. Spring resuelve las dependencias **por tipo**, y aquí el tipo no basta.

El contexto no arranca: `UnsatisfiedDependencyException`, con causa raíz `NoUniqueBeanDefinitionException`.

Antes de rendirse, Spring prueba en este orden:

1. ¿Hay un único candidato del tipo? Listo.
2. ¿Alguno es `@Primary`?
3. ¿El punto de inyección lleva `@Qualifier`?
4. ¿Algún bean se llama igual que el parámetro o el campo?

> [!exam]
> El paso 4 es fácil de olvidar: `ByParameterName(PaymentMethod cashPayment)` funciona porque el parámetro se llama como un bean (Spring Boot compila con `-parameters`, así que el nombre está disponible).
@describe: Receipts, en rojo, pide un PaymentMethod a la interfaz; cashPayment y bizum, también resaltados, son dos candidatos para el mismo hueco.

## @step:primary — @Primary: el candidato por defecto
`CardPayment` lleva `@Primary`. A partir de ahí, quien pida **un** `PaymentMethod` sin más detalles recibe la tarjeta. `CheckoutService` lo usa como forma de pago por defecto.

`@Primary` también vale en un método `@Bean`. Solo puede haber un `@Primary` por tipo; con dos, vuelves a la ambigüedad.

> [!key-idea]
> `@Primary` lo decide **quien ofrece** el bean. `@Qualifier`, en cambio, lo decide **quien lo pide**.
@describe: cardPayment y CheckoutService están resaltados. Desde PaymentMethod llega al servicio un paquete @Primary.

## @step:qualifier — @Qualifier, listas y mapas
Mira el constructor de `CheckoutService`, que pide varias cosas del mismo tipo:

- `PaymentMethod defaultMethod`: el `@Primary`, la tarjeta.
- `@Qualifier("cashPayment") PaymentMethod cash`: uno concreto, por nombre. **`@Qualifier` gana a `@Primary`.**
- `List<PaymentMethod> all`: **todos** los beans de ese tipo (ordenados con `@Order` u `Ordered` si los tienen).
- `Map<String, PaymentMethod> byName`: todos, con el **nombre del bean** como clave. Así `pay("Leo", "bizum", …)` elige en tiempo de ejecución.

Como la clase tiene **un solo constructor**, no hace falta `@Autowired`. Con varios constructores, marcas cuál debe usar Spring.

> [!warning]
> `@Autowired` también vale en setters y campos. La inyección de campo es cómoda pero esconde dependencias y no permite `final`; en el examen la respuesta «recomendada» es el constructor.
@describe: CheckoutService y PaymentMethod están resaltados. Un paquete List · Map viaja de la interfaz al servicio: recibe todas las formas de pago.

## @step:optional — Dependencias opcionales
`LoyaltyProgram` es una interfaz que, de momento, nadie implementa. Si `CheckoutService` la pidiera como un parámetro normal, el arranque fallaría con `NoSuchBeanDefinitionException`.

Para lo que puede no estar tienes varias opciones:

- `Optional<LoyaltyProgram>`: llega vacío si no hay bean (es lo que usa el ejemplo).
- `@Autowired(required = false)` en un setter o campo: no se llama o se queda en `null`.
- `ObjectProvider<LoyaltyProgram>`: lo resuelves cuando lo necesitas, con `getIfAvailable()`.
- `@Nullable` en el parámetro.

> [!exam]
> En un constructor o método con varios parámetros, `required` se aplica **a todos a la vez**. Para que solo uno sea opcional, usa `Optional`, `@Nullable` u `ObjectProvider` en ese parámetro.
@describe: Aparece la interfaz LoyaltyProgram?, resaltada en ámbar; un paquete empty viaja hacia CheckoutService porque no hay ningún bean que la implemente.

## @step:request — Un pago, de principio a fin
El atleta paga 15 € con Bizum: `POST /api/checkout?athlete=Leo&method=bizum&amount=15`.

`CheckoutService` comprueba en el repositorio que Leo es socio, busca `"bizum"` en el mapa y llama a `charge()`. Sin `method`, usaría la forma por defecto, la tarjeta `@Primary`.

El test lo comprueba todo con un contexto que solo carga `BoxScanConfig` y `CheckoutService`: el `@Primary`, el `@Qualifier`, la lista de tres, el mapa por nombre y el `Optional` vacío.
@describe: El atleta envía method=bizum a CheckoutService, resaltado, y la llamada charge() vuelve a través de la interfaz PaymentMethod hacia la forma de pago elegida.

## @step:recap — Resumen
- **`@Component`** (o `@Service`, `@Repository`, `@Controller`, `@Configuration`) + **`@ComponentScan`** = beans sin escribir `@Bean`.
- El escaneo empieza en el paquete de la clase anotada salvo que digas otra cosa, y se afina con filtros.
- **Resolución**: tipo → `@Primary` → `@Qualifier` → nombre del parámetro. Si nada desempata, el arranque falla.
- **Varios**: `List<T>` y `Map<String, T>`. **Ninguno**: `Optional`, `required = false`, `ObjectProvider`.

> [!key-idea]
> El escaneo encuentra los beans; los tipos, `@Primary` y `@Qualifier` deciden cómo se conectan.
@describe: Vista final: BoxScanConfig, CheckoutService, MembershipRepository, la interfaz PaymentMethod y sus tres implementaciones dentro del contexto.
