---
title: Propiedades, perfiles y SpEL
summary: El nombre del box y el aforo estaban escritos en el código. Sácalos a un fichero de propiedades, léelos con @Value y el Environment, calcula valores con SpEL y cambia de implementación según el entorno con @Profile.
minutes: 14
level: intermediate
recap:
  intent: La configuración que cambia entre entornos vive fuera del código. El `Environment` de Spring junta varias fuentes de propiedades (ficheros, variables de entorno, propiedades del sistema) y sabe qué perfiles están activos; `@Value` inyecta sus valores y `@Profile` decide qué beans existen.
  pieces:
    - "`@PropertySource(\"classpath:box.properties\")`: añade un fichero al `Environment`"
    - "`Environment`: `getProperty(key)`, `getProperty(key, default)`, `getProperty(key, Type)`, `getRequiredProperty(key)`, `getActiveProfiles()`"
    - "`@Value(\"${clave:porDefecto}\")`: marcador de propiedad; `@Value(\"#{expresión}\")`: SpEL"
    - "`PropertySourcesPlaceholderConfigurer`: resuelve los `${…}` de forma estricta; se declara con un `@Bean` **static**"
    - "`@Profile(\"prod\")`, `@Profile({\"dev\", \"default\"})`, `@Profile(\"!prod\")`, `@Profile(\"dev & cloud\")`"
    - "Activar perfiles: `spring.profiles.active`, `env.setActiveProfiles()`, `@ActiveProfiles` en tests"
  remember:
    - "`${…}` lee una propiedad; `#{…}` evalúa una expresión SpEL; se pueden anidar: `#{${box.capacity} * 2}`"
    - "En SpEL, un bean se referencia por su nombre: `#{coachRoster.size()}`; una clase con `T(java.lang.Math)`"
    - "Variables útiles de SpEL: `systemProperties`, `systemEnvironment`; operador Elvis `?:` y navegación segura `?.`"
    - "En Spring a secas, las propiedades del sistema (`-D`) ganan a las variables de entorno, y estas a `@PropertySource`"
    - "Si no hay ningún perfil activo, se activa el perfil `default`"
    - "Los perfiles se activan **antes** de refrescar el contexto; cambiarlos después no tiene efecto"
  traps:
    - "Sin `PropertySourcesPlaceholderConfigurer`, un `${clave}` que no existe se queda tal cual, como texto literal; con él (y en Spring Boot), el arranque falla"
    - "El `@Bean` de `PropertySourcesPlaceholderConfigurer` debe ser `static`; si no, se crea tarde y los `@Value` de esa clase no se resuelven"
    - "En Spring a secas, `@Value(\"${lista}\") List<String>` no separa por comas (recibes un solo elemento); usa `String[]`, SpEL `.split(',')` o Spring Boot"
    - "`getProperty` devuelve `null` si falta la clave; `getRequiredProperty` lanza `IllegalStateException`"
    - "Un bean sin `@Profile` existe siempre, con cualquier perfil activo"
  related:
    - component-scan
    - bean-lifecycle
    - boot-properties
