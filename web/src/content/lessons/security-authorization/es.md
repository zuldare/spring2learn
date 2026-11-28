---
title: "Autorización: URLs y métodos"
summary: Los permisos del box eran ifs repartidos por los controladores, y uno estaba mal. Declara qué rol puede hacer qué en la cadena de filtros, entiende hasRole frente a hasAuthority, protege métodos con @PreAuthorize y @PostAuthorize, y descubre por qué un POST sin token CSRF da 403.
minutes: 15
level: intermediate
recap:
  intent: "Una vez autenticado el usuario, Spring Security decide si puede acceder a cada recurso. A nivel de URL, con reglas en `authorizeHttpRequests` que se evalúan en orden; a nivel de método, con `@PreAuthorize`, `@PostAuthorize`, `@Secured` o `@RolesAllowed`, aplicadas por un proxy. Si se deniega el acceso, la respuesta es 401 (no autenticado) o 403 (sin permiso)."
  pieces:
    - "`authorizeHttpRequests(auth -> auth.requestMatchers(...).hasRole(...)…anyRequest()…)`"
    - "`permitAll()`, `denyAll()`, `authenticated()`, `hasRole()`, `hasAnyRole()`, `hasAuthority()`, `hasAnyAuthority()`, `access(...)`"
    - "`@EnableMethodSecurity` (`prePostEnabled` por defecto; `securedEnabled`, `jsr250Enabled`)"
    - "`@PreAuthorize(\"SpEL\")`, `@PostAuthorize(\"… returnObject …\")`, `@Secured(\"ROLE_X\")`, `@RolesAllowed(\"X\")`"
    - "`AuthorizationFilter`, `ExceptionTranslationFilter`, `AccessDeniedException`"
    - "CSRF: `CsrfFilter`, `csrf(...)`; en tests, `.with(csrf())`"
  remember:
    - "Las reglas de URL se evalúan **de arriba abajo y gana la primera que casa**: lo específico antes que lo general"
    - "`anyRequest()` va **al final**; detrás de él no se puede añadir otra regla"
    - "`hasRole(\"ADMIN\")` comprueba la autoridad `ROLE_ADMIN`; `hasAuthority(\"ROLE_ADMIN\")` es lo mismo, escrito entero"
    - "`@PreAuthorize` admite SpEL con los argumentos (`#athlete`) y `authentication`; `@PostAuthorize`, también `returnObject`"
    - "`@Secured` usa el nombre de autoridad completo (`ROLE_COACH`) y no admite SpEL; `@RolesAllowed` (JSR-250) usa el nombre del rol"
    - "No autenticado → 401; autenticado sin permiso → 403"
    - "CSRF está activo por defecto: los métodos que cambian estado (POST, PUT, DELETE, PATCH) necesitan un token; GET no"
  traps:
    - "`hasRole(\"ROLE_ADMIN\")` falla: Spring añade el prefijo y buscaría `ROLE_ROLE_ADMIN` (de hecho lanza una excepción al configurarlo)"
    - "Poner `requestMatchers(\"/api/**\").authenticated()` antes de una regla más específica la anula"
    - "La seguridad de métodos funciona con proxies: llamadas internas (`this`) y métodos privados no se comprueban"
    - "`@PostAuthorize` ejecuta el método **antes** de comprobar: no sirve para impedir efectos secundarios"
    - "Desactivar CSRF solo tiene sentido en APIs sin estado (sin sesión ni cookies de autenticación)"
  related:
    - security-architecture
    - aop-concepts
    - rest-controllers
