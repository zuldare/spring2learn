---
title: El contenedor IoC
summary: El servicio de reservas del box se fabricaba sus propias piezas con new. Pásale las dependencias por el constructor, deja que el ApplicationContext las cree y las conecte, y entiende qué te pregunta el examen sobre todo ello.
minutes: 12
level: beginner
recap:
  intent: Tus clases no crean sus dependencias, las reciben. El contenedor de Spring (el ApplicationContext) lee la configuración, crea los beans y se los inyecta unos a otros. Eso es inversión de control (IoC) y su forma concreta, la inyección de dependencias (DI).
  pieces:
    - "`ApplicationContext`: el contenedor; hereda de `BeanFactory` y añade eventos, i18n, recursos y arranque *eager* de los singletons"
    - "`AnnotationConfigApplicationContext`: la implementación que arranca desde clases `@Configuration`"
    - "`@Configuration` + `@Bean`: una receta por bean; el nombre del bean es el del método"
    - "`getBean(Class)`, `getBean(String)`, `getBean(String, Class)`: buscar beans a mano (en tu código, casi nunca)"
    - "Bean: cualquier objeto cuyo ciclo de vida gestiona el contenedor"
  remember:
    - IoC es el principio (otro controla la creación); DI es la técnica (las dependencias entran por constructor, setter o campo)
    - El ámbito por defecto es singleton, una instancia por contenedor, creada al arrancar
    - La inyección por constructor es la recomendada; permite campos `final` y tests sin Spring
    - Si una clase tiene un solo constructor, Spring lo usa sin necesidad de `@Autowired`
    - El contenedor se cierra con `close()` (o try-with-resources) y entonces llama a los métodos de destrucción
    - En Spring Boot no creas el contexto tú, lo hace `SpringApplication.run()`
  traps:
    - "`getBean(Notifier.class)` con dos beans de ese tipo lanza `NoUniqueBeanDefinitionException`, no devuelve el primero"
    - "Un nombre que no existe lanza `NoSuchBeanDefinitionException`, nunca devuelve `null`"
    - "Un ciclo entre constructores (A necesita B y B necesita A) falla al arrancar con `BeanCurrentlyInCreationException`"
    - "`BeanFactory` crea los singletons de forma perezosa; `ApplicationContext`, al arrancar"
  related:
    - java-config
    - component-scan
    - bean-scopes
quiz:
  - q: ¿Qué describe mejor la inversión de control (IoC)?
    options:
      - Las clases llaman a Spring para pedirle cada dependencia cuando la necesitan
      - El control de crear y conectar los objetos pasa de tu código a un contenedor externo
      - Spring invierte el orden de ejecución de los métodos de un bean
      - Una técnica para evitar herencia usando interfaces
    answer: 1
    explain: Con IoC tu código deja de decidir qué objetos crea y cómo los conecta. Lo hace el contenedor. La inyección de dependencias es la forma concreta de hacerlo; pedirle cosas a Spring a mano (getBean) es justo lo contrario, el patrón *service locator*.
  - q: Un contexto tiene dos beans de tipo Notifier, emailNotifier y smsNotifier. ¿Qué hace context.getBean(Notifier.class)?
    options:
      - Devuelve el primero que se registró
      - Devuelve null
      - Lanza NoUniqueBeanDefinitionException
      - Devuelve una lista con los dos
    answer: 2
    explain: Buscar por tipo exige un único candidato (o uno marcado como @Primary). Con dos, Spring no adivina y lanza NoUniqueBeanDefinitionException. Para obtenerlos todos existe getBeansOfType(Notifier.class).
  - q: ¿Qué nombre tiene el bean definido por este método? `@Bean public Notifier notifier() { … }` dentro de BoxConfig
    options:
      - notifier
      - Notifier
      - boxConfig.notifier
      - emailNotifier, por la clase que devuelve
    answer: 0
    explain: Por defecto, el nombre de un bean @Bean es el nombre del método. Puedes cambiarlo con @Bean("otroNombre") o @Bean(name = {"a", "b"}), que además admite alias.
  - q: ¿Cuál es una diferencia real entre BeanFactory y ApplicationContext?
    options:
      - BeanFactory solo funciona con XML y ApplicationContext solo con anotaciones
      - ApplicationContext crea los singletons al arrancar y añade eventos, mensajes i18n y acceso a recursos; BeanFactory es el núcleo mínimo y crea los beans al pedirlos
      - BeanFactory es más moderno y sustituye a ApplicationContext
      - No hay diferencia; son dos nombres de la misma interfaz
    answer: 1
    explain: ApplicationContext extiende BeanFactory. Lo que añade (arranque eager de singletons, publicación de eventos, MessageSource, ResourceLoader, registro automático de BeanPostProcessors) es la razón por la que en la práctica siempre usas un ApplicationContext.
  - q: ¿Por qué se recomienda la inyección por constructor frente a la de campo (@Autowired en el atributo)?
    options:
      - Porque la inyección de campo no funciona con beans singleton
      - Porque es la única que Spring Boot soporta
      - Porque las dependencias quedan explícitas, pueden ser final y puedes instanciar la clase en un test sin Spring
      - Porque es más rápida en tiempo de ejecución
    answer: 2
    explain: Con constructor, la clase no se puede crear sin sus dependencias, los campos son inmutables y un test unitario hace new BookingService(fake1, fake2). La inyección de campo esconde las dependencias y obliga a usar reflexión o Spring para probar.
  - q: Coach tiene un constructor que recibe Schedule y Schedule uno que recibe Coach, los dos @Component. ¿Qué pasa al arrancar?
    options:
      - Spring crea primero uno vacío y luego le inyecta el otro
      - El contexto no arranca; la causa raíz es BeanCurrentlyInCreationException
      - Arranca, pero el segundo bean recibe null
      - Spring crea dos instancias de cada uno para romper el ciclo
    answer: 1
    explain: Con inyección por constructor no hay forma de crear ninguno de los dos primero. Spring lo detecta y falla. Rediseñar para quitar el ciclo es la solución buena; @Lazy en uno de los parámetros o la inyección por setter son parches.
