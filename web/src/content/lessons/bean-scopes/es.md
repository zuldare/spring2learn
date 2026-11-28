---
title: Ámbitos de los beans
summary: La clasificación del box es una para todos, pero cada atleta necesita su propio cronómetro. Elige el ámbito de cada bean, descubre por qué un prototype dentro de un singleton se congela y cómo lo arreglan ObjectProvider, @Lookup y los proxies con ámbito.
minutes: 13
level: intermediate
recap:
  intent: El ámbito (*scope*) dice cuántas instancias de un bean crea el contenedor y cuánto viven. Singleton (por defecto) es una por contenedor; prototype, una nueva cada vez que se pide; request y session, una por petición o sesión HTTP.
  pieces:
    - "`@Scope(\"singleton\" | \"prototype\" | \"request\" | \"session\" | \"application\")` o las constantes de `ConfigurableBeanFactory` y `WebApplicationContext`"
    - "`@RequestScope`, `@SessionScope`, `@ApplicationScope`: atajos que ya traen `proxyMode = TARGET_CLASS`"
    - "`ObjectProvider<T>` (o `jakarta.inject.Provider<T>`): pide el bean al contenedor en cada uso"
    - "`@Lookup`: Spring sobrescribe un método para que devuelva un bean nuevo"
    - "`@Lazy`: retrasa la creación de un singleton hasta que se usa"
  remember:
    - "Singleton = una instancia **por contenedor** (no por JVM, como el patrón Singleton del GoF)"
    - Los singletons se crean al arrancar el contexto; los prototypes, cuando se piden
    - Un singleton con estado mutable debe ser seguro para hilos; lo ideal es que no tenga estado
    - "El contenedor no gestiona el final de un prototype: no llama a `@PreDestroy` ni a `destroy-method`"
    - "request, session y application solo existen en un contexto web"
    - "Para meter un bean de ámbito corto en uno largo, inyecta un **proxy** (`proxyMode`) o un `ObjectProvider`"
  traps:
    - "Inyectar un prototype en un singleton por constructor lo crea **una sola vez**: el singleton siempre usa el mismo"
    - "`@Scope(\"request\")` sin `proxyMode` inyectado en un singleton falla al arrancar: no hay petición en curso"
    - "Cerrar el contexto no destruye los prototypes"
    - "`@Lazy` en la clase solo retrasa la creación; si otro bean no lazy lo inyecta, se crea igualmente al arrancar (salvo que también pongas `@Lazy` en el punto de inyección)"
  related:
    - ioc-container
    - bean-lifecycle
    - aop-concepts
quiz:
  - q: ¿Cuál es el ámbito por defecto de un bean de Spring y qué significa?
    options:
      - prototype; una instancia nueva por cada inyección
      - singleton; una instancia por contenedor de Spring
      - singleton; una instancia por JVM
      - request; una instancia por petición HTTP
    answer: 1
    explain: El singleton de Spring es una instancia por ApplicationContext. Si arrancas dos contextos en la misma JVM, cada uno tiene la suya, a diferencia del patrón Singleton del GoF.
  - q: CoachBoard (singleton) recibe un WodTimer (prototype) por constructor. ¿Cuántos WodTimer usará CoachBoard a lo largo de la vida de la aplicación?
    options:
      - Uno; se inyectó al crear el singleton y no se vuelve a pedir
      - Uno por llamada a sus métodos
      - Ninguno; no se puede inyectar un prototype en un singleton
      - Uno por hilo
    answer: 0
    explain: La inyección ocurre una sola vez, al crear el singleton. Para obtener uno nuevo cada vez hay que volver a pedírselo al contenedor, con ObjectProvider, Provider, @Lookup o un proxy con ámbito.
  - q: Cierras el contexto con close(). ¿A qué beans se les llama el método @PreDestroy?
    options:
      - A todos los beans, sea cual sea su ámbito
      - Solo a los prototypes
      - Solo a los singletons (y a los beans de ámbitos que gestionan su destrucción)
      - A ninguno; @PreDestroy solo se llama al parar la JVM
    answer: 2
    explain: El contenedor crea los prototypes, los configura y se los entrega al cliente, y a partir de ahí se olvida de ellos. Su limpieza es responsabilidad de quien los pidió.
  - q: Un singleton TraceController inyecta un bean @Scope("request") sin proxyMode. ¿Qué pasa al arrancar la aplicación web?
    options:
      - Funciona; Spring crea el bean request al arrancar
      - Spring cambia automáticamente el ámbito a singleton
      - Se inyecta null hasta que llega la primera petición
      - Falla, porque al crear el singleton no hay ninguna petición activa de la que sacar el bean
    answer: 3
    explain: Sin proxy, Spring intenta resolver el bean request en el arranque y no hay petición en curso (lanza una excepción del tipo «Scope 'request' is not active»). Con proxyMode = TARGET_CLASS, o con @RequestScope, se inyecta un proxy que busca el bean de la petición actual en cada llamada.
  - q: ¿Qué hace @Lookup sobre un método abstracto `protected abstract WodTimer newTimer()`?
    options:
      - Busca el bean WodTimer en el classpath al compilar
      - Spring genera una subclase que implementa el método para que devuelva el bean WodTimer del contenedor en cada llamada
      - Marca el método como opcional
      - Convierte la clase en un prototype
    answer: 1
    explain: Es la «inyección por método» (method injection). Spring sobrescribe el método con CGLIB y cada llamada hace un getBean(WodTimer.class); si el bean es prototype, cada vez obtienes uno nuevo.
  - q: LazyReport lleva @Lazy y nadie lo inyecta. ¿Cuándo se crea?
    options:
      - La primera vez que alguien lo pide al contenedor
      - Al arrancar el contexto, como todos los singletons
      - Nunca; los beans @Lazy hay que crearlos a mano
      - Cada vez que se pide, porque @Lazy implica prototype
    answer: 0
    explain: "@Lazy no cambia el ámbito, solo el momento de crear el singleton. Ojo: si un bean no lazy lo inyecta, se crea al arrancar para satisfacer esa dependencia, salvo que el punto de inyección también lleve @Lazy (entonces se inyecta un proxy perezoso)."
