---
title: "AOP: conceptos y pointcuts"
summary: La línea de auditoría estaba copiada en cada método de cada servicio del box. Sácala a un aspecto, aprende el vocabulario de AOP que pregunta el examen, a leer expresiones de pointcut y por qué un proxy JDK no es lo mismo que uno CGLIB.
minutes: 15
level: intermediate
recap:
  intent: La programación orientada a aspectos separa las preocupaciones transversales (auditoría, seguridad, transacciones, métricas) del código de negocio. Un aspecto dice qué hacer (advice) y dónde (pointcut); Spring AOP lo aplica en tiempo de ejecución envolviendo los beans en proxies.
  pieces:
    - "`@Aspect` + `@Component`: la clase que contiene advices (sin `@Component` el escaneo no la encuentra)"
    - "`@EnableAspectJAutoProxy`: activa los aspectos en Spring a secas; Spring Boot lo hace solo"
    - "`@Pointcut(\"expresión\")` en un método vacío: pointcut con nombre reutilizable"
    - "Designadores: `execution`, `within`, `@annotation`, `args`, `bean`, `this`, `target`, `@within`"
    - "`JoinPoint`: da acceso a `getSignature()`, `getArgs()`, `getTarget()`, `getThis()`"
  remember:
    - "Vocabulario: **join point** (punto de ejecución, en Spring siempre una ejecución de método), **pointcut** (expresión que elige join points), **advice** (código que se ejecuta), **aspect** (pointcut + advice), **target** (objeto real), **proxy** (envoltorio), **weaving** (aplicar aspectos)"
    - "Spring AOP teje en **tiempo de ejecución** con proxies; AspectJ completo puede tejer al compilar o al cargar clases"
    - "`execution([modificadores] tipoRetorno [tipo.]método(parámetros) [throws])`: `*` = cualquier cosa en un segmento; `..` = cualquier número de parámetros o de subpaquetes"
    - "Los pointcuts se combinan con `&&`, `||` y `!`"
    - "Con interfaz, Spring a secas crea un **proxy JDK** (implementa las interfaces); sin interfaz, **CGLIB** (subclase). Spring Boot usa CGLIB siempre por defecto"
  traps:
    - "Las llamadas internas (`this.metodo()`) no pasan por el proxy: el advice no se ejecuta"
    - "Métodos `private` o `final` (y clases `final` con CGLIB) no se pueden interceptar"
    - "Con proxy JDK, el bean no es de la clase concreta: `getBean(MembershipService.class)` falla; hay que pedirlo por la interfaz"
    - "`@Aspect` no es un estereotipo: sin `@Component` (o un `@Bean`) el aspecto no existe"
    - "Spring AOP solo intercepta beans de Spring; un objeto creado con `new` no tiene proxy"
  related:
    - aop-advice
    - bean-lifecycle
    - transactions
quiz:
  - q: En la terminología de AOP, ¿qué es un pointcut?
    options:
      - El código que se ejecuta antes o después del método
      - Una expresión que selecciona los join points donde se aplica un advice
      - El objeto real que hay detrás del proxy
      - El proceso de aplicar los aspectos
    answer: 1
    explain: El advice es el qué (el código), el pointcut es el dónde (la expresión), el aspecto los junta y el weaving es el proceso de aplicarlos. En Spring AOP los join points son siempre ejecuciones de métodos.
  - q: "¿Qué métodos selecciona execution(* com.box.service.*.*(..))?"
    options:
      - Cualquier método, con cualquier retorno y cualquier parámetro, de cualquier clase del paquete com.box.service (sin subpaquetes)
      - Solo los métodos sin parámetros de com.box.service
      - Cualquier método de com.box.service y de todos sus subpaquetes
      - Solo los métodos que devuelven void
    answer: 0
    explain: El primer * es el tipo de retorno; service.* es cualquier clase del paquete; el siguiente * es cualquier método y (..) cualquier número de parámetros. Para incluir subpaquetes haría falta service..*.*(..).
  - q: bookBoth() llama dos veces a this.book(). Un @Before aplica a todos los métodos públicos del servicio. ¿Cuántas veces se ejecuta el advice al llamar a bookBoth() desde el controlador?
    options:
      - Tres, una por cada método
      - Una, solo para bookBoth(); las llamadas por this no pasan por el proxy
      - Ninguna
      - Dos, solo para las llamadas a book()
    answer: 1
    explain: El controlador habla con el proxy, que ejecuta el advice y delega en el objeto real. Dentro del objeto real, this.book() es una llamada Java normal que no vuelve a pasar por el proxy.
  - q: En una aplicación Spring sin Boot con @EnableAspectJAutoProxy, MembershipService implementa la interfaz Renewals y un aspecto la intercepta. ¿Qué pasa con getBean(MembershipService.class)?
    options:
      - Devuelve el proxy, porque es una subclase de MembershipService
      - Devuelve el objeto real sin proxy
      - Devuelve null
      - Lanza NoSuchBeanDefinitionException; el proxy JDK implementa Renewals pero no es un MembershipService
    answer: 3
    explain: Por defecto (proxyTargetClass = false), si el bean implementa alguna interfaz Spring crea un proxy dinámico de la JDK, que solo implementa esas interfaces. Con proxyTargetClass = true, o en Spring Boot, se usa CGLIB y sí funcionaría.
  - q: ¿Cuál de estas afirmaciones sobre Spring AOP es FALSA?
    options:
      - Teje los aspectos en tiempo de ejecución mediante proxies
      - Solo intercepta ejecuciones de métodos de beans de Spring
      - Puede interceptar el acceso a campos y la ejecución de constructores
      - Usa la sintaxis de pointcuts de AspectJ
    answer: 2
    explain: Interceptar campos o constructores requiere AspectJ completo (tejido en compilación o carga). Spring AOP usa la sintaxis y las anotaciones de AspectJ, pero solo para ejecuciones de métodos a través de un proxy.
  - q: Una clase está anotada con @Aspect pero no con @Component, y no hay ningún @Bean que la registre. ¿Qué pasa?
    options:
      - Spring la detecta igualmente al escanear
      - El aspecto no se aplica, porque no es un bean
      - El arranque falla
      - Se aplica solo a los beans del mismo paquete
    answer: 1
    explain: "@Aspect lo procesa el auto-proxy creator, pero solo sobre beans existentes. @Aspect no está meta-anotada con @Component, así que el escaneo la ignora."
