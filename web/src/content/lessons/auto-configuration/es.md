---
title: Autoconfiguración
summary: Cada app del box copiaba la misma clase para montar el marcador. Conviértelo en una autoconfiguración que Spring Boot descubre sola, que se activa según el classpath y las propiedades, que se aparta si la app trae su propio bean y que puedes inspeccionar, excluir y probar.
minutes: 14
level: advanced
recap:
  intent: "La autoconfiguración son clases `@Configuration` normales, listadas en `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, cuyos beans solo se crean si se cumplen unas condiciones (`@ConditionalOnClass`, `@ConditionalOnMissingBean`, `@ConditionalOnProperty`…). Así Boot configura lo habitual y se aparta en cuanto declaras lo tuyo."
  pieces:
    - "`@EnableAutoConfiguration` (dentro de `@SpringBootApplication`)"
    - "`@AutoConfiguration` (con `before`/`after` para ordenar) y el fichero `AutoConfiguration.imports`"
    - "`@ConditionalOnClass` / `@ConditionalOnMissingClass`, `@ConditionalOnBean` / `@ConditionalOnMissingBean`"
    - "`@ConditionalOnProperty(prefix, name, havingValue, matchIfMissing)`, `@ConditionalOnWebApplication`, `@ConditionalOnResource`"
    - "`exclude` / `excludeName` en `@SpringBootApplication`, `spring.autoconfigure.exclude`"
    - "`debug=true` / `--debug` → informe de condiciones; endpoint de Actuator `conditions`"
    - "`ApplicationContextRunner`, `WebApplicationContextRunner`, `FilteredClassLoader` para probar"
  remember:
    - "La autoconfiguración se procesa **después** de tu configuración: por eso `@ConditionalOnMissingBean` sabe si ya declaraste el bean"
    - "*Back-off*: si defines tu propio bean del tipo, el autoconfigurado no se crea"
    - "`@ConditionalOnClass` mira el classpath: añadir un starter activa autoconfiguraciones; quitarlo, las desactiva"
    - "Desde Boot 2.7/3.0 las autoconfiguraciones se registran en `AutoConfiguration.imports`; antes, en `spring.factories`"
    - "El informe de condiciones (`debug=true`) lista *positive matches*, *negative matches*, exclusiones y clases sin condiciones"
    - "Un starter propio suele tener un módulo `…-autoconfigure` con el código y un `…-starter` vacío que lo trae con sus dependencias"
  traps:
    - "Las clases de autoconfiguración **no** deben estar en un paquete que escanee tu `@ComponentScan`: se cargarían como configuración normal, sin respetar el orden"
    - "`@ConditionalOnBean` depende del orden de evaluación: en autoconfiguraciones, ordénalas con `after`/`@AutoConfigureAfter`"
    - "En una clase con clases anidadas, las anidadas se procesan antes que los `@Bean` de la exterior: un `@ConditionalOnBean` en una anidada no ve esos beans"
    - "`@EnableWebMvc` o tu propio `DataSource` desactivan (por *back-off*) partes enteras de la autoconfiguración"
  related:
    - boot-intro
    - boot-properties
    - java-config
quiz:
  - q: ¿Dónde busca Spring Boot 3/4 las clases de autoconfiguración candidatas?
    options:
      - En todas las clases anotadas con @Configuration del classpath
      - En los ficheros META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports de cada jar
      - En application.properties
      - En el paquete de la clase principal
    answer: 1
    explain: Cada jar con autoconfiguración lista sus clases, una por línea, en ese fichero. En Boot 2.x se usaba la clave EnableAutoConfiguration de META-INF/spring.factories, que ya no se admite para esto.
  - q: Una autoconfiguración declara @Bean @ConditionalOnMissingBean Scoreboard scoreboard(). Tu aplicación define su propio bean Scoreboard. ¿Qué pasa?
    options:
      - La autoconfiguración se aparta (back-off) y solo existe tu bean
      - Hay dos beans Scoreboard y el arranque falla
      - El de la autoconfiguración sustituye al tuyo
      - Spring Boot pide que elijas con @Primary
    answer: 0
    explain: La autoconfiguración se evalúa después de la configuración del usuario, así que @ConditionalOnMissingBean ve tu bean y no crea el suyo. Es el mecanismo que te permite personalizar cualquier cosa de Boot declarando un bean.
  - q: ¿Qué hace @ConditionalOnClass(name = "org.springframework.jdbc.core.JdbcTemplate")?
    options:
      - Crea un JdbcTemplate
      - Exige que exista un bean JdbcTemplate
      - Activa la configuración solo si esa clase está en el classpath
      - Falla si la clase no existe
    answer: 2
    explain: Las condiciones de clase permiten que la autoconfiguración reaccione a las dependencias. Usar el nombre como texto (name) evita errores de carga cuando la clase no está.
  - q: ¿Cómo ves por qué una autoconfiguración se ha aplicado o no?
    options:
      - No se puede saber
      - Mirando el pom.xml
      - Con @EnableAutoConfiguration(verbose = true)
      - Arrancando con debug=true (o --debug), que imprime el informe de condiciones; o con el endpoint conditions de Actuator
    answer: 3
    explain: El ConditionEvaluationReport recoge el resultado de cada condición (positive y negative matches, exclusiones). debug=true lo escribe en el log al arrancar.
  - q: ¿Cómo desactivas una autoconfiguración concreta?
    options:
      - Borrando su jar
      - Con @SpringBootApplication(exclude = X.class) o la propiedad spring.autoconfigure.exclude
      - Con @Profile("none")
      - No se puede
    answer: 1
    explain: Además de exclude existe excludeName (por nombre, útil si la clase no está en el classpath). La propiedad permite hacerlo sin tocar código, por entorno.
  - q: ¿Para qué sirve ApplicationContextRunner?
    options:
      - Para probar autoconfiguraciones arrancando contextos pequeños con distintas propiedades, configuraciones de usuario o classpath filtrado
      - Para arrancar la aplicación en producción
      - Para ejecutar CommandLineRunners
      - Para medir el tiempo de arranque
    answer: 0
    explain: Cada run() crea un contexto aislado y rápido. Con withPropertyValues, withUserConfiguration o withClassLoader(new FilteredClassLoader(...)) pruebas cada rama de las condiciones.
