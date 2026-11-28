---
title: Ciclo de vida de un bean
summary: El controlador de la puerta del box intentaba abrir en su constructor, antes de tener el reloj. Recorre las fases por las que pasa cada bean, desde la receta hasta la destrucción, y el orden exacto de los callbacks que pregunta el examen.
minutes: 14
level: intermediate
recap:
  intent: "Spring crea cada bean en un orden fijo: primero ajusta las recetas (BeanFactoryPostProcessor), luego instancia, inyecta, llama a los Aware, pasa el bean por los BeanPostProcessor antes y después de inicializarlo y, al cerrar, lo destruye. Saber qué ocurre en cada fase te dice dónde poner cada cosa."
  pieces:
    - "`BeanFactoryPostProcessor`: modifica **definiciones** antes de crear beans (p. ej. `PropertySourcesPlaceholderConfigurer`)"
    - "`BeanPostProcessor`: `postProcessBeforeInitialization` y `postProcessAfterInitialization`, para **cada** bean"
    - "Inicialización: `@PostConstruct` → `InitializingBean.afterPropertiesSet()` → `@Bean(initMethod)`"
    - "Destrucción: `@PreDestroy` → `DisposableBean.destroy()` → `@Bean(destroyMethod)`"
    - "Interfaces `Aware`: `BeanNameAware`, `BeanFactoryAware`, `ApplicationContextAware`"
  remember:
    - "Orden completo: definiciones → BFPP → constructor → inyección → Aware → BPP before → init (`@PostConstruct`, `afterPropertiesSet`, `initMethod`) → BPP after → listo → destrucción (`@PreDestroy`, `destroy`, `destroyMethod`)"
    - "En el constructor todavía no hay inyección por setter o campo: el trabajo de arranque va en `@PostConstruct`"
    - "`@PostConstruct` lo ejecuta un BeanPostProcessor (`CommonAnnotationBeanPostProcessor`); `@Autowired`, otro (`AutowiredAnnotationBeanPostProcessor`)"
    - "Los proxies de AOP y `@Transactional` se crean en `postProcessAfterInitialization`: el contexto guarda el proxy, no tu objeto"
    - "Los `@Bean` que devuelven BFPP (y conviene también los BPP) se declaran `static`"
    - "`@PostConstruct` y `@PreDestroy` son de Jakarta (`jakarta.annotation`), no de Spring"
  traps:
    - "Un BFPP trabaja con definiciones, no con instancias: si llama a `getBean()` crea beans antes de tiempo y se saltan los BPP"
    - "Los prototypes no reciben callbacks de destrucción"
    - "Con `@Bean`, un método público `close()` o `shutdown()` se usa como destroy method **inferido** aunque no lo declares"
    - "Llamar a la lógica de inicio desde el constructor con dependencias de setter da `NullPointerException`"
  related:
    - java-config
    - bean-scopes
    - aop-concepts