quiz:
  - q: ¿Qué diferencia hay entre @Value("${box.capacity}") y @Value("#{box.capacity}")?
    options:
      - Ninguna, son sinónimos
      - "${…} lee la propiedad box.capacity del Environment; #{…} evalúa SpEL, y ahí box.capacity sería la propiedad capacity de un bean llamado box"
      - "${…} es SpEL y #{…} lee propiedades"
      - "#{…} solo funciona en ficheros XML"
    answer: 1
    explain: "Los marcadores ${…} se resuelven contra las fuentes de propiedades. #{…} es el Spring Expression Language, que puede leer beans, llamar a métodos, hacer cuentas, usar T(Clase) y, si quieres, contener un ${…} dentro."
  - q: "Tienes @Value(\"${box.capacity:10}\"). ¿Qué valor se inyecta si box.capacity=12 está en el fichero?"
    options:
      - "10"
      - "12"
      - "\"12:10\""
      - Falla, porque hay dos valores
    answer: 1
    explain: Lo que va detrás de los dos puntos es el valor por defecto y solo se usa si la propiedad no existe en ninguna fuente.
  - q: Un contexto de Spring (sin Boot) no declara PropertySourcesPlaceholderConfigurer y un bean tiene @Value("${box.owner}"), que no existe. ¿Qué ocurre?
    options:
      - El arranque falla con «Could not resolve placeholder»
      - Se inyecta null
      - Se inyecta el texto literal "${box.owner}"
      - Se inyecta una cadena vacía
    answer: 2
    explain: Sin el configurador, Spring usa un resolvedor por defecto que es permisivo y deja el marcador sin resolver. Con PropertySourcesPlaceholderConfigurer (que Spring Boot registra solo) es estricto y el arranque falla. Por eso se recomienda declararlo siempre.
  - q: ¿Por qué el método @Bean que devuelve un PropertySourcesPlaceholderConfigurer debe ser static?
    options:
      - Porque los beans static son más rápidos
      - Porque es un BeanFactoryPostProcessor y debe crearse antes que los demás beans, sin instanciar su clase de configuración
      - Porque solo puede haber uno por JVM
      - No tiene por qué; es solo una convención
    answer: 1
    explain: Los BeanFactoryPostProcessor actúan sobre las definiciones antes de crear los beans normales. Si el método no es static, Spring tiene que crear antes la clase @Configuration para llamarlo, y sus propios @Value se quedan sin procesar (Spring avisa en el log).
  - q: Ningún perfil está activo. ¿Qué bean se crea, @Profile({"dev", "default"}) ConsoleMailer o @Profile("prod") SmtpMailer?
    options:
      - Los dos
      - Ninguno
      - ConsoleMailer, porque sin perfiles activos se activa el perfil default
      - SmtpMailer, porque prod es el perfil por defecto
    answer: 2
    explain: Si no activas ningún perfil, Spring activa el perfil llamado default (configurable con spring.profiles.default). Por eso @Profile("default") sirve para la implementación de serie.
  - q: ¿Qué expresión de perfil activa un bean en todos los entornos excepto en producción?
    options:
      - "@Profile(\"!prod\")"
      - "@Profile(\"not-prod\")"
      - "@Profile(\"-prod\")"
      - "@Profile(\"prod=false\")"
    answer: 0
    explain: Las expresiones de perfil admiten ! (no), & (y) y | (o), con paréntesis para combinarlas, por ejemplo @Profile("dev & (cloud | local)").
---
## @step:problem — Valores escritos a fuego
`HardcodedSettings` devuelve el nombre del box, el aforo y los planes **escritos en el código**.

Si mañana abres un segundo box con aforo 20, o quieres un aforo pequeño en los tests, tienes que **cambiar código y recompilar**. Y lo mismo con cosas que dependen del entorno: en desarrollo los correos deberían salir por consola, no por SMTP.

> [!problem]
> El código debería ser el mismo en todos los entornos. Lo que cambia (valores y algunas piezas) tiene que estar fuera.
@describe: Dentro del contexto solo está HardcodedSettings, resaltado en rojo: los valores están escritos en el código.

## @step:property-source — Un fichero y el Environment
Los valores pasan a `box.properties`, y `@PropertySource("classpath:box.properties")` lo añade al **`Environment`**.

El `Environment` es la pieza de Spring que sabe dos cosas:

- **Propiedades**: una lista ordenada de fuentes (*property sources*). Al buscar una clave, gana la primera fuente que la tenga.
- **Perfiles**: cuáles están activos y cuál es el perfil por defecto.

Lo puedes inyectar como cualquier bean y preguntarle con `getProperty("box.name")`, con un valor por defecto o pidiendo un tipo: `getProperty("box.capacity", Integer.class)`.
@describe: Fuera del contexto aparece el fichero box.properties, que envía @PropertySource al Environment; los dos están resaltados. Al lado está BoxSettings.

## @step:value — @Value y los marcadores ${…}
Lo habitual es no pedirle cosas al `Environment` a mano, sino inyectar el valor directamente con **`@Value`**:

- `@Value("${box.name}")`: un **marcador de propiedad**. Spring lo sustituye por el valor.
- `@Value("${box.capacity:10}")`: lo que va tras los dos puntos es el **valor por defecto** si la clave no existe.
- Spring **convierte** el texto al tipo del parámetro: `"12"` pasa a `int`.

`@Value` vale en parámetros de constructor (como aquí), en campos y en setters.

> [!key-idea]
> `${…}` = «búscame esta propiedad». No calcula nada: solo sustituye.
@describe: El Environment, conectado al fichero, inyecta ${box.name} en BoxSettings, resaltado.

## @step:spel — SpEL: expresiones con #{…}
Cuando necesitas **calcular**, usas el *Spring Expression Language* con `#{…}`:

- `#{${box.capacity} * 2}`: un marcador dentro de una expresión. Primero se resuelve `${…}` y luego SpEL hace la cuenta: 24.
- `#{coachRoster.size() * 6}`: llama a un método de **otro bean**, por su nombre.
- `#{systemProperties['box.tz'] ?: 'Europe/Madrid'}`: lee una propiedad del sistema con el **operador Elvis** como plan B.
- `#{'${box.plans}'.split(',')}`: parte la lista separada por comas.

Más piezas de SpEL que salen en el examen: `T(java.lang.Math).max(a, b)` para clases y métodos estáticos, `systemEnvironment['HOME']`, navegación segura `bean?.campo` y operadores lógicos y de comparación.
@describe: coachRoster, resaltado junto a BoxSettings, le inyecta el resultado de #{coachRoster.size()}.

