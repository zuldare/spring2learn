---
title: "Autorisation : URL et méthodes"
summary: Les permissions de la box étaient des if éparpillés dans les contrôleurs, et l'un d'eux était faux. Déclare quel rôle peut faire quoi dans la chaîne de filtres, comprends hasRole face à hasAuthority, protège des méthodes avec @PreAuthorize et @PostAuthorize, et découvre pourquoi un POST sans token CSRF donne 403.
minutes: 15
level: intermediate
recap:
  intent: "Une fois l'utilisateur authentifié, Spring Security décide s'il peut accéder à chaque ressource. Au niveau des URL, avec des règles dans `authorizeHttpRequests` évaluées dans l'ordre ; au niveau des méthodes, avec `@PreAuthorize`, `@PostAuthorize`, `@Secured` ou `@RolesAllowed`, appliquées par un proxy. Si l'accès est refusé, la réponse est 401 (non authentifié) ou 403 (non autorisé)."
  pieces:
    - "`authorizeHttpRequests(auth -> auth.requestMatchers(...).hasRole(...)…anyRequest()…)`"
    - "`permitAll()`, `denyAll()`, `authenticated()`, `hasRole()`, `hasAnyRole()`, `hasAuthority()`, `hasAnyAuthority()`, `access(...)`"
    - "`@EnableMethodSecurity` (`prePostEnabled` par défaut ; `securedEnabled`, `jsr250Enabled`)"
    - "`@PreAuthorize(\"SpEL\")`, `@PostAuthorize(\"… returnObject …\")`, `@Secured(\"ROLE_X\")`, `@RolesAllowed(\"X\")`"
    - "`AuthorizationFilter`, `ExceptionTranslationFilter`, `AccessDeniedException`"
    - "CSRF : `CsrfFilter`, `csrf(...)` ; dans les tests, `.with(csrf())`"
  remember:
    - "Les règles d'URL sont évaluées **de haut en bas et la première qui correspond l'emporte** : le spécifique avant le général"
    - "`anyRequest()` va **en dernier** ; aucune règle ne peut être ajoutée après"
    - "`hasRole(\"ADMIN\")` vérifie l'authority `ROLE_ADMIN` ; `hasAuthority(\"ROLE_ADMIN\")` est la même chose, écrite en entier"
    - "`@PreAuthorize` accepte du SpEL avec les arguments (`#athlete`) et `authentication` ; `@PostAuthorize`, aussi `returnObject`"
    - "`@Secured` utilise le nom complet de l'authority (`ROLE_COACH`) et pas de SpEL ; `@RolesAllowed` (JSR-250) utilise le nom du rôle"
    - "Non authentifié → 401 ; authentifié sans permission → 403"
    - "CSRF est activé par défaut : les méthodes qui modifient l'état (POST, PUT, DELETE, PATCH) exigent un token ; GET non"
  traps:
    - "`hasRole(\"ROLE_ADMIN\")` échoue : Spring ajoute le préfixe et chercherait `ROLE_ROLE_ADMIN` (en réalité, il lève une exception dès la configuration)"
    - "Mettre `requestMatchers(\"/api/**\").authenticated()` avant une règle plus spécifique l'écrase"
    - "La sécurité des méthodes fonctionne avec des proxies : les appels internes (`this`) et les méthodes privées ne sont pas vérifiés"
    - "`@PostAuthorize` exécute la méthode **avant** de vérifier : il ne peut pas empêcher les effets de bord"
    - "Désactiver CSRF n'a de sens que pour les API stateless (sans session ni cookies d'authentification)"
  related:
    - security-architecture
    - aop-concepts
    - rest-controllers
