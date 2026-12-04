---
title: "Spring Security : architecture et authentification"
summary: L'espace coachs de la box vérifiait l'identifiant et le mot de passe à la main dans chaque endpoint, avec le mot de passe en clair. Découvre comment une chaîne de filtres intercepte chaque requête, comment on authentifie quelqu'un avec AuthenticationManager, UserDetailsService et PasswordEncoder, et où son identité est conservée.
minutes: 15
level: intermediate
recap:
  intent: "Spring Security protège une application web avec une chaîne de filtres servlet qui s'exécute avant tes contrôleurs. Un filtre d'authentification extrait les identifiants (credentials) et les passe à l'`AuthenticationManager`, qui les valide avec un `AuthenticationProvider` (utilisateurs fournis par un `UserDetailsService`, mots de passe vérifiés par un `PasswordEncoder`). Le résultat, une `Authentication`, est stocké dans le `SecurityContextHolder` du thread."
  pieces:
    - "`DelegatingFilterProxy` → `FilterChainProxy` (bean `springSecurityFilterChain`) → `SecurityFilterChain` (une ou plusieurs)"
    - "`SecurityFilterChain` en `@Bean` configurée avec `HttpSecurity`"
    - "`AuthenticationManager` → `ProviderManager` → `AuthenticationProvider` (`DaoAuthenticationProvider`)"
    - "`UserDetailsService.loadUserByUsername()`, `UserDetails`, `User.withUsername(...).roles(...)`"
    - "`PasswordEncoder` : `BCryptPasswordEncoder`, `DelegatingPasswordEncoder` (`{bcrypt}…`)"
    - "`SecurityContextHolder` → `SecurityContext` → `Authentication` (principal, credentials, authorities)"
  remember:
    - "**Authentification** (authentication) : qui tu es. **Autorisation** (authorization) : ce que tu as le droit de faire"
    - "Non authentifié → **401 Unauthorized** ; authentifié mais non autorisé → **403 Forbidden**"
    - "Les filtres de sécurité agissent **avant** le `DispatcherServlet`"
    - "`roles(\"COACH\")` crée l'authority `ROLE_COACH`"
    - "`SecurityContextHolder` utilise un `ThreadLocal` par défaut : l'`Authentication` appartient au thread de la requête"
    - "Après l'authentification, les credentials sont effacés de l'`Authentication` (`eraseCredentials`)"
    - "Spring Boot sans configuration : tout est protégé, *form login* et *HTTP Basic*, et un `user` avec un mot de passe généré dans le log"
  traps:
    - "Ne stocke jamais de mots de passe en clair : `NoOpPasswordEncoder` est réservé aux tests"
    - "Le même texte encodé deux fois avec BCrypt donne des hashes différents (salt aléatoire) : compare avec `matches()`, pas `equals()`"
    - "`loadUserByUsername` doit lever `UsernameNotFoundException`, pas renvoyer `null`"
    - "`WebSecurityConfigurerAdapter` n'existe plus (supprimé dans Spring Security 6) : tu déclares des beans `SecurityFilterChain`"
    - "`@WithMockUser` saute l'authentification : il ne teste ni ton `UserDetailsService` ni tes mots de passe"
  related:
    - security-authorization
    - spring-mvc
    - boot-test
