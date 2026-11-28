---
title: "Spring Boot: starters y arranque"
summary: "Arrancar la app del box a mano era crear el contexto, el Tomcat y el DispatcherServlet en el main. Mira qué hace Spring Boot por ti: @SpringBootApplication, SpringApplication.run, los starters, los runners, los eventos de arranque y el jar ejecutable."
minutes: 13
level: beginner
recap:
  intent: "Spring Boot es Spring con opiniones: los *starters* traen dependencias coherentes, la autoconfiguración crea los beans habituales según lo que hay en el classpath y `SpringApplication.run` arranca el contexto y el servidor embebido desde un `main`. El resultado se empaqueta como un jar ejecutable."
  pieces:
    - "`@SpringBootApplication` = `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan`"
    - "`SpringApplication.run(App.class, args)` → `ConfigurableApplicationContext`"
    - "`SpringApplicationBuilder`, `setWebApplicationType(...)`, `spring.main.*`"
    - "Starters: `spring-boot-starter-webmvc`, `-data-jpa`, `-security`, `-actuator`, `-test`…"
    - "`spring-boot-starter-parent` (o el BOM `spring-boot-dependencies`) y `spring-boot-maven-plugin`"
    - "`CommandLineRunner`, `ApplicationRunner`, `ApplicationReadyEvent`"
  remember:
    - "`@SpringBootConfiguration` es un `@Configuration`; por eso la clase principal puede declarar `@Bean`"
    - "`@ComponentScan` empieza en el paquete de la clase principal: ponla en el paquete raíz"
    - "`SpringApplication` decide el tipo de contexto según el classpath: servlet (Spring MVC), reactivo (WebFlux) o ninguno"
    - "Un starter es una dependencia sin código que agrupa otras; el *parent*/BOM fija sus versiones, por eso no pones `<version>`"
    - "Los runners se ejecutan cuando el contexto ya está listo, antes de `ApplicationReadyEvent`; su orden se fija con `@Order`"
    - "`CommandLineRunner` recibe `String... args`; `ApplicationRunner`, un `ApplicationArguments` ya analizado (`--box=norte`)"
    - "`spring-boot-maven-plugin` reempaqueta un **jar ejecutable** (*fat jar*) con las dependencias en `BOOT-INF/lib`: `java -jar app.jar`"
  traps:
    - "Si la clase principal está en un subpaquete, los componentes de los paquetes hermanos **no** se escanean"
    - "Spring Boot no es un framework distinto: sigue siendo Spring (mismo contenedor, mismas anotaciones)"
    - "Poner `@EnableWebMvc` en tu configuración **desactiva** la autoconfiguración de Spring MVC de Boot"
    - "Para desplegar como WAR en un servidor externo hace falta extender `SpringBootServletInitializer`"
  related:
    - auto-configuration
    - boot-properties
    - component-scan
quiz:
  - q: ¿Qué tres anotaciones combina @SpringBootApplication?
    options:
      - "@Configuration, @EnableWebMvc y @ComponentScan"
      - "@SpringBootConfiguration, @EnableAutoConfiguration y @ComponentScan"
      - "@SpringBootConfiguration, @EnableTransactionManagement y @EnableAutoConfiguration"
      - "@Component, @Bean y @Import"
    answer: 1
    explain: "@SpringBootConfiguration (una especialización de @Configuration), @EnableAutoConfiguration (activa la autoconfiguración) y @ComponentScan (desde el paquete de la clase)."
  - q: ¿Qué es un starter de Spring Boot?
    options:
      - Una dependencia que agrupa un conjunto coherente de dependencias para una funcionalidad (por ejemplo web, JPA o seguridad)
      - Una clase que arranca la aplicación
      - Un plugin de Maven obligatorio
      - Un script de inicio del sistema operativo
    answer: 0
    explain: Los starters apenas tienen código; son descriptores de dependencias. Con spring-boot-starter-webmvc tienes Spring MVC, Jackson y Tomcat embebido, y sus versiones las fija el parent o el BOM de Spring Boot.
  - q: ¿Cuándo se ejecuta un bean CommandLineRunner?
    options:
      - Antes de crear el contexto
      - Solo si se ejecuta desde la línea de comandos sin argumentos
      - Después de que el contexto se ha refrescado, durante SpringApplication.run y antes de ApplicationReadyEvent
      - Al cerrar la aplicación
    answer: 2
    explain: SpringApplication.run crea y refresca el contexto (arrancando el servidor), llama a los CommandLineRunner y ApplicationRunner en el orden de @Order y después publica ApplicationReadyEvent.
  - q: La clase @SpringBootApplication está en com.box.app y un @Service está en com.box.billing. ¿Qué pasa?
    options:
      - Se registra igualmente; Spring Boot escanea todo el classpath
      - No se registra, porque el escaneo empieza en com.box.app y solo baja por sus subpaquetes
      - Se registra solo si tiene @Primary
      - La aplicación no compila
    answer: 1
    explain: "@ComponentScan sin atributos usa el paquete de la clase anotada. Por eso se recomienda poner la clase principal en el paquete raíz (com.box), o usar scanBasePackages."
  - q: ¿Qué produce spring-boot-maven-plugin al empaquetar?
    options:
      - Un jar normal sin dependencias
      - Siempre un WAR
      - Una imagen de Docker obligatoriamente
      - Un jar ejecutable con las dependencias dentro (BOOT-INF/lib) que se arranca con java -jar
    answer: 3
    explain: El objetivo repackage crea un fat jar con un lanzador propio (JarLauncher) que carga tus clases y las dependencias anidadas y llama a tu main. También puede construir imágenes OCI con build-image, pero no es obligatorio.
  - q: Con spring-boot-starter-webmvc en el classpath, ¿cómo arrancas la aplicación sin servidor web (por ejemplo, para un proceso por lotes)?
    options:
      - "SpringApplicationBuilder(...).web(WebApplicationType.NONE), o spring.main.web-application-type=none"
      - No se puede; con el starter siempre arranca Tomcat
      - Quitando @SpringBootApplication
      - Poniendo server.port=-1 siempre
    answer: 0
    explain: SpringApplication deduce el tipo según el classpath, pero puedes forzarlo. Con NONE se crea un ApplicationContext normal, sin servidor embebido.
