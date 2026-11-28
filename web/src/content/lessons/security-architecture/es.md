---
title: "Spring Security: arquitectura y autenticación"
summary: La zona de coaches del box comprobaba usuario y contraseña a mano en cada endpoint, con la contraseña en claro. Mira cómo una cadena de filtros intercepta cada petición, cómo se autentica a alguien con AuthenticationManager, UserDetailsService y PasswordEncoder, y dónde queda guardado quién es.
minutes: 15
level: intermediate
recap:
  intent: "Spring Security protege una aplicación web con una cadena de filtros de servlet que se ejecuta antes de tus controladores. Un filtro de autenticación extrae las credenciales y se las pasa al `AuthenticationManager`, que las valida con un `AuthenticationProvider` (usuarios de un `UserDetailsService`, contraseñas con un `PasswordEncoder`). El resultado, un `Authentication`, queda en el `SecurityContextHolder` del hilo."
  pieces:
    - "`DelegatingFilterProxy` → `FilterChainProxy` (bean `springSecurityFilterChain`) → `SecurityFilterChain` (una o varias)"
    - "`SecurityFilterChain` como `@Bean` configurado con `HttpSecurity`"
    - "`AuthenticationManager` → `ProviderManager` → `AuthenticationProvider` (`DaoAuthenticationProvider`)"
    - "`UserDetailsService.loadUserByUsername()`, `UserDetails`, `User.withUsername(...).roles(...)`"
    - "`PasswordEncoder`: `BCryptPasswordEncoder`, `DelegatingPasswordEncoder` (`{bcrypt}…`)"
    - "`SecurityContextHolder` → `SecurityContext` → `Authentication` (principal, credentials, authorities)"
  remember:
    - "**Autenticación**: quién eres. **Autorización**: qué puedes hacer"
    - "Sin autenticar → **401 Unauthorized**; autenticado pero sin permiso → **403 Forbidden**"
    - "Los filtros de seguridad actúan **antes** del `DispatcherServlet`"
    - "`roles(\"COACH\")` crea la autoridad `ROLE_COACH`"
    - "`SecurityContextHolder` usa por defecto un `ThreadLocal`: el `Authentication` es del hilo de la petición"
    - "Tras autenticar, las credenciales se borran del `Authentication` (`eraseCredentials`)"
    - "Spring Boot sin configuración: todo protegido, *form login* y *HTTP Basic*, y un usuario `user` con contraseña generada en el log"
  traps:
    - "Nunca guardes contraseñas en claro: `NoOpPasswordEncoder` solo para pruebas"
    - "Un mismo texto codificado dos veces con BCrypt da hashes distintos (sal aleatoria): se compara con `matches()`, no con `equals()`"
    - "`loadUserByUsername` debe lanzar `UsernameNotFoundException`, no devolver `null`"
    - "`WebSecurityConfigurerAdapter` ya no existe (eliminado en Spring Security 6): se declaran beans `SecurityFilterChain`"
    - "`@WithMockUser` se salta la autenticación: no prueba tu `UserDetailsService` ni tus contraseñas"
  related:
    - security-authorization
    - spring-mvc
    - boot-test
quiz:
  - q: ¿Qué diferencia hay entre autenticación y autorización?
    options:
      - Son sinónimos
      - La autenticación comprueba quién eres; la autorización, qué puedes hacer
      - La autorización va siempre antes
      - La autenticación solo existe en aplicaciones web
    answer: 1
    explain: Primero se establece la identidad (autenticación) y después se decide el acceso a cada recurso (autorización). Un fallo de lo primero da 401 y de lo segundo, 403.
  - q: ¿Qué papel tiene el DelegatingFilterProxy?
    options:
      - Valida las contraseñas
      - Es un filtro de servlet registrado en el contenedor que delega en un bean de Spring, el FilterChainProxy, para que los filtros de seguridad puedan ser beans
      - Guarda el usuario en la sesión
      - Sustituye al DispatcherServlet
    answer: 1
    explain: El contenedor de servlets no conoce los beans de Spring. DelegatingFilterProxy hace de puente con el bean springSecurityFilterChain (un FilterChainProxy), que a su vez elige la SecurityFilterChain que corresponde a la petición.
  - q: ¿Qué interfaz implementas para decirle a Spring Security cómo cargar un usuario por su nombre?
    options:
      - AuthenticationManager
      - PasswordEncoder
      - UserDetailsService
      - SecurityFilterChain
    answer: 2
    explain: UserDetailsService.loadUserByUsername devuelve un UserDetails (usuario, contraseña codificada, autoridades). DaoAuthenticationProvider lo usa junto con el PasswordEncoder para validar el login.
  - q: Llamas dos veces a encoder.encode("wod123") con BCrypt. ¿Qué obtienes?
    options:
      - El mismo hash las dos veces
      - Un error, porque no se puede codificar dos veces
      - La contraseña en claro con el prefijo {bcrypt}
      - Dos hashes distintos, porque cada uno lleva una sal aleatoria; matches() valida los dos
    answer: 3
    explain: BCrypt incluye la sal dentro del propio hash. Por eso no se compara con equals, sino con encoder.matches(textoPlano, hash).
  - q: Una petición llega sin credenciales a un endpoint que exige autenticación. ¿Qué responde Spring Security?
    options:
      - 403 Forbidden
      - 401 Unauthorized (con HTTP Basic, junto con la cabecera WWW-Authenticate)
      - 404 Not Found
      - "500"
    answer: 1
    explain: Si no sabe quién eres, es 401. El ExceptionTranslationFilter lanza el AuthenticationEntryPoint, que en HTTP Basic responde 401 con WWW-Authenticate. 403 es para un usuario autenticado sin permiso.
  - q: ¿Dónde guarda Spring Security el Authentication del usuario de la petición actual?
    options:
      - En el SecurityContext del SecurityContextHolder, que por defecto usa un ThreadLocal
      - En una variable estática compartida por todas las peticiones
      - En la base de datos
      - En el bean UserDetailsService
    answer: 0
    explain: Cada hilo de petición tiene su SecurityContext. Lo puedes leer con SecurityContextHolder.getContext().getAuthentication(), o pedir a Spring MVC que inyecte el Authentication o el principal (@AuthenticationPrincipal).
