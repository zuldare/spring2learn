---
title: Propiedades en Spring Boot
summary: La configuración del box estaba repartida en decenas de @Value con el prefijo repetido y sin validar. Agrúpala en un record con @ConfigurationProperties, aprende dónde busca Boot las propiedades y en qué orden, cómo funcionan los perfiles y el relaxed binding, y cómo validar al arrancar.
minutes: 14
level: intermediate
recap:
  intent: "Spring Boot carga las propiedades de muchas fuentes (ficheros `application.properties`/`.yml`, ficheros por perfil, variables de entorno, propiedades del sistema, argumentos…) en un orden fijo de precedencia, y `@ConfigurationProperties` las vuelca en un objeto con tipos, valores por defecto y validación."
  pieces:
    - "`application.properties` / `application.yml` en `classpath:/`, `classpath:/config/`, `./` y `./config/`"
    - "`application-{perfil}.yml` + `spring.profiles.active`; documentos YAML con `spring.config.activate.on-profile`"
    - "`@ConfigurationProperties(prefix = \"box\")` sobre una clase o un *record*"
    - "`@ConfigurationPropertiesScan` o `@EnableConfigurationProperties(BoxProperties.class)`"
    - "`@Validated` + Bean Validation; `@DefaultValue` para valores por defecto en constructores"
    - "`spring.config.import`, `spring-boot-configuration-processor` (metadatos para el IDE)"
  remember:
    - "Precedencia (de más a menos, resumida): propiedades de test → argumentos de línea de comandos → `SPRING_APPLICATION_JSON` → propiedades del sistema (`-D`) → variables de entorno → ficheros de configuración → `@PropertySource` → valores por defecto"
    - "Entre ficheros: los de perfil ganan a los generales y los de fuera del jar, a los de dentro"
    - "*Relaxed binding*: `box.max-athletes`, `box.maxAthletes`, `box.max_athletes` y la variable `BOX_MAXATHLETES` llegan al mismo campo; la forma canónica es *kebab-case*"
    - "`@ConfigurationProperties` convierte tipos: `Duration` (`60m`, `PT45M`), `DataSize`, listas, mapas y objetos anidados"
    - "Un *record* o un constructor único se enlaza por constructor (inmutable); una clase con setters, por setters"
    - "Con `@Validated`, un valor inválido **impide arrancar** la aplicación"
  traps:
    - "Una clase `@ConfigurationProperties` no es un bean por sí sola: hace falta `@ConfigurationPropertiesScan`, `@EnableConfigurationProperties` o `@Component`"
    - "El *relaxed binding* no vale para `@Value`, que pide el nombre exacto (salvo la forma *kebab-case* canónica)"
    - "Si el mismo directorio tiene `application.properties` y `application.yml`, gana el `.properties`"
    - "`@ConfigurationProperties` no admite SpEL; `@Value` sí"
  related:
    - properties-profiles
    - auto-configuration
    - actuator