---
## @step:problem — Montarlo todo en el main
Antes de Spring Boot, arrancar la app web del box era trabajo de fontanería en el `main`:

1. Crear un `AnnotationConfigWebApplicationContext` y registrar la configuración, con `@EnableWebMvc`, Jackson, `DataSource`, transacciones… todo declarado a mano.
2. Crear un **Tomcat**, configurar el puerto y el conector.
3. Registrar el **`DispatcherServlet`** y mapearlo a `/`.
4. Arrancar y esperar.

Y además elegir y alinear a mano las versiones de decenas de dependencias.

> [!problem]
> Casi todas las aplicaciones Spring necesitan las mismas piezas, configuradas casi igual. Repetirlo en cada proyecto es tiempo perdido y fuente de errores.
@describe: El comando java -jar llama a ManualBootstrap, resaltado en rojo, que crea a mano el Tomcat y el DispatcherServlet.

## @step:annotation — @SpringBootApplication
Con Spring Boot, la clase principal lleva una anotación que es la suma de tres:

- **`@SpringBootConfiguration`**: es un `@Configuration` (puedes declarar `@Bean` en ella) y marca la clase que buscarán los tests con `@SpringBootTest`.
- **`@EnableAutoConfiguration`**: activa la **autoconfiguración** (siguiente lección).
- **`@ComponentScan`**: escanea **desde el paquete de esta clase** hacia abajo.

El test lo comprueba con `AnnotatedElementUtils`: la clase tiene las tres (y `@Configuration`, a través de `@SpringBootConfiguration`).

> [!exam]
> Pon la clase principal en el **paquete raíz**. Si está en `com.box.app`, un `@Service` en `com.box.billing` no se encuentra.
@describe: SpringApplication recibe la clase anotada con @SpringBootApplication, resaltada, como fuente principal de la configuración.

## @step:run — SpringApplication.run
`SpringApplication.run(BoxApplication.class, args)` hace todo el arranque:

1. Prepara el `Environment` (propiedades, perfiles, argumentos).
2. Elige el **tipo de contexto** según el classpath: con Spring MVC, uno web de servlet; con WebFlux, uno reactivo; sin nada web, uno normal.
3. Crea y **refresca** el contexto: escaneo, autoconfiguración y beans. Si es web, arranca el **servidor embebido**.
4. Ejecuta los **runners** y publica `ApplicationReadyEvent`.
5. **Devuelve** el `ConfigurableApplicationContext`.

El test arranca la app con `server.port=0` (un puerto libre) y comprueba que el contexto es un `WebServerApplicationContext` con un puerto real.
@describe: El comando llama a run(args) en SpringApplication; la autoconfiguración se activa y arranca el Tomcat embebido. SpringApplication y Tomcat están resaltados.

## @step:starters — Starters y el parent
¿De dónde salen Tomcat, Jackson o Hibernate? De los **starters**: dependencias **sin código** que agrupan todo lo necesario para una funcionalidad.

```xml
<parent>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-parent</artifactId>
  <version>4.0.9</version>
</parent>
<dependencies>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc</artifactId> <!-- sin <version> -->
  </dependency>
</dependencies>
```