## @step:precedence — ¿Quién gana? El orden de las fuentes
La misma clave puede estar en varios sitios. En una aplicación Spring estándar (`StandardEnvironment`), el orden de búsqueda es:

1. **Propiedades del sistema de la JVM** (`-Dbox.name=…`).
2. **Variables de entorno** del sistema operativo.
3. Los ficheros añadidos con **`@PropertySource`**, en el orden en que se declaran.

El test arranca con `-Dbox.name=CrossFit Sur`, y gana al fichero. También muestra que `getRequiredProperty` lanza `IllegalStateException` si la clave no existe, mientras que `getProperty` devolvería `null`.

> [!exam]
> En Spring Boot la lista de fuentes es mucho más larga (argumentos de línea de comandos, `application.properties`, perfiles…). La verás en la lección de propiedades en Boot.
@describe: Aparece la propiedad del sistema -Dbox.name, que envía CrossFit Sur al Environment, ambos resaltados: gana al fichero.

## @step:placeholder-trap — Trampa: el ${…} que no existe
¿Qué pasa si un `@Value("${box.owner}")` pide una clave que nadie define? Depende:

- **Sin** `PropertySourcesPlaceholderConfigurer`, Spring usa un resolvedor permisivo y el bean recibe el texto literal `"${box.owner}"`. El error pasa desapercibido.
- **Con** él, la resolución es **estricta** y el arranque falla: «Could not resolve placeholder 'box.owner'».

Por eso `PropsConfig` lo declara con un método `@Bean` **static**. Es un `BeanFactoryPostProcessor`: tiene que existir antes que los demás beans, y siendo `static` Spring no necesita crear antes la clase de configuración.

> [!exam]
> Spring Boot registra este configurador automáticamente, así que en Boot un marcador sin resolver **siempre** rompe el arranque (salvo que tenga valor por defecto).
@describe: PlaceholderConfigurer, resaltado en ámbar, envía resolve ${…} a BoxSettings: con él, un marcador sin valor hace fallar el arranque.

## @step:profiles — @Profile: beans según el entorno
Los valores no son lo único que cambia entre entornos; a veces cambia **la pieza**. En desarrollo los correos van a la consola y en producción, por SMTP.

- `@Profile({"dev", "default"}) ConsoleMailer`: existe si está activo `dev`… o si **no hay ningún perfil activo** (entonces se activa el perfil `default`).
- `@Profile("prod") SmtpMailer`: solo en producción.
- `@Profile("!prod") AuditMailListener`: en todas partes **menos** en producción. También hay `&` y `|`.

Un bean **sin** `@Profile` se crea siempre. `@Profile` vale en clases `@Component`, en clases `@Configuration` (afecta a todos sus `@Bean`) y en métodos `@Bean`.
@describe: Aparecen WelcomeService y los dos mailers, ConsoleMailer y SmtpMailer, resaltados. Sin perfil activo, el paquete default llega desde ConsoleMailer.

## @step:activate — Activar un perfil
Formas de activar perfiles:

- Propiedad `spring.profiles.active=prod` (como `-D`, variable de entorno `SPRING_PROFILES_ACTIVE` o en Boot, en `application.properties`).
- Por código: `ctx.getEnvironment().setActiveProfiles("prod")` **antes** de `register()` y `refresh()`.
- En tests: `@ActiveProfiles("prod")`.

Con `prod` activo, `WelcomeService` recibe `SmtpMailer`; `ConsoleMailer` y `AuditMailListener` no existen.

> [!exam]
> Activar el perfil después de refrescar el contexto no cambia nada: los beans ya se crearon. Y ojo: en cuanto activas algún perfil, `default` **deja** de estar activo.
@describe: Solo queda SmtpMailer, resaltado junto a WelcomeService, que recibe el paquete prod.

## @step:recap — Resumen
- **Fuentes** → `Environment` → `@Value("${…}")`. Valor por defecto con `:`.
- **SpEL** con `#{…}`: cálculos, beans por nombre, `T(...)`, `systemProperties`, Elvis.
- **Orden** en Spring a secas: `-D` > variables de entorno > `@PropertySource`.
- **`PropertySourcesPlaceholderConfigurer`** (`@Bean static`) hace estrictos los `${…}`; Boot lo trae de serie.
- **`@Profile`** decide qué beans existen; sin perfiles activos, rige `default`.

> [!key-idea]
> El mismo artefacto en todos los entornos; lo que cambia lo deciden las propiedades y los perfiles.
@describe: Vista final: el fichero y la propiedad del sistema alimentan el Environment, que alimenta BoxSettings y WelcomeService; debajo, los dos mailers por perfil.