quiz:
  - q: Quelle est la différence entre authentification et autorisation ?
    options:
      - Ce sont des synonymes
      - L'authentification vérifie qui tu es ; l'autorisation, ce que tu as le droit de faire
      - L'autorisation passe toujours en premier
      - L'authentification n'existe que dans les applications web
    answer: 1
    explain: D'abord on établit l'identité (authentification), puis on décide de l'accès à chaque ressource (autorisation). Un échec de la première donne 401, de la seconde 403.
  - q: Quel rôle joue le DelegatingFilterProxy ?
    options:
      - Il valide les mots de passe
      - C'est un filtre servlet enregistré dans le conteneur qui délègue à un bean Spring, le FilterChainProxy, pour que les filtres de sécurité puissent être des beans
      - Il stocke l'utilisateur dans la session
      - Il remplace le DispatcherServlet
    answer: 1
    explain: Le conteneur servlet ne connaît pas les beans Spring. DelegatingFilterProxy fait le pont vers le bean springSecurityFilterChain (un FilterChainProxy), qui choisit à son tour la SecurityFilterChain correspondant à la requête.
  - q: Quelle interface implémentes-tu pour indiquer à Spring Security comment charger un utilisateur par son nom ?
    options:
      - AuthenticationManager
      - PasswordEncoder
      - UserDetailsService
      - SecurityFilterChain
    answer: 2
    explain: UserDetailsService.loadUserByUsername renvoie un UserDetails (identifiant, mot de passe encodé, authorities). DaoAuthenticationProvider l'utilise avec le PasswordEncoder pour valider la connexion.
  - q: Tu appelles deux fois encoder.encode("wod123") avec BCrypt. Qu'obtiens-tu ?
    options:
      - Le même hash les deux fois
      - Une erreur, car on ne peut pas encoder deux fois
      - Le mot de passe en clair avec le préfixe {bcrypt}
      - Deux hashes différents, car chacun contient un salt aléatoire ; matches() valide les deux
    answer: 3
    explain: BCrypt intègre le salt dans le hash lui-même. C'est pourquoi on ne compare pas avec equals mais avec encoder.matches(texteEnClair, hash).
  - q: Une requête sans identifiants arrive sur un endpoint qui exige une authentification. Que répond Spring Security ?
    options:
      - 403 Forbidden
      - 401 Unauthorized (avec HTTP Basic, accompagné de l'en-tête WWW-Authenticate)
      - 404 Not Found
      - "500"
    answer: 1
    explain: S'il ne sait pas qui tu es, c'est 401. L'ExceptionTranslationFilter déclenche l'AuthenticationEntryPoint, qui pour HTTP Basic répond 401 avec WWW-Authenticate. Le 403 concerne un utilisateur authentifié sans permission.
  - q: Où Spring Security conserve-t-il l'Authentication de l'utilisateur de la requête en cours ?
    options:
      - Dans le SecurityContext du SecurityContextHolder, qui utilise un ThreadLocal par défaut
      - Dans une variable statique partagée par toutes les requêtes
      - Dans la base de données
      - Dans le bean UserDetailsService
    answer: 0
    explain: Chaque thread de requête a son propre SecurityContext. Tu peux le lire avec SecurityContextHolder.getContext().getAuthentication(), ou demander à Spring MVC d'injecter l'Authentication ou le principal (@AuthenticationPrincipal).
---
## @step:problem — Des mots de passe dans chaque endpoint
L'espace coachs de la box a commencé avec `ManualAuthController` : chaque endpoint lit l'en-tête `Authorization`, le décode depuis le Base64, sépare identifiant et mot de passe et les compare… **avec un mot de passe en clair** écrit dans le code.

- C'est répété dans chaque endpoint (et il suffit de l'oublier dans un seul).
- Les mots de passe ne sont pas protégés.
- La sécurité est mélangée à la logique de la box.

> [!problem]
> La sécurité est une préoccupation transverse, et délicate : tu ne veux pas la réinventer. Elle doit agir **avant** d'atteindre le contrôleur.
@describe: L'athlète envoie l'en-tête Authorization directement à ManualAuthController, surligné en rouge, qui le décode et le compare à la main.

## @step:filters — Une chaîne de filtres devant tout
Spring Security se branche sur l'application avec des **filtres servlet**, qui s'exécutent avant le `DispatcherServlet` :