- `spring-boot-starter-webmvc` trae Spring MVC, Jackson y Tomcat embebido; `-data-jpa`, Hibernate y Spring Data; `-security`, `-actuator`, `-test`…
- El **parent** (o importar el BOM `spring-boot-dependencies`) fija versiones compatibles de todo: por eso no escribes `<version>`. También configura el compilador, los recursos y el plugin de Boot.

> [!spring]
> En Spring Boot 4 el starter web de servlet se llama `spring-boot-starter-webmvc`; en versiones anteriores, `spring-boot-starter-web`. La idea es la misma.
@describe: Los starters del pom, fuera del contexto y resaltados, ponen los jar en el classpath; la autoconfiguración los ve y actúa.

## @step:runners — Código al arrancar: runners
Para hacer algo al arrancar (cargar datos, comprobar algo, lanzar un proceso), declara un bean de tipo:

- **`CommandLineRunner`**: recibe los argumentos tal cual, `String... args`.
- **`ApplicationRunner`**: recibe un **`ApplicationArguments`** ya analizado: `args.getOptionValues("box")` para `--box=norte`.

Se ejecutan cuando el contexto **ya está listo** (todos los beans creados, servidor arrancado), dentro de `run()`, en el orden de **`@Order`**. El test lo comprueba: `seed: 2 args` y luego `open: box=[norte]`.
@describe: SpringApplication llama a run(args) en los runners, resaltados, cuando el contexto ya está listo.

## @step:events — Eventos del arranque
Durante el arranque, `SpringApplication` publica eventos. Los más útiles:

- **`ApplicationStartedEvent`**: contexto refrescado, **antes** de los runners.
- **`ApplicationReadyEvent`**: **después** de los runners. La aplicación está lista para recibir tráfico.
- **`ApplicationFailedEvent`**: el arranque ha fallado.

`StartupHooks` escucha `ApplicationReadyEvent` con `@EventListener` y apunta `ready`, que en el log aparece **después** de los dos runners.

> [!exam]
> Orden para recordar: contexto refrescado → `ApplicationStartedEvent` → runners → `ApplicationReadyEvent`.
@describe: SpringApplication publica ApplicationReadyEvent, resaltado, después de ejecutar los runners.

## @step:customize — Personalizar el arranque
`SpringApplication` se puede ajustar antes de arrancar, con **`SpringApplicationBuilder`** o con propiedades `spring.main.*`:

- `.web(WebApplicationType.NONE)`: sin servidor aunque Spring MVC esté en el classpath (útil para procesos por lotes o herramientas).
- `.properties(...)`, `.profiles(...)`, banner (`spring.main.banner-mode=off`), arranque perezoso (`spring.main.lazy-initialization`)…

El segundo test arranca la misma aplicación sin servidor: el contexto **no** es un `WebServerApplicationContext`.
@describe: El comando pide web(NONE) a SpringApplication, resaltado: la aplicación arranca sin Tomcat.

## @step:jar — El jar ejecutable
`spring-boot-maven-plugin` (objetivo `repackage`) convierte el jar normal en un **jar ejecutable** (*fat jar*):

```text
box.jar
├── META-INF/MANIFEST.MF     Main-Class: org.springframework.boot.loader.launch.JarLauncher
├── BOOT-INF/classes/        tus clases y recursos
└── BOOT-INF/lib/            todas las dependencias, como jars anidados
```

`java -jar box.jar` arranca el **`JarLauncher`** de Spring Boot, que monta un classpath con los jars anidados y llama a tu `main`. No hace falta un servidor de aplicaciones: Tomcat va dentro.

> [!exam]
> Para desplegar como **WAR** en un Tomcat externo, empaqueta como `war` y extiende `SpringBootServletInitializer`. El plugin también puede crear imágenes de contenedor con `spring-boot:build-image`.
@describe: java -jar box.jar, resaltado, arranca el JarLauncher, que llama al main y este a SpringApplication.

## @step:recap — Resumen
- **`@SpringBootApplication`** = `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan` (desde el paquete raíz).
- **`SpringApplication.run`**: entorno → tipo de contexto → refresco (y servidor) → runners → `ApplicationReadyEvent`.
- **Starters** + **parent/BOM**: dependencias coherentes, sin versiones.
- **`CommandLineRunner`/`ApplicationRunner`** con `@Order`; **eventos** de arranque.
- **Fat jar** con `spring-boot-maven-plugin`: `java -jar`.

> [!key-idea]
> Spring Boot no sustituye a Spring: lo configura por ti con valores razonables que puedes cambiar.
@describe: Vista final: el comando, SpringApplication, la clase principal, la autoconfiguración y Tomcat en fila; los starters arriba y los runners y el evento de listo debajo.
