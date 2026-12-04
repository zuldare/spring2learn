---
title: Spring MVC
summary: "Le planning du box était servi par une servlet qui routait, convertissait et écrivait le JSON à la main. Découvre comment le DispatcherServlet reçoit chaque requête, trouve le contrôleur, lie les paramètres et choisit entre une vue et le corps de la réponse."
minutes: 14
level: intermediate
recap:
  intent: "Spring MVC implémente le pattern Front Controller : une seule servlet, le `DispatcherServlet`, reçoit toutes les requêtes, demande aux `HandlerMapping` quelle méthode de contrôleur s'en charge, lie les paramètres, l'invoque et transforme le résultat en vue (avec un `ViewResolver`) ou en corps de réponse (avec un `HttpMessageConverter`)."
  pieces:
    - "`DispatcherServlet` : le front controller ; Spring Boot l'enregistre sur `/`"
    - "`HandlerMapping` (URL → méthode), `HandlerAdapter` (invoque la méthode), `ViewResolver` (nom → vue)"
    - "`@Controller` (renvoie des noms de vue) et `@RestController` (= `@Controller` + `@ResponseBody`)"
    - "`@RequestMapping` sur la classe et la méthode ; raccourcis `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `@PatchMapping`"
    - "Paramètres : `@RequestParam`, `@PathVariable`, `@RequestHeader`, `@CookieValue`, `@RequestBody`, `Model`"
    - "`ResponseStatusException`, `redirect:` et `forward:` comme valeurs de retour"
  remember:
    - "Flux : requête → `DispatcherServlet` → `HandlerMapping` → `HandlerAdapter` → contrôleur → `ViewResolver`/`HttpMessageConverter` → réponse"
    - "Une `String` renvoyée par un `@Controller` est un **nom de vue logique** ; avec `@ResponseBody`, c'est le corps"
    - "`@RequestParam` est **obligatoire par défaut** ; `required = false` ou `defaultValue` le rendent optionnel (`defaultValue` implique `required = false`)"
    - "Spring convertit le texte en types (`\"2\"` → `long`) ; s'il n'y arrive pas, il répond 400"
    - "`@RequestMapping` sur la classe ajoute un préfixe à toutes les méthodes"
    - "Spring Boot démarre un Tomcat embarqué, enregistre le `DispatcherServlet` et configure Jackson, les ressources statiques et les view resolvers"
  traps:
    - "Un `@RequestParam` obligatoire absent → 400 (`MissingServletRequestParameterException`), pas 500"
    - "Un type impossible à convertir (`/classes/two` pour un `long`) → 400 (`MethodArgumentTypeMismatchException`)"
    - "Dans un `@Controller`, oublier `@ResponseBody` fait chercher à Spring une **vue** portant ce nom"
    - "Un `@PathVariable` sans nom exige que le paramètre s'appelle comme la variable de l'URL (et de compiler avec `-parameters`)"
  related:
    - rest-controllers
    - boot-test
    - security-architecture
quiz:
  - q: Quel pattern le DispatcherServlet implémente-t-il ?
    options:
      - Front Controller ; un point d'entrée unique qui délègue chaque requête au bon contrôleur
      - Singleton ; il ne peut y en avoir qu'un par JVM
      - Proxy ; il enveloppe chaque contrôleur
      - Observer ; il publie des événements pour chaque requête
    answer: 0
    explain: Toutes les requêtes arrivent au DispatcherServlet, qui consulte les HandlerMapping, invoque le handler via un HandlerAdapter et résout la vue ou écrit la réponse. Tes contrôleurs ne voient jamais la servlet.
  - q: Une méthode d'un @Controller (sans @ResponseBody) renvoie la String "schedule". Que fait Spring ?
    options:
      - Il écrit le texte "schedule" dans le corps de la réponse
      - Il la traite comme un nom de vue logique et utilise un ViewResolver pour la trouver (par exemple templates/schedule.html)
      - Il redirige vers /schedule
      - Il lève une erreur car @ResponseBody manque
    answer: 1
    explain: "Dans un @Controller, une String est un nom de vue. Pour l'écrire dans le corps, il faut @ResponseBody ou un @RestController. Pour rediriger, le préfixe redirect:."
  - q: "`@GetMapping(\"/week\") public String week(@RequestParam int weekNumber)`. GET /week arrive sans paramètres. Quelle est la réponse ?"
    options:
      - 200 avec weekNumber = 0
      - 400 Bad Request
      - 404 Not Found
      - 500 Internal Server Error
    answer: 1
    explain: "@RequestParam est obligatoire par défaut. S'il manque, Spring lève MissingServletRequestParameterException, traduite en 400. Pour le rendre optionnel, required = false (avec un type nullable) ou defaultValue."
  - q: Quelle est la différence entre @Controller et @RestController ?
    options:
      - "@RestController ne supporte que GET"
      - "@Controller ne s'utilise pas avec Spring Boot"
      - Aucune
      - "@RestController, c'est @Controller + @ResponseBody : la valeur de retour de chaque méthode va dans le corps de la réponse"
    answer: 3
    explain: Avec @RestController, il n'y a pas de résolution de vue ; les objets renvoyés sont convertis (généralement en JSON avec Jackson) par un HttpMessageConverter.
  - q: Que fait Spring Boot pour toi dans une application avec spring-boot-starter-webmvc ?
    options:
      - Rien ; tu dois déclarer le DispatcherServlet dans web.xml
      - Il démarre un serveur embarqué (Tomcat par défaut), enregistre le DispatcherServlet sur "/" et configure les message converters et les view resolvers
      - Il génère des contrôleurs à partir des entités
      - Il déploie l'application sur un serveur externe
    answer: 1
    explain: C'est l'auto-configuration. Tu peux changer de serveur (Jetty, Undertow), de port (server.port) ou de chemin de servlet (spring.mvc.servlet.path) avec des propriétés.
  - q: Quelle annotation lie le 2 de l'URL /schedule/classes/2 au paramètre long id ?
    options:
      - "@RequestParam"
      - "@RequestBody"
      - "@PathVariable"
      - "@RequestHeader"
    answer: 2
    explain: "@PathVariable lit les variables du template d'URL ({id}). @RequestParam lit les paramètres de requête ou de formulaire (?coach=…), @RequestHeader les en-têtes et @RequestBody le corps."
