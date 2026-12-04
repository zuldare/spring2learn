---
title: Propriétés, profils et SpEL
summary: Le nom et la capacité de la box étaient écrits dans le code. Déplace-les dans un fichier de propriétés, lis-les avec @Value et l'Environment, calcule des valeurs avec SpEL et change d'implémentation selon l'environnement avec @Profile.
minutes: 14
level: intermediate
recap:
  intent: La configuration qui change d'un environnement à l'autre vit en dehors du code. L'`Environment` de Spring combine plusieurs sources de propriétés (fichiers, variables d'environnement, propriétés système) et sait quels profils sont actifs ; `@Value` injecte leurs valeurs et `@Profile` décide quels beans existent.
  pieces:
    - "`@PropertySource(\"classpath:box.properties\")` : ajoute un fichier à l'`Environment`"
    - "`Environment` : `getProperty(key)`, `getProperty(key, default)`, `getProperty(key, Type)`, `getRequiredProperty(key)`, `getActiveProfiles()`"
    - "`@Value(\"${key:default}\")` : property placeholder ; `@Value(\"#{expression}\")` : SpEL"
    - "`PropertySourcesPlaceholderConfigurer` : résout `${…}` de façon stricte ; se déclare avec un `@Bean` **static**"
    - "`@Profile(\"prod\")`, `@Profile({\"dev\", \"default\"})`, `@Profile(\"!prod\")`, `@Profile(\"dev & cloud\")`"
    - "Activer des profils : `spring.profiles.active`, `env.setActiveProfiles()`, `@ActiveProfiles` dans les tests"
  remember:
    - "`${…}` lit une propriété ; `#{…}` évalue une expression SpEL ; on peut les imbriquer : `#{${box.capacity} * 2}`"
    - "En SpEL, on référence un bean par son nom : `#{coachRoster.size()}` ; une classe avec `T(java.lang.Math)`"
    - "Variables SpEL pratiques : `systemProperties`, `systemEnvironment` ; opérateur Elvis `?:` et navigation sûre `?.`"
    - "Avec Spring seul, les propriétés système (`-D`) l'emportent sur les variables d'environnement, qui l'emportent sur `@PropertySource`"
    - "Quand aucun profil n'est actif, le profil `default` est activé"
    - "Les profils s'activent **avant** le refresh du contexte ; les changer après n'a aucun effet"
  traps:
    - "Sans `PropertySourcesPlaceholderConfigurer`, un `${key}` manquant reste du texte littéral ; avec lui (et dans Spring Boot), le démarrage échoue"
    - "Le `@Bean` `PropertySourcesPlaceholderConfigurer` doit être `static` ; sinon il est créé trop tard et les `@Value` de cette classe ne sont pas résolus"
    - "Avec Spring seul, `@Value(\"${list}\") List<String>` ne découpe pas sur les virgules (tu obtiens un seul élément) ; utilise `String[]`, le `.split(',')` de SpEL ou Spring Boot"
    - "`getProperty` renvoie `null` pour une clé absente ; `getRequiredProperty` lève `IllegalStateException`"
    - "Un bean sans `@Profile` existe toujours, quel que soit le profil actif"
  related:
    - component-scan
    - bean-lifecycle
    - boot-properties
