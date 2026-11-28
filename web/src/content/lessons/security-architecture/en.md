---
title: "Spring Security: architecture and authentication"
summary: The box's coach area checked username and password by hand in every endpoint, with the password in plain text. See how a filter chain intercepts every request, how someone is authenticated with AuthenticationManager, UserDetailsService and PasswordEncoder, and where their identity is kept.
minutes: 15
level: intermediate
recap:
  intent: "Spring Security protects a web application with a chain of servlet filters that runs before your controllers. An authentication filter extracts the credentials and passes them to the `AuthenticationManager`, which validates them with an `AuthenticationProvider` (users from a `UserDetailsService`, passwords with a `PasswordEncoder`). The result, an `Authentication`, is stored in the thread's `SecurityContextHolder`."
  pieces:
    - "`DelegatingFilterProxy` → `FilterChainProxy` (bean `springSecurityFilterChain`) → `SecurityFilterChain` (one or more)"
    - "`SecurityFilterChain` as a `@Bean` configured with `HttpSecurity`"
    - "`AuthenticationManager` → `ProviderManager` → `AuthenticationProvider` (`DaoAuthenticationProvider`)"
    - "`UserDetailsService.loadUserByUsername()`, `UserDetails`, `User.withUsername(...).roles(...)`"
    - "`PasswordEncoder`: `BCryptPasswordEncoder`, `DelegatingPasswordEncoder` (`{bcrypt}…`)"
    - "`SecurityContextHolder` → `SecurityContext` → `Authentication` (principal, credentials, authorities)"
  remember:
    - "**Authentication**: who you are. **Authorization**: what you may do"
    - "Not authenticated → **401 Unauthorized**; authenticated but not allowed → **403 Forbidden**"
    - "Security filters act **before** the `DispatcherServlet`"
    - "`roles(\"COACH\")` creates the authority `ROLE_COACH`"
    - "`SecurityContextHolder` uses a `ThreadLocal` by default: the `Authentication` belongs to the request thread"
    - "After authenticating, credentials are erased from the `Authentication` (`eraseCredentials`)"
    - "Spring Boot with no configuration: everything protected, *form login* and *HTTP Basic*, and a `user` with a password generated in the log"
  traps:
    - "Never store plain-text passwords: `NoOpPasswordEncoder` is for tests only"
    - "The same text encoded twice with BCrypt gives different hashes (random salt): compare with `matches()`, not `equals()`"
    - "`loadUserByUsername` must throw `UsernameNotFoundException`, not return `null`"
    - "`WebSecurityConfigurerAdapter` no longer exists (removed in Spring Security 6): you declare `SecurityFilterChain` beans"
    - "`@WithMockUser` skips authentication: it doesn't test your `UserDetailsService` or your passwords"
  related:
    - security-authorization
    - spring-mvc
    - boot-test
quiz:
  - q: What's the difference between authentication and authorization?
    options:
      - They're synonyms
      - Authentication checks who you are; authorization, what you may do
      - Authorization always comes first
      - Authentication only exists in web applications
    answer: 1
    explain: First the identity is established (authentication) and then access to each resource is decided (authorization). A failure of the first gives 401 and of the second, 403.
  - q: What role does the DelegatingFilterProxy play?
    options:
      - It validates passwords
      - It's a servlet filter registered in the container that delegates to a Spring bean, the FilterChainProxy, so security filters can be beans
      - It stores the user in the session
      - It replaces the DispatcherServlet
    answer: 1
    explain: The servlet container doesn't know about Spring beans. DelegatingFilterProxy bridges to the springSecurityFilterChain bean (a FilterChainProxy), which in turn picks the SecurityFilterChain matching the request.
  - q: Which interface do you implement to tell Spring Security how to load a user by name?
    options:
      - AuthenticationManager
      - PasswordEncoder
      - UserDetailsService
      - SecurityFilterChain
    answer: 2
    explain: UserDetailsService.loadUserByUsername returns a UserDetails (username, encoded password, authorities). DaoAuthenticationProvider uses it together with the PasswordEncoder to validate the login.
  - q: You call encoder.encode("wod123") twice with BCrypt. What do you get?
    options:
      - The same hash both times
      - An error, because you can't encode twice
      - The plain password with the {bcrypt} prefix
      - Two different hashes, because each carries a random salt; matches() validates both
    answer: 3
    explain: BCrypt embeds the salt in the hash itself. That's why you don't compare with equals but with encoder.matches(plainText, hash).
  - q: A request without credentials reaches an endpoint that requires authentication. What does Spring Security answer?
    options:
      - 403 Forbidden
      - 401 Unauthorized (with HTTP Basic, along with the WWW-Authenticate header)
      - 404 Not Found
      - "500"
    answer: 1
    explain: If it doesn't know who you are, it's 401. The ExceptionTranslationFilter triggers the AuthenticationEntryPoint, which for HTTP Basic answers 401 with WWW-Authenticate. 403 is for an authenticated user without permission.
  - q: Where does Spring Security keep the Authentication of the current request's user?
    options:
      - In the SecurityContext of the SecurityContextHolder, which uses a ThreadLocal by default
      - In a static variable shared by all requests
      - In the database
      - In the UserDetailsService bean
    answer: 0
    explain: Each request thread has its own SecurityContext. You can read it with SecurityContextHolder.getContext().getAuthentication(), or ask Spring MVC to inject the Authentication or the principal (@AuthenticationPrincipal).
