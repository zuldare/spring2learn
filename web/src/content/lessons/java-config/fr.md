---
title: La configuration Java
summary: Deux services utilisent la grille tarifaire de la box et il ne doit y en avoir qu'une. Découvre comment une classe @Configuration le garantit avec un proxy CGLIB, ce qui change en mode lite, et comment @Import découpe la configuration.
minutes: 12
level: beginner
recap:
  intent: Une classe `@Configuration` est une fabrique de beans écrite en Java. Chaque méthode `@Bean` est une recette ; Spring l'appelle une fois et garde le résultat. Pour que les appels entre méthodes `@Bean` respectent le singleton, Spring remplace ta classe par une sous-classe CGLIB.
  pieces:
    - "`@Configuration` : marque la classe comme source de définitions ; `proxyBeanMethods = true` par défaut"
    - "`@Bean` : la méthode renvoie le bean ; le nom est celui de la méthode, sauf avec `@Bean(name = …)`"
    - "Paramètres d'une méthode `@Bean` : Spring les résout comme des dépendances"
    - "`@Import({A.class, B.class})` : compose plusieurs classes de configuration"
    - "`@Configuration(proxyBeanMethods = false)` : mode *lite*, sans sous-classe CGLIB"
    - "`AnnotationConfigApplicationContext(BoxConfig.class)` : démarre à partir d'une ou plusieurs classes de configuration"
  remember:
    - "Dans une classe `@Configuration` normale, appeler `priceList()` depuis une autre méthode `@Bean` renvoie le singleton du conteneur, pas un nouvel objet"
    - "C'est une sous-classe générée (`PricingConfig$$SpringCGLIB$$0`), qui intercepte les méthodes `@Bean`, qui rend cela possible"
    - "En mode lite (ou avec `@Bean` dans un `@Component`), un appel entre méthodes est un appel Java : il crée un autre objet"
    - "Demander la dépendance en **paramètre** de la méthode `@Bean` fonctionne pareil dans les deux modes"
    - "`@Bean(name = {\"boxClock\", \"clock\"})` : le premier est le nom, les autres sont des alias"
    - "`@Import` accepte aussi des classes `@Component`, des `ImportSelector` et des `ImportBeanDefinitionRegistrar`"
  traps:
    - "Une classe `@Configuration` ne peut pas être `final` (CGLIB doit en hériter) : elle échoue avec `BeanDefinitionParsingException`"
    - "Les méthodes `@Bean` ne peuvent pas non plus être `private` ou `final` si tu veux que le proxy les intercepte"
    - "Deux beans avec le même nom : Spring seul laisse gagner le dernier sans rien dire ; Spring Boot échoue au démarrage avec `BeanDefinitionOverrideException`"
    - "Une méthode `@Bean` `static` ne passe pas par le proxy (on l'utilise pour les `BeanFactoryPostProcessor`, voir la leçon sur le cycle de vie)"
  related:
    - ioc-container
    - component-scan
    - bean-lifecycle
quiz:
  - q: "Dans une classe annotée uniquement avec @Configuration, membershipService() et dropInService() appellent priceList(). Combien d'objets PriceList y a-t-il dans le conteneur ?"
    options:
      - Trois, un par appel plus le bean
      - Deux, un par service
      - Un ; le proxy CGLIB renvoie le singleton à chaque appel
      - Aucun ; les appels entre méthodes @Bean ne sont pas autorisés
    answer: 2
    explain: Spring génère une sous-classe CGLIB de la classe @Configuration. Quand une méthode @Bean en appelle une autre, la sous-classe intercepte l'appel et renvoie le bean déjà présent dans le conteneur.
  - q: Qu'est-ce qui change avec @Configuration(proxyBeanMethods = false) ?
    options:
      - Les beans passent en scope prototype
      - La classe n'est pas enveloppée par CGLIB ; un appel à une autre méthode @Bean crée un nouvel objet
      - Spring cesse d'enregistrer les méthodes @Bean
      - Seuls les noms des beans changent
    answer: 1
    explain: En mode lite, il n'y a pas de proxy. Les méthodes @Bean enregistrent toujours des beans, mais en appeler une depuis une autre est du Java pur. C'est pour ça qu'en mode lite on demande les dépendances en paramètres. Spring Boot utilise ce mode dans ses auto-configurations parce qu'il démarre plus vite.
  - q: Que se passe-t-il quand un contexte démarre avec une classe `final` annotée @Configuration ?
    options:
      - Il passe automatiquement en mode lite
      - Il échoue avec BeanDefinitionParsingException, car CGLIB ne peut pas créer la sous-classe
      - Il démarre, mais ses beans sont des prototypes
      - Il démarre sans problème ; final n'affecte pas Spring
    answer: 1
    explain: Spring valide les classes @Configuration avec proxyBeanMethods = true et rejette celles qui sont final avec le message "@Configuration class … may not be final". Avec proxyBeanMethods = false, ce serait autorisé.
  - q: "Quel est le nom du bean de cette méthode ? `@Bean(name = {\"boxClock\", \"clock\"}) public Clock systemClock()`"
    options:
      - boxClock, avec l'alias clock ; systemClock n'existe pas comme nom
      - systemClock, avec les alias boxClock et clock
      - clock, parce que le dernier gagne
      - Clock, d'après le type
    answer: 0
    explain: La première valeur de name est le nom du bean et les autres sont des alias. Dès que tu donnes un nom explicite, le nom de la méthode n'est plus utilisé.
  - q: Deux classes de configuration définissent un bean appelé greeting. Que se passe-t-il dans une application Spring Boot avec la configuration par défaut ?
    options:
      - Le premier enregistré gagne
      - Le dernier gagne, sans rien dire
      - Le démarrage échoue avec BeanDefinitionOverrideException
      - Spring renomme le second en greeting#1
    answer: 2
    explain: Spring Framework autorise l'écrasement des définitions (le dernier gagne), mais Spring Boot le désactive par défaut (spring.main.allow-bean-definition-overriding=false) pour qu'un nom répété ne passe pas inaperçu.
  - q: Que fait @Import(PricingConfig.class) sur BoxConfig ?
    options:
      - Copie le code de PricingConfig dans BoxConfig à la compilation
      - Fait hériter PricingConfig de BoxConfig
      - Ne fonctionne que si PricingConfig est dans le même package
      - Enregistre aussi les définitions de PricingConfig quand BoxConfig est chargée
    answer: 3
    explain: Avec @Import, tu composes la configuration. Tu démarres avec une seule classe d'entrée et Spring traite aussi les classes importées, sans dépendre du scan des packages.