quiz:
  - q: "Tu as .requestMatchers(\"/api/**\").authenticated() et en dessous .requestMatchers(\"/api/admin/**\").hasRole(\"ADMIN\"). Un ATHLETE authentifié demande /api/admin/stats. Que se passe-t-il ?"
    options:
      - 403, car la règle admin l'interdit
      - Ça passe, car la première règle qui correspond est /api/** et elle exige seulement d'être authentifié
      - Spring réordonne les règles par spécificité
      - 500 à cause de règles en conflit
    answer: 1
    explain: Les règles sont évaluées dans l'ordre de déclaration et la première qui correspond s'applique. C'est pourquoi les chemins spécifiques passent avant les généraux, et anyRequest() en dernier.
  - q: Quelle authority vérifie hasRole("COACH") ?
    options:
      - COACH
      - ROLE_COACH
      - COACH_ROLE
      - Aucune ; rôles et authorities n'ont rien à voir
    answer: 1
    explain: Un rôle est une authority avec le préfixe ROLE_. hasRole("COACH") équivaut à hasAuthority("ROLE_COACH"). De même, User.withUsername(...).roles("COACH") crée l'authority ROLE_COACH.
  - q: "Qu'autorise @PreAuthorize(\"hasRole('COACH') or #athlete == authentication.name\") sur history(String athlete) ?"
    options:
      - Seulement les coachs
      - N'importe quel utilisateur authentifié
      - "Personne ; #athlete n'est pas valide"
      - Les coachs, et l'athlète lui-même quand il consulte son propre historique
    answer: 3
    explain: "@PreAuthorize évalue du SpEL avant d'exécuter la méthode, avec accès aux arguments par leur nom (#athlete) et à l'Authentication courante. Si l'expression est fausse, il lève AccessDeniedException."
  - q: Que faut-il pour que @PreAuthorize prenne effet dans une application Spring Boot ?
    options:
      - Rien, c'est toujours actif
      - "@EnableMethodSecurity sur une classe de configuration"
      - "@EnableWebSecurity sur chaque contrôleur"
      - "@Secured sur la classe"
    answer: 1
    explain: "@EnableMethodSecurity active la sécurité des méthodes (prePostEnabled = true par défaut). Pour @Secured, il faut securedEnabled = true et pour @RolesAllowed, jsr250Enabled = true. Les anciennes versions utilisaient @EnableGlobalMethodSecurity."
  - q: Un utilisateur authentifié avec le rôle COACH fait un POST avec MockMvc sans .with(csrf()), et la protection CSRF est active. Quelle est la réponse ?
    options:
      - "200"
      - "401"
      - "403"
      - "405"
    answer: 2
    explain: Le CsrfFilter rejette avec 403 les requêtes qui modifient l'état sans token CSRF valide. GET, HEAD, OPTIONS et TRACE ne sont pas vérifiés.
  - q: Qu'est-ce qui distingue @PostAuthorize de @PreAuthorize ?
    options:
      - "@PostAuthorize est vérifié après l'exécution de la méthode et peut utiliser returnObject"
      - "@PostAuthorize ne fonctionne que sur les contrôleurs"
      - Rien ; ce sont des synonymes
      - "@PostAuthorize n'accepte pas le SpEL"
    answer: 0
    explain: Il sert à décider en fonction du résultat (par exemple, que le résultat appartient à l'utilisateur). Attention, la méthode a déjà été exécutée, donc il n'empêche pas les effets de bord.
---
## @step:problem — Des permissions faites de if
`IfBasedWodController` vérifie les permissions dans chaque méthode avec `request.isUserInRole(...)` :

- `publish` exige `COACH`. Très bien.
- `delete` exige **aussi** `COACH`… alors que supprimer des WOD devrait être réservé à `ADMIN`. Quelqu'un a copié le `if` sans le modifier.

> [!problem]
> Des règles d'accès éparpillées dans le code sont difficiles à relire et faciles à rater. Tu veux les voir toutes ensemble, au même endroit, et qu'elles s'appliquent avant d'atteindre le contrôleur.
@describe: L'athlète, avec le rôle COACH, envoie DELETE wod à IfBasedWodController, surligné en rouge, qui le laisse passer à cause d'un if mal copié.

## @step:url-rules — Règles d'URL : la première qui correspond l'emporte
Dans la `SecurityFilterChain`, `authorizeHttpRequests` déclare les règles, et l'**`AuthorizationFilter`** les applique à chaque requête :

- `/api/public/**` → `permitAll()`.
- `DELETE /api/wods/**` → `hasRole("ADMIN")`.
- `POST /api/wods/**` → `hasRole("COACH")`.
- `/api/admin/**` → `hasAuthority("ROLE_ADMIN")`.
- Tout le reste → `authenticated()`.

Elles sont évaluées **de haut en bas** et **la première qui correspond l'emporte**. C'est pourquoi le spécifique passe d'abord et `anyRequest()` en dernier (Spring ne te laisse pas ajouter de règles après).

> [!exam]
> Question piège classique : une règle générale (`/api/**`) placée avant une spécifique (`/api/admin/**`) fait que la spécifique ne s'applique **jamais**.
@describe: L'AuthorizationFilter, surligné, reçoit POST /api/wods et demande au SecurityContext si l'utilisateur a ROLE_COACH.

## @step:roles — Rôles et authorities
Pour Spring Security, tout est une **authority** (`GrantedAuthority`) : des chaînes comme `ROLE_ADMIN` ou `wods:write`. Un **rôle** est une authority avec le préfixe **`ROLE_`** :

- `hasRole("ADMIN")` vérifie `ROLE_ADMIN` (Spring ajoute le préfixe).
- `hasAuthority("ROLE_ADMIN")` vérifie exactement cette chaîne.
- `hasAnyRole("COACH", "ADMIN")`, `hasAnyAuthority(...)`, `denyAll()` et `access(...)` pour des règles sur mesure.

> [!exam]
> `hasRole("ROLE_ADMIN")` est faux : il chercherait `ROLE_ROLE_ADMIN` (en fait, Spring le rejette au démarrage). Et `roles("COACH")` sur un `User` crée l'authority `ROLE_COACH`.
@describe: Le SecurityContext, surligné, reçoit la vérification hasRole("ADMIN"), qui revient à chercher l'authority ROLE_ADMIN.

## @step:denied — 401 ou 403
Quand l'`AuthorizationFilter` refuse l'accès, il lève `AccessDeniedException`. L'**`ExceptionTranslationFilter`** la transforme en réponse :

- Si l'utilisateur est **anonyme**, il lance l'authentification (`AuthenticationEntryPoint`) : **401**, avec HTTP Basic.
- S'il est **authentifié** mais non autorisé, `AccessDeniedHandler` : **403**.

Le test le parcourt : anonyme sur `/api/wods` → 401 ; `ana` (ATHLETE) qui publie → 403 ; `marta` (COACH) qui publie → 200, mais qui supprime → 403 ; `root` (ADMIN) qui supprime → 200.
@describe: L'AuthorizationFilter envoie AccessDenied à l'ExceptionTranslationFilter, surligné, qui répond 403 (ou 401 si l'utilisateur est anonyme).

## @step:pre-authorize — Sécurité des méthodes : @PreAuthorize
Les règles d'URL ne savent rien des données. « Un athlète peut voir **son propre** historique, un coach celui de tout le monde » demande de regarder les arguments. C'est le rôle de la **sécurité des méthodes** (method security) :

- **`@EnableMethodSecurity`** l'active (avec `@PreAuthorize`/`@PostAuthorize` par défaut).
- `@PreAuthorize("hasRole('COACH') or #athlete == authentication.name")` évalue du SpEL **avant** d'exécuter `history(athlete)` : `#athlete` est l'argument et `authentication`, l'utilisateur courant.

Ça passe par un **proxy** autour de `ResultService` (le même mécanisme AOP). Si l'expression est fausse : `AccessDeniedException` → 403.

> [!warning]
> Les pièges des proxies s'appliquent : les appels internes via `this` et les méthodes `private` ne sont pas vérifiés.
@describe: Le contrôleur appelle history("leo") sur le proxy de ResultService, surligné, qui vérifie dans le SecurityContext si l'argument correspond au nom de l'utilisateur.

## @step:post-authorize — @PostAuthorize, @Secured et @RolesAllowed
D'autres annotations de méthode :

- **`@PostAuthorize("returnObject.athlete() == authentication.name or hasRole('COACH')")`** : vérifie **après** l'exécution, en regardant le **résultat**. Utile pour « tu ne peux voir que tes propres résultats ». Attention : la méthode a déjà été exécutée.
- **`@Secured("ROLE_COACH")`** : l'ancienne annotation de Spring. Nom **complet** de l'authority et pas de SpEL. Exige `securedEnabled = true`.
- **`@RolesAllowed("ADMIN")`** : le standard JSR-250. Nom du **rôle** (le préfixe est ajouté). Exige `jsr250Enabled = true`.

> [!exam]
> Dans l'ancien examen, tu verras `@EnableGlobalMethodSecurity(prePostEnabled = true)`. Son remplaçant est `@EnableMethodSecurity`, qui a déjà `prePostEnabled` activé.
@describe: Le proxy de ResultService passe result(2) au vrai service et vérifie l'objet renvoyé avant de le transmettre ; les deux sont surlignés.

## @step:own-data — À chaque athlète ses données
`MethodSecurityTest` appelle le service directement, sans web, avec `@WithMockUser(username = "ana", roles = "ATHLETE")` :

- `history("ana")` fonctionne ; `history("leo")` lève `AccessDeniedException`.
- `result(1)` (celui d'Ana) fonctionne ; `result(2)` (celui de Leo) lève l'exception **après** l'exécution.
- `countAll()` (`@Secured("ROLE_COACH")`) lève aussi l'exception.

Sans aucun utilisateur dans le contexte, la sécurité des méthodes n'exécute même pas la méthode : `AuthenticationCredentialsNotFoundException`.
@describe: Le contrôleur appelle le proxy de ResultService, surligné, en tant qu'ana : seuls les appels sur ses propres données passent.

## @step:csrf — CSRF : le 403 surprise
Avec CSRF activé (par défaut), une requête qui **modifie l'état** (POST, PUT, DELETE, PATCH) exige un **token CSRF** valide. Sans lui, le **`CsrfFilter`** répond **403**, même si l'utilisateur a le bon rôle.

- Ça protège contre un autre site qui ferait envoyer au navigateur d'un utilisateur connecté des requêtes avec ses cookies.
- Dans les tests : `.with(csrf())` ajoute un token valide.
- GET, HEAD, OPTIONS et TRACE ne sont pas vérifiés (ils ne devraient rien modifier).

> [!exam]
> Le désactiver (`csrf(c -> c.disable())`) est raisonnable pour une **API stateless** (sans session ni cookies d'authentification, avec des tokens dans les en-têtes). Dans une application web avec session, garde-le activé.
@describe: Un POST sans token arrive au CsrfFilter, surligné, qui le rejette avec 403 avant même de regarder les rôles.

## @step:recap — Récapitulatif
- **URL** : `authorizeHttpRequests`, dans l'ordre, la première qui correspond l'emporte ; `anyRequest()` en dernier.
- **Rôles** = authorities avec `ROLE_` : `hasRole("X")` = `hasAuthority("ROLE_X")`.
- **401** anonyme, **403** non autorisé (`ExceptionTranslationFilter`).
- **Méthodes** : `@EnableMethodSecurity` + `@PreAuthorize` (SpEL, arguments), `@PostAuthorize` (`returnObject`), `@Secured`, `@RolesAllowed` ; via un proxy.
- **CSRF** activé par défaut : POST sans token → 403.

> [!key-idea]
> Les règles d'URL pour « qui peut entrer ici » ; les règles de méthode pour « qui peut toucher à ces données ».
@describe: Vue finale : la chaîne de filtres, l'AuthorizationFilter, le contrôleur et le proxy de ResultService en haut ; le CsrfFilter, l'ExceptionTranslationFilter, le SecurityContext et le vrai service en bas.
