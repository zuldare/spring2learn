---
title: Le cycle de vie d'un bean
summary: Le contrôleur de la porte de la box essayait d'ouvrir dans son constructeur, avant d'avoir une horloge. Parcours les phases que traverse chaque bean, de la recette à la destruction, et l'ordre exact des callbacks que demande l'examen.
minutes: 14
level: intermediate
recap:
  intent: "Spring crée chaque bean dans un ordre fixe : d'abord il ajuste les recettes (BeanFactoryPostProcessor), puis il instancie, injecte, appelle les interfaces Aware, fait passer le bean par les BeanPostProcessor avant et après son initialisation et, à l'arrêt, le détruit. Savoir ce qui se passe dans chaque phase te dit où placer les choses."
  pieces:
    - "`BeanFactoryPostProcessor` : modifie les **définitions** avant la création des beans (ex. `PropertySourcesPlaceholderConfigurer`)"
    - "`BeanPostProcessor` : `postProcessBeforeInitialization` et `postProcessAfterInitialization`, pour **chaque** bean"
    - "Initialisation : `@PostConstruct` → `InitializingBean.afterPropertiesSet()` → `@Bean(initMethod)`"
    - "Destruction : `@PreDestroy` → `DisposableBean.destroy()` → `@Bean(destroyMethod)`"
    - "Interfaces `Aware` : `BeanNameAware`, `BeanFactoryAware`, `ApplicationContextAware`"
  remember:
    - "Ordre complet : définitions → BFPP → constructeur → injection → Aware → BPP before → init (`@PostConstruct`, `afterPropertiesSet`, `initMethod`) → BPP after → prêt → destruction (`@PreDestroy`, `destroy`, `destroyMethod`)"
    - "Dans le constructeur, il n'y a encore aucune injection par setter ou par champ : le travail de démarrage va dans `@PostConstruct`"
    - "`@PostConstruct` est exécuté par un BeanPostProcessor (`CommonAnnotationBeanPostProcessor`) ; `@Autowired`, par un autre (`AutowiredAnnotationBeanPostProcessor`)"
    - "Les proxies AOP et `@Transactional` sont créés dans `postProcessAfterInitialization` : le contexte garde le proxy, pas ton objet"
    - "Les méthodes `@Bean` qui renvoient des BFPP (et de préférence des BPP) se déclarent `static`"
    - "`@PostConstruct` et `@PreDestroy` viennent de Jakarta (`jakarta.annotation`), pas de Spring"
  traps:
    - "Un BFPP travaille sur des définitions, pas sur des instances : s'il appelle `getBean()`, il crée des beans trop tôt et ceux-ci échappent aux BPP"
    - "Les prototypes ne reçoivent pas de callbacks de destruction"
    - "Avec `@Bean`, une méthode publique `close()` ou `shutdown()` sert de méthode de destruction **inférée** même si tu ne la déclares pas"
    - "Appeler de la logique de démarrage depuis le constructeur avec des dépendances par setter provoque une `NullPointerException`"
  related:
    - java-config
    - bean-scopes
    - aop-concepts