---
## @step:problem — Un servicio que se lo guisa todo
En el box, `BookingController` recibe la reserva de un atleta y llama a `NewingBookingService`. Para hacer su trabajo, el servicio necesita dos colaboradores: un repositorio que lleva la cuenta de las plazas y un notificador que manda el correo de confirmación.

El servicio los crea él mismo, con `new`, en sus propios atributos.

> [!problem]
> El servicio no solo decide **qué** hace (reservar), también decide **con qué** lo hace: un `InMemorySpotRepository` de 12 plazas y un `EmailNotifier`. Esa segunda decisión no le corresponde.
@describe: El atleta envía POST booking a BookingController, que llama a book() en NewingBookingService, resaltado en rojo. El servicio está conectado directamente a InMemorySpotRepository y a EmailNotifier.

## @step:smell — Atado a sus piezas
Ese `new` tiene consecuencias:

- **No puedes probarlo** sin una base de datos real (o lo que haya detrás del repositorio). No hay forma de colarle un doble de test.
- **No puedes cambiar** el notificador por SMS sin editar y recompilar el servicio.
- **Cada servicio** que necesite un repositorio crea el suyo, así que hay varias copias con estados distintos.

> [!warning]
> El acoplamiento no está en el `import`, está en el `new`. Quien hace `new` de una clase concreta queda atado a ella para siempre.
@describe: El diagrama no cambia. InMemorySpotRepository y EmailNotifier están resaltados: el servicio los crea con new y no se pueden sustituir.

## @step:injection — Que te den las piezas: inyección de dependencias
Dale la vuelta. `BookingService` declara lo que necesita en su **constructor**, y lo declara con interfaces: `SpotRepository` y `Notifier`. Ya no sabe qué implementación le llega, ni le importa.

Esto es la **inyección de dependencias (DI)**: las dependencias entran desde fuera. Hay tres sabores:

- **Constructor** (la recomendada): dependencias obligatorias, campos `final`, objeto completo desde el primer momento.
- **Setter**: para dependencias opcionales o que cambian.
- **Campo** (`@Autowired` en el atributo): cómoda, pero esconde las dependencias y complica los tests.

> [!key-idea]
> La **inversión de control (IoC)** es el principio: tu clase deja de controlar la creación de sus colaboradores. La DI es la técnica que lo hace posible.
@describe: Aparece BookingService, resaltado junto a las interfaces SpotRepository y Notifier, que se le inyectan. InMemorySpotRepository implementa SpotRepository y EmailNotifier implementa Notifier.

## @step:container — Alguien tiene que hacer los new: el ApplicationContext
Si el servicio ya no hace `new`, alguien tiene que hacerlo. Ese alguien es el **contenedor IoC** de Spring, el `ApplicationContext`.

Le das una **configuración** (aquí, la clase `BoxConfig` con un método `@Bean` por objeto) y él:

1. Lee las definiciones de los beans.
2. Crea cada bean en el orden que piden sus dependencias.
3. Inyecta unos en otros: ve que `bookingService(...)` pide un `SpotRepository` y un `Notifier` y le pasa los dos beans que ya tiene.

Un **bean** no es más que eso: un objeto cuyo ciclo de vida gestiona el contenedor.

> [!spring]
> En un test o una app sin Boot creas el contexto tú: `new AnnotationConfigApplicationContext(BoxConfig.class)`. En Spring Boot lo crea `SpringApplication.run()`, pero es el mismo contenedor.
@describe: Aparece la plataforma del ApplicationContext con BoxConfig, ambos resaltados. Un paquete @Bean viaja de BoxConfig a BookingService: la configuración le dice al contenedor cómo crearlo.

