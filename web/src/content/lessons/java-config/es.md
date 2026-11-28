---
title: Configuración Java
summary: La lista de precios del box la usan dos servicios y debe existir una sola. Mira cómo una clase @Configuration lo garantiza con un proxy CGLIB, qué cambia en modo lite y cómo se reparte la configuración con @Import.
minutes: 12
level: beginner
recap:
  intent: Una clase `@Configuration` es una fábrica de beans escrita en Java. Cada método `@Bean` es una receta; Spring la llama una vez y guarda el resultado. Para que las llamadas entre métodos `@Bean` respeten el singleton, Spring sustituye tu clase por una subclase CGLIB.
  pieces:
    - "`@Configuration`: marca la clase como fuente de definiciones; por defecto `proxyBeanMethods = true`"
    - "`@Bean`: el método devuelve el bean; el nombre es el del método salvo `@Bean(name = …)`"
    - "Parámetros de un método `@Bean`: Spring los resuelve como dependencias"
    - "`@Import({A.class, B.class})`: compone varias clases de configuración"
    - "`@Configuration(proxyBeanMethods = false)`: modo *lite*, sin subclase CGLIB"
    - "`AnnotationConfigApplicationContext(BoxConfig.class)`: arranca desde una o varias clases de configuración"
  remember:
    - "En una clase `@Configuration` normal, llamar a `priceList()` desde otro método `@Bean` devuelve el singleton del contenedor, no un objeto nuevo"
    - "Lo consigue una subclase generada (`PricingConfig$$SpringCGLIB$$0`) que intercepta los métodos `@Bean`"
    - "En modo lite (o con `@Bean` dentro de un `@Component`) una llamada entre métodos es una llamada Java: crea otro objeto"
    - "Pedir la dependencia como **parámetro** del método `@Bean` funciona igual en los dos modos"
    - "`@Bean(name = {\"boxClock\", \"clock\"})`: el primero es el nombre, el resto son alias"
    - "`@Import` también acepta clases `@Component`, `ImportSelector` e `ImportBeanDefinitionRegistrar`"
  traps:
    - "Una clase `@Configuration` no puede ser `final` (CGLIB necesita heredar): falla con `BeanDefinitionParsingException`"
    - "Los métodos `@Bean` tampoco pueden ser `private` ni `final` si quieres que el proxy los intercepte"
    - "Dos beans con el mismo nombre: en Spring «a pelo» gana el último en silencio; en Spring Boot el arranque falla con `BeanDefinitionOverrideException`"
    - "Un método `@Bean` `static` no pasa por el proxy (se usa para `BeanFactoryPostProcessor`, lo verás en el ciclo de vida)"
  related:
    - ioc-container
    - component-scan
    - bean-lifecycle
quiz:
  - q: "En una clase anotada solo con @Configuration, membershipService() y dropInService() llaman a priceList(). ¿Cuántos PriceList hay en el contenedor?"
    options:
      - Tres, uno por llamada más el bean
      - Dos, uno por servicio
      - Uno; el proxy CGLIB devuelve el singleton en cada llamada
      - Ninguno; las llamadas entre métodos @Bean no están permitidas
    answer: 2
    explain: Spring genera una subclase CGLIB de la clase @Configuration. Cuando un método @Bean llama a otro, la subclase intercepta la llamada y devuelve el bean ya creado del contenedor.
  - q: ¿Qué cambia con @Configuration(proxyBeanMethods = false)?
    options:
      - Los beans pasan a tener ámbito prototype
      - La clase no se envuelve en CGLIB; una llamada a otro método @Bean crea un objeto nuevo
      - Spring deja de registrar los métodos @Bean
      - Solo cambia el nombre de los beans
    answer: 1
    explain: En modo lite no hay proxy. Los métodos @Bean siguen registrando beans, pero llamar a uno desde otro es Java normal. Por eso, en modo lite, las dependencias se piden como parámetros. Spring Boot usa este modo en sus autoconfiguraciones porque arranca más rápido.
  - q: ¿Qué pasa al arrancar un contexto con una clase `final` anotada con @Configuration?
    options:
      - Arranca en modo lite automáticamente
      - Falla con BeanDefinitionParsingException, porque CGLIB no puede crear la subclase
      - Arranca, pero sus beans son prototype
      - Arranca sin problemas; final no afecta a Spring
    answer: 1
    explain: Spring valida las clases @Configuration con proxyBeanMethods = true y rechaza las final con el mensaje «@Configuration class … may not be final». Con proxyBeanMethods = false sí se permitiría.
  - q: "¿Cómo se llama el bean de este método? `@Bean(name = {\"boxClock\", \"clock\"}) public Clock systemClock()`"
    options:
      - boxClock, con el alias clock; systemClock no existe como nombre
      - systemClock, con alias boxClock y clock
      - clock, porque gana el último
      - Clock, por el tipo
    answer: 0
    explain: El primer valor de name es el nombre del bean y los demás son alias. Cuando das un nombre explícito, el del método deja de usarse.
  - q: Dos clases de configuración definen un bean llamado greeting. ¿Qué ocurre en una aplicación Spring Boot con la configuración por defecto?
    options:
      - Gana el primero que se registró
      - Gana el último, sin avisar
      - El arranque falla con BeanDefinitionOverrideException
      - Spring renombra el segundo a greeting#1
    answer: 2
    explain: Spring Framework permite sobrescribir definiciones (gana la última), pero Spring Boot lo desactiva por defecto (spring.main.allow-bean-definition-overriding=false) para que un nombre repetido no pase desapercibido.
  - q: ¿Qué hace @Import(PricingConfig.class) sobre BoxConfig?
    options:
      - Copia el código de PricingConfig dentro de BoxConfig al compilar
      - Hace que PricingConfig herede de BoxConfig
      - Solo funciona si PricingConfig está en el mismo paquete
      - Registra también las definiciones de PricingConfig cuando se carga BoxConfig
    answer: 3
    explain: Con @Import compones la configuración. Arrancas con una sola clase de entrada y Spring procesa también las importadas, sin depender del escaneo de paquetes.