---
## @step:problem — La misma clase copiada en cada app
El marcador del box (`Scoreboard`) lo usan varias aplicaciones. Cada una copiaba `CopyPastedScoreboardConfig`:

- Crea **siempre** el marcador, con el título escrito a fuego.
- Crea **siempre** el controlador web, también en apps sin capa web.
- Si una app quiere su propio marcador, tiene que borrar o editar la clase copiada.

> [!problem]
> Una librería debería **configurarse sola** con valores razonables, **adaptarse** a lo que hay en la aplicación y **apartarse** cuando la aplicación quiere otra cosa. Es lo que hace Spring Boot con Tomcat, Jackson o el `DataSource`.
@describe: CopyPastedScoreboardConfig, resaltado en rojo, crea siempre ConsoleScoreboard y ScoreboardController.

## @step:imports — Cómo encuentra Boot las autoconfiguraciones
`@SpringBootApplication` incluye **`@EnableAutoConfiguration`**, que:

1. Lee de **cada jar** del classpath el fichero `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
2. Cada línea es una clase candidata. Este módulo trae la suya:

```text
com.spring2learn.box.autoconfig.scoreboard.ScoreboardAutoConfiguration
```

3. Evalúa sus condiciones y registra los beans que las cumplen, **después** de tu propia configuración.

La clase lleva **`@AutoConfiguration`** (un `@Configuration` sin proxies CGLIB, con `before`/`after` para ordenar respecto a otras).

> [!exam]
> En Boot 2.x la lista estaba en `META-INF/spring.factories`, bajo la clave `EnableAutoConfiguration`. Desde Boot 3 solo vale el fichero `.imports`. Y la autoconfiguración **no** debe estar en un paquete escaneado por la aplicación (por eso la app vive en `…autoconfig.app`).
@describe: @EnableAutoConfiguration lee el fichero AutoConfiguration.imports, que apunta a ScoreboardAutoConfiguration; los dos están resaltados.

## @step:conditions — Beans condicionales
Una autoconfiguración es una `@Configuration` cuyas piezas llevan **condiciones**:

- En la **clase**: `@ConditionalOnProperty(prefix = "box.scoreboard", name = "enabled", havingValue = "true", matchIfMissing = true)`. Activa salvo que pongas `box.scoreboard.enabled=false`.
- En el **`@Bean`**: `@ConditionalOnMissingBean`. Solo si no hay ya un `Scoreboard`.

Familia de condiciones más preguntada: `@ConditionalOnClass` / `@ConditionalOnMissingClass`, `@ConditionalOnBean` / `@ConditionalOnMissingBean`, `@ConditionalOnProperty`, `@ConditionalOnWebApplication` / `@ConditionalOnNotWebApplication` y `@ConditionalOnResource`. Todas se basan en `@Conditional` de Spring Framework.
@describe: ScoreboardAutoConfiguration pide evaluar las condiciones, resaltadas; como se cumplen, se crea ConsoleScoreboard.

## @step:back-off — Back-off: tu bean gana
Si la aplicación declara su **propio** `Scoreboard` (aquí, `tvScoreboard`), `@ConditionalOnMissingBean` lo ve y la autoconfiguración **no crea el suyo**. Queda un solo bean: el tuyo.

Funciona porque las autoconfiguraciones se procesan **después** de la configuración del usuario.

> [!key-idea]
> Esta es la regla de oro de Spring Boot: para cambiar algo autoconfigurado, **declara tu propio bean**. Tu `DataSource`, tu `ObjectMapper` o tu `SecurityFilterChain` hacen que Boot se aparte.
@describe: Tu propio Scoreboard, resaltado, llega a las condiciones: como ya existe uno, la autoconfiguración no crea el suyo.

## @step:classpath — Reaccionar al classpath
Las partes opcionales se activan según el **classpath** y el **tipo de aplicación**:

- `ScoreboardWebConfiguration` necesita `@ConditionalOnWebApplication` **y** `@ConditionalOnClass(name = "…DispatcherServlet")`: el controlador solo aparece en apps web con Spring MVC.
- `JdbcScoreboardConfiguration` pide `JdbcTemplate`, que **no** está en este módulo: no se crea.

Así funciona todo Boot: añadir `spring-boot-starter-data-jpa` pone Hibernate en el classpath y se activan sus autoconfiguraciones; quitarlo las apaga.

> [!warning]
> Usa `name = "…"` (texto) en `@ConditionalOnClass` cuando la clase puede faltar: una referencia `.class` a una clase ausente puede romper la carga de la configuración.
@describe: El classpath, resaltado, dice que hay DispatcherServlet pero no JdbcTemplate: se crea ScoreboardController y se salta JdbcScoreboard.

## @step:runner — Probar autoconfiguraciones: ApplicationContextRunner
Para probar cada rama sin arrancar la aplicación entera, **`ApplicationContextRunner`** crea contextos pequeños y rápidos:

- `.withConfiguration(AutoConfigurations.of(ScoreboardAutoConfiguration.class))`: la autoconfiguración que pruebas.
- `.withPropertyValues(...)`, `.withUserConfiguration(...)`: propiedades y beans de usuario.
- `.withClassLoader(new FilteredClassLoader(DispatcherServlet.class))`: simula que una clase no está.
- `WebApplicationContextRunner` para un contexto web.

`assertThat(ctx).hasSingleBean(...)` / `doesNotHaveBean(...)` comprueban el resultado.
@describe: ScoreboardAutoConfiguration y las condiciones, resaltadas, se evalúan en un contexto pequeño por cada caso de prueba.

## @step:report — El informe de condiciones
¿Por qué no tengo un `DataSource`? ¿Por qué se creó este bean? Arranca con **`debug=true`** (o `--debug`) y Boot imprime el **informe de condiciones**:

- *Positive matches*: autoconfiguraciones aplicadas y por qué.
- *Negative matches*: las descartadas y qué condición falló.
- *Exclusions* y *Unconditional classes*.

El test lee ese mismo informe (`ConditionEvaluationReport`) y comprueba que `ScoreboardAutoConfiguration#scoreboard` se aplicó y que no hay `DataSource` (no hay JDBC en el classpath). Con Actuator, el endpoint **`/actuator/conditions`** da lo mismo en JSON.
@describe: ScoreboardAutoConfiguration envía al informe de condiciones, resaltado, sus coincidencias positivas y negativas.

