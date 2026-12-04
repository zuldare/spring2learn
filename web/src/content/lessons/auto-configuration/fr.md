---
title: Auto-configuration
summary: Chaque application de la box copiait la même classe pour mettre en place le tableau des scores. Transforme-la en auto-configuration que Spring Boot découvre tout seul, qui s'active selon le classpath et les propriétés, qui s'efface si l'application apporte son propre bean, et que tu peux inspecter, exclure et tester.
minutes: 14
level: advanced
recap:
  intent: "Les auto-configurations sont des classes `@Configuration` ordinaires, listées dans `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, dont les beans ne sont créés que si certaines conditions sont remplies (`@ConditionalOnClass`, `@ConditionalOnMissingBean`, `@ConditionalOnProperty`…). C'est ainsi que Boot configure le nécessaire et s'efface dès que tu déclares le tien."
  pieces:
    - "`@EnableAutoConfiguration` (à l'intérieur de `@SpringBootApplication`)"
    - "`@AutoConfiguration` (avec `before`/`after` pour l'ordre) et le fichier `AutoConfiguration.imports`"
    - "`@ConditionalOnClass` / `@ConditionalOnMissingClass`, `@ConditionalOnBean` / `@ConditionalOnMissingBean`"
    - "`@ConditionalOnProperty(prefix, name, havingValue, matchIfMissing)`, `@ConditionalOnWebApplication`, `@ConditionalOnResource`"
    - "`exclude` / `excludeName` sur `@SpringBootApplication`, `spring.autoconfigure.exclude`"
    - "`debug=true` / `--debug` → rapport d'évaluation des conditions ; l'endpoint `conditions` d'Actuator"
    - "`ApplicationContextRunner`, `WebApplicationContextRunner`, `FilteredClassLoader` pour tester"
  remember:
    - "L'auto-configuration est traitée **après** ta configuration : c'est ainsi que `@ConditionalOnMissingBean` sait si tu as déjà déclaré le bean"
    - "*Back-off* : si tu définis ton propre bean du type, celui de l'auto-configuration n'est pas créé"
    - "`@ConditionalOnClass` regarde le classpath : ajouter un starter active des auto-configurations ; le retirer les désactive"
    - "Depuis Boot 2.7/3.0, les auto-configurations sont enregistrées dans `AutoConfiguration.imports` ; avant, dans `spring.factories`"
    - "Le rapport des conditions (`debug=true`) liste les *positive matches*, les *negative matches*, les exclusions et les classes inconditionnelles"
    - "Un starter maison a en général un module `…-autoconfigure` avec le code et un `…-starter` vide qui l'apporte avec ses dépendances"
  traps:
    - "Les classes d'auto-configuration ne doivent **pas** se trouver dans un package couvert par ton `@ComponentScan` : elles seraient chargées comme une configuration ordinaire, sans respecter l'ordre"
    - "`@ConditionalOnBean` dépend de l'ordre d'évaluation : dans les auto-configurations, ordonne-les avec `after`/`@AutoConfigureAfter`"
    - "Dans une classe avec des classes imbriquées, celles-ci sont traitées avant les `@Bean` de la classe externe : un `@ConditionalOnBean` sur une classe imbriquée ne voit pas ces beans"
    - "`@EnableWebMvc` ou ton propre `DataSource` désactivent (par *back-off*) des pans entiers de l'auto-configuration"
  related:
    - boot-intro
    - boot-properties
    - java-config
