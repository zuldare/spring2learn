---
title: "Authorization: URLs and methods"
summary: The box's permissions were ifs scattered across the controllers, and one was wrong. Declare which role may do what in the filter chain, understand hasRole versus hasAuthority, protect methods with @PreAuthorize and @PostAuthorize, and find out why a POST without a CSRF token gives 403.
minutes: 15
level: intermediate
recap:
  intent: "Once the user is authenticated, Spring Security decides whether they may access each resource. At URL level, with rules in `authorizeHttpRequests` evaluated in order; at method level, with `@PreAuthorize`, `@PostAuthorize`, `@Secured` or `@RolesAllowed`, applied by a proxy. If access is denied, the response is 401 (not authenticated) or 403 (not allowed)."
  pieces:
    - "`authorizeHttpRequests(auth -> auth.requestMatchers(...).hasRole(...)…anyRequest()…)`"
    - "`permitAll()`, `denyAll()`, `authenticated()`, `hasRole()`, `hasAnyRole()`, `hasAuthority()`, `hasAnyAuthority()`, `access(...)`"
    - "`@EnableMethodSecurity` (`prePostEnabled` by default; `securedEnabled`, `jsr250Enabled`)"
    - "`@PreAuthorize(\"SpEL\")`, `@PostAuthorize(\"… returnObject …\")`, `@Secured(\"ROLE_X\")`, `@RolesAllowed(\"X\")`"
    - "`AuthorizationFilter`, `ExceptionTranslationFilter`, `AccessDeniedException`"
    - "CSRF: `CsrfFilter`, `csrf(...)`; in tests, `.with(csrf())`"
  remember:
    - "URL rules are evaluated **top-down and the first match wins**: specific before general"
    - "`anyRequest()` goes **last**; no rule can be added after it"
    - "`hasRole(\"ADMIN\")` checks the authority `ROLE_ADMIN`; `hasAuthority(\"ROLE_ADMIN\")` is the same, written in full"
    - "`@PreAuthorize` supports SpEL with the arguments (`#athlete`) and `authentication`; `@PostAuthorize`, also `returnObject`"
    - "`@Secured` uses the full authority name (`ROLE_COACH`) and no SpEL; `@RolesAllowed` (JSR-250) uses the role name"
    - "Not authenticated → 401; authenticated without permission → 403"
    - "CSRF is on by default: state-changing methods (POST, PUT, DELETE, PATCH) need a token; GET doesn't"
  traps:
    - "`hasRole(\"ROLE_ADMIN\")` fails: Spring adds the prefix and would look for `ROLE_ROLE_ADMIN` (in fact it throws when configured)"
    - "Putting `requestMatchers(\"/api/**\").authenticated()` before a more specific rule overrides it"
    - "Method security works with proxies: internal calls (`this`) and private methods aren't checked"
    - "`@PostAuthorize` runs the method **before** checking: it can't prevent side effects"
    - "Disabling CSRF only makes sense for stateless APIs (no session or authentication cookies)"
  related:
    - security-architecture
    - aop-concepts
    - rest-controllers