quiz:
  - q: La propiedad box.max-athletes vale 12 en application.yml, 20 en application-prod.yml y arrancas con el perfil prod y --box.max-athletes=40. ¿Qué valor se usa?
    options:
      - "12"
      - "20"
      - "40"
      - Falla por valores duplicados
    answer: 2
    explain: Los argumentos de línea de comandos tienen más prioridad que cualquier fichero de configuración. Sin el argumento, ganaría application-prod.yml (20) sobre application.yml (12).
  - q: ¿Qué ventaja tiene @ConfigurationProperties frente a @Value?
    options:
      - Admite expresiones SpEL
      - Agrupa propiedades con un prefijo en un objeto con tipos, relaxed binding, objetos anidados y validación
      - Es más rápido en tiempo de ejecución
      - Funciona sin Spring Boot
    answer: 1
    explain: "@Value inyecta valores sueltos, con SpEL pero sin validación ni relaxed binding. @ConfigurationProperties es la forma recomendada para configuración estructurada en Boot."
  - q: Tienes un record BoxProperties anotado con @ConfigurationProperties("box"). ¿Qué falta para que exista como bean?
    options:
      - Nada; la anotación ya lo registra
      - "@ConfigurationPropertiesScan, @EnableConfigurationProperties(BoxProperties.class) o @Component"
      - "@Bean en cada campo"
      - "@Value en el constructor"
    answer: 1
    explain: "@ConfigurationProperties solo describe cómo enlazar. Para registrarlo hay que escanear las clases de propiedades, habilitarlas explícitamente o, en clases con setters, marcarlas como @Component."
  - q: ¿Cuál de estas formas NO llega al campo maxAthletes de @ConfigurationProperties("box") por relaxed binding?
    options:
      - box.max-athletes
      - box.maxAthletes
      - Variable de entorno BOX_MAXATHLETES
      - box.athletes.max
    answer: 3
    explain: El relaxed binding acepta kebab-case, camelCase, guiones bajos y la forma en mayúsculas de las variables de entorno, pero no cambia la estructura del nombre. box.athletes.max sería otra propiedad anidada.
  - q: BoxProperties lleva @Validated y @Min(1) en maxAthletes. Arrancas con box.max-athletes=0. ¿Qué pasa?
    options:
      - Arranca con el valor 0
      - Arranca con el valor por defecto
      - La aplicación no arranca y el error indica la propiedad y la restricción incumplida
      - Se ignora la validación porque es un record
    answer: 2
    explain: La validación de @ConfigurationProperties se hace al enlazar, durante el arranque. Es mucho mejor fallar al arrancar que descubrir el valor erróneo en producción.
  - q: ¿Cuándo se carga application-prod.yml?
    options:
      - Siempre, después de application.yml
      - Solo cuando el perfil prod está activo, y sus valores prevalecen sobre los de application.yml
      - Solo si se importa con @PropertySource
      - Nunca; los ficheros por perfil están obsoletos
    answer: 1
    explain: Boot carga application.yml y, para cada perfil activo, application-{perfil}.yml, que tiene más prioridad. Un YAML también puede tener varios documentos separados por --- con spring.config.activate.on-profile.
---
## @step:problem — Un @Value por propiedad
`ValueBasedSettings` lee la configuración del box con un `@Value` por propiedad:

- El prefijo `box.` se repite en cada línea, y una errata solo se descubre al arrancar (o peor, se queda sin resolver).
- `class-duration` llega como `String` y hay que convertirla a mano.
- Nadie comprueba que `max-athletes` tenga sentido.

> [!problem]
> La configuración de un módulo es **un objeto**: debería leerse de una vez, con sus tipos y sus reglas.
@describe: El Environment rellena ValueBasedSettings, resaltado en rojo, con un @Value por cada propiedad.

## @step:files — application.yml y dónde lo busca Boot
Spring Boot carga solo los ficheros **`application.properties`** o **`application.yml`**. Los busca en `classpath:/`, `classpath:/config/`, el directorio actual y `./config/` (los de fuera del jar tienen más prioridad).

```yaml
box:
  name: CrossFit Norte
  max-athletes: 12
  class-duration: 60m
  plans: [monthly, ten-pack, drop-in]
  address:
    city: Madrid
```

YAML permite jerarquías y listas sin repetir prefijos. Para traer más ficheros, `spring.config.import=optional:file:./secrets.yml`.

> [!warning]
> Si en el mismo sitio hay un `application.properties` y un `application.yml` con la misma clave, gana el `.properties`.
@describe: El fichero application.yml, fuera del contexto y resaltado junto al Environment, se carga al arrancar.

## @step:configuration-properties — @ConfigurationProperties
`BoxProperties` es un **record** anotado con `@ConfigurationProperties(prefix = "box")`. El **`Binder`** de Boot coge todas las propiedades `box.*` y las vuelca en él **por nombre**:

- `box.name` → `name`, `box.max-athletes` → `maxAthletes`…
- Al ser un record, se enlaza **por constructor**: un objeto inmutable. Una clase con *setters* también vale.
- Se registra como bean con **`@ConfigurationPropertiesScan`** en la aplicación (o `@EnableConfigurationProperties(BoxProperties.class)`), y se inyecta como cualquier otro: `BoxInfoService(BoxProperties box)`.

> [!exam]
> `@ConfigurationProperties` **sola** no crea un bean. Y, a diferencia de `@Value`, no admite SpEL.
@describe: El Environment pasa box.* al Binder, que crea el BoxProperties; los dos están resaltados.

## @step:types — Tipos, listas y objetos anidados
El `Binder` convierte el texto al tipo de cada campo:

- `int maxAthletes` ← `"12"`.
- `Duration classDuration` ← `"60m"` (también `PT45M`, `30s`, `2h`). Con **`@DefaultValue("60m")`**, si falta la propiedad.
- `List<String> plans` ← una lista YAML (o `"a,b,c"`).
- `Address address` ← `box.address.*`: un objeto **anidado**. Con `@Valid`, también se validan sus campos.