---
## @step:problem — Contraseñas en cada endpoint
La zona de coaches del box empezó con `ManualAuthController`: cada endpoint lee la cabecera `Authorization`, la decodifica en Base64, separa usuario y contraseña y los compara… **con una contraseña escrita en claro** en el código.

- Se repite en cada endpoint (y basta olvidarlo en uno).
- Las contraseñas no están protegidas.
- Mezcla seguridad con lógica del box.

> [!problem]
> La seguridad es una preocupación transversal, y además delicada: no quieres reinventarla. Tiene que actuar **antes** de llegar al controlador.
@describe: El atleta envía la cabecera Authorization directamente a ManualAuthController, resaltado en rojo, que la decodifica y compara a mano.

## @step:filters — Una cadena de filtros delante de todo
Spring Security se engancha a la aplicación con **filtros de servlet**, que se ejecutan antes del `DispatcherServlet`:

1. **`DelegatingFilterProxy`**: un filtro registrado en el contenedor (Tomcat) que **delega en un bean** de Spring llamado `springSecurityFilterChain`. Es el puente entre el contenedor, que no conoce Spring, y los beans.
2. **`FilterChainProxy`**: ese bean. Elige qué **`SecurityFilterChain`** aplica a la petición (puede haber varias, por ejemplo una para `/api/**` y otra para la web).
3. La **`SecurityFilterChain`**: la lista ordenada de filtros de seguridad. El test enumera algunos: `SecurityContextHolderFilter`, `BasicAuthenticationFilter`, `ExceptionTranslationFilter` y `AuthorizationFilter`.

> [!key-idea]
> Antes de los filtros, dos palabras: **autenticación** (quién eres) y **autorización** (qué puedes hacer). El **principal** es el usuario, las **credentials** su contraseña y las **authorities** sus permisos.
@describe: La petición GET /api/me pasa por el DelegatingFilterProxy, que delega en el FilterChainProxy y este en la SecurityFilterChain; los tres están resaltados.

## @step:filter-chain — Configurar la cadena: un bean SecurityFilterChain
La cadena se configura con un **`@Bean SecurityFilterChain`** construido a partir de `HttpSecurity`:

- `authorizeHttpRequests(...)`: `/api/public/**` es libre (`permitAll()`) y el resto exige estar autenticado.
- `httpBasic(withDefaults())`: añade el filtro de *HTTP Basic*.
- `csrf(...)`: lo verás en la siguiente lección.

> [!exam]
> En el examen antiguo verás `extends WebSecurityConfigurerAdapter` con `configure(HttpSecurity)`. Esa clase está **eliminada** desde Spring Security 6: hoy se declaran beans `SecurityFilterChain`. Y sin ningún bean propio, **Spring Boot protege todo**, con form login, HTTP Basic y un usuario `user` cuya contraseña sale en el log.
@describe: El FilterChainProxy pasa la petición a la SecurityFilterChain, resaltada, cuya configuración decide qué rutas son libres y cómo se autentica.

## @step:manager — AuthenticationManager y sus providers
El `BasicAuthenticationFilter` saca usuario y contraseña de la cabecera, los mete en un `UsernamePasswordAuthenticationToken` (todavía **no autenticado**) y se lo pasa al **`AuthenticationManager`**:

- La implementación habitual es **`ProviderManager`**, que recorre una lista de **`AuthenticationProvider`** y usa el primero que *soporta* ese tipo de token.
- Para usuario y contraseña es **`DaoAuthenticationProvider`**.
- Si todo cuadra, devuelve un `Authentication` **autenticado**, con las autoridades y **sin credenciales** (se borran). Si no, lanza `BadCredentialsException`.
@describe: La SecurityFilterChain envía authenticate(token) a ProviderManager, que lo pasa a DaoAuthenticationProvider; los dos están resaltados.

## @step:user-details — UserDetailsService: ¿quién es marta?
`DaoAuthenticationProvider` no sabe dónde viven tus usuarios. Se lo dice un **`UserDetailsService`**, una interfaz con un solo método:

`UserDetails loadUserByUsername(String username)`

`MemberUserDetailsService` los tiene en memoria (en la vida real, en la base de datos). Cada `UserDetails` lleva el nombre, la **contraseña codificada** y las **autoridades**: `roles("COACH")` crea la autoridad `ROLE_COACH`.

> [!warning]
> Si el usuario no existe, lanza **`UsernameNotFoundException`**; nunca devuelvas `null`. Spring también trae `InMemoryUserDetailsManager` y `JdbcUserDetailsManager` listos para usar.
@describe: DaoAuthenticationProvider pide loadUserByUsername("marta") al UserDetailsService, resaltado.

## @step:encoder — PasswordEncoder: hashes, no contraseñas
El provider compara la contraseña recibida con la guardada usando un **`PasswordEncoder`**:

- `encode(raw)` produce un **hash con sal**; `matches(raw, hash)` lo comprueba.
- BCrypt mete una **sal aleatoria** en cada hash: codificar dos veces lo mismo da hashes distintos. Por eso se compara con `matches`, nunca con `equals`.
- **`DelegatingPasswordEncoder`** antepone el algoritmo: `{bcrypt}$2a$…`. Así puedes migrar de algoritmo sin romper las contraseñas antiguas.

> [!exam]
> `PasswordEncoderFactories.createDelegatingPasswordEncoder()` usa BCrypt por defecto. `NoOpPasswordEncoder` (texto plano) existe, pero está obsoleto y solo vale para pruebas.
@describe: DaoAuthenticationProvider envía matches(raw, hash) al PasswordEncoder, resaltado.

## @step:security-context — SecurityContextHolder: quién está aquí
Con el usuario autenticado, el filtro guarda el `Authentication` en el **`SecurityContext`**, dentro del **`SecurityContextHolder`**. Por defecto es un **`ThreadLocal`**: cada hilo de petición tiene el suyo.

Desde tu código lo lees de tres formas, y las tres dan **el mismo objeto**:

- `SecurityContextHolder.getContext().getAuthentication()`.
- Un parámetro `Authentication` (o `Principal`) en el método del controlador.
- `@AuthenticationPrincipal UserDetails user` para el principal directamente.

> [!warning]
> Si lanzas tareas en otros hilos (`@Async`, ejecutores), el contexto **no viaja solo**: hay que propagarlo, por ejemplo con `DelegatingSecurityContextExecutor`.
@describe: La SecurityFilterChain guarda el Authentication en el SecurityContextHolder, resaltado, y BoxController lo lee con getAuthentication().

## @step:request — La petición completa
Juntando todo, el test prueba los cuatro casos con `MockMvc` y `httpBasic(...)` de `spring-security-test`:

- `/api/public/timetable` sin credenciales → **200** (`permitAll`).
- `/api/me` sin credenciales → **401**: no sabe quién eres.
- `/api/me` con contraseña errónea → **401**.
- `/api/me` como `marta` → **200**, con `ROLE_COACH`.

Y con **`@WithMockUser(username = "ana", roles = "ATHLETE")`**, el test arranca con un `SecurityContext` ya preparado, **sin pasar por la autenticación**. Es útil para probar autorización, pero no prueba tus usuarios ni tus contraseñas.
@describe: GET /api/me con Basic marta entra por la cadena de filtros, resaltada, y llega al controlador con un 200; sin credenciales se queda en 401.

## @step:recap — Resumen
- **Filtros**: `DelegatingFilterProxy` → `FilterChainProxy` → `SecurityFilterChain`, antes del `DispatcherServlet`.
- **Configuración**: un `@Bean SecurityFilterChain` con `HttpSecurity` (adiós `WebSecurityConfigurerAdapter`).
- **Autenticación**: `AuthenticationManager` (`ProviderManager`) → `DaoAuthenticationProvider` → `UserDetailsService` + `PasswordEncoder`.
- **Resultado**: un `Authentication` en el `SecurityContextHolder` (`ThreadLocal`).
- **401** = no autenticado; **403** = sin permiso (siguiente lección).

> [!key-idea]
> Tu controlador nunca ve una contraseña: cuando la petición le llega, Spring Security ya sabe quién es el usuario.
@describe: Vista final: la cadena de filtros arriba, el gestor de autenticación con su provider, el UserDetailsService y el PasswordEncoder debajo, y el SecurityContextHolder a la derecha.