quiz:
  - q: ¿En qué orden se llaman los métodos de inicialización de un bean que usa los tres mecanismos?
    options:
      - initMethod → afterPropertiesSet → @PostConstruct
      - "@PostConstruct → afterPropertiesSet → initMethod"
      - afterPropertiesSet → @PostConstruct → initMethod
      - El orden no está definido
    answer: 1
    explain: Primero la anotación (la procesa un BeanPostProcessor en la fase «before initialization»), luego la interfaz InitializingBean y por último el método declarado en @Bean(initMethod). La destrucción sigue el mismo patrón, anotación, interfaz y método declarado.
  - q: ¿Qué diferencia a un BeanFactoryPostProcessor de un BeanPostProcessor?
    options:
      - Ninguna, uno es el alias del otro
      - El BFPP solo funciona en Spring Boot
      - El BPP se ejecuta una sola vez y el BFPP una vez por bean
      - El BFPP trabaja sobre las definiciones de los beans antes de que se cree ninguno; el BPP trabaja sobre cada instancia, antes y después de su inicialización
    answer: 3
    explain: Un BFPP modifica las «recetas» (propiedades, ámbito, marcadores ${…}). Un BPP recibe cada objeto ya creado y puede modificarlo o sustituirlo, por ejemplo por un proxy.
  - q: ¿En qué fase crea Spring el proxy de un bean con métodos @Transactional?
    options:
      - En el constructor del bean
      - En un BeanFactoryPostProcessor
      - En postProcessAfterInitialization de un BeanPostProcessor
      - Al compilar, con un plugin de Maven
    answer: 2
    explain: Los auto-proxy creators de AOP son BeanPostProcessors que, después de inicializar el bean, devuelven un proxy en su lugar. Por eso lo que te inyectan es el proxy.
  - q: "Un bean recibe su Clock por un setter con @Autowired y en el constructor hace LocalTime.now(clock). ¿Qué pasa?"
    options:
      - Funciona, Spring inyecta antes de llamar al constructor
      - NullPointerException al crear el bean, porque la inyección por setter ocurre después del constructor
      - Spring detecta el problema y reordena las llamadas
      - Se usa el reloj del sistema por defecto
    answer: 1
    explain: Primero se instancia (constructor) y después se inyectan setters y campos. La lógica que necesita dependencias va en @PostConstruct, o bien las dependencias entran por el constructor.
  - q: ¿Por qué se recomienda declarar static el método @Bean que devuelve un BeanFactoryPostProcessor?
    options:
      - Para que solo exista uno por JVM
      - Porque los métodos static son más rápidos
      - Para que Spring pueda crearlo sin instanciar antes su clase @Configuration, que de otro modo se crearía demasiado pronto
      - Es obligatorio, si no, no compila
    answer: 2
    explain: Los BFPP se ejecutan antes que cualquier bean normal. Si el método no es static, la clase de configuración se tiene que crear antes de tiempo y pierde el procesado de @Autowired y @Value; Spring lo avisa en el log.
  - q: Cierras el contexto. ¿En qué orden se llaman los callbacks de destrucción de un singleton que usa los tres?
    options:
      - "@PreDestroy → DisposableBean.destroy() → destroyMethod"
      - destroyMethod → destroy() → @PreDestroy
      - destroy() → @PreDestroy → destroyMethod
      - Solo se llama uno de los tres
    answer: 0
    explain: El mismo orden que en la inicialización, anotación, interfaz y método declarado. Y recuerda que a los prototypes no se les llama ninguno.
---
## @step:problem — Abrir la puerta antes de tener reloj
El controlador de la puerta del box (`EagerDoor`) tiene que apuntar a qué hora abre. Recibe el `Clock` por un **setter** con `@Autowired` y, en su **constructor**, hace `LocalTime.now(clock)`.

Resultado: `NullPointerException` al arrancar. Cuando se ejecuta el constructor, Spring **todavía no ha inyectado** nada: el setter se llama después.

> [!problem]
> Necesitas un momento «el bean ya tiene todas sus dependencias, ahora inicialízate». Ese momento existe, pero para usarlo hay que conocer las fases del ciclo de vida.
@describe: EagerDoor, en rojo, recibe el Clock demasiado tarde: el paquete too late llega cuando el constructor ya ha fallado.

## @step:definitions — Fase 0: las recetas y el BeanFactoryPostProcessor
Antes de crear un solo bean, Spring lee la configuración y construye una **`BeanDefinition`** por bean: la receta (clase, ámbito, dependencias, propiedades, métodos de inicio y fin).

Un **`BeanFactoryPostProcessor`** (BFPP) puede **modificar las recetas** en ese momento. `CapacityPostProcessor` cambia la definición de `doorController` para que Spring le ponga `capacity = 20`.

El BFPP más famoso es `PropertySourcesPlaceholderConfigurer`, el que sustituye los `${…}`.

> [!exam]
> Un BFPP trabaja con **definiciones, no con objetos**. Por eso su método `@Bean` debe ser `static`: se ejecuta antes de que exista cualquier bean, incluida su propia clase de configuración.
@describe: LifecycleConfig envía una BeanDefinition a CapacityPostProcessor, los dos resaltados; DoorController aún no está creado.

## @step:build — Fases 1 a 3: instanciar, inyectar, Aware
Con las recetas listas, para cada singleton:

1. **Instancia**: llama al constructor (si el constructor tiene parámetros, esas dependencias se resuelven aquí).
2. **Inyecta** lo demás: `@Autowired` en setters y campos (`setClock`) y las propiedades de la definición (`setCapacity(20)`, que puso el BFPP).
3. Llama a las interfaces **`Aware`** que implemente: `BeanNameAware.setBeanName`, `BeanFactoryAware`, `ApplicationContextAware`…

> [!key-idea]
> Tras el paso 3 el objeto tiene todo lo que necesita… pero todavía no se ha **inicializado**.
@describe: DoorController, resaltado, recibe capacity=20 del post-processor y setClock() del Clock, también resaltado.

## @step:bpp — Fase 4 y 8: el BeanPostProcessor
Un **`BeanPostProcessor`** (BPP) recibe **cada bean** del contexto en dos momentos:

- `postProcessBeforeInitialization`: justo antes de los callbacks de inicio.
- `postProcessAfterInitialization`: justo después.

Los dos devuelven un objeto: puede ser el mismo bean o **otro que lo sustituya**.

Gran parte de Spring está hecha de BPPs: `@Autowired` lo procesa `AutowiredAnnotationBeanPostProcessor` y `@PostConstruct`, `CommonAnnotationBeanPostProcessor`. Nuestro `LoggingBeanPostProcessor` es `PriorityOrdered` para ejecutarse antes que este último y que el log muestre el orden clásico.
@describe: LoggingBeanPostProcessor, resaltado, envía before / after a DoorController: lo procesa antes y después de inicializarse.

## @step:init — Fases 5 a 7: los callbacks de inicio
Entre el «before» y el «after» van los métodos de inicialización, **en este orden**:

1. **`@PostConstruct`** (anotación de Jakarta). Aquí es donde `DoorController` calcula `openedAt`: el reloj ya está.
2. **`InitializingBean.afterPropertiesSet()`** (interfaz de Spring, acopla tu clase a Spring).
3. **`@Bean(initMethod = "openDoors")`** (útil para clases que no puedes anotar, como las de una librería).

> [!exam]
> Memoriza el patrón: **anotación → interfaz → método declarado**. Vale igual para la destrucción. La opción recomendada es `@PostConstruct`, que no te ata a Spring.
@describe: DoorController, resaltado, ejecuta sus tres callbacks de inicio con todas sus dependencias ya inyectadas.

## @step:proxy — Después de inicializar llega el proxy
`postProcessAfterInitialization` puede devolver **otro objeto**. `AuditingPostProcessor` lo hace con las clases anotadas con `@Audited`: crea un proxy con `ProxyFactory` que anota cada llamada y devuelve el proxy.

A partir de ahí, el contexto guarda y reparte **el proxy**, no tu `CheckInDesk`. El test lo comprueba con `AopUtils.isCglibProxy`.

> [!spring]
> Así funcionan AOP, `@Transactional`, `@Cacheable` o `@Async`: un BPP (un *auto-proxy creator*) sustituye el bean por un proxy al final de su inicialización.
@describe: AuditingPostProcessor, resaltado, envía getProxy() a CheckInDesk (proxy): el contexto guardará el proxy en lugar del objeto original.

## @step:order — El orden completo, comprobado
El test arranca el contexto, cierra y compara el registro con la lista exacta:

`BFPP` → `constructor` → `inyección` → `BeanNameAware` → `BPP before` → `@PostConstruct` → `afterPropertiesSet` → `initMethod` → `BPP after` → (bean en uso) → `@PreDestroy` → `destroy()` → `destroyMethod`.

> [!exam]
> Es probablemente el diagrama más preguntado de Spring Core. Si te lían con nombres, piensa en tres bloques: **recetas** (BFPP), **construcción** (constructor, inyección, Aware) e **inicialización envuelta por los BPP**.
@describe: CapacityPostProcessor, DoorController y LoggingBeanPostProcessor resaltados: las tres piezas del orden completo.

## @step:destroy — Al cerrar: la destrucción
Al llamar a `close()` (o al parar la aplicación), Spring destruye los singletons en orden inverso de dependencias:

1. **`@PreDestroy`**.
2. **`DisposableBean.destroy()`**.
3. **`@Bean(destroyMethod = "lockDoors")`**.

> [!warning]
> Con `@Bean`, si la clase tiene un método público `close()` o `shutdown()`, Spring lo llama aunque no lo declares (*destroy method inferido*). Para evitarlo: `@Bean(destroyMethod = "")`. Y a los **prototypes** no se les llama nada.
@describe: DoorController, resaltado, ejecuta sus tres callbacks de destrucción al cerrarse el contexto.

## @step:recap — Resumen
- **Recetas**: `BeanDefinition` + `BeanFactoryPostProcessor` (static).
- **Construcción**: constructor → inyección → `Aware`.
- **Inicialización**: BPP before → `@PostConstruct` → `afterPropertiesSet` → `initMethod` → BPP after (aquí aparecen los proxies).
- **Destrucción**: `@PreDestroy` → `destroy` → `destroyMethod` (no para prototypes).

> [!key-idea]
> No hagas trabajo en el constructor que dependa de otros beans: para eso está `@PostConstruct`.
@describe: Vista final de la escalera: LifecycleConfig, CapacityPostProcessor, DoorController con su Clock y LoggingBeanPostProcessor.