quiz:
  - q: Quelle est la différence entre @Value("${box.capacity}") et @Value("#{box.capacity}") ?
    options:
      - Aucune, ce sont des synonymes
      - "${…} lit la propriété box.capacity dans l'Environment ; #{…} évalue du SpEL, où box.capacity serait la propriété capacity d'un bean nommé box"
      - "${…} est du SpEL et #{…} lit des propriétés"
      - "#{…} ne fonctionne que dans les fichiers XML"
    answer: 1
    explain: "Les placeholders ${…} sont résolus à partir des sources de propriétés. #{…} est le Spring Expression Language, qui peut lire des beans, appeler des méthodes, faire de l'arithmétique, utiliser T(Class) et, si tu veux, contenir un ${…}."
  - q: "Tu as @Value(\"${box.capacity:10}\"). Qu'est-ce qui est injecté si box.capacity=12 figure dans le fichier ?"
    options:
      - "10"
      - "12"
      - "\"12:10\""
      - Ça échoue, car il y a deux valeurs
    answer: 1
    explain: Ce qui suit les deux-points est la valeur par défaut, utilisée seulement si la propriété n'existe dans aucune source.
  - q: Un contexte Spring (sans Boot) ne déclare pas de PropertySourcesPlaceholderConfigurer et un bean a @Value("${box.owner}"), qui n'existe pas. Que se passe-t-il ?
    options:
      - Le démarrage échoue avec "Could not resolve placeholder"
      - null est injecté
      - Le texte littéral "${box.owner}" est injecté
      - Une chaîne vide est injectée
    answer: 2
    explain: Sans le configurer, Spring utilise un résolveur par défaut tolérant qui laisse le placeholder non résolu. Avec PropertySourcesPlaceholderConfigurer (que Spring Boot enregistre tout seul), il est strict et le démarrage échoue. C'est pourquoi il est toujours recommandé de le déclarer.
  - q: Pourquoi la méthode @Bean qui renvoie un PropertySourcesPlaceholderConfigurer doit-elle être static ?
    options:
      - Parce que les beans static sont plus rapides
      - Parce que c'est un BeanFactoryPostProcessor qui doit être créé avant les autres beans, sans instancier sa classe de configuration
      - Parce qu'il ne peut y en avoir qu'un par JVM
      - Elle n'a pas à l'être ; c'est juste une convention
    answer: 1
    explain: Les BeanFactoryPostProcessor agissent sur les définitions avant la création des beans ordinaires. Si la méthode n'est pas static, Spring doit d'abord créer la classe @Configuration pour l'appeler, et les @Value de cette classe restent non traités (Spring affiche un avertissement).
  - q: Aucun profil n'est actif. Quel bean est créé, @Profile({"dev", "default"}) ConsoleMailer ou @Profile("prod") SmtpMailer ?
    options:
      - Les deux
      - Aucun
      - ConsoleMailer, car sans profil actif le profil default est activé
      - SmtpMailer, car prod est le profil par défaut
    answer: 2
    explain: Si tu n'actives aucun profil, Spring active le profil nommé default (configurable avec spring.profiles.default). C'est pour ça que @Profile("default") fonctionne pour l'implémentation standard.
  - q: Quelle expression de profil active un bean dans tous les environnements sauf la production ?
    options:
      - "@Profile(\"!prod\")"
      - "@Profile(\"not-prod\")"
      - "@Profile(\"-prod\")"
      - "@Profile(\"prod=false\")"
    answer: 0
    explain: Les expressions de profil acceptent ! (non), & (et) et | (ou), avec des parenthèses pour les combiner, par exemple @Profile("dev & (cloud | local)").
---
## @step:problem — Des valeurs gravées dans le code
`HardcodedSettings` renvoie le nom, la capacité et les formules de la box **écrits dans le code**.

Si demain tu ouvres une deuxième box d'une capacité de 20, ou si tu veux une petite capacité dans les tests, tu dois **modifier le code et recompiler**. Pareil pour ce qui dépend de l'environnement : en développement, les e-mails devraient aller dans la console, pas passer par SMTP.

> [!problem]
> Le code devrait être le même dans tous les environnements. Ce qui change (les valeurs et certaines pièces) doit vivre à l'extérieur.
@describe: Seul HardcodedSettings est dans le contexte, surligné en rouge : les valeurs sont écrites dans le code.

## @step:property-source — Un fichier et l'Environment
Les valeurs passent dans `box.properties`, et `@PropertySource("classpath:box.properties")` l'ajoute à l'**`Environment`**.

L'`Environment` est le composant Spring qui sait deux choses :

- **Les propriétés** : une liste ordonnée de *property sources*. Quand on cherche une clé, la première source qui l'a gagne.
- **Les profils** : lesquels sont actifs et quel est le profil par défaut.

Tu peux l'injecter comme n'importe quel bean et lui demander `getProperty("box.name")`, avec une valeur par défaut ou en demandant un type : `getProperty("box.capacity", Integer.class)`.
@describe: Hors du contexte apparaît le fichier box.properties, qui envoie @PropertySource à l'Environment ; les deux sont surlignés. BoxSettings est à côté.

## @step:value — @Value et les placeholders ${…}
En général, tu n'interroges pas l'`Environment` à la main ; tu injectes directement la valeur avec **`@Value`** :

- `@Value("${box.name}")` : un **property placeholder**. Spring le remplace par la valeur.
- `@Value("${box.capacity:10}")` : ce qui suit les deux-points est la **valeur par défaut** si la clé n'existe pas.
- Spring **convertit** le texte dans le type du paramètre : `"12"` devient un `int`.

`@Value` fonctionne sur les paramètres de constructeur (comme ici), les champs et les setters.

> [!key-idea]
> `${…}` = « cherche-moi cette propriété ». Il ne calcule rien : il se contente de substituer.
@describe: L'Environment, relié au fichier, injecte ${box.name} dans BoxSettings, surligné.

## @step:spel — SpEL : des expressions avec #{…}
Quand tu dois **calculer**, tu utilises le *Spring Expression Language* avec `#{…}` :

- `#{${box.capacity} * 2}` : un placeholder dans une expression. `${…}` est résolu d'abord, puis SpEL fait le calcul : 24.
- `#{coachRoster.size() * 6}` : appelle une méthode sur **un autre bean**, par son nom.
- `#{systemProperties['box.tz'] ?: 'Europe/Madrid'}` : lit une propriété système avec l'**opérateur Elvis** en plan B.
- `#{'${box.plans}'.split(',')}` : découpe la liste séparée par des virgules.

D'autres éléments de SpEL qui tombent à l'examen : `T(java.lang.Math).max(a, b)` pour les classes et méthodes statiques, `systemEnvironment['HOME']`, la navigation sûre `bean?.field` et les opérateurs logiques et de comparaison.
@describe: coachRoster, surligné avec BoxSettings, lui injecte le résultat de #{coachRoster.size()}.