## @step:request — Una reserva, con todo conectado
Ahora sigue la petición. El atleta hace `POST /api/bookings?athlete=Ana&wod=Fran`, el controlador llama a `book()` y el servicio usa sus dos dependencias inyectadas: `takeSpot()` en el repositorio y `send()` en el notificador.

El test pide los beans al contexto de dos formas:

- **Por tipo**: `getBean(BookingService.class)`.
- **Por nombre y tipo**: `getBean("notifier", Notifier.class)`. El nombre de un bean `@Bean` es el nombre de su método.

Y comprueba algo importante: pedir el bean dos veces devuelve **la misma instancia**. El ámbito por defecto es **singleton**: un objeto por contenedor, creado al arrancar.

> [!warning]
> `getBean()` está bien en tests y en código de arranque. En tu lógica de negocio, no: pedirle cosas al contenedor a mano es el patrón *service locator*, lo contrario de la inyección.
@describe: Los paquetes recorren la cadena: POST booking del atleta al controlador, book() al servicio resaltado, y desde el servicio takeSpot() hacia SpotRepository y send() hacia Notifier.

## @step:plain-test — El premio: tests sin Spring
Como `BookingService` recibe sus dependencias, un test unitario no necesita contenedor. Le pasas dos **dobles** escritos como lambdas (las dos interfaces tienen un solo método):

- un repositorio falso que dice que quedan 0 plazas;
- un notificador que apunta a quién ha avisado.

El test es Java puro: `new BookingService(fake, recorder)`, y en milisegundos.

> [!key-idea]
> Si para probar una clase necesitas arrancar Spring, probablemente esa clase está creando sus dependencias o escondiéndolas. La DI por constructor hace que la clase sea fácil de probar por diseño.
@describe: Sin el contexto de Spring: BookingService con sus dos interfaces y, en lugar de las implementaciones reales, dos dobles de test resaltados, wod -> 0 y recorder.

## @step:lookup — Cuando la búsqueda falla
Vuelve al contenedor. Si añades un segundo notificador, `smsNotifier`, ahora hay **dos beans de tipo `Notifier`**. ¿Qué devuelve `getBean(Notifier.class)`?

Nada: lanza `NoUniqueBeanDefinitionException`. Spring no elige por ti. Y si pides un nombre que no existe, `getBean("coach")`, lanza `NoSuchBeanDefinitionException`. **Nunca devuelve `null`.**

Sobre la diferencia entre las dos interfaces del contenedor:

- `BeanFactory` es el núcleo: crea beans cuando se los piden (de forma perezosa).
- `ApplicationContext` la extiende y crea los singletons **al arrancar** (así los errores salen pronto), publica eventos, resuelve mensajes i18n y carga recursos.

> [!exam]
> Pregunta clásica: «¿qué pasa si hay dos beans del mismo tipo?». Al buscar o al inyectar por tipo, `NoUniqueBeanDefinitionException`, salvo que uno sea `@Primary` o desambigües con `@Qualifier` o por nombre. Lo verás en la lección de component scanning.
@describe: El contexto muestra un tercer bloque, smsNotifier, que también implementa Notifier. Notifier, EmailNotifier y smsNotifier están resaltados: dos candidatos para el mismo tipo.

## @step:cycle — Trampa: dependencias circulares
`Coach` necesita un `Schedule` en su constructor y `Schedule` necesita un `Coach` en el suyo. Para crear el primero hace falta el segundo, y para el segundo, el primero.

Spring lo detecta al arrancar y el contexto **no llega a levantarse**: la causa raíz es `BeanCurrentlyInCreationException`.

> [!exam]
> Con inyección por constructor, un ciclo es un error de arranque. Con inyección por setter o de campo Spring puede romperlo (crea uno, luego el otro y después inyecta), y por eso a veces «funciona». Spring Boot prohíbe los ciclos por defecto desde la versión 2.6 (`spring.main.allow-circular-references=false`). La respuesta correcta casi siempre es rediseñar.
@describe: Dentro del contexto solo quedan Coach y Schedule, los dos en rojo, con flechas que van de uno al otro en los dos sentidos: un ciclo que impide crear cualquiera de ellos.

## @step:recap — Resumen
Empezaste con un servicio que hacía `new` de todo y terminaste con un contenedor que lo monta:

- **IoC**: el contenedor controla la creación; **DI**: las dependencias entran por constructor (mejor), setter o campo.
- **ApplicationContext** lee la configuración, crea los beans al arrancar y los conecta.
- **Singleton por defecto**: una instancia por contenedor.
- **Buscar por tipo** exige un candidato único; buscar algo que no existe lanza excepción, nunca `null`.
- **Ciclos entre constructores** rompen el arranque.

> [!key-idea]
> Cada vez que en Spring escribes una clase con un constructor que recibe interfaces, estás dejando que el contenedor haga el trabajo sucio por ti.
@describe: Vista final: el atleta, el controlador y BookingService dentro del ApplicationContext, con BoxConfig, las interfaces SpotRepository y Notifier y sus implementaciones.