## @step:exclude — Excluir una autoconfiguración
Si no quieres una autoconfiguración:

- `@SpringBootApplication(exclude = ScoreboardAutoConfiguration.class)`, o `excludeName = "…"` si la clase puede no estar en el classpath.
- La propiedad **`spring.autoconfigure.exclude=…`**, que permite hacerlo por entorno sin tocar código (es lo que usa el test).

> [!exam]
> Excluir es más drástico que el *back-off*: con exclude no se crea **nada** de esa autoconfiguración. Si solo quieres sustituir un bean, declara el tuyo.
@describe: La propiedad spring.autoconfigure.exclude llega a ScoreboardAutoConfiguration, resaltada, y la aplicación arranca sin ella.

## @step:recap — Resumen
- **`@EnableAutoConfiguration`** carga las clases de `AutoConfiguration.imports`, **después** de tu configuración.
- **Condiciones**: `OnClass`, `OnMissingBean`, `OnProperty`, `OnWebApplication`…
- **Back-off**: tu bean gana; es la forma normal de personalizar Boot.
- **`debug=true`** → informe de condiciones; **`exclude`** / `spring.autoconfigure.exclude` para quitarlas.
- **`ApplicationContextRunner`** + `FilteredClassLoader` para probarlas.
- Un **starter propio** = módulo `-autoconfigure` + módulo `-starter` con las dependencias.

> [!key-idea]
> La autoconfiguración no es magia: son `@Configuration` normales con condiciones, y siempre puedes preguntar por qué se aplicaron.
@describe: Vista final: el descubrimiento arriba, las condiciones en el centro alimentadas por el classpath y tus beans, y los beans resultantes abajo.