---
## @step:bean-method — Una receta por bean
La lista de precios del box (`PriceList`) es cara de construir: en la vida real saldría de un fichero o de la base de datos. En la lección anterior viste que una clase `@Configuration` describe los beans. Ahora mira cada pieza con calma:

- `@Configuration` marca la clase como fuente de definiciones de beans.
- Cada método `@Bean` es una **receta**: Spring lo llama y lo que devuelve pasa a ser un bean.
- El **nombre** del bean es el del método (`priceList`) y el **tipo**, el que devuelve.

> [!key-idea]
> La configuración Java es código normal: puedes usar `if`, leer propiedades o llamar a constructores con lo que quieras. A cambio, el compilador te avisa de los errores de tipos.
@describe: En el contexto aparecen PricingConfig y PriceList, resaltados. Un paquete new PriceList() viaja de la configuración al bean.

## @step:inter-bean — ¿Uno o dos PriceList?
Los dos servicios necesitan la lista. La forma más directa es que sus métodos `@Bean` **llamen** a `priceList()`.

Pero espera: en Java, llamar dos veces a un método que hace `new PriceList()` crea **dos objetos**. Si fuera así, la membresía y el drop-in tendrían listas distintas, y una actualización de precios solo llegaría a una de ellas.

> [!problem]
> Si cada llamada a `priceList()` creara una lista nueva, el «singleton» no sería tal.
@describe: Aparecen MembershipService y DropInService. PricingConfig, resaltado, envía priceList() a cada uno de los dos servicios.

## @step:cglib — El proxy CGLIB de @Configuration
Spring lo resuelve así: al arrancar, **no** usa tu clase `PricingConfig` tal cual. Genera una subclase con CGLIB (`PricingConfig$$SpringCGLIB$$0`) que sobrescribe cada método `@Bean`:

1. Si el bean ya existe en el contenedor, lo devuelve.
2. Si no, llama a tu método original, guarda el resultado y lo devuelve.

Así, `priceList()` devuelve **siempre el mismo objeto** y los dos servicios comparten lista. El test lo demuestra con `isSameAs` y mirando el nombre de la clase.

> [!spring]
> Es el mismo mecanismo de proxy que verás en AOP y en `@Transactional`: Spring se pone delante de tus métodos sin que cambies una línea.
@describe: En lugar de PricingConfig está su proxy CGLIB, resaltado junto a PriceList. Los paquetes same viajan de PriceList a cada servicio: los dos reciben el mismo objeto.

## @step:lite — Modo lite: sin proxy
Con `@Configuration(proxyBeanMethods = false)` le dices a Spring que **no** genere la subclase. Es el **modo lite**:

- Arranca algo más rápido y gasta menos memoria (Spring Boot lo usa en todas sus autoconfiguraciones).
- Pero una llamada entre métodos `@Bean` vuelve a ser Java normal: `membershipService()` recibe una **copia nueva** de `PriceList` que ni siquiera es un bean.