---
## @step:problem — Une servlet qui fait tout
Le planning du box a commencé avec une simple `HttpServlet`. Pour servir `GET /classes/2`, `ClassesServlet` :

- **route** à la main en regardant `getPathInfo()`,
- **convertit** à la main le texte `"2"` en `long`,
- choisit à la main le **code d'erreur**,
- et écrit le **JSON** en concaténant des chaînes.

> [!problem]
> Chaque nouvelle URL, c'est une servlet de plus ou d'autres `if` sur le chemin, et chacune répète le parsing, la validation et la sérialisation. Rien de tout ça n'est de la logique du box.
@describe: Le navigateur envoie GET /classes/2 au Tomcat embarqué, qui appelle doGet() sur ClassesServlet, surligné en rouge.

## @step:front-controller — DispatcherServlet : le front controller
Spring MVC enregistre **une seule servlet**, le `DispatcherServlet`, qui reçoit **toutes** les requêtes (le pattern *Front Controller*). Pour chacune :

1. Il demande aux **`HandlerMapping`** quelle méthode gère cette URL et cette méthode HTTP. `RequestMappingHandlerMapping` le sait grâce à tes `@GetMapping`.
2. Un **`HandlerAdapter`** invoque cette méthode : il lie les paramètres et convertit les types.
3. Avec le résultat, soit un **`ViewResolver`** trouve la vue et l'affiche, soit un **`HttpMessageConverter`** écrit le corps (JSON).
4. Si quelque chose échoue, les **`HandlerExceptionResolver`** transforment l'exception en réponse.

Le test demande le `DispatcherServlet` au contexte, vérifie que le mapping connaît `/schedule/classes/{id}` et que le `ViewResolver` sait résoudre `"schedule"`.
@describe: Toutes les requêtes entrent par le DispatcherServlet, surligné, qui demande au HandlerMapping, surligné lui aussi, qui gère /schedule. Le ViewResolver et le template attendent en dessous.

## @step:controller — Un @Controller avec sa vue
`ScheduleController` est un **`@Controller`** :

- `@RequestMapping("/schedule")` sur la classe fixe le **préfixe**.
- `@GetMapping` (sans chemin) gère `GET /schedule`. C'est un raccourci pour `@RequestMapping(method = GET)`.
- Il reçoit un **`Model`**, y ajoute les données (`day`, `classes`) et renvoie **`"schedule"`** : un **nom de vue logique**, pas le texte de la réponse.

> [!key-idea]
> Le contrôleur ne sait rien des servlets ni du HTML : il reçoit des données déjà converties, appelle le service et dit quelle vue il veut.
@describe: Le DispatcherServlet transmet la requête à ScheduleController, surligné, qui demande au service les cours du lundi.

## @step:params — Lier la requête aux paramètres
Le `HandlerAdapter` remplit les paramètres de la méthode à partir de la requête :

- **`@PathVariable long id`** : le `{id}` de l'URL, converti en `long`.
- **`@RequestParam(required = false) String coach`** : `?coach=…`, optionnel. Sans `required = false`, **il serait obligatoire**.
- **`@RequestParam(defaultValue = "mon")`** : avec une valeur par défaut (ce qui implique `required = false`).
- **`@RequestHeader("X-Box")`** : un en-tête HTTP. Il existe aussi `@CookieValue`, `@RequestBody` (le corps) et des objets comme `HttpServletRequest`, `Principal` ou `Locale`.