1. **`DelegatingFilterProxy`** : un filtre enregistré dans le conteneur (Tomcat) qui **délègue à un bean Spring** nommé `springSecurityFilterChain`. C'est le pont entre le conteneur, qui ne connaît pas Spring, et les beans.
2. **`FilterChainProxy`** : ce bean. Il choisit quelle **`SecurityFilterChain`** s'applique à la requête (il peut y en avoir plusieurs, par exemple une pour `/api/**` et une autre pour les pages web).
3. La **`SecurityFilterChain`** : la liste ordonnée des filtres de sécurité. Le test en liste quelques-uns : `SecurityContextHolderFilter`, `BasicAuthenticationFilter`, `ExceptionTranslationFilter` et `AuthorizationFilter`.

> [!key-idea]
> Avant les filtres, deux mots : **authentification** (qui tu es) et **autorisation** (ce que tu as le droit de faire). Le **principal** est l'utilisateur, les **credentials** son mot de passe et les **authorities** ses permissions.
@describe: La requête GET /api/me traverse le DelegatingFilterProxy, qui délègue au FilterChainProxy, qui délègue à la SecurityFilterChain ; les trois sont surlignés.

## @step:filter-chain — Configurer la chaîne : un bean SecurityFilterChain
La chaîne se configure avec un **`@Bean SecurityFilterChain`** construit à partir de `HttpSecurity` :

- `authorizeHttpRequests(...)` : `/api/public/**` est ouvert (`permitAll()`) et le reste exige d'être authentifié.
- `httpBasic(withDefaults())` : ajoute le filtre *HTTP Basic*.
- `csrf(...)` : tu le verras dans la leçon suivante.

> [!exam]
> Dans l'ancien examen, tu verras `extends WebSecurityConfigurerAdapter` avec `configure(HttpSecurity)`. Cette classe est **supprimée** depuis Spring Security 6 : aujourd'hui, on déclare des beans `SecurityFilterChain`. Et sans bean à toi, **Spring Boot protège tout**, avec form login, HTTP Basic et un `user` dont le mot de passe apparaît dans le log.
@describe: Le FilterChainProxy passe la requête à la SecurityFilterChain, surlignée, dont la configuration décide quels chemins sont ouverts et comment on s'authentifie.

## @step:manager — AuthenticationManager et ses providers
Le `BasicAuthenticationFilter` prend l'identifiant et le mot de passe dans l'en-tête, les place dans un `UsernamePasswordAuthenticationToken` (encore **non authentifié**) et le passe à l'**`AuthenticationManager`** :

- L'implémentation habituelle est **`ProviderManager`**, qui parcourt une liste d'**`AuthenticationProvider`** et utilise le premier qui *supporte* ce type de token.
- Pour identifiant et mot de passe, c'est **`DaoAuthenticationProvider`**.
- Si tout est bon, il renvoie une `Authentication` **authentifiée**, avec ses authorities et **sans credentials** (ils sont effacés). Sinon, il lève `BadCredentialsException`.
@describe: La SecurityFilterChain envoie authenticate(token) au ProviderManager, qui le passe au DaoAuthenticationProvider ; les deux sont surlignés.

## @step:user-details — UserDetailsService : qui est marta ?
`DaoAuthenticationProvider` ne sait pas où vivent tes utilisateurs. C'est un **`UserDetailsService`** qui le lui dit, une interface avec une seule méthode :

`UserDetails loadUserByUsername(String username)`

`MemberUserDetailsService` les garde en mémoire (en vrai, en base de données). Chaque `UserDetails` contient le nom, le **mot de passe encodé** et les **authorities** : `roles("COACH")` crée l'authority `ROLE_COACH`.

> [!warning]
> Si l'utilisateur n'existe pas, lève **`UsernameNotFoundException`** ; ne renvoie jamais `null`. Spring fournit aussi `InMemoryUserDetailsManager` et `JdbcUserDetailsManager`, prêts à l'emploi.
@describe: DaoAuthenticationProvider demande au UserDetailsService, surligné, loadUserByUsername("marta").