quiz:
  - q: Où Spring Boot 3/4 cherche-t-il les classes candidates à l'auto-configuration ?
    options:
      - Dans toutes les classes annotées @Configuration du classpath
      - Dans les fichiers META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports de chaque jar
      - Dans application.properties
      - Dans le package de la classe principale
    answer: 1
    explain: Chaque jar avec de l'auto-configuration liste ses classes, une par ligne, dans ce fichier. Boot 2.x utilisait la clé EnableAutoConfiguration dans META-INF/spring.factories, qui n'est plus prise en charge pour cet usage.
  - q: Une auto-configuration déclare @Bean @ConditionalOnMissingBean Scoreboard scoreboard(). Ton application définit son propre bean Scoreboard. Que se passe-t-il ?
    options:
      - L'auto-configuration s'efface et seul ton bean existe
      - Il y a deux beans Scoreboard et le démarrage échoue
      - Celui de l'auto-configuration remplace le tien
      - Spring Boot te demande de choisir avec @Primary
    answer: 0
    explain: L'auto-configuration est évaluée après la configuration de l'utilisateur, donc @ConditionalOnMissingBean voit ton bean et ne crée pas le sien. C'est le mécanisme qui te permet de personnaliser n'importe quoi dans Boot en déclarant un bean.
  - q: Que fait @ConditionalOnClass(name = "org.springframework.jdbc.core.JdbcTemplate") ?
    options:
      - Il crée un JdbcTemplate
      - Il exige qu'un bean JdbcTemplate existe
      - Il n'active la configuration que si cette classe est dans le classpath
      - Il échoue si la classe n'existe pas
    answer: 2
    explain: Les conditions sur les classes permettent à l'auto-configuration de réagir aux dépendances. Utiliser le nom en texte (name) évite les erreurs de chargement quand la classe est absente.
  - q: Comment voir pourquoi une auto-configuration a été appliquée ou non ?
    options:
      - Impossible de le savoir
      - En regardant le pom.xml
      - Avec @EnableAutoConfiguration(verbose = true)
      - En démarrant avec debug=true (ou --debug), qui affiche le rapport d'évaluation des conditions ; ou avec l'endpoint conditions d'Actuator
    answer: 3
    explain: Le ConditionEvaluationReport enregistre le résultat de chaque condition (positive et negative matches, exclusions). debug=true l'écrit dans le log au démarrage.
  - q: Comment désactiver une auto-configuration précise ?
    options:
      - En supprimant son jar
      - Avec @SpringBootApplication(exclude = X.class) ou la propriété spring.autoconfigure.exclude
      - Avec @Profile("none")
      - C'est impossible
    answer: 1
    explain: En plus d'exclude, il y a excludeName (par nom, pratique si la classe n'est pas dans le classpath). La propriété permet de le faire par environnement sans toucher au code.
  - q: À quoi sert ApplicationContextRunner ?
    options:
      - À tester des auto-configurations en démarrant de petits contextes avec différentes propriétés, configurations utilisateur ou un classpath filtré
      - À exécuter l'application en production
      - À exécuter les CommandLineRunner
      - À mesurer le temps de démarrage
    answer: 0
    explain: Chaque run() crée un contexte isolé et rapide. Avec withPropertyValues, withUserConfiguration ou withClassLoader(new FilteredClassLoader(...)), tu testes chaque branche des conditions.
---
## @step:problem — La même classe copiée dans chaque application
Le tableau des scores de la box (`Scoreboard`) est utilisé par plusieurs applications. Chacune a copié `CopyPastedScoreboardConfig` :

- Elle crée **toujours** le tableau, avec un titre codé en dur.
- Elle crée **toujours** le contrôleur web, même dans les applications sans couche web.
- Si une application veut son propre tableau, elle doit supprimer ou modifier la classe copiée.

> [!problem]
> Une bibliothèque devrait **se configurer toute seule** avec des valeurs par défaut sensées, **s'adapter** à ce que contient l'application et **s'effacer** quand l'application veut autre chose. C'est ce que fait Spring Boot avec Tomcat, Jackson ou le `DataSource`.
@describe: CopyPastedScoreboardConfig, surligné en rouge, crée toujours ConsoleScoreboard et ScoreboardController.

## @step:imports — Comment Boot trouve les auto-configurations
`@SpringBootApplication` inclut **`@EnableAutoConfiguration`**, qui :