## @step:precedence — Qui gagne ? L'ordre des sources
La même clé peut se trouver à plusieurs endroits. Dans une application Spring standard (`StandardEnvironment`), l'ordre de recherche est :

1. Les **propriétés système de la JVM** (`-Dbox.name=…`).
2. Les **variables d'environnement** du système d'exploitation.
3. Les fichiers ajoutés avec **`@PropertySource`**, dans l'ordre de déclaration.

Le test démarre avec `-Dbox.name=CrossFit Sur`, qui l'emporte sur le fichier. Il montre aussi que `getRequiredProperty` lève `IllegalStateException` quand la clé manque, alors que `getProperty` renverrait `null`.

> [!exam]
> Dans Spring Boot, la liste des sources est bien plus longue (arguments de ligne de commande, `application.properties`, profils…). Tu la verras dans la leçon sur les propriétés de Boot.
@describe: La propriété système -Dbox.name apparaît et envoie CrossFit Sur à l'Environment, tous deux surlignés : elle l'emporte sur le fichier.

## @step:placeholder-trap — Piège : le ${…} qui n'existe pas
Et si un `@Value("${box.owner}")` demande une clé que personne ne définit ? Ça dépend :

- **Sans** `PropertySourcesPlaceholderConfigurer`, Spring utilise un résolveur tolérant et le bean reçoit le texte littéral `"${box.owner}"`. L'erreur passe inaperçue.
- **Avec** lui, la résolution est **stricte** et le démarrage échoue : "Could not resolve placeholder 'box.owner'".

C'est pourquoi `PropsConfig` le déclare avec une méthode `@Bean` **static**. C'est un `BeanFactoryPostProcessor` : il doit exister avant les autres beans et, comme il est `static`, Spring n'a pas besoin de créer d'abord la classe de configuration.

> [!exam]
> Spring Boot enregistre ce configurer automatiquement, donc dans Boot un placeholder non résolu casse **toujours** le démarrage (sauf s'il a une valeur par défaut).
@describe: PlaceholderConfigurer, surligné en orange, envoie resolve ${…} à BoxSettings : avec lui, un placeholder sans valeur fait échouer le démarrage.

## @step:profiles — @Profile : des beans par environnement
Les valeurs ne sont pas les seules à changer d'un environnement à l'autre ; parfois, c'est **la pièce** qui change. En développement, les e-mails vont dans la console et en production, par SMTP.

- `@Profile({"dev", "default"}) ConsoleMailer` : existe si `dev` est actif… ou si **aucun profil n'est actif** (le profil `default` est alors activé).
- `@Profile("prod") SmtpMailer` : en production uniquement.
- `@Profile("!prod") AuditMailListener` : partout **sauf** en production. Il existe aussi `&` et `|`.

Un bean **sans** `@Profile` est toujours créé. `@Profile` fonctionne sur les classes `@Component`, sur les classes `@Configuration` (et s'applique alors à tous leurs `@Bean`) et sur les méthodes `@Bean`.
@describe: WelcomeService et les deux mailers apparaissent, ConsoleMailer et SmtpMailer, surlignés. Sans profil actif, le paquet default vient de ConsoleMailer.

## @step:activate — Activer un profil
Les façons d'activer des profils :

- La propriété `spring.profiles.active=prod` (en `-D`, avec la variable d'environnement `SPRING_PROFILES_ACTIVE` ou, dans Boot, dans `application.properties`).
- Dans le code : `ctx.getEnvironment().setActiveProfiles("prod")` **avant** `register()` et `refresh()`.
- Dans les tests : `@ActiveProfiles("prod")`.

Avec `prod` actif, `WelcomeService` reçoit `SmtpMailer` ; `ConsoleMailer` et `AuditMailListener` n'existent pas.

> [!exam]
> Activer le profil après le refresh du contexte ne change rien : les beans sont déjà créés. Et attention : dès que tu actives un profil quelconque, `default` **n'est plus** actif.
@describe: Il ne reste que SmtpMailer, surligné avec WelcomeService, qui reçoit le paquet prod.

## @step:recap — Récapitulatif
- **Sources** → `Environment` → `@Value("${…}")`. Valeur par défaut avec `:`.
- **SpEL** avec `#{…}` : arithmétique, beans par nom, `T(...)`, `systemProperties`, Elvis.
- **Ordre** avec Spring seul : `-D` > variables d'environnement > `@PropertySource`.
- **`PropertySourcesPlaceholderConfigurer`** (`static @Bean`) rend `${…}` strict ; Boot l'apporte d'office.
- **`@Profile`** décide quels beans existent ; sans profil actif, c'est `default` qui s'applique.

> [!key-idea]
> Le même artefact dans tous les environnements ; les propriétés et les profils décident de ce qui change.
@describe: Vue finale : le fichier et la propriété système alimentent l'Environment, qui alimente BoxSettings et WelcomeService ; en dessous, les deux mailers par profil.