---
## @step:bean-method — Une recette par bean
La grille tarifaire de la box (`PriceList`) est coûteuse à construire : en vrai, elle viendrait d'un fichier ou de la base de données. Dans la leçon précédente, tu as vu qu'une classe `@Configuration` décrit les beans. Regarde maintenant chaque pièce tranquillement :

- `@Configuration` marque la classe comme source de définitions de beans.
- Chaque méthode `@Bean` est une **recette** : Spring l'appelle et ce qu'elle renvoie devient un bean.
- Le **nom** du bean est le nom de la méthode (`priceList`) et son **type**, le type de retour.

> [!key-idea]
> La configuration Java, c'est du code ordinaire : tu peux utiliser des `if`, lire des propriétés ou appeler des constructeurs avec ce que tu veux. En échange, le compilateur te prévient des erreurs de type.
@describe: PricingConfig et PriceList apparaissent dans le contexte, surlignés. Un paquet new PriceList() voyage de la configuration vers le bean.

## @step:inter-bean — Une PriceList ou deux ?
Les deux services ont besoin de la grille. Le plus direct, c'est que leurs méthodes `@Bean` **appellent** `priceList()`.

Mais attention : en Java, appeler deux fois une méthode qui fait `new PriceList()` crée **deux objets**. Si c'était le cas, l'abonnement et le drop-in auraient des grilles différentes, et une mise à jour des prix n'atteindrait que l'une des deux.

> [!problem]
> Si chaque appel à `priceList()` créait une nouvelle grille, le « singleton » n'en serait pas un.
@describe: MembershipService et DropInService apparaissent. PricingConfig, surligné, envoie priceList() à chacun des deux services.

## @step:cglib — Le proxy CGLIB de @Configuration
Spring résout ça ainsi : au démarrage, il n'utilise **pas** ta classe `PricingConfig` telle quelle. Il génère une sous-classe CGLIB (`PricingConfig$$SpringCGLIB$$0`) qui redéfinit chaque méthode `@Bean` :

1. Si le bean existe déjà dans le conteneur, elle le renvoie.
2. Sinon, elle appelle ta méthode d'origine, stocke le résultat et le renvoie.

Ainsi, `priceList()` **renvoie toujours le même objet** et les deux services partagent la grille. Le test le prouve avec `isSameAs` et en regardant le nom de la classe.

> [!spring]
> C'est le même mécanisme de proxy que tu verras avec l'AOP et `@Transactional` : Spring se place devant tes méthodes sans que tu changes une ligne.
@describe: À la place de PricingConfig se trouve son proxy CGLIB, surligné avec PriceList. Les mêmes paquets voyagent de PriceList vers chaque service : les deux reçoivent le même objet.

## @step:lite — Le mode lite : pas de proxy
Avec `@Configuration(proxyBeanMethods = false)`, tu dis à Spring de **ne pas** générer la sous-classe. C'est le **mode lite** :