> [!exam]
> `@RequestParam` lit les paramètres de requête (`?a=1`) **et** les paramètres de formulaire (`application/x-www-form-urlencoded`). `@PathVariable` lit le chemin.
@describe: Le DispatcherServlet remet à ScheduleController, tous deux surlignés, les valeurs id=2 et X-Box=Sur déjà converties.

## @step:view — La vue : ViewResolver et template
Avec le nom `"schedule"`, un **`ViewResolver`** cherche la vue. Avec Thymeleaf dans le classpath, Spring Boot en configure un qui ajoute un préfixe et un suffixe : `classpath:/templates/` + `schedule` + `.html`.

Le template reçoit le **modèle** et génère le HTML. Le test, avec `MockMvc`, vérifie les trois choses séparément : `view().name("schedule")`, `model().attribute("classes", hasSize(2))` et le HTML obtenu.

> [!spring]
> Valeurs de retour spéciales : `"redirect:/schedule?day=mon"` envoie un 302 et `"forward:/other"` transfère à l'intérieur du serveur. Tu peux aussi renvoyer un `ModelAndView`.
@describe: Le DispatcherServlet passe "schedule" au ViewResolver, qui affiche schedule.html avec le modèle ; tous deux sont surlignés.

## @step:response-body — @ResponseBody : pas de vue, direct dans le corps
`byId()` est dans le même `@Controller` mais porte **`@ResponseBody`** : le `WodClass` renvoyé n'est **pas** une vue, il est écrit dans le **corps**.

Pour l'écrire, un **`HttpMessageConverter`** choisit le format selon le type et l'en-tête `Accept`. Avec Jackson dans le classpath (Spring Boot l'apporte), il sort en JSON.

Si toutes les méthodes d'une classe sont ainsi, utilise **`@RestController`** = `@Controller` + `@ResponseBody` sur toutes. C'est la prochaine leçon.
@describe: À la place du ViewResolver apparaît le HttpMessageConverter, surligné, qui reçoit le WodClass et le transforme en JSON.

## @step:errors — Erreurs de binding : 400, pas 500
Quand la requête ne correspond pas à la méthode, Spring répond avec le bon code sans que tu écrives quoi que ce soit :

- Un `@RequestParam` obligatoire manque → **400** (`MissingServletRequestParameterException`).
- `/classes/two` pour un `long` → **400** (`MethodArgumentTypeMismatchException`).
- Tu lèves `ResponseStatusException(NOT_FOUND)` → **404**.
- Aucune route ne correspond → **404** ; la route existe mais pas pour cette méthode HTTP → **405**.

> [!exam]
> Un paramètre obligatoire manquant est une erreur du **client** (400). C'est une question typique pour piéger ceux qui répondent 500.
@describe: Le DispatcherServlet, surligné, renvoie 400 et 404 à Tomcat quand la requête ne correspond pas.

## @step:boot — Ce que Spring Boot met en place
Avec `spring-boot-starter-webmvc`, Spring Boot :

- Démarre un **Tomcat embarqué** (port `server.port`, 8080 par défaut) dans ton `main`. Pas de WAR, pas de serveur externe.
- Enregistre le **`DispatcherServlet`** sur `/`.
- Configure **Jackson** et les `HttpMessageConverter`, les **ressources statiques** (`/static`, `/public`…), les `ViewResolver` de la technologie de templates qu'il trouve et une page d'erreur par défaut.

`DispatcherTest` démarre l'application avec `webEnvironment = RANDOM_PORT`, c'est-à-dire avec un vrai Tomcat sur un port libre.

> [!exam]
> Tu peux passer à Jetty ou Undertow en excluant `spring-boot-starter-tomcat` et en ajoutant l'autre. Tout ce qui est auto-configuré peut être remplacé en déclarant ton propre bean.
@describe: Le Tomcat embarqué et le DispatcherServlet, surlignés : les deux pièces que Spring Boot démarre et enregistre.

## @step:recap — Récapitulatif
- **Front Controller** : `DispatcherServlet` → `HandlerMapping` → `HandlerAdapter` → contrôleur → `ViewResolver` ou `HttpMessageConverter`.
- **`@Controller`** renvoie des noms de vue ; **`@ResponseBody`**/**`@RestController`**, le corps.
- **`@RequestMapping`** (et ses raccourcis) pour router ; **`@RequestParam`**, **`@PathVariable`**, **`@RequestHeader`** pour lier.
- **Erreurs de binding** → 400 ; `ResponseStatusException` pour le reste.
- **Spring Boot** : Tomcat embarqué, `DispatcherServlet` sur `/`, Jackson, templates.

> [!key-idea]
> Tu écris des méthodes avec des données en entrée et en sortie ; Spring MVC s'occupe du HTTP.
@describe: Vue finale : le navigateur, le Tomcat embarqué, le DispatcherServlet, le contrôleur et le service alignés ; en dessous, HandlerMapping, ViewResolver et le template.
