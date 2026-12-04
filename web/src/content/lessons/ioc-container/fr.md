---
title: Le conteneur IoC
summary: Le service de réservation de la box construisait ses propres pièces avec new. Passe-lui ses dépendances par le constructeur, laisse l'ApplicationContext les créer et les câbler, et découvre ce que l'examen demande sur tout ça.
minutes: 12
level: beginner
recap:
  intent: Tes classes ne créent pas leurs dépendances, elles les reçoivent. Le conteneur Spring (l'ApplicationContext) lit la configuration, crée les beans et les injecte les uns dans les autres. C'est l'inversion de contrôle (IoC), et sa forme concrète, l'injection de dépendances (DI).
  pieces:
    - "`ApplicationContext` : le conteneur ; étend `BeanFactory` et ajoute événements, i18n, ressources et création *eager* des singletons"
    - "`AnnotationConfigApplicationContext` : l'implémentation qui démarre à partir de classes `@Configuration`"
    - "`@Configuration` + `@Bean` : une recette par bean ; le nom du bean est le nom de la méthode"
    - "`getBean(Class)`, `getBean(String)`, `getBean(String, Class)` : chercher des beans à la main (presque jamais dans ton propre code)"
    - "Bean : tout objet dont le conteneur gère le cycle de vie"
  remember:
    - L'IoC est le principe (quelqu'un d'autre contrôle la création) ; la DI est la technique (les dépendances arrivent par constructeur, setter ou champ)
    - Le scope par défaut est singleton, une instance par conteneur, créée au démarrage
    - L'injection par constructeur est la recommandée ; elle permet des champs `final` et des tests sans Spring
    - Si une classe a un seul constructeur, Spring l'utilise sans `@Autowired`
    - On ferme le conteneur avec `close()` (ou try-with-resources), qui appelle les callbacks de destruction
    - Dans Spring Boot, tu ne crées pas le contexte, c'est `SpringApplication.run()` qui le fait
  traps:
    - "`getBean(Notifier.class)` avec deux beans de ce type lève `NoUniqueBeanDefinitionException` ; il ne renvoie pas le premier"
    - "Un nom qui n'existe pas lève `NoSuchBeanDefinitionException` ; il ne renvoie jamais `null`"
    - "Un cycle entre constructeurs (A a besoin de B et B de A) échoue au démarrage avec `BeanCurrentlyInCreationException`"
    - "`BeanFactory` crée les singletons de façon paresseuse (lazy) ; `ApplicationContext`, au démarrage"
  related:
    - java-config
    - component-scan
    - bean-scopes
quiz:
  - q: Qu'est-ce qui décrit le mieux l'inversion de contrôle (IoC) ?
    options:
      - Les classes appellent Spring pour demander chaque dépendance quand elles en ont besoin
      - Le contrôle de la création et du câblage des objets passe de ton code à un conteneur externe
      - Spring inverse l'ordre d'exécution des méthodes d'un bean
      - Une technique pour éviter l'héritage en utilisant des interfaces
    answer: 1
    explain: Avec l'IoC, ton code ne décide plus quels objets il crée ni comment ils sont connectés ; c'est le conteneur qui le fait. L'injection de dépendances est la façon concrète de le faire. Demander des choses à Spring à la main (getBean) est exactement l'inverse, le pattern *service locator*.
  - q: Un contexte contient deux beans de type Notifier, emailNotifier et smsNotifier. Que fait context.getBean(Notifier.class) ?
    options:
      - Il renvoie le premier enregistré
      - Il renvoie null
      - Il lève NoUniqueBeanDefinitionException
      - Il renvoie une liste avec les deux
    answer: 2
    explain: Une recherche par type exige un seul candidat (ou un marqué @Primary). Avec deux, Spring ne devine pas et lève NoUniqueBeanDefinitionException. Pour les obtenir tous, il y a getBeansOfType(Notifier.class).
  - q: "Quel est le nom du bean défini par cette méthode ? `@Bean public Notifier notifier() { … }` dans BoxConfig"
    options:
      - notifier
      - Notifier
      - boxConfig.notifier
      - emailNotifier, d'après la classe qu'elle renvoie
    answer: 0
    explain: Par défaut, le nom d'un bean @Bean est le nom de la méthode. Tu peux le changer avec @Bean("otherName") ou @Bean(name = {"a", "b"}), ce qui donne aussi des alias.
  - q: Laquelle est une vraie différence entre BeanFactory et ApplicationContext ?
    options:
      - BeanFactory ne fonctionne qu'avec du XML et ApplicationContext qu'avec des annotations
      - ApplicationContext crée les singletons au démarrage et ajoute événements, messages i18n et accès aux ressources ; BeanFactory est le noyau minimal et crée les beans à la demande
      - BeanFactory est plus récent et remplace ApplicationContext
      - Il n'y a aucune différence ; ce sont deux noms pour la même interface
    answer: 1
    explain: ApplicationContext étend BeanFactory. Ce qu'il ajoute (création eager des singletons, publication d'événements, MessageSource, ResourceLoader, enregistrement automatique des BeanPostProcessor) explique pourquoi, en pratique, on utilise toujours un ApplicationContext.
  - q: Pourquoi l'injection par constructeur est-elle recommandée plutôt que l'injection par champ (@Autowired sur l'attribut) ?
    options:
      - Parce que l'injection par champ ne fonctionne pas avec les beans singleton
      - Parce que c'est la seule que Spring Boot supporte
      - Parce que les dépendances deviennent explicites, peuvent être final, et tu peux instancier la classe dans un test sans Spring
      - Parce qu'elle est plus rapide à l'exécution
    answer: 2
    explain: Avec un constructeur, la classe ne peut pas être créée sans ses dépendances, les champs sont immuables et un test unitaire fait simplement new BookingService(fake1, fake2). L'injection par champ cache les dépendances et oblige à passer par la réflexion ou Spring dans les tests.
  - q: Coach a un constructeur qui prend un Schedule et Schedule un qui prend un Coach, tous deux @Component. Que se passe-t-il au démarrage ?
    options:
      - Spring en crée d'abord un vide et injecte l'autre plus tard
      - Le contexte ne démarre pas ; la cause racine est BeanCurrentlyInCreationException
      - Il démarre, mais le second bean reçoit null
      - Spring crée deux instances de chacun pour casser le cycle
    answer: 1
    explain: Avec l'injection par constructeur, impossible de créer l'un des deux en premier. Spring le détecte et échoue. Revoir la conception pour supprimer le cycle est la bonne solution ; @Lazy sur l'un des paramètres ou l'injection par setter sont des rustines.
---
## @step:problem — Un service qui fait tout lui-même
Dans la box, `BookingController` reçoit la réservation d'un athlète et appelle `NewingBookingService`. Pour faire son travail, le service a besoin de deux collaborateurs : un repository qui suit les places et un notifier qui envoie l'e-mail de confirmation.

Le service les crée lui-même, avec `new`, dans ses propres champs.

> [!problem]
> Le service décide non seulement **ce qu'il** fait (réserver) mais aussi **avec quoi** : un `InMemorySpotRepository` de 12 places et un `EmailNotifier`. Cette seconde décision n'est pas son rôle.
@describe: L'athlète envoie POST booking à BookingController, qui appelle book() sur NewingBookingService, surligné en rouge. Le service est relié directement à InMemorySpotRepository et EmailNotifier.

## @step:smell — Attaché à ses pièces
Ce `new` a des conséquences :

- **Tu ne peux pas le tester** sans une vraie base de données (ou ce qu'il y a derrière le repository). Aucun moyen de glisser une doublure de test.
- **Tu ne peux pas passer** le notifier en SMS sans modifier et recompiler le service.
- **Chaque service** qui a besoin d'un repository crée le sien, donc il y a plusieurs copies avec des états différents.

> [!warning]
> Le couplage n'est pas dans l'`import`, il est dans le `new`. Celui qui fait `new` sur une classe concrète y est attaché pour de bon.
@describe: Le diagramme ne change pas. InMemorySpotRepository et EmailNotifier sont surlignés : le service les crée avec new et on ne peut pas les remplacer.

## @step:injection — Recevoir ses pièces : l'injection de dépendances
Inverse la logique. `BookingService` déclare ce dont il a besoin dans son **constructeur**, et il le déclare avec des interfaces : `SpotRepository` et `Notifier`. Il ne sait plus quelle implémentation il reçoit, et ça lui est égal.

C'est l'**injection de dépendances (DI)** : les dépendances arrivent de l'extérieur. Elle existe en trois variantes :

- **Constructeur** (la recommandée) : dépendances obligatoires, champs `final`, un objet complet dès le premier instant.
- **Setter** : pour les dépendances optionnelles ou qui changent.
- **Champ** (`@Autowired` sur l'attribut) : pratique, mais cache les dépendances et complique les tests.

> [!key-idea]
> L'**inversion de contrôle (IoC)** est le principe : ta classe cesse de contrôler la création de ses collaborateurs. La DI est la technique qui le rend possible.
@describe: BookingService apparaît, surligné avec les interfaces SpotRepository et Notifier qui lui sont injectées. InMemorySpotRepository implémente SpotRepository et EmailNotifier implémente Notifier.

## @step:container — Quelqu'un doit faire new : l'ApplicationContext
Si le service ne fait plus `new`, quelqu'un doit le faire. Ce quelqu'un, c'est le **conteneur IoC** de Spring, l'`ApplicationContext`.

Tu lui donnes une **configuration** (ici, la classe `BoxConfig` avec une méthode `@Bean` par objet) et il :

1. Lit les définitions de beans.
2. Crée chaque bean dans l'ordre qu'exigent ses dépendances.
3. Les injecte les uns dans les autres : il voit que `bookingService(...)` demande un `SpotRepository` et un `Notifier` et lui passe les deux beans qu'il a déjà.

Un **bean**, c'est juste ça : un objet dont le conteneur gère le cycle de vie.

> [!spring]
> Dans un test ou une appli sans Boot, tu crées le contexte toi-même : `new AnnotationConfigApplicationContext(BoxConfig.class)`. Dans Spring Boot, c'est `SpringApplication.run()` qui le crée, mais c'est le même conteneur.
@describe: La plateforme ApplicationContext apparaît avec BoxConfig, tous deux surlignés. Un paquet @Bean voyage de BoxConfig vers BookingService : la configuration dit au conteneur comment le créer.

## @step:request — Une réservation, tout câblé
Suis maintenant la requête. L'athlète envoie `POST /api/bookings?athlete=Ana&wod=Fran`, le contrôleur appelle `book()` et le service utilise ses deux dépendances injectées : `takeSpot()` sur le repository et `send()` sur le notifier.

Le test demande des beans au contexte de deux façons :

- **Par type** : `getBean(BookingService.class)`.
- **Par nom et type** : `getBean("notifier", Notifier.class)`. Le nom d'un bean `@Bean` est le nom de sa méthode.

Et il vérifie un point important : demander le bean deux fois renvoie **la même instance**. Le scope par défaut est **singleton** : un objet par conteneur, créé au démarrage.

> [!warning]
> `getBean()` est acceptable dans les tests et le code de bootstrap. Dans ta logique métier, non : demander des choses au conteneur à la main, c'est le pattern *service locator*, l'inverse de l'injection.
@describe: Des paquets parcourent la chaîne : POST booking de l'athlète vers le contrôleur, book() vers le service surligné, et du service takeSpot() vers SpotRepository et send() vers Notifier.

## @step:plain-test — La récompense : des tests sans Spring
Comme `BookingService` reçoit ses dépendances, un test unitaire n'a besoin d'aucun conteneur. Tu passes deux **doublures** écrites en lambdas (les deux interfaces ont une seule méthode) :

- un faux repository qui dit qu'il reste 0 place ;
- un notifier qui enregistre qui il a prévenu.

Le test est du Java pur : `new BookingService(fake, recorder)`, et il s'exécute en quelques millisecondes.

> [!key-idea]
> Si tester une classe exige de démarrer Spring, cette classe crée ou cache probablement ses dépendances. La DI par constructeur rend une classe facile à tester par conception.
@describe: Sans le contexte Spring : BookingService avec ses deux interfaces et, à la place des vraies implémentations, deux doublures de test surlignées, wod -> 0 et recorder.

## @step:lookup — Quand la recherche échoue
Retour au conteneur. Si tu ajoutes un second notifier, `smsNotifier`, il y a maintenant **deux beans de type `Notifier`**. Que renvoie `getBean(Notifier.class)` ?

Rien : il lève `NoUniqueBeanDefinitionException`. Spring ne choisit pas à ta place. Et si tu demandes un nom qui n'existe pas, `getBean("coach")`, il lève `NoSuchBeanDefinitionException`. **Il ne renvoie jamais `null`.**

Sur la différence entre les deux interfaces de conteneur :

- `BeanFactory` est le noyau : il crée les beans à la demande (lazy).
- `ApplicationContext` l'étend et crée les singletons **au démarrage** (les erreurs apparaissent donc tôt), publie des événements, résout les messages i18n et charge des ressources.

> [!exam]
> Question classique : « que se passe-t-il avec deux beans du même type ? ». En recherche ou injection par type, `NoUniqueBeanDefinitionException`, sauf si l'un est `@Primary` ou si tu lèves l'ambiguïté avec `@Qualifier` ou par nom. Tu le verras dans la leçon sur le component scanning.
@describe: Le contexte montre un troisième bloc, smsNotifier, qui implémente aussi Notifier. Notifier, EmailNotifier et smsNotifier sont surlignés : deux candidats pour le même type.

## @step:cycle — Piège : les dépendances circulaires
`Coach` a besoin d'un `Schedule` dans son constructeur et `Schedule` d'un `Coach` dans le sien. Pour créer le premier, il te faut le second, et pour le second, le premier.

Spring le détecte au démarrage et le contexte **ne démarre jamais** : la cause racine est `BeanCurrentlyInCreationException`.

> [!exam]
> Avec l'injection par constructeur, un cycle est une erreur de démarrage. Avec l'injection par setter ou par champ, Spring peut le casser (créer l'un, puis l'autre, puis injecter), d'où le fait que ça « marche » parfois. Spring Boot interdit les cycles par défaut depuis la 2.6 (`spring.main.allow-circular-references=false`). La bonne réponse est presque toujours de revoir la conception.
@describe: Il ne reste que Coach et Schedule dans le contexte, tous deux en rouge, avec des flèches de l'un à l'autre dans les deux sens : un cycle qui empêche de créer l'un ou l'autre.

## @step:recap — Récapitulatif
Tu es parti d'un service qui faisait `new` sur tout et tu arrives à un conteneur qui l'assemble :

- **IoC** : le conteneur contrôle la création ; **DI** : les dépendances arrivent par le constructeur (le mieux), un setter ou un champ.
- **ApplicationContext** lit la configuration, crée les beans au démarrage et les câble.
- **Singleton par défaut** : une instance par conteneur.
- **La recherche par type** exige un candidat unique ; chercher quelque chose qui n'existe pas lève une exception, ne renvoie jamais `null`.
- **Les cycles entre constructeurs** cassent le démarrage.

> [!key-idea]
> Chaque fois que tu écris une classe Spring dont le constructeur prend des interfaces, tu laisses le conteneur faire le sale boulot à ta place.
@describe: Vue finale : l'athlète, le contrôleur et BookingService dans l'ApplicationContext, avec BoxConfig, les interfaces SpotRepository et Notifier et leurs implémentations.