quiz:
  - q: Dans quel ordre sont appelées les méthodes d'initialisation d'un bean qui utilise les trois mécanismes ?
    options:
      - initMethod → afterPropertiesSet → @PostConstruct
      - "@PostConstruct → afterPropertiesSet → initMethod"
      - afterPropertiesSet → @PostConstruct → initMethod
      - L'ordre n'est pas défini
    answer: 1
    explain: D'abord l'annotation (traitée par un BeanPostProcessor dans la phase « before initialization »), puis l'interface InitializingBean et enfin la méthode déclarée dans @Bean(initMethod). La destruction suit le même schéma, annotation, interface et méthode déclarée.
  - q: Qu'est-ce qui distingue un BeanFactoryPostProcessor d'un BeanPostProcessor ?
    options:
      - Rien, l'un est un alias de l'autre
      - Le BFPP ne fonctionne que dans Spring Boot
      - Le BPP s'exécute une fois et le BFPP une fois par bean
      - Le BFPP travaille sur les définitions de beans avant la création de tout bean ; le BPP travaille sur chaque instance, avant et après son initialisation
    answer: 3
    explain: Un BFPP modifie les « recettes » (propriétés, scope, placeholders ${…}). Un BPP reçoit chaque objet une fois créé et peut le modifier ou le remplacer, par exemple par un proxy.
  - q: Dans quelle phase Spring crée-t-il le proxy d'un bean avec des méthodes @Transactional ?
    options:
      - Dans le constructeur du bean
      - Dans un BeanFactoryPostProcessor
      - Dans le postProcessAfterInitialization d'un BeanPostProcessor
      - À la compilation, avec un plugin Maven
    answer: 2
    explain: Les auto-proxy creators de l'AOP sont des BeanPostProcessor qui, une fois le bean initialisé, renvoient un proxy à sa place. C'est pour ça que ce qui est injecté, c'est le proxy.
  - q: "Un bean reçoit son Clock par un setter @Autowired et appelle LocalTime.now(clock) dans son constructeur. Que se passe-t-il ?"
    options:
      - Ça fonctionne, Spring injecte avant d'appeler le constructeur
      - NullPointerException à la création du bean, car l'injection par setter a lieu après le constructeur
      - Spring détecte le problème et réordonne les appels
      - L'horloge système par défaut est utilisée
    answer: 1
    explain: D'abord le bean est instancié (constructeur), puis les setters et les champs sont injectés. La logique qui a besoin des dépendances va dans @PostConstruct, ou les dépendances arrivent par le constructeur.
  - q: Pourquoi est-il recommandé de déclarer static la méthode @Bean qui renvoie un BeanFactoryPostProcessor ?
    options:
      - Pour qu'il n'en existe qu'un par JVM
      - Parce que les méthodes static sont plus rapides
      - Pour que Spring puisse le créer sans instancier d'abord sa classe @Configuration, qui serait sinon créée trop tôt
      - C'est obligatoire, sinon ça ne compile pas
    answer: 2
    explain: Les BFPP s'exécutent avant tout bean ordinaire. Si la méthode n'est pas static, la classe de configuration doit être créée trop tôt et perd le traitement de @Autowired et @Value ; Spring affiche un avertissement à ce sujet.
  - q: Tu fermes le contexte. Dans quel ordre sont appelés les callbacks de destruction d'un singleton qui utilise les trois ?
    options:
      - "@PreDestroy → DisposableBean.destroy() → destroyMethod"
      - destroyMethod → destroy() → @PreDestroy
      - destroy() → @PreDestroy → destroyMethod
      - Un seul des trois est appelé
    answer: 0
    explain: Le même ordre que l'initialisation, annotation, interface et méthode déclarée. Et n'oublie pas qu'aucun n'est appelé pour les prototypes.
---
## @step:problem — Ouvrir la porte avant d'avoir une horloge
Le contrôleur de la porte de la box (`EagerDoor`) doit noter l'heure d'ouverture. Il reçoit le `Clock` par un **setter** `@Autowired` et, dans son **constructeur**, appelle `LocalTime.now(clock)`.

Résultat : `NullPointerException` au démarrage. Quand le constructeur s'exécute, Spring **n'a encore rien injecté** : le setter est appelé après.

> [!problem]
> Il te faut un moment « le bean a maintenant toutes ses dépendances, initialise-toi ». Ce moment existe, mais pour l'utiliser, il faut connaître les phases du cycle de vie.
@describe: EagerDoor, en rouge, reçoit le Clock trop tard : le paquet too late arrive quand le constructeur a déjà échoué.