---
## @step:singleton — Una clasificación para todos
`Leaderboard` guarda el mejor tiempo de cada atleta. Tiene que haber **una sola**, compartida por todo el box. Es el comportamiento por defecto: **singleton**.

- Una instancia **por contenedor**, creada al arrancar.
- Todos los beans que la inyectan reciben la misma.
- Todas las peticiones (y todos los hilos) la usan a la vez.

> [!warning]
> Si un singleton tiene estado que cambia, debe ser **seguro para hilos**. Por eso `Leaderboard` usa un `ConcurrentHashMap`. Lo ideal en un servicio es no guardar estado de una petición en sus atributos.
@describe: El atleta envía record() a Leaderboard, resaltado dentro del contexto: una sola clasificación compartida.

## @step:prototype — Un cronómetro para cada atleta
El cronómetro (`WodTimer`) es distinto: guarda **cuándo empezó un atleta concreto**. Si fuera singleton, el segundo atleta pisaría la hora de salida del primero.

Con `@Scope("prototype")` (o la constante `ConfigurableBeanFactory.SCOPE_PROTOTYPE`), el contenedor crea **una instancia nueva cada vez** que alguien la pide, ya sea con `getBean()` o al inyectarla.

> [!key-idea]
> Singleton para lo compartido y sin estado de conversación (servicios, repositorios). Prototype para objetos con estado propio que no deben compartirse.
@describe: Tres cronómetros, WodTimer #1, #2 y #3, resaltados en ámbar: cada petición al contenedor crea uno nuevo.

## @step:no-destroy — Nadie limpia los prototypes
El test pide dos cronómetros y comprueba que son distintos. Luego cierra el contexto… y `@PreDestroy` **no se llama** en ninguno.

Para un prototype, el contenedor crea el objeto, lo configura (inyecta dependencias, llama a `@PostConstruct`) y se lo entrega a quien lo pidió. A partir de ahí **no guarda referencia**: no sabe cuándo dejarás de usarlo.

> [!exam]
> «El contenedor no gestiona el ciclo de vida completo de un prototype» es casi literal la respuesta que buscan. Si tiene recursos que liberar, la limpieza es cosa del cliente.
@describe: Los tres cronómetros siguen en el contexto, sin resaltar: al cerrar el contenedor ninguno recibe la llamada de destrucción.

## @step:trap — Trampa: un prototype dentro de un singleton
`CoachBoard` es un singleton y recibe un `WodTimer` por el constructor. Parece que cada atleta tendrá su cronómetro, pero no:

- La inyección ocurre **una vez**, cuando se crea `CoachBoard`.
- Desde entonces, `timerForNextAthlete()` devuelve **siempre el mismo** objeto.

El ámbito prototype significa «uno nuevo cada vez que **se pide al contenedor**», y el singleton solo lo pidió una vez.