1. Lit, dans **chaque jar** du classpath, le fichier `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
2. Chaque ligne est une classe candidate. Ce module apporte la sienne :

```text
com.spring2learn.box.autoconfig.scoreboard.ScoreboardAutoConfiguration
```

3. Évalue leurs conditions et enregistre les beans qui les remplissent, **après** ta propre configuration.

La classe porte **`@AutoConfiguration`** (une `@Configuration` sans proxies CGLIB, avec `before`/`after` pour l'ordonner par rapport aux autres).

> [!exam]
> Dans Boot 2.x, la liste se trouvait dans `META-INF/spring.factories`, sous la clé `EnableAutoConfiguration`. Depuis Boot 3, seul le fichier `.imports` fonctionne. Et l'auto-configuration ne doit **pas** se trouver dans un package que l'application scanne (c'est pourquoi l'application vit dans `…autoconfig.app`).
@describe: @EnableAutoConfiguration lit le fichier AutoConfiguration.imports, qui pointe vers ScoreboardAutoConfiguration ; les deux sont surlignés.

## @step:conditions — Des beans conditionnels
Une auto-configuration est une `@Configuration` dont les parties portent des **conditions** :

- Sur la **classe** : `@ConditionalOnProperty(prefix = "box.scoreboard", name = "enabled", havingValue = "true", matchIfMissing = true)`. Active, sauf si tu mets `box.scoreboard.enabled=false`.
- Sur le **`@Bean`** : `@ConditionalOnMissingBean`. Seulement s'il n'existe pas encore de `Scoreboard`.

La famille de conditions la plus demandée : `@ConditionalOnClass` / `@ConditionalOnMissingClass`, `@ConditionalOnBean` / `@ConditionalOnMissingBean`, `@ConditionalOnProperty`, `@ConditionalOnWebApplication` / `@ConditionalOnNotWebApplication` et `@ConditionalOnResource`. Toutes reposent sur le `@Conditional` de Spring Framework.
@describe: ScoreboardAutoConfiguration demande l'évaluation des conditions, surlignées ; comme elles sont remplies, ConsoleScoreboard est créé.

## @step:back-off — Back-off : ton bean l'emporte
Si l'application déclare son **propre** `Scoreboard` (ici, `tvScoreboard`), `@ConditionalOnMissingBean` le voit et l'auto-configuration **ne crée pas le sien**. Il ne reste qu'un bean : le tien.

Ça fonctionne parce que les auto-configurations sont traitées **après** la configuration de l'utilisateur.

> [!key-idea]
> C'est la règle d'or de Spring Boot : pour changer quelque chose d'auto-configuré, **déclare ton propre bean**. Ton `DataSource`, ton `ObjectMapper` ou ta `SecurityFilterChain` font s'effacer Boot.
@describe: Ton propre Scoreboard, surligné, arrive aux conditions : comme il en existe déjà un, l'auto-configuration ne crée pas le sien.

## @step:classpath — Réagir au classpath
Les parties optionnelles s'activent selon le **classpath** et le **type d'application** :

- `ScoreboardWebConfiguration` exige `@ConditionalOnWebApplication` **et** `@ConditionalOnClass(name = "…DispatcherServlet")` : le contrôleur n'apparaît que dans les applications web avec Spring MVC.
- `JdbcScoreboardConfiguration` demande `JdbcTemplate`, qui n'est **pas** dans ce module : elle n'est pas créée.

Tout Boot fonctionne ainsi : ajouter `spring-boot-starter-data-jpa` met Hibernate dans le classpath et ses auto-configurations s'activent ; le retirer les désactive.

> [!warning]
> Utilise `name = "…"` (texte) dans `@ConditionalOnClass` quand la classe peut manquer : une référence `.class` vers une classe absente peut casser le chargement de la configuration.
@describe: Le classpath, surligné, indique que DispatcherServlet est présent mais pas JdbcTemplate : ScoreboardController est créé et JdbcScoreboard est ignoré.

## @step:runner — Tester les auto-configurations : ApplicationContextRunner
Pour tester chaque branche sans démarrer toute l'application, **`ApplicationContextRunner`** crée de petits contextes rapides :

- `.withConfiguration(AutoConfigurations.of(ScoreboardAutoConfiguration.class))` : l'auto-configuration testée.
- `.withPropertyValues(...)`, `.withUserConfiguration(...)` : propriétés et beans de l'utilisateur.
- `.withClassLoader(new FilteredClassLoader(DispatcherServlet.class))` : simule l'absence d'une classe.
- `WebApplicationContextRunner` pour un contexte web.

`assertThat(ctx).hasSingleBean(...)` / `doesNotHaveBean(...)` vérifient le résultat.
@describe: ScoreboardAutoConfiguration et les conditions, surlignées, sont évaluées dans un petit contexte pour chaque cas de test.

## @step:report — Le rapport d'évaluation des conditions
Pourquoi n'ai-je pas de `DataSource` ? Pourquoi ce bean a-t-il été créé ? Démarre avec **`debug=true`** (ou `--debug`) et Boot affiche le **rapport d'évaluation des conditions** :

- *Positive matches* : les auto-configurations appliquées et pourquoi.
- *Negative matches* : celles écartées et quelle condition a échoué.
- *Exclusions* et *Unconditional classes*.

Le test lit ce même rapport (`ConditionEvaluationReport`) et vérifie que `ScoreboardAutoConfiguration#scoreboard` a été appliquée et qu'il n'y a pas de `DataSource` (pas de JDBC dans le classpath). Avec Actuator, l'endpoint **`/actuator/conditions`** donne la même chose en JSON.
@describe: ScoreboardAutoConfiguration envoie au rapport des conditions, surligné, ses positive et negative matches.

## @step:exclude — Exclure une auto-configuration
Si tu ne veux pas d'une auto-configuration :

- `@SpringBootApplication(exclude = ScoreboardAutoConfiguration.class)`, ou `excludeName = "…"` si la classe peut être absente du classpath.
- La propriété **`spring.autoconfigure.exclude=…`**, qui permet de le faire par environnement sans toucher au code (c'est ce qu'utilise le test).

> [!exam]
> Exclure est plus radical que le *back-off* : avec exclude, **rien** de cette auto-configuration n'est créé. Si tu veux seulement remplacer un bean, déclare le tien.
@describe: La propriété spring.autoconfigure.exclude arrive à ScoreboardAutoConfiguration, surlignée, et l'application démarre sans elle.

## @step:recap — Récapitulatif
- **`@EnableAutoConfiguration`** charge les classes de `AutoConfiguration.imports`, **après** ta configuration.
- **Conditions** : `OnClass`, `OnMissingBean`, `OnProperty`, `OnWebApplication`…
- **Back-off** : ton bean l'emporte ; c'est la façon normale de personnaliser Boot.
- **`debug=true`** → rapport des conditions ; **`exclude`** / `spring.autoconfigure.exclude` pour les retirer.
- **`ApplicationContextRunner`** + `FilteredClassLoader` pour les tester.
- Un **starter maison** = un module `-autoconfigure` + un module `-starter` avec les dépendances.

> [!key-idea]
> L'auto-configuration n'a rien de magique : c'est de la `@Configuration` ordinaire avec des conditions, et tu peux toujours demander pourquoi elle a été appliquée.
@describe: Vue finale : la découverte en haut, les conditions au milieu alimentées par le classpath et tes beans, et les beans obtenus en bas.