quiz:
  - q: "You have .requestMatchers(\"/api/**\").authenticated() and below it .requestMatchers(\"/api/admin/**\").hasRole(\"ADMIN\"). An authenticated ATHLETE requests /api/admin/stats. What happens?"
    options:
      - 403, because the admin rule forbids it
      - It goes through, because the first matching rule is /api/** and it only requires being authenticated
      - Spring reorders the rules by specificity
      - 500 because of conflicting rules
    answer: 1
    explain: Rules are evaluated in declaration order and the first match applies. That's why specific paths go before general ones, and anyRequest() last.
  - q: Which authority does hasRole("COACH") check?
    options:
      - COACH
      - ROLE_COACH
      - COACH_ROLE
      - None; roles and authorities are unrelated
    answer: 1
    explain: A role is an authority with the ROLE_ prefix. hasRole("COACH") is equivalent to hasAuthority("ROLE_COACH"). Likewise, User.withUsername(...).roles("COACH") creates the authority ROLE_COACH.
  - q: "What does @PreAuthorize(\"hasRole('COACH') or #athlete == authentication.name\") allow on history(String athlete)?"
    options:
      - Coaches only
      - Any authenticated user
      - "Nobody; #athlete isn't valid"
      - Coaches, and the athlete themself when viewing their own history
    answer: 3
    explain: "@PreAuthorize evaluates SpEL before running the method, with access to the arguments by name (#athlete) and to the current Authentication. If the expression is false, it throws AccessDeniedException."
  - q: What's needed for @PreAuthorize to take effect in a Spring Boot application?
    options:
      - Nothing, it's always on
      - "@EnableMethodSecurity on a configuration class"
      - "@EnableWebSecurity on each controller"
      - "@Secured on the class"
    answer: 1
    explain: "@EnableMethodSecurity enables method security (prePostEnabled = true by default). For @Secured you need securedEnabled = true and for @RolesAllowed, jsr250Enabled = true. Older versions used @EnableGlobalMethodSecurity."
  - q: An authenticated user with role COACH does a POST with MockMvc without .with(csrf()), and CSRF protection is on. What's the response?
    options:
      - "200"
      - "401"
      - "403"
      - "405"
    answer: 2
    explain: The CsrfFilter rejects state-changing requests without a valid CSRF token with 403. GET, HEAD, OPTIONS and TRACE aren't checked.
  - q: What sets @PostAuthorize apart from @PreAuthorize?
    options:
      - "@PostAuthorize is checked after the method runs and can use returnObject"
      - "@PostAuthorize only works on controllers"
      - Nothing; they're synonyms
      - "@PostAuthorize doesn't support SpEL"
    answer: 0
    explain: It's for deciding based on the result (for instance, that the result belongs to the user). Careful, the method has already run, so it doesn't prevent side effects.
---
## @step:problem — Permissions made of ifs
`IfBasedWodController` checks permissions inside each method with `request.isUserInRole(...)`:

- `publish` requires `COACH`. Fine.
- `delete` **also** requires `COACH`… but deleting WODs should be `ADMIN` only. Someone copied the `if` and didn't change it.

> [!problem]
> Access rules scattered across the code are hard to review and easy to get wrong. You want to see them all together, in one place, and have them applied before reaching the controller.
@describe: The athlete, with role COACH, sends DELETE wod to IfBasedWodController, highlighted in red, which lets it through because of a badly copied if.

## @step:url-rules — URL rules: the first match wins
In the `SecurityFilterChain`, `authorizeHttpRequests` declares the rules, and the **`AuthorizationFilter`** applies them to each request:

- `/api/public/**` → `permitAll()`.
- `DELETE /api/wods/**` → `hasRole("ADMIN")`.
- `POST /api/wods/**` → `hasRole("COACH")`.
- `/api/admin/**` → `hasAuthority("ROLE_ADMIN")`.
- Everything else → `authenticated()`.

They're evaluated **top-down** and **the first match wins**. That's why specific goes first and `anyRequest()` last (Spring won't let you add rules after it).

> [!exam]
> Typical trick question: a general rule (`/api/**`) placed before a specific one (`/api/admin/**`) means the specific one **never** applies.
@describe: The AuthorizationFilter, highlighted, receives POST /api/wods and asks the SecurityContext whether the user has ROLE_COACH.

## @step:roles — Roles and authorities
For Spring Security everything is an **authority** (`GrantedAuthority`): strings like `ROLE_ADMIN` or `wods:write`. A **role** is an authority with the **`ROLE_`** prefix:

- `hasRole("ADMIN")` checks `ROLE_ADMIN` (Spring adds the prefix).
- `hasAuthority("ROLE_ADMIN")` checks exactly that string.
- `hasAnyRole("COACH", "ADMIN")`, `hasAnyAuthority(...)`, `denyAll()` and `access(...)` for custom rules.

> [!exam]
> `hasRole("ROLE_ADMIN")` is wrong: it would look for `ROLE_ROLE_ADMIN` (Spring actually rejects it at startup). And `roles("COACH")` on a `User` creates the authority `ROLE_COACH`.
@describe: The SecurityContext, highlighted, receives the hasRole("ADMIN") check, which amounts to looking for the authority ROLE_ADMIN.

## @step:denied — 401 or 403
When the `AuthorizationFilter` denies access, it throws `AccessDeniedException`. The **`ExceptionTranslationFilter`** turns it into a response:

- If the user is **anonymous**, it starts authentication (`AuthenticationEntryPoint`): **401**, with HTTP Basic.
- If they're **authenticated** but not allowed, `AccessDeniedHandler`: **403**.

The test walks through it: anonymous on `/api/wods` → 401; `ana` (ATHLETE) publishing → 403; `marta` (COACH) publishing → 200, but deleting → 403; `root` (ADMIN) deleting → 200.
@describe: The AuthorizationFilter sends AccessDenied to the ExceptionTranslationFilter, highlighted, which answers 403 (or 401 if the user is anonymous).

## @step:pre-authorize — Method security: @PreAuthorize
URL rules know nothing about data. "An athlete may see **their own** history, a coach everyone's" needs to look at the arguments. That's what **method security** is for:

- **`@EnableMethodSecurity`** enables it (with `@PreAuthorize`/`@PostAuthorize` by default).
- `@PreAuthorize("hasRole('COACH') or #athlete == authentication.name")` evaluates SpEL **before** running `history(athlete)`: `#athlete` is the argument and `authentication`, the current user.

It works through a **proxy** around `ResultService` (the same AOP mechanism). If the expression is false: `AccessDeniedException` → 403.

> [!warning]
> The proxy traps apply: internal calls through `this` and `private` methods aren't checked.
@describe: The controller calls history("leo") on the ResultService proxy, highlighted, which checks in the SecurityContext whether the argument matches the user's name.

## @step:post-authorize — @PostAuthorize, @Secured and @RolesAllowed
More method annotations:

- **`@PostAuthorize("returnObject.athlete() == authentication.name or hasRole('COACH')")`**: checks **after** running, looking at the **result**. Useful for "you may only see your own results". Careful: the method has already run.
- **`@Secured("ROLE_COACH")`**: Spring's older annotation. **Full** authority name and no SpEL. Needs `securedEnabled = true`.
- **`@RolesAllowed("ADMIN")`**: the JSR-250 standard. **Role** name (the prefix is added). Needs `jsr250Enabled = true`.

> [!exam]
> In the older exam you'll see `@EnableGlobalMethodSecurity(prePostEnabled = true)`. Its replacement is `@EnableMethodSecurity`, which already has `prePostEnabled` on.
@describe: The ResultService proxy passes result(2) to the real service and checks the returned object before handing it over; both are highlighted.

## @step:own-data — Every athlete, their own
`MethodSecurityTest` calls the service directly, no web, with `@WithMockUser(username = "ana", roles = "ATHLETE")`:

- `history("ana")` works; `history("leo")` throws `AccessDeniedException`.
- `result(1)` (Ana's) works; `result(2)` (Leo's) throws the exception **after** running.
- `countAll()` (`@Secured("ROLE_COACH")`) throws too.

With no user in the context at all, method security doesn't even run the method: `AuthenticationCredentialsNotFoundException`.
@describe: The controller calls the ResultService proxy, highlighted, as ana: only the calls about her own data get through.

## @step:csrf — CSRF: the surprising 403
With CSRF on (the default), a **state-changing** request (POST, PUT, DELETE, PATCH) needs a valid **CSRF token**. Without one, the **`CsrfFilter`** answers **403**, even if the user has the right role.

- It protects against another site making a logged-in user's browser send requests with their cookies.
- In tests: `.with(csrf())` adds a valid token.
- GET, HEAD, OPTIONS and TRACE aren't checked (they shouldn't change anything).

> [!exam]
> Disabling it (`csrf(c -> c.disable())`) is reasonable for a **stateless API** (no session or authentication cookies, tokens in headers). In a web application with a session, keep it on.
@describe: A POST without a token reaches the CsrfFilter, highlighted, which rejects it with 403 before looking at roles.

## @step:recap — Recap
- **URL**: `authorizeHttpRequests`, in order, first match wins; `anyRequest()` last.
- **Roles** = authorities with `ROLE_`: `hasRole("X")` = `hasAuthority("ROLE_X")`.
- **401** anonymous, **403** not allowed (`ExceptionTranslationFilter`).
- **Methods**: `@EnableMethodSecurity` + `@PreAuthorize` (SpEL, arguments), `@PostAuthorize` (`returnObject`), `@Secured`, `@RolesAllowed`; via a proxy.
- **CSRF** on by default: POST without a token → 403.

> [!key-idea]
> URL rules for "who may come in here"; method rules for "who may touch this data".
@describe: Final view: the filter chain, the AuthorizationFilter, the controller and the ResultService proxy on top; the CsrfFilter, the ExceptionTranslationFilter, the SecurityContext and the real service below.