---
## @step:problem — La misma línea en cada método
Auditoría: el box quiere apuntar cada operación de sus servicios (quién reservó, quién canceló, quién renovó). La versión inicial añade una línea `audit.add(...)` **al principio de cada método**.

Funciona, pero esa línea está repetida en `book`, en `cancel`, en `MembershipService`, en `PaymentService`… y se mezcla con la lógica de negocio.

> [!problem]
> La auditoría es una **preocupación transversal** (*cross-cutting concern*): atraviesa muchas clases que no tienen nada más en común. Como la seguridad, las transacciones o las métricas.
@describe: El atleta envía POST booking al controlador, que llama a book() en LoggingBookingService, resaltado en rojo: la auditoría está mezclada con el negocio.

## @step:vocabulary — El vocabulario de AOP
AOP saca ese código a un sitio aparte. Antes de ver código, el vocabulario (sale en el examen casi literal):

- **Join point**: un punto de la ejecución donde se puede intervenir. En Spring AOP, siempre **la ejecución de un método**.
- **Pointcut**: una expresión que **elige** join points («todos los métodos públicos de los servicios»).
- **Advice**: el **código** que se ejecuta en esos puntos, y cuándo (antes, después, alrededor).
- **Aspect**: el módulo que junta pointcuts y advices.
- **Target**: el objeto real, `BookingService`, que ya solo tiene negocio.
- **Proxy**: el objeto que Spring pone delante del target para ejecutar los advices.
- **Weaving**: el proceso de aplicar los aspectos. Spring lo hace **en tiempo de ejecución, con proxies**.

> [!key-idea]
> Advice = qué y cuándo. Pointcut = dónde. Aspect = los dos juntos.
@describe: Dentro del contexto, el controlador, el proxy de BookingService y el target BookingService; debajo, AuditAspect. El proxy y el aspecto están resaltados.

## @step:aspect — Un aspecto con @Aspect
`AuditAspect` es una clase normal con dos anotaciones:

- **`@Aspect`**: contiene advices.
- **`@Component`**: tiene que ser un bean. `@Aspect` **no** es un estereotipo, así que sin `@Component` (o un `@Bean`) el escaneo no la registra.

Su método `audit(JoinPoint jp)` lleva **`@Before(...)`**: se ejecutará antes de cada método que cumpla el pointcut. El `JoinPoint` le dice qué método es (`getSignature()`) y con qué argumentos (`getArgs()`).

> [!spring]
> En Spring a secas hace falta **`@EnableAspectJAutoProxy`** en una clase de configuración. Spring Boot lo activa solo en cuanto encuentra AspectJ en el classpath (aquí, `spring-boot-starter-aspectj`).
@describe: AuditAspect, resaltado, envía add() a AuditLog. Arriba, el flujo controlador, proxy y BookingService.

## @step:pointcuts — Pointcuts con nombre
Puedes escribir la expresión dentro del `@Before`, pero es mejor darle **nombre** con `@Pointcut` sobre un método vacío y reutilizarla:

- `serviceLayer()`: `execution(public * com.spring2learn.box.aop.service.*Service.*(..))`.
- `tracked()`: `@annotation(com.spring2learn.box.aop.Tracked)`, cualquier método con esa anotación.
- `serviceCallFor(athlete)`: combina con `&&` y **enlaza** el primer argumento con `args(athlete, ..)`.

