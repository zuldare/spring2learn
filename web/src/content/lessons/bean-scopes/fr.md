---
title: Les scopes de beans
summary: Le classement de la box est le même pour tous, mais chaque athlète a besoin de son propre chrono. Choisis le scope de chaque bean, découvre pourquoi un prototype dans un singleton se fige et comment ObjectProvider, @Lookup et les scoped proxies règlent le problème.
minutes: 13
level: intermediate
recap:
  intent: Le scope indique combien d'instances d'un bean le conteneur crée et combien de temps elles vivent. Singleton (par défaut), c'est une par conteneur ; prototype, une nouvelle à chaque demande ; request et session, une par requête ou session HTTP.
  pieces:
    - "`@Scope(\"singleton\" | \"prototype\" | \"request\" | \"session\" | \"application\")` ou les constantes de `ConfigurableBeanFactory` et `WebApplicationContext`"
    - "`@RequestScope`, `@SessionScope`, `@ApplicationScope` : des raccourcis qui fixent déjà `proxyMode = TARGET_CLASS`"
    - "`ObjectProvider<T>` (ou `jakarta.inject.Provider<T>`) : demande le bean au conteneur à chaque utilisation"
    - "`@Lookup` : Spring redéfinit une méthode pour qu'elle renvoie un bean tout neuf"
    - "`@Lazy` : retarde la création d'un singleton jusqu'à son utilisation"
  remember:
    - "Singleton = une instance **par conteneur** (pas par JVM, comme le pattern Singleton du GoF)"
    - Les singletons sont créés au démarrage du contexte ; les prototypes, à la demande
    - Un singleton avec un état modifiable doit être thread-safe ; l'idéal est qu'il n'ait aucun état
    - "Le conteneur ne gère pas la fin d'un prototype : il n'appelle ni `@PreDestroy` ni `destroy-method`"
    - "request, session et application n'existent que dans un contexte web"
    - "Pour mettre un bean à courte durée de vie dans un bean à longue durée de vie, injecte un **proxy** (`proxyMode`) ou un `ObjectProvider`"
  traps:
    - "Injecter un prototype dans un singleton par le constructeur ne le crée **qu'une seule fois** : le singleton utilise toujours le même"
    - "`@Scope(\"request\")` sans `proxyMode` injecté dans un singleton échoue au démarrage : il n'y a pas de requête active"
    - "Fermer le contexte ne détruit pas les prototypes"
    - "`@Lazy` sur la classe ne fait que retarder la création ; si un bean non lazy l'injecte, il est quand même créé au démarrage (sauf si le point d'injection est aussi `@Lazy`)"
  related:
    - ioc-container
    - bean-lifecycle
    - aop-concepts
quiz:
  - q: Quel est le scope par défaut d'un bean Spring et que signifie-t-il ?
    options:
      - prototype ; une nouvelle instance à chaque injection
      - singleton ; une instance par conteneur Spring
      - singleton ; une instance par JVM
      - request ; une instance par requête HTTP
    answer: 1
    explain: Le singleton de Spring, c'est une instance par ApplicationContext. Si tu démarres deux contextes dans la même JVM, chacun a la sienne, contrairement au pattern Singleton du GoF.
  - q: CoachBoard (singleton) reçoit un WodTimer (prototype) par son constructeur. Combien d'objets WodTimer CoachBoard utilisera-t-il pendant toute la vie de l'application ?
    options:
      - Un ; il a été injecté à la création du singleton et n'est plus jamais redemandé
      - Un par appel à ses méthodes
      - Aucun ; un prototype ne peut pas être injecté dans un singleton
      - Un par thread
    answer: 0
    explain: L'injection n'a lieu qu'une fois, à la création du singleton. Pour en obtenir un nouveau à chaque fois, il faut redemander au conteneur, avec ObjectProvider, Provider, @Lookup ou un scoped proxy.
  - q: Tu fermes le contexte avec close(). Sur quels beans la méthode @PreDestroy est-elle appelée ?
    options:
      - Tous les beans, quel que soit leur scope
      - Seulement les prototypes
      - Seulement les singletons (et les beans des scopes qui gèrent leur destruction)
      - Aucun ; @PreDestroy n'est appelé qu'à l'arrêt de la JVM
    answer: 2
    explain: Le conteneur crée les prototypes, les configure et les remet au client, puis les oublie. Les nettoyer est le travail de celui qui les a demandés.
  - q: Un singleton TraceController injecte un bean @Scope("request") sans proxyMode. Que se passe-t-il au démarrage de l'application web ?
    options:
      - Ça fonctionne ; Spring crée le bean request au démarrage
      - Spring passe automatiquement le scope en singleton
      - null est injecté jusqu'à l'arrivée de la première requête
      - Ça échoue, car à la création du singleton il n'y a pas de requête active d'où tirer le bean
    answer: 3
    explain: Sans proxy, Spring essaie de résoudre le bean request au démarrage et aucune requête n'est en cours (il lève une exception du genre "Scope 'request' is not active"). Avec proxyMode = TARGET_CLASS, ou avec @RequestScope, on injecte un proxy qui cherche le bean de la requête courante à chaque appel.
  - q: Que fait @Lookup sur une méthode abstraite `protected abstract WodTimer newTimer()` ?
    options:
      - Cherche le bean WodTimer dans le classpath à la compilation
      - Spring génère une sous-classe qui implémente la méthode pour qu'elle renvoie le bean WodTimer du conteneur à chaque appel
      - Marque la méthode comme optionnelle
      - Transforme la classe en prototype
    answer: 1
    explain: C'est la « method injection ». Spring redéfinit la méthode avec CGLIB et chaque appel fait getBean(WodTimer.class) ; si le bean est un prototype, tu en obtiens un nouveau à chaque fois.
  - q: LazyReport porte @Lazy et personne ne l'injecte. Quand est-il créé ?
    options:
      - La première fois que quelqu'un le demande au conteneur
      - Au démarrage du contexte, comme tout singleton
      - Jamais ; les beans @Lazy doivent être créés à la main
      - À chaque demande, car @Lazy implique prototype
    answer: 0
    explain: "@Lazy ne change pas le scope, seulement le moment où le singleton est créé. Attention : si un bean non lazy l'injecte, il est créé au démarrage pour satisfaire cette dépendance, sauf si le point d'injection est aussi @Lazy (on injecte alors un proxy lazy)."