## @step:encoder — PasswordEncoder : des hashes, pas des mots de passe
Le provider compare le mot de passe reçu avec celui stocké grâce à un **`PasswordEncoder`** :

- `encode(raw)` produit un **hash salé** ; `matches(raw, hash)` le vérifie.
- BCrypt met un **salt aléatoire** dans chaque hash : encoder deux fois le même texte donne des hashes différents. C'est pourquoi on compare avec `matches`, jamais avec `equals`.
- **`DelegatingPasswordEncoder`** préfixe l'algorithme : `{bcrypt}$2a$…`. Tu peux ainsi changer d'algorithme sans casser les anciens mots de passe.

> [!exam]
> `PasswordEncoderFactories.createDelegatingPasswordEncoder()` utilise BCrypt par défaut. `NoOpPasswordEncoder` (texte en clair) existe, mais il est déprécié et ne convient qu'aux tests.
@describe: DaoAuthenticationProvider envoie matches(raw, hash) au PasswordEncoder, surligné.

## @step:security-context — SecurityContextHolder : qui est là
Une fois l'utilisateur authentifié, le filtre stocke l'`Authentication` dans le **`SecurityContext`**, à l'intérieur du **`SecurityContextHolder`**. Par défaut, c'est un **`ThreadLocal`** : chaque thread de requête a le sien.

Depuis ton code, tu le lis de trois façons, et toutes trois donnent **le même objet** :

- `SecurityContextHolder.getContext().getAuthentication()`.
- Un paramètre `Authentication` (ou `Principal`) dans la méthode du contrôleur.
- `@AuthenticationPrincipal UserDetails user` pour le principal lui-même.

> [!warning]
> Si tu lances du travail sur d'autres threads (`@Async`, executors), le contexte **ne voyage pas tout seul** : tu dois le propager, par exemple avec `DelegatingSecurityContextExecutor`.
@describe: La SecurityFilterChain stocke l'Authentication dans le SecurityContextHolder, surligné, et BoxController la lit avec getAuthentication().

## @step:request — La requête complète
En assemblant le tout, le test couvre quatre cas avec `MockMvc` et `httpBasic(...)` de `spring-security-test` :

- `/api/public/timetable` sans identifiants → **200** (`permitAll`).
- `/api/me` sans identifiants → **401** : il ne sait pas qui tu es.
- `/api/me` avec un mauvais mot de passe → **401**.
- `/api/me` en tant que `marta` → **200**, avec `ROLE_COACH`.

Et avec **`@WithMockUser(username = "ana", roles = "ATHLETE")`**, le test démarre avec un `SecurityContext` déjà prêt, **sans passer par l'authentification**. Pratique pour tester l'autorisation, mais ça ne teste ni tes utilisateurs ni tes mots de passe.
@describe: GET /api/me en Basic marta traverse la chaîne de filtres, surlignée, et atteint le contrôleur avec un 200 ; sans identifiants, il s'arrête au 401.

## @step:recap — Récapitulatif
- **Filtres** : `DelegatingFilterProxy` → `FilterChainProxy` → `SecurityFilterChain`, avant le `DispatcherServlet`.
- **Configuration** : un `@Bean SecurityFilterChain` avec `HttpSecurity` (adieu `WebSecurityConfigurerAdapter`).
- **Authentification** : `AuthenticationManager` (`ProviderManager`) → `DaoAuthenticationProvider` → `UserDetailsService` + `PasswordEncoder`.
- **Résultat** : une `Authentication` dans le `SecurityContextHolder` (`ThreadLocal`).
- **401** = non authentifié ; **403** = non autorisé (leçon suivante).

> [!key-idea]
> Ton contrôleur ne voit jamais de mot de passe : quand la requête lui arrive, Spring Security sait déjà qui est l'utilisateur.
@describe: Vue finale : la chaîne de filtres en haut, le gestionnaire d'authentification avec son provider, le UserDetailsService et le PasswordEncoder en dessous, et le SecurityContextHolder à droite.