La forma segura, en cualquier modo, es pedir la dependencia como **parámetro** del método: `dropInService(PriceList priceList)`. Spring resuelve el parámetro con el bean del contenedor.

> [!exam]
> Los métodos `@Bean` dentro de una clase `@Component` (o sin ninguna anotación de clase) también funcionan en modo lite. Si el examen te enseña llamadas entre métodos `@Bean` en un `@Component`, la respuesta es «se crean objetos distintos».
@describe: Ahora está LitePricingConfig, resaltado. Además del bean PriceList aparece una copia, también resaltada, que va a MembershipService; DropInService recibe el bean de verdad.

## @step:import — Repartir la configuración con @Import
Una sola clase de configuración para todo el box crecería sin control. Lo normal es repartirla por temas y componerla:

- `PricingConfig` con los precios y servicios de cobro.
- `ClockConfig` con el reloj del box.
- `BoxConfig`, la entrada, con `@Import({PricingConfig.class, ClockConfig.class})`.

Arrancas el contenedor con `BoxConfig` y Spring procesa también las importadas. No depende del escaneo de paquetes: la composición es explícita.

> [!spring]
> El ejemplo arranca Spring Boot escaneando solo el paquete `web` y trae la configuración con `@Import(BoxConfig.class)`. Así `LitePricingConfig` se queda fuera y no choca con `PricingConfig`.
@describe: Vista completa. BoxConfig, resaltado arriba, envía @Import a PricingConfig y a ClockConfig. Debajo, los beans PriceList, MembershipService, DropInService y boxClock.

## @step:naming — Nombres y alias
Por defecto, el nombre del bean es el del método. Lo cambias con `@Bean(name = …)`:

- `@Bean("boxClock")` le da otro nombre.
- `@Bean(name = {"boxClock", "clock"})`: el primero es el **nombre** y los demás, **alias**. Los dos llevan al mismo objeto.
- En cuanto das un nombre explícito, el del método (`systemClock`) **deja de existir** como nombre.

> [!warning]
> Los nombres importan cuando hay varios beans del mismo tipo: buscar o inyectar por nombre es una forma de desambiguar.
@describe: ClockConfig y el bean boxClock están resaltados. Un paquete con los nombres boxClock y clock viaja de la configuración al bean.

## @step:overriding — Trampa: dos beans con el mismo nombre
`FirstConfig` y `SecondConfig` definen los dos un bean llamado `greeting`. ¿Qué pasa?

- En **Spring Framework** a secas, la segunda definición **sustituye** a la primera sin avisar: `greeting` vale `"second"`.
- En **Spring Boot**, el arranque **falla** con `BeanDefinitionOverrideException`, porque `spring.main.allow-bean-definition-overriding` es `false` por defecto.

> [!exam]
> Pregunta trampa típica: el comportamiento depende de si hay Spring Boot o no. En Boot puedes reactivar la sobrescritura con esa propiedad, pero casi siempre es mejor renombrar.
@describe: FirstConfig y SecondConfig, este último en rojo, envían "first" y "second" al mismo bean greeting, resaltado.

## @step:final-trap — Trampa: final y private
Como Spring necesita **heredar** de tu clase `@Configuration` para crear el proxy:

- La clase **no puede ser `final`**: el contexto no arranca y el mensaje dice que la clase *may not be final*.
- Los métodos `@Bean` no deberían ser `private` ni `final`: el proxy no puede sobrescribirlos.

> [!exam]
> Si la clase es `final` pero lleva `proxyBeanMethods = false`, sí arranca, porque ya no hay subclase. Lo que el examen quiere oír es la causa: CGLIB funciona por herencia.
@describe: En lugar de PricingConfig hay una clase final FinalConfig, en rojo con un aviso, junto al bean PriceList que no llega a crearse.

## @step:recap — Resumen
- **`@Configuration` + `@Bean`**: recetas en Java; nombre del bean = nombre del método.
- **Proxy CGLIB** (por defecto): las llamadas entre métodos `@Bean` devuelven el singleton.
- **Modo lite** (`proxyBeanMethods = false` o `@Bean` en un `@Component`): sin proxy; pide las dependencias como parámetros.
- **`@Import`** compone la configuración desde una entrada.
- **Trampas**: clase `final`, nombres repetidos (Boot falla, Spring sobrescribe).

> [!key-idea]
> Cuando una anotación de Spring «hace magia» con tus métodos, piensa en un proxy. Aquí es CGLIB sobre tu clase de configuración.
@describe: Vista final: BoxConfig importa PricingConfig y ClockConfig, que crean PriceList, MembershipService, DropInService y boxClock dentro del contexto.