---
## @step:problem — Passwords in every endpoint
The box's coach area started with `ManualAuthController`: each endpoint reads the `Authorization` header, decodes it from Base64, splits username and password and compares them… **with a plain-text password** written in the code.

- It's repeated in every endpoint (and forgetting it in one is enough).
- Passwords aren't protected.
- It mixes security with box logic.

> [!problem]
> Security is a cross-cutting concern, and a delicate one: you don't want to reinvent it. It has to act **before** reaching the controller.
@describe: The athlete sends the Authorization header straight to ManualAuthController, highlighted in red, which decodes and compares it by hand.

## @step:filters — A chain of filters in front of everything
Spring Security hooks into the application with **servlet filters**, which run before the `DispatcherServlet`:

1. **`DelegatingFilterProxy`**: a filter registered in the container (Tomcat) that **delegates to a Spring bean** called `springSecurityFilterChain`. It's the bridge between the container, which doesn't know Spring, and the beans.
2. **`FilterChainProxy`**: that bean. It picks which **`SecurityFilterChain`** applies to the request (there can be several, for instance one for `/api/**` and another for the web pages).
3. The **`SecurityFilterChain`**: the ordered list of security filters. The test lists some of them: `SecurityContextHolderFilter`, `BasicAuthenticationFilter`, `ExceptionTranslationFilter` and `AuthorizationFilter`.

> [!key-idea]
> Before the filters, two words: **authentication** (who you are) and **authorization** (what you may do). The **principal** is the user, the **credentials** their password and the **authorities** their permissions.
@describe: The GET /api/me request goes through the DelegatingFilterProxy, which delegates to the FilterChainProxy and that to the SecurityFilterChain; all three are highlighted.

## @step:filter-chain — Configuring the chain: a SecurityFilterChain bean
The chain is configured with a **`@Bean SecurityFilterChain`** built from `HttpSecurity`:

- `authorizeHttpRequests(...)`: `/api/public/**` is open (`permitAll()`) and the rest requires being authenticated.
- `httpBasic(withDefaults())`: adds the *HTTP Basic* filter.
- `csrf(...)`: you'll see it in the next lesson.

> [!exam]
> In the older exam you'll see `extends WebSecurityConfigurerAdapter` with `configure(HttpSecurity)`. That class is **removed** since Spring Security 6: today you declare `SecurityFilterChain` beans. And with no bean of your own, **Spring Boot protects everything**, with form login, HTTP Basic and a `user` whose password appears in the log.
@describe: The FilterChainProxy passes the request to the SecurityFilterChain, highlighted, whose configuration decides which paths are open and how authentication happens.

## @step:manager — AuthenticationManager and its providers
The `BasicAuthenticationFilter` takes username and password from the header, puts them in a `UsernamePasswordAuthenticationToken` (still **unauthenticated**) and passes it to the **`AuthenticationManager`**:

- The usual implementation is **`ProviderManager`**, which goes through a list of **`AuthenticationProvider`**s and uses the first one that *supports* that token type.
- For username and password it's **`DaoAuthenticationProvider`**.
- If everything checks out, it returns an **authenticated** `Authentication`, with authorities and **without credentials** (they're erased). Otherwise it throws `BadCredentialsException`.
@describe: The SecurityFilterChain sends authenticate(token) to ProviderManager, which passes it to DaoAuthenticationProvider; both are highlighted.

## @step:user-details — UserDetailsService: who is marta?
`DaoAuthenticationProvider` doesn't know where your users live. A **`UserDetailsService`** tells it, an interface with a single method:

`UserDetails loadUserByUsername(String username)`

`MemberUserDetailsService` keeps them in memory (in real life, in the database). Each `UserDetails` carries the name, the **encoded password** and the **authorities**: `roles("COACH")` creates the authority `ROLE_COACH`.

> [!warning]
> If the user doesn't exist, throw **`UsernameNotFoundException`**; never return `null`. Spring also ships `InMemoryUserDetailsManager` and `JdbcUserDetailsManager`, ready to use.
@describe: DaoAuthenticationProvider asks the UserDetailsService, highlighted, for loadUserByUsername("marta").

## @step:encoder — PasswordEncoder: hashes, not passwords
The provider compares the received password with the stored one using a **`PasswordEncoder`**:

- `encode(raw)` produces a **salted hash**; `matches(raw, hash)` checks it.
- BCrypt puts a **random salt** in each hash: encoding the same text twice gives different hashes. That's why you compare with `matches`, never with `equals`.
- **`DelegatingPasswordEncoder`** prefixes the algorithm: `{bcrypt}$2a$…`. That way you can migrate algorithms without breaking old passwords.

> [!exam]
> `PasswordEncoderFactories.createDelegatingPasswordEncoder()` uses BCrypt by default. `NoOpPasswordEncoder` (plain text) exists, but it's deprecated and only fit for tests.
@describe: DaoAuthenticationProvider sends matches(raw, hash) to the PasswordEncoder, highlighted.

## @step:security-context — SecurityContextHolder: who's here
With the user authenticated, the filter stores the `Authentication` in the **`SecurityContext`**, inside the **`SecurityContextHolder`**. By default it's a **`ThreadLocal`**: each request thread has its own.

From your code you read it three ways, and all three give **the same object**:

- `SecurityContextHolder.getContext().getAuthentication()`.
- An `Authentication` (or `Principal`) parameter on the controller method.
- `@AuthenticationPrincipal UserDetails user` for the principal itself.

> [!warning]
> If you launch work on other threads (`@Async`, executors), the context **doesn't travel on its own**: you must propagate it, for instance with `DelegatingSecurityContextExecutor`.
@describe: The SecurityFilterChain stores the Authentication in the SecurityContextHolder, highlighted, and BoxController reads it with getAuthentication().

## @step:request — The full request
Putting it all together, the test covers four cases with `MockMvc` and `httpBasic(...)` from `spring-security-test`:

- `/api/public/timetable` without credentials → **200** (`permitAll`).
- `/api/me` without credentials → **401**: it doesn't know who you are.
- `/api/me` with a wrong password → **401**.
- `/api/me` as `marta` → **200**, with `ROLE_COACH`.

And with **`@WithMockUser(username = "ana", roles = "ATHLETE")`**, the test starts with a ready-made `SecurityContext`, **without going through authentication**. Handy for testing authorization, but it doesn't test your users or passwords.
@describe: GET /api/me with Basic marta goes through the filter chain, highlighted, and reaches the controller with a 200; without credentials it stops at 401.

## @step:recap — Recap
- **Filters**: `DelegatingFilterProxy` → `FilterChainProxy` → `SecurityFilterChain`, before the `DispatcherServlet`.
- **Configuration**: a `@Bean SecurityFilterChain` with `HttpSecurity` (goodbye `WebSecurityConfigurerAdapter`).
- **Authentication**: `AuthenticationManager` (`ProviderManager`) → `DaoAuthenticationProvider` → `UserDetailsService` + `PasswordEncoder`.
- **Result**: an `Authentication` in the `SecurityContextHolder` (`ThreadLocal`).
- **401** = not authenticated; **403** = not allowed (next lesson).

> [!key-idea]
> Your controller never sees a password: by the time the request reaches it, Spring Security already knows who the user is.
@describe: Final view: the filter chain on top, the authentication manager with its provider, the UserDetailsService and the PasswordEncoder below, and the SecurityContextHolder on the right.