---
## @step:singleton — Un seul classement pour tous
`Leaderboard` stocke le meilleur temps de chaque athlète. Il ne doit y en avoir **qu'un seul**, partagé par toute la box. C'est le comportement par défaut : **singleton**.

- Une instance **par conteneur**, créée au démarrage.
- Chaque bean qui l'injecte reçoit la même.
- Toutes les requêtes (et tous les threads) l'utilisent en même temps.

> [!warning]
> Si un singleton a un état qui change, il doit être **thread-safe**. C'est pour ça que `Leaderboard` utilise une `ConcurrentHashMap`. L'idéal est qu'un service ne garde aucun état propre à une requête dans ses champs.
@describe: L'athlète envoie record() à Leaderboard, surligné dans le contexte : un seul classement partagé.

## @step:prototype — Un chrono pour chaque athlète
Le chrono (`WodTimer`), c'est différent : il stocke **quand un athlète précis a commencé**. S'il était singleton, le deuxième athlète écraserait l'heure de départ du premier.

Avec `@Scope("prototype")` (ou la constante `ConfigurableBeanFactory.SCOPE_PROTOTYPE`), le conteneur crée **une nouvelle instance à chaque fois** qu'on la demande, que ce soit avec `getBean()` ou par injection.

> [!key-idea]
> Singleton pour ce qui est partagé et sans état conversationnel (services, repositories). Prototype pour les objets avec leur propre état qui ne doivent pas être partagés.
@describe: Trois chronos, WodTimer #1, #2 et #3, surlignés en orange : chaque demande au conteneur en crée un nouveau.

## @step:no-destroy — Personne ne nettoie les prototypes
Le test demande deux chronos et vérifie qu'ils sont différents. Puis il ferme le contexte… et `@PreDestroy` **n'est appelé** sur aucun des deux.

Pour un prototype, le conteneur crée l'objet, le configure (injecte les dépendances, appelle `@PostConstruct`) et le remet à celui qui l'a demandé. Ensuite, il **ne garde aucune référence** : il ne peut pas savoir quand tu cesseras de l'utiliser.

> [!exam]
> « Le conteneur ne gère pas le cycle de vie complet d'un prototype », c'est presque mot pour mot la réponse attendue. S'il détient des ressources à libérer, le nettoyage revient au client.
@describe: Les trois chronos sont toujours dans le contexte, non surlignés : à la fermeture du conteneur, aucun ne reçoit le callback de destruction.

## @step:trap — Piège : un prototype dans un singleton
`CoachBoard` est un singleton et reçoit un `WodTimer` par son constructeur. On dirait que chaque athlète aura son propre chrono, mais non :

- L'injection a lieu **une seule fois**, à la création de `CoachBoard`.
- Ensuite, `timerForNextAthlete()` **renvoie toujours le même** objet.

Le scope prototype signifie « un nouveau à chaque fois **qu'on le demande au conteneur** », et le singleton ne l'a demandé qu'une fois.