Hay conversores para `DataSize` (`10MB`), enumeraciones, `Map`, etc. El test comprueba cada uno.
@describe: El Binder entrega a BoxProperties, resaltado, el valor "60m" ya convertido en Duration.

## @step:relaxed — Relaxed binding
Boot acepta **varias formas** de escribir el mismo nombre:

- `box.max-athletes` (*kebab-case*, la forma canónica, recomendada en ficheros).
- `box.maxAthletes` (*camelCase*), `box.max_athletes`.
- `BOX_MAXATHLETES` como **variable de entorno** (mayúsculas, el punto pasa a `_`, sin guiones).

El test usa `box.maxAthletes=25` y una duración ISO (`PT45M`), y los dos llegan.

> [!exam]
> El *relaxed binding* es de `@ConfigurationProperties`. Con `@Value` hay que usar el nombre en su forma canónica.
@describe: El Binder, resaltado, recibe maxAthletes y lo enlaza como si fuera max-athletes.

## @step:profiles — Ficheros por perfil
Con el perfil `prod` activo, Boot carga además **`application-prod.yml`**, que **gana** a `application.yml`:

- `box.max-athletes` pasa a 20.
- El resto (`name`, `address`…) sigue saliendo de `application.yml`.

El perfil se activa con `spring.profiles.active=prod` (en un fichero, como `-D`, como variable `SPRING_PROFILES_ACTIVE` o como argumento) o con `@ActiveProfiles` en los tests. En un solo YAML puedes separar documentos con `---` y `spring.config.activate.on-profile: prod`.
@describe: application-prod.yml, resaltado, aporta max-athletes 20 al Environment, que gana a application.yml.

## @step:precedence — ¿Quién gana? El orden en Boot
Boot ordena sus fuentes de propiedades. Resumen, **de más a menos** prioridad:

1. Propiedades de los tests (`@TestPropertySource`, `@SpringBootTest(properties = …)`).
2. **Argumentos de línea de comandos** (`--box.max-athletes=40`).
3. `SPRING_APPLICATION_JSON`.
4. **Propiedades del sistema** de Java (`-D`).
5. **Variables de entorno**.
6. **Ficheros de configuración**: de perfil fuera del jar > de perfil dentro > generales fuera > generales dentro.
7. `@PropertySource`.
8. Valores por defecto (`SpringApplication.setDefaultProperties`).

El test lo comprueba: `-D` (30) gana a los dos YAML, y el argumento (40) gana a todo.

> [!exam]
> Lo que más se pregunta: la **línea de comandos** gana a casi todo, y los ficheros de **perfil** ganan a los generales.
@describe: El argumento --box.max-athletes=40, resaltado junto al Environment, gana a los ficheros YAML.

## @step:validation — Validar al arrancar
Con **`@Validated`** en la clase de propiedades y anotaciones de Bean Validation (`@NotBlank`, `@Min`, `@Max`…), el `Binder` valida al enlazar. Con `box.max-athletes=0` la aplicación **no arranca**, y el error dice qué propiedad incumple qué regla: `box.maxAthletes`, «must be greater than or equal to 1».

> [!key-idea]
> Fallar al arrancar con un mensaje claro es mucho mejor que descubrir el valor erróneo en producción. Para validar objetos anidados, `@Valid` en el campo.
@describe: El Binder pide a Bean Validation, resaltado, que compruebe @Min(1); falla y la aplicación no arranca.

## @step:recap — Resumen
- **Ficheros**: `application.properties`/`.yml` y `application-{perfil}.yml`.
- **Orden**: tests > línea de comandos > `-D` > entorno > ficheros (perfil > general, fuera > dentro) > `@PropertySource`.
- **`@ConfigurationProperties(prefix)`** + `@ConfigurationPropertiesScan`: tipos, listas, anidados, `@DefaultValue`.
- **Relaxed binding**: `max-athletes` = `maxAthletes` = `BOX_MAXATHLETES`.
- **`@Validated`**: el arranque falla con valores inválidos.

> [!key-idea]
> `@Value` para un valor suelto; `@ConfigurationProperties` para la configuración de un módulo.
@describe: Vista final: los ficheros y argumentos fuera, el Environment, el Binder, BoxProperties con su validación y BoxInfoService dentro del contexto.