- Il démarre un peu plus vite et consomme moins de mémoire (Spring Boot l'utilise dans toutes ses auto-configurations).
- Mais un appel entre méthodes `@Bean` redevient du Java pur : `membershipService()` reçoit une **copie toute neuve** de `PriceList`, qui n'est même pas un bean.

La façon sûre, dans tous les modes, c'est de demander la dépendance en **paramètre** de la méthode : `dropInService(PriceList priceList)`. Spring résout le paramètre avec le bean du conteneur.

> [!exam]
> Les méthodes `@Bean` dans une classe `@Component` (ou sans aucune annotation de classe) s'exécutent aussi en mode lite. Si l'examen montre des appels entre méthodes `@Bean` dans un `@Component`, la réponse est « des objets différents sont créés ».
@describe: C'est maintenant LitePricingConfig, surligné. En plus du bean PriceList, une copie apparaît, surlignée elle aussi, qui va vers MembershipService ; DropInService reçoit le vrai bean.

## @step:import — Découper la configuration avec @Import
Une seule classe de configuration pour toute la box grossirait sans contrôle. L'usage est de la découper par thème et de la composer :

- `PricingConfig` avec les prix et les services de facturation.
- `ClockConfig` avec l'horloge de la box.
- `BoxConfig`, le point d'entrée, avec `@Import({PricingConfig.class, ClockConfig.class})`.

Tu démarres le conteneur avec `BoxConfig` et Spring traite aussi les classes importées. Ça ne dépend pas du scan des packages : la composition est explicite.

> [!spring]
> L'exemple démarre Spring Boot en ne scannant que le package `web` et fait entrer la configuration avec `@Import(BoxConfig.class)`. Cela laisse `LitePricingConfig` dehors, pour qu'il n'entre pas en conflit avec `PricingConfig`.
@describe: Vue complète. BoxConfig, surligné en haut, envoie @Import à PricingConfig et ClockConfig. En dessous, les beans PriceList, MembershipService, DropInService et boxClock.

## @step:naming — Noms et alias
Par défaut, le nom du bean est le nom de la méthode. Tu le changes avec `@Bean(name = …)` :

- `@Bean("boxClock")` lui donne un autre nom.
- `@Bean(name = {"boxClock", "clock"})` : le premier est le **nom** et les autres sont des **alias**. Tous mènent au même objet.
- Dès que tu donnes un nom explicite, le nom de la méthode (`systemClock`) **n'existe plus** comme nom.

> [!warning]
> Les noms comptent quand il y a plusieurs beans du même type : chercher ou injecter par nom est une façon de lever l'ambiguïté.
@describe: ClockConfig et le bean boxClock sont surlignés. Un paquet avec les noms boxClock et clock voyage de la configuration vers le bean.

## @step:overriding — Piège : deux beans avec le même nom
`FirstConfig` et `SecondConfig` définissent toutes deux un bean appelé `greeting`. Que se passe-t-il ?

- Avec **Spring Framework** seul, la seconde définition **remplace** la première sans prévenir : `greeting` vaut `"second"`.
- Avec **Spring Boot**, le démarrage **échoue** avec `BeanDefinitionOverrideException`, car `spring.main.allow-bean-definition-overriding` vaut `false` par défaut.

> [!exam]
> Question piège classique : le comportement dépend de la présence de Spring Boot. Dans Boot, tu peux réactiver l'écrasement avec cette propriété, mais renommer est presque toujours mieux.
@describe: FirstConfig et SecondConfig, cette dernière en rouge, envoient "first" et "second" au même bean greeting, surligné.

## @step:final-trap — Piège : final et private
Comme Spring doit **hériter** de ta classe `@Configuration` pour créer le proxy :

- La classe **ne peut pas être `final`** : le contexte ne démarre pas et le message indique que la classe *may not be final*.
- Les méthodes `@Bean` ne devraient pas être `private` ou `final` : le proxy ne peut pas les redéfinir.

> [!exam]
> Si la classe est `final` mais a `proxyBeanMethods = false`, elle démarre, car il n'y a plus de sous-classe. Ce que l'examen veut entendre, c'est la cause : CGLIB fonctionne par héritage.
@describe: À la place de PricingConfig se trouve une classe final FinalConfig, en rouge avec un avertissement, à côté du bean PriceList qui n'est jamais créé.

## @step:recap — Récapitulatif
- **`@Configuration` + `@Bean`** : des recettes en Java ; nom du bean = nom de la méthode.
- **Proxy CGLIB** (par défaut) : les appels entre méthodes `@Bean` renvoient le singleton.
- **Mode lite** (`proxyBeanMethods = false` ou `@Bean` dans un `@Component`) : pas de proxy ; demande les dépendances en paramètres.
- **`@Import`** compose la configuration à partir d'un point d'entrée.
- **Pièges** : classe `final`, noms répétés (Boot échoue, Spring écrase).

> [!key-idea]
> Quand une annotation Spring « fait de la magie » avec tes méthodes, pense à un proxy. Ici, c'est CGLIB sur ta classe de configuration.
@describe: Vue finale : BoxConfig importe PricingConfig et ClockConfig, qui créent PriceList, MembershipService, DropInService et boxClock dans le contexte.