> [!exam]
> C'est l'une des questions sur les scopes les plus fréquentes. La réponse : il faut redemander au conteneur à chaque utilisation (étape suivante).
@describe: CoachBoard et WodTimer #1, surlignés. Un paquet only once va du chrono au singleton : il a été injecté une seule fois.

## @step:provider — ObjectProvider : demander à chaque fois
`HeatService` n'injecte pas un chrono mais un **`ObjectProvider<WodTimer>`** : une poignée pour demander des chronos au conteneur quand il veut.

Chaque `timers.getObject()` est un `getBean()` en miniature, donc chaque athlète en reçoit un nouveau (#2, #3…). Il a aussi `getIfAvailable()` et `getIfUnique()` pour les dépendances optionnelles.

> [!spring]
> `jakarta.inject.Provider<T>` fait la même chose avec le standard JSR-330. Tu verras les deux à l'examen. L'alternative « moche » serait d'injecter l'`ApplicationContext` et d'appeler `getBean()`, ce qui couple ta classe à Spring.
@describe: HeatService, surligné, envoie getObject() deux fois et obtient deux chronos différents, WodTimer #2 et #3, surlignés eux aussi.

## @step:lookup — @Lookup : la method injection
Une autre façon, sans l'API de Spring dans ton code : déclare une méthode (elle peut être abstraite) qui renvoie le type voulu et annote-la avec **`@Lookup`**.

Spring génère une sous-classe (encore CGLIB) qui **implémente cette méthode** pour qu'elle appelle `getBean(WodTimer.class)` à chaque fois. On appelle ça la *method injection*.

> [!warning]
> Comme il y a une sous-classe CGLIB, la classe ne peut pas être `final` et la méthode ne peut pas être `private`. `@Lookup` ne fonctionne pas sur les beans créés avec `@Bean` (là, Spring ne contrôle pas l'instanciation).
@describe: LookupHeatService, surligné, envoie newTimer() deux fois et reçoit WodTimer #2 et WodTimer #3.

## @step:request-scope — request et session : un proxy devant
Dans une application web, il existe des scopes liés à HTTP : **request** (un par requête), **session** (un par session), **application** (un par `ServletContext`).

`RequestTrace` est `@RequestScope` : chaque requête a son propre identifiant. Mais `TraceController` est un singleton créé au démarrage, quand il n'y a aucune requête. Que lui injecte-t-on ?

Un **proxy**. `@RequestScope` équivaut à `@Scope(value = "request", proxyMode = ScopedProxyMode.TARGET_CLASS)`. Le contrôleur garde le proxy et, à chaque appel à `id()`, le proxy cherche le `RequestTrace` **de la requête courante**.

> [!exam]
> Avec un simple `@Scope("request")`, sans `proxyMode`, l'injecter dans un singleton **échoue au démarrage** ("Scope 'request' is not active"). Les raccourcis `@RequestScope` et `@SessionScope` apportent déjà le proxy.
@describe: L'athlète envoie GET /api/trace à TraceController ; le proxy RequestTrace, surligné, transmet id() à l'objet de la requête 1. L'objet de la requête 2 attend à droite.

## @step:lazy — @Lazy : créer à la première utilisation
Les singletons sont créés au démarrage, donc les erreurs apparaissent tôt. Mais un bean coûteux et rarement utilisé (un rapport mensuel) peut attendre : **`@Lazy`** retarde sa création jusqu'à ce que quelqu'un le demande.

- `@Lazy` ne change pas le scope : c'est toujours un singleton.
- Si un autre bean **non** lazy l'injecte, il est créé au démarrage pour satisfaire la dépendance… sauf si le point d'injection est aussi `@Lazy` : Spring injecte alors un proxy lazy.

> [!spring]
> Dans Spring Boot, tu peux rendre tous les beans lazy avec `spring.main.lazy-initialization=true`. Ça démarre plus vite, mais les erreurs de configuration apparaissent tard.
@describe: LazyReport, surligné en orange, apparaît dans le contexte à côté d'autres beans : il n'est créé que la première fois qu'on le demande.

## @step:recap — Récapitulatif
- **singleton** (par défaut) : un par conteneur, créé au démarrage, partagé ; idéalement sans état.
- **prototype** : un nouveau par demande au conteneur ; Spring ne le détruit pas.
- **request / session / application** : web uniquement, et avec un **proxy** s'il est injecté dans quelque chose qui vit plus longtemps.
- **Prototype dans un singleton** : il se fige. Solutions : `ObjectProvider`/`Provider`, `@Lookup`, scoped proxy.
- **`@Lazy`** : même scope, créé à la première utilisation.

> [!key-idea]
> Le scope répond à une question : combien de temps cet état doit-il vivre et qui le partage ?
@describe: Vue finale : CoachBoard, HeatService et TraceController en haut, les trois chronos en dessous et le proxy RequestTrace à droite.