Los advices se refieren a ellos por su nombre completo: `@Before("com.spring2learn.box.aop.aspect.BoxPointcuts.serviceLayer()")`.
@describe: BoxPointcuts, resaltado, envía serviceLayer() a AuditAspect: el aspecto usa el pointcut con nombre.

## @step:expressions — Leer una expresión execution
La anatomía: `execution(modificadores? retorno tipo-declarante?.método(parámetros) throws?)`. Lo que lleva `?` es opcional.

- `*` = cualquier cosa en **un** segmento (un tipo, un nombre, un paquete).
- `..` = **cualquier número**: de parámetros en `(..)`, de subpaquetes en `com.box..*`.
- `(String, String)` exige exactamente esos parámetros; `(String)` no casa con un método de dos.

Otros designadores frecuentes: `within(paquete..*)` (todo lo de un paquete), `@annotation(Anotación)`, `bean(*Service)` (por nombre de bean, solo en Spring), `args(...)`, `this(Tipo)` (el proxy) y `target(Tipo)` (el objeto real).

> [!exam]
> El test comprueba cada expresión con `AspectJExpressionPointcut.matches(...)`. En el examen te darán expresiones así y te preguntarán si un método concreto casa. Fíjate en el retorno, en los paquetes (`.*` frente a `..*`) y en los parámetros.
@describe: BoxPointcuts sigue resaltado mientras el código muestra qué métodos casan con cada expresión.

## @step:request — La petición atraviesa el proxy
Sigue `POST /api/bookings`:

1. El controlador llama a `book()`… en el **proxy** (es lo que Spring le inyectó).
2. El proxy ve que `book` casa con `serviceLayer()` y ejecuta el **`@Before`**: se apunta la línea.
3. El proxy llama a `book()` en el **target**, que devuelve la reserva.

El test confirma el resultado, la línea de auditoría y que el bean es un proxy **CGLIB**: `BookingService` no implementa ninguna interfaz, así que Spring crea una subclase.
@describe: Los paquetes recorren la cadena: POST booking al controlador, book() al proxy, @Before hacia AuditAspect y book() del proxy al target BookingService.

## @step:self-invocation — Trampa: this se salta el proxy
`bookBoth()` llama dos veces a `this.book()`. Desde el controlador, el proxy intercepta `bookBoth()` y el advice se ejecuta **una vez**.

Pero las dos llamadas internas ocurren **dentro del target**: `this` es el objeto real, no el proxy, así que el advice **no se ejecuta** para ellas.

> [!exam]
> Es la trampa número uno de AOP (y de `@Transactional`, `@Cacheable`, `@Async`…). Tampoco se interceptan métodos `private` ni `final`, ni objetos creados con `new` fuera del contenedor.
@describe: El paquete bookBoth() va del proxy a BookingService, resaltado: las llamadas internas a book() se quedan dentro del target.

## @step:jdk-cglib — Proxy JDK o proxy CGLIB
`MembershipService` sí implementa una interfaz, `Renewals`. En Spring a secas (`proxyTargetClass = false`, el valor por defecto de `@EnableAspectJAutoProxy`):

- Con interfaz → **proxy dinámico de la JDK**: un objeto nuevo que **implementa las mismas interfaces**, pero no hereda de tu clase.
- Sin interfaz → **CGLIB**: una **subclase** de tu clase.

Consecuencia: `getBean(MembershipService.class)` **falla** (el proxy no es un `MembershipService`) y hay que pedirlo como `Renewals`. Además, el `JoinPoint` informa del método de la interfaz (`Renewals.renew`).

> [!exam]
> Spring Boot pone `spring.aop.proxy-target-class=true` por defecto: **siempre CGLIB**, haya interfaz o no. Por eso en Boot sí puedes inyectar la clase concreta (lo comprueba `BootProxyTest`).
@describe: El controlador envía renew() al proxy JDK, resaltado junto a la interfaz Renewals: el proxy y MembershipService implementan Renewals, pero el proxy no es un MembershipService.

## @step:recap — Resumen
- **AOP** separa preocupaciones transversales: aspect = pointcut (dónde) + advice (qué y cuándo).
- **Spring AOP** = proxies en tiempo de ejecución, solo ejecuciones de métodos de beans.
- **`@Aspect` + `@Component`**, y `@EnableAspectJAutoProxy` fuera de Boot.
- **`execution(...)`**: `*` un segmento, `..` cualquier número.
- **Trampas**: `this`, `private`/`final`, y proxy JDK (Spring) frente a CGLIB (Boot).

> [!key-idea]
> Si algo «mágico» no ocurre al llamar a tu método, pregúntate primero si la llamada pasó por el proxy.
@describe: Vista final: controlador, proxy y BookingService arriba; AuditAspect con sus pointcuts y el AuditLog debajo.