> [!exam]
> Es una de las preguntas más repetidas de ámbitos. La respuesta: hay que volver a pedírselo al contenedor en cada uso (siguiente paso).
@describe: CoachBoard y WodTimer #1, resaltados. Un paquete only once va del cronómetro al singleton: se inyectó una sola vez.

## @step:provider — ObjectProvider: pedirlo cada vez
`HeatService` no inyecta un cronómetro, sino un **`ObjectProvider<WodTimer>`**: un mango para pedirle cronómetros al contenedor cuando quiera.

Cada `timers.getObject()` es un `getBean()` en miniatura, así que cada atleta recibe uno nuevo (#2, #3…). Además tiene `getIfAvailable()` y `getIfUnique()` para dependencias opcionales.

> [!spring]
> `jakarta.inject.Provider<T>` hace lo mismo con el estándar JSR-330. En el examen verás las dos. La alternativa «fea» sería inyectar el `ApplicationContext` y llamar a `getBean()`, que acopla tu clase a Spring.
@describe: HeatService, resaltado, envía getObject() dos veces y obtiene dos cronómetros distintos, WodTimer #2 y #3, también resaltados.

## @step:lookup — @Lookup: inyección por método
Otra forma, sin tocar la API de Spring en tu código: declara un método (puede ser abstracto) que devuelva el tipo que quieres y anótalo con **`@Lookup`**.

Spring genera una subclase (CGLIB otra vez) que **implementa ese método** para que haga `getBean(WodTimer.class)` en cada llamada. Es la llamada *method injection*.

> [!warning]
> Como hay una subclase CGLIB, la clase no puede ser `final`, y el método no puede ser `private`. `@Lookup` no funciona en beans creados con `@Bean` (ahí Spring no controla la instanciación).
@describe: LookupHeatService, resaltado, envía newTimer() dos veces y recibe WodTimer #2 y WodTimer #3.

## @step:request-scope — request y session: un proxy delante
En una aplicación web hay ámbitos ligados a HTTP: **request** (uno por petición), **session** (uno por sesión), **application** (uno por `ServletContext`).

`RequestTrace` es `@RequestScope`: cada petición tiene su propio identificador. Pero `TraceController` es un singleton creado al arrancar, cuando no hay ninguna petición. ¿Qué se le inyecta?

Un **proxy**. `@RequestScope` equivale a `@Scope(value = "request", proxyMode = ScopedProxyMode.TARGET_CLASS)`. El controlador guarda el proxy y, en cada llamada a `id()`, el proxy busca el `RequestTrace` **de la petición en curso**.

> [!exam]
> Con `@Scope("request")` a secas, sin `proxyMode`, inyectarlo en un singleton **falla al arrancar** («Scope 'request' is not active»). Los atajos `@RequestScope` y `@SessionScope` ya traen el proxy.
@describe: El atleta envía GET /api/trace a TraceController; el proxy de RequestTrace, resaltado, le pasa id() al objeto de la petición 1. A la derecha espera el de la petición 2.

## @step:lazy — @Lazy: crear al primer uso
Los singletons se crean al arrancar, y así los errores salen pronto. Pero un bean caro que casi nunca se usa (un informe mensual) puede esperar: **`@Lazy`** retrasa su creación hasta que alguien lo pide.

- `@Lazy` no cambia el ámbito: sigue siendo singleton.
- Si otro bean que **no** es lazy lo inyecta, se crea al arrancar para satisfacer la dependencia… salvo que el punto de inyección también lleve `@Lazy`, y entonces Spring inyecta un proxy perezoso.

> [!spring]
> En Spring Boot puedes hacer todos los beans perezosos con `spring.main.lazy-initialization=true`. Arranca antes, pero los errores de configuración aparecen tarde.
@describe: LazyReport, resaltado en ámbar, aparece en el contexto junto a otros beans: solo se crea la primera vez que alguien lo pide.

## @step:recap — Resumen
- **singleton** (por defecto): uno por contenedor, creado al arrancar, compartido; mejor sin estado.
- **prototype**: uno nuevo por petición al contenedor; Spring no lo destruye.
- **request / session / application**: solo en web, y con **proxy** si los inyectas en algo más longevo.
- **Prototype en singleton**: se congela. Soluciones: `ObjectProvider`/`Provider`, `@Lookup`, proxy con ámbito.
- **`@Lazy`**: mismo ámbito, creación al primer uso.

> [!key-idea]
> El ámbito responde a una pregunta: ¿cuánto tiempo debe vivir este estado y con quién se comparte?
@describe: Vista final: CoachBoard, HeatService y TraceController arriba, los tres cronómetros debajo y el proxy de RequestTrace a la derecha.