## @step:definitions — Phase 0 : les recettes et le BeanFactoryPostProcessor
Avant de créer le moindre bean, Spring lit la configuration et construit une **`BeanDefinition`** par bean : la recette (classe, scope, dépendances, propriétés, méthodes d'init et de destruction).

Un **`BeanFactoryPostProcessor`** (BFPP) peut **modifier les recettes** à ce moment-là. `CapacityPostProcessor` change la définition de `doorController` pour que Spring fixe `capacity = 20`.

Le BFPP le plus connu est `PropertySourcesPlaceholderConfigurer`, celui qui remplace les `${…}`.

> [!exam]
> Un BFPP travaille sur des **définitions, pas des objets**. C'est pour ça que sa méthode `@Bean` doit être `static` : il s'exécute avant qu'aucun bean n'existe, y compris sa propre classe de configuration.
@describe: LifecycleConfig envoie une BeanDefinition à CapacityPostProcessor, tous deux surlignés ; DoorController n'est pas encore créé.

## @step:build — Phases 1 à 3 : instancier, injecter, Aware
Une fois les recettes prêtes, pour chaque singleton :

1. **Instancier** : appeler le constructeur (s'il a des paramètres, ces dépendances sont résolues ici).
2. **Injecter** le reste : `@Autowired` sur les setters et les champs (`setClock`) et les propriétés de la définition (`setCapacity(20)`, fixée par le BFPP).
3. Appeler les interfaces **`Aware`** qu'il implémente : `BeanNameAware.setBeanName`, `BeanFactoryAware`, `ApplicationContextAware`…

> [!key-idea]
> Après l'étape 3, l'objet a tout ce dont il a besoin… mais il n'est pas encore **initialisé**.
@describe: DoorController, surligné, reçoit capacity=20 du post-processor et setClock() du Clock, surligné lui aussi.

## @step:bpp — Phases 4 et 8 : le BeanPostProcessor
Un **`BeanPostProcessor`** (BPP) reçoit **chaque bean** du contexte à deux moments :

- `postProcessBeforeInitialization` : juste avant les callbacks d'init.
- `postProcessAfterInitialization` : juste après.

Les deux renvoient un objet : ce peut être le même bean ou **un autre qui le remplace**.

Une bonne partie de Spring est faite de BPP : `@Autowired` est traité par `AutowiredAnnotationBeanPostProcessor` et `@PostConstruct` par `CommonAnnotationBeanPostProcessor`. Notre `LoggingBeanPostProcessor` est `PriorityOrdered` pour s'exécuter avant ce dernier, et le log montre l'ordre classique.
@describe: LoggingBeanPostProcessor, surligné, envoie before / after à DoorController : il le traite avant et après l'initialisation.

## @step:init — Phases 5 à 7 : les callbacks d'init
Entre « before » et « after » viennent les méthodes d'initialisation, **dans cet ordre** :

1. **`@PostConstruct`** (annotation Jakarta). C'est ici que `DoorController` calcule `openedAt` : l'horloge est là.
2. **`InitializingBean.afterPropertiesSet()`** (interface Spring, couple ta classe à Spring).
3. **`@Bean(initMethod = "openDoors")`** (pratique pour les classes que tu ne peux pas annoter, comme celles d'une bibliothèque).

> [!exam]
> Mémorise le schéma : **annotation → interface → méthode déclarée**. C'est le même pour la destruction. L'option recommandée est `@PostConstruct`, qui ne te lie pas à Spring.
@describe: DoorController, surligné, exécute ses trois callbacks d'init avec toutes ses dépendances déjà injectées.

## @step:proxy — Après l'initialisation vient le proxy
`postProcessAfterInitialization` peut renvoyer **un autre objet**. `AuditingPostProcessor` le fait pour les classes annotées avec `@Audited` : il crée un proxy avec `ProxyFactory` qui enregistre chaque appel et renvoie le proxy.

Dès lors, le contexte garde et distribue **le proxy**, pas ton `CheckInDesk`. Le test le vérifie avec `AopUtils.isCglibProxy`.

> [!spring]
> C'est ainsi que fonctionnent l'AOP, `@Transactional`, `@Cacheable` et `@Async` : un BPP (un *auto-proxy creator*) remplace le bean par un proxy à la fin de son initialisation.
@describe: AuditingPostProcessor, surligné, envoie getProxy() à CheckInDesk (proxy) : le contexte gardera le proxy à la place de l'objet d'origine.

## @step:order — L'ordre complet, vérifié
Le test démarre le contexte, le ferme et compare le log avec la liste exacte :

`BFPP` → `constructor` → `injection` → `BeanNameAware` → `BPP before` → `@PostConstruct` → `afterPropertiesSet` → `initMethod` → `BPP after` → (bean en service) → `@PreDestroy` → `destroy()` → `destroyMethod`.

> [!exam]
> C'est sans doute le schéma le plus demandé de Spring Core. Si les noms t'embrouillent, pense à trois blocs : **recettes** (BFPP), **construction** (constructeur, injection, Aware) et **initialisation encadrée par les BPP**.
@describe: CapacityPostProcessor, DoorController et LoggingBeanPostProcessor surlignés : les trois pièces de l'ordre complet.

## @step:destroy — À l'arrêt : la destruction
Quand `close()` est appelé (ou que l'application s'arrête), Spring détruit les singletons dans l'ordre inverse des dépendances :

1. **`@PreDestroy`**.
2. **`DisposableBean.destroy()`**.
3. **`@Bean(destroyMethod = "lockDoors")`**.

> [!warning]
> Avec `@Bean`, si la classe a une méthode publique `close()` ou `shutdown()`, Spring l'appelle même si tu ne la déclares pas (*inferred destroy method*). Pour l'éviter : `@Bean(destroyMethod = "")`. Et les **prototypes** ne reçoivent rien.
@describe: DoorController, surligné, exécute ses trois callbacks de destruction à la fermeture du contexte.

## @step:recap — Récapitulatif
- **Recettes** : `BeanDefinition` + `BeanFactoryPostProcessor` (static).
- **Construction** : constructeur → injection → `Aware`.
- **Initialisation** : BPP before → `@PostConstruct` → `afterPropertiesSet` → `initMethod` → BPP after (les proxies apparaissent ici).
- **Destruction** : `@PreDestroy` → `destroy` → `destroyMethod` (pas pour les prototypes).

> [!key-idea]
> Ne fais pas dans le constructeur de travail qui dépend d'autres beans : `@PostConstruct` est là pour ça.
@describe: Vue finale de l'escalier : LifecycleConfig, CapacityPostProcessor, DoorController avec son Clock et LoggingBeanPostProcessor.