quiz:
  - q: "Tienes .requestMatchers(\"/api/**\").authenticated() y debajo .requestMatchers(\"/api/admin/**\").hasRole(\"ADMIN\"). Un ATHLETE autenticado pide /api/admin/stats. ¿Qué pasa?"
    options:
      - 403, porque la regla de admin lo prohíbe
      - Pasa, porque la primera regla que casa es /api/** y solo exige estar autenticado
      - Spring reordena las reglas por especificidad
      - 500 por reglas en conflicto
    answer: 1
    explain: Las reglas se evalúan en el orden en que se declaran y se aplica la primera que casa. Por eso las rutas específicas van antes que las generales, y anyRequest() al final.
  - q: ¿Qué autoridad comprueba hasRole("COACH")?
    options:
      - COACH
      - ROLE_COACH
      - COACH_ROLE
      - Ninguna; los roles y las autoridades no tienen relación
    answer: 1
    explain: Un rol es una autoridad con el prefijo ROLE_. hasRole("COACH") equivale a hasAuthority("ROLE_COACH"). Del mismo modo, User.withUsername(...).roles("COACH") crea la autoridad ROLE_COACH.
  - q: "¿Qué permite @PreAuthorize(\"hasRole('COACH') or #athlete == authentication.name\") en history(String athlete)?"
    options:
      - Solo a los coaches
      - A cualquier usuario autenticado
      - "A nadie; #athlete no es válido"
      - A los coaches y al propio atleta cuando consulta su historial
    answer: 3
    explain: "@PreAuthorize evalúa SpEL antes de ejecutar el método, con acceso a los argumentos por nombre (#athlete) y al Authentication actual. Si la expresión es falsa, lanza AccessDeniedException."
  - q: ¿Qué hace falta para que @PreAuthorize tenga efecto en una aplicación Spring Boot?
    options:
      - Nada, está activo siempre
      - "@EnableMethodSecurity en una clase de configuración"
      - "@EnableWebSecurity en cada controlador"
      - "@Secured en la clase"
    answer: 1
    explain: "@EnableMethodSecurity activa la seguridad de métodos (prePostEnabled = true por defecto). Para @Secured hay que poner securedEnabled = true y para @RolesAllowed, jsr250Enabled = true. En versiones antiguas se usaba @EnableGlobalMethodSecurity."
  - q: Un usuario autenticado con rol COACH hace un POST con MockMvc sin .with(csrf()), y la protección CSRF está activa. ¿Qué responde?
    options:
      - "200"
      - "401"
      - "403"
      - "405"
    answer: 2
    explain: El CsrfFilter rechaza con 403 las peticiones que cambian estado sin un token CSRF válido. GET, HEAD, OPTIONS y TRACE no se comprueban.
  - q: ¿Qué diferencia a @PostAuthorize de @PreAuthorize?
    options:
      - "@PostAuthorize se comprueba después de ejecutar el método y puede usar returnObject"
      - "@PostAuthorize solo vale en controladores"
      - Ninguna; son sinónimos
      - "@PostAuthorize no admite SpEL"
    answer: 0
    explain: Sirve para decidir según el resultado (por ejemplo, que el resultado pertenezca al usuario). Ojo, el método ya se ha ejecutado, así que no impide efectos secundarios.
---
## @step:problem — Permisos a base de ifs
`IfBasedWodController` comprueba los permisos dentro de cada método con `request.isUserInRole(...)`:

- `publish` exige `COACH`. Bien.
- `delete` **también** exige `COACH`… pero borrar WODs debería ser solo para `ADMIN`. Alguien copió el `if` y no lo cambió.

> [!problem]
> Las reglas de acceso repartidas por el código son difíciles de revisar y fáciles de equivocar. Quieres verlas todas juntas, en un sitio, y que se apliquen antes de llegar al controlador.
@describe: El atleta, con rol COACH, envía DELETE wod a IfBasedWodController, resaltado en rojo, que lo deja pasar por un if mal copiado.

## @step:url-rules — Reglas por URL: la primera que casa
En la `SecurityFilterChain`, `authorizeHttpRequests` declara las reglas, y el **`AuthorizationFilter`** las aplica a cada petición:

- `/api/public/**` → `permitAll()`.
- `DELETE /api/wods/**` → `hasRole("ADMIN")`.
- `POST /api/wods/**` → `hasRole("COACH")`.
- `/api/admin/**` → `hasAuthority("ROLE_ADMIN")`.
- Todo lo demás → `authenticated()`.

Se evalúan **de arriba abajo** y **gana la primera que casa**. Por eso lo específico va antes y `anyRequest()` al final (Spring no te deja añadir reglas detrás de él).

> [!exam]
> Pregunta trampa típica: una regla general (`/api/**`) colocada antes que una específica (`/api/admin/**`) hace que la específica **nunca** se aplique.
@describe: El AuthorizationFilter, resaltado, recibe POST /api/wods y pregunta al SecurityContext si el usuario tiene ROLE_COACH.

## @step:roles — Roles y autoridades
Para Spring Security todo son **autoridades** (`GrantedAuthority`): cadenas como `ROLE_ADMIN` o `wods:write`. Un **rol** es una autoridad con el prefijo **`ROLE_`**:

- `hasRole("ADMIN")` comprueba `ROLE_ADMIN` (el prefijo lo pone Spring).
- `hasAuthority("ROLE_ADMIN")` comprueba exactamente esa cadena.
- `hasAnyRole("COACH", "ADMIN")`, `hasAnyAuthority(...)`, `denyAll()` y `access(...)` para reglas propias.

> [!exam]
> `hasRole("ROLE_ADMIN")` está mal: buscaría `ROLE_ROLE_ADMIN` (Spring de hecho lo rechaza al arrancar). Y `roles("COACH")` en un `User` crea la autoridad `ROLE_COACH`.
@describe: El SecurityContext, resaltado, recibe la comprobación hasRole("ADMIN"), que equivale a buscar la autoridad ROLE_ADMIN.

## @step:denied — 401 o 403
Cuando el `AuthorizationFilter` deniega el acceso, lanza `AccessDeniedException`. El **`ExceptionTranslationFilter`** la convierte en respuesta:

- Si el usuario es **anónimo**, lanza la autenticación (`AuthenticationEntryPoint`): **401**, con HTTP Basic.
- Si está **autenticado** pero no tiene permiso, `AccessDeniedHandler`: **403**.

El test lo recorre: anónimo en `/api/wods` → 401; `ana` (ATHLETE) publicando → 403; `marta` (COACH) publicando → 200, pero borrando → 403; `root` (ADMIN) borrando → 200.
@describe: El AuthorizationFilter envía AccessDenied al ExceptionTranslationFilter, resaltado, que responde 403 (o 401 si el usuario es anónimo).

## @step:pre-authorize — Seguridad de métodos: @PreAuthorize
Las reglas de URL no saben nada de los datos. «Un atleta puede ver **su** historial, un coach el de todos» necesita mirar los argumentos. Para eso está la **seguridad de métodos**:

- **`@EnableMethodSecurity`** la activa (con `@PreAuthorize`/`@PostAuthorize` por defecto).
- `@PreAuthorize("hasRole('COACH') or #athlete == authentication.name")` evalúa SpEL **antes** de ejecutar `history(athlete)`: `#athlete` es el argumento y `authentication`, el usuario actual.

Funciona con un **proxy** alrededor de `ResultService` (el mismo mecanismo de AOP). Si la expresión es falsa: `AccessDeniedException` → 403.

> [!warning]
> Las trampas de los proxies aplican: las llamadas internas por `this` y los métodos `private` no se comprueban.
@describe: El controlador llama a history("leo") en el proxy de ResultService, resaltado, que comprueba en el SecurityContext si el argumento coincide con el nombre del usuario.

## @step:post-authorize — @PostAuthorize, @Secured y @RolesAllowed
Más anotaciones de método:

- **`@PostAuthorize("returnObject.athlete() == authentication.name or hasRole('COACH')")`**: comprueba **después** de ejecutar, mirando el **resultado**. Útil para «solo puedes ver resultados tuyos». Ojo: el método ya se ejecutó.
- **`@Secured("ROLE_COACH")`**: la anotación antigua de Spring. Nombre de autoridad **completo** y sin SpEL. Necesita `securedEnabled = true`.
- **`@RolesAllowed("ADMIN")`**: la estándar JSR-250. Nombre del **rol** (el prefijo se añade). Necesita `jsr250Enabled = true`.

> [!exam]
> En el examen antiguo verás `@EnableGlobalMethodSecurity(prePostEnabled = true)`. Su sustituto es `@EnableMethodSecurity`, que ya trae `prePostEnabled` activado.
@describe: El proxy de ResultService pasa result(2) al servicio real y comprueba el objeto devuelto antes de entregarlo; los dos están resaltados.

## @step:own-data — Cada atleta, lo suyo
`MethodSecurityTest` llama al servicio directamente, sin web, con `@WithMockUser(username = "ana", roles = "ATHLETE")`:

- `history("ana")` funciona; `history("leo")` lanza `AccessDeniedException`.
- `result(1)` (de Ana) funciona; `result(2)` (de Leo) lanza la excepción **después** de ejecutar.
- `countAll()` (`@Secured("ROLE_COACH")`) también lanza.

Sin ningún usuario en el contexto, la seguridad de métodos ni siquiera ejecuta el método: `AuthenticationCredentialsNotFoundException`.
@describe: El controlador llama al proxy de ResultService, resaltado, como ana: solo pasan las llamadas sobre sus propios datos.

## @step:csrf — CSRF: el 403 que sorprende
Con CSRF activado (el valor por defecto), una petición que **cambia estado** (POST, PUT, DELETE, PATCH) necesita un **token CSRF** válido. Si no lo trae, el **`CsrfFilter`** responde **403**, aunque el usuario tenga el rol correcto.

- Protege de que otra web haga que el navegador de un usuario logueado envíe peticiones con sus cookies.
- En los tests: `.with(csrf())` añade un token válido.
- GET, HEAD, OPTIONS y TRACE no se comprueban (no deberían cambiar nada).

> [!exam]
> Desactivarlo (`csrf(c -> c.disable())`) es razonable en una **API sin estado** (sin sesión ni cookies de autenticación, con tokens en cabeceras). En una aplicación web con sesión, déjalo activo.
@describe: Un POST sin token llega al CsrfFilter, resaltado, que lo rechaza con 403 antes de mirar los roles.

## @step:recap — Resumen
- **URL**: `authorizeHttpRequests`, en orden, la primera que casa gana; `anyRequest()` al final.
- **Roles** = autoridades con `ROLE_`: `hasRole("X")` = `hasAuthority("ROLE_X")`.
- **401** anónimo, **403** sin permiso (`ExceptionTranslationFilter`).
- **Métodos**: `@EnableMethodSecurity` + `@PreAuthorize` (SpEL, argumentos), `@PostAuthorize` (`returnObject`), `@Secured`, `@RolesAllowed`; con proxy.
- **CSRF** activo por defecto: POST sin token → 403.

> [!key-idea]
> URL para el «quién puede entrar aquí»; método para el «quién puede tocar este dato».
@describe: Vista final: la cadena de filtros, el AuthorizationFilter, el controlador y el proxy de ResultService arriba; el CsrfFilter, el ExceptionTranslationFilter, el SecurityContext y el servicio real debajo.
