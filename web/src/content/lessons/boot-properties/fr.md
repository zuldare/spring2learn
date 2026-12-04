---
title: Les propriétés dans Boot
summary: La configuration de la box était éparpillée dans des dizaines de @Value avec le préfixe répété et aucune validation. Regroupe-la dans un record avec @ConfigurationProperties, apprends où Boot cherche les propriétés et dans quel ordre, comment fonctionnent les profils et le relaxed binding, et comment valider au démarrage.
minutes: 14
level: intermediate
recap:
  intent: "Spring Boot charge des propriétés depuis de nombreuses sources (fichiers `application.properties`/`.yml`, fichiers par profil, variables d'environnement, propriétés système, arguments…) selon un ordre de priorité fixe, et `@ConfigurationProperties` les verse dans un objet avec types, valeurs par défaut et validation."
  pieces:
    - "`application.properties` / `application.yml` dans `classpath:/`, `classpath:/config/`, `./` et `./config/`"
    - "`application-{profile}.yml` + `spring.profiles.active` ; documents YAML avec `spring.config.activate.on-profile`"
    - "`@ConfigurationProperties(prefix = \"box\")` sur une classe ou un *record*"
    - "`@ConfigurationPropertiesScan` ou `@EnableConfigurationProperties(BoxProperties.class)`"
    - "`@Validated` + Bean Validation ; `@DefaultValue` pour les valeurs par défaut dans les constructeurs"
    - "`spring.config.import`, `spring-boot-configuration-processor` (métadonnées pour l'IDE)"
  remember:
    - "Priorité (de la plus haute à la plus basse, en résumé) : propriétés de test → arguments de ligne de commande → `SPRING_APPLICATION_JSON` → propriétés système (`-D`) → variables d'environnement → fichiers de config → `@PropertySource` → propriétés par défaut"
    - "Entre fichiers : ceux d'un profil battent les généraux, et ceux hors du jar battent ceux à l'intérieur"
    - "*Relaxed binding* : `box.max-athletes`, `box.maxAthletes`, `box.max_athletes` et la variable `BOX_MAXATHLETES` arrivent au même champ ; la forme canonique est le *kebab-case*"
    - "`@ConfigurationProperties` convertit les types : `Duration` (`60m`, `PT45M`), `DataSize`, listes, maps et objets imbriqués"
    - "Un *record* ou un constructeur unique se lie par le constructeur (immuable) ; une classe avec setters, par les setters"
    - "Avec `@Validated`, une valeur invalide **empêche l'application de démarrer**"
  traps:
    - "Une classe `@ConfigurationProperties` n'est pas un bean à elle seule : il faut `@ConfigurationPropertiesScan`, `@EnableConfigurationProperties` ou `@Component`"
    - "Le relaxed binding ne s'applique pas à `@Value`, qui exige le nom exact (dans sa forme canonique kebab-case)"
    - "Si le même répertoire contient `application.properties` et `application.yml`, c'est le `.properties` qui l'emporte"
    - "`@ConfigurationProperties` n'accepte pas le SpEL ; `@Value` oui"
  related:
    - properties-profiles
    - auto-configuration
    - actuator
quiz:
  - q: La propriété box.max-athletes vaut 12 dans application.yml, 20 dans application-prod.yml, et tu démarres avec le profil prod et --box.max-athletes=40. Quelle valeur est utilisée ?
    options:
      - "12"
      - "20"
      - "40"
      - Ça échoue à cause des valeurs en double
    answer: 2
    explain: Les arguments de ligne de commande ont une priorité plus haute que n'importe quel fichier de config. Sans l'argument, application-prod.yml (20) battrait application.yml (12).
  - q: Quel est l'avantage de @ConfigurationProperties sur @Value ?
    options:
      - Il accepte les expressions SpEL
      - Il regroupe les propriétés sous un préfixe dans un objet avec types, relaxed binding, objets imbriqués et validation
      - Il est plus rapide à l'exécution
      - Il fonctionne sans Spring Boot
    answer: 1
    explain: "@Value injecte des valeurs isolées, avec SpEL mais sans validation ni relaxed binding. @ConfigurationProperties est la façon recommandée de gérer une configuration structurée dans Boot."
  - q: Tu as un record BoxProperties annoté @ConfigurationProperties("box"). Que manque-t-il pour qu'il existe en tant que bean ?
    options:
      - Rien ; l'annotation l'enregistre déjà
      - "@ConfigurationPropertiesScan, @EnableConfigurationProperties(BoxProperties.class) ou @Component"
      - "@Bean sur chaque champ"
      - "@Value sur le constructeur"
    answer: 1
    explain: "@ConfigurationProperties décrit seulement comment lier. Pour l'enregistrer, on scanne les classes de propriétés, on les active explicitement ou, pour les classes à setters, on les marque @Component."
  - q: Lequel de ces éléments n'atteint PAS le champ maxAthletes de @ConfigurationProperties("box") par relaxed binding ?
    options:
      - box.max-athletes
      - box.maxAthletes
      - La variable d'environnement BOX_MAXATHLETES
      - box.athletes.max
    answer: 3
    explain: Le relaxed binding accepte le kebab-case, le camelCase, les underscores et la forme en majuscules des variables d'environnement, mais il ne change pas la structure du nom. box.athletes.max serait une autre propriété imbriquée.
  - q: BoxProperties porte @Validated et @Min(1) sur maxAthletes. Tu démarres avec box.max-athletes=0. Que se passe-t-il ?
    options:
      - Elle démarre avec la valeur 0
      - Elle démarre avec la valeur par défaut
      - L'application ne démarre pas et l'erreur indique la propriété et la contrainte non respectée
      - La validation est ignorée parce que c'est un record
    answer: 2
    explain: "La validation de @ConfigurationProperties a lieu au moment du binding, pendant le démarrage. Échouer au démarrage vaut bien mieux que découvrir la mauvaise valeur en production."
  - q: Quand application-prod.yml est-il chargé ?
    options:
      - Toujours, après application.yml
      - Seulement quand le profil prod est actif, et ses valeurs priment sur application.yml
      - Seulement s'il est importé avec @PropertySource
      - Jamais ; les fichiers par profil sont dépréciés
    answer: 1
    explain: Boot charge application.yml et, pour chaque profil actif, application-{profile}.yml, qui a une priorité plus haute. Un fichier YAML peut aussi contenir plusieurs documents séparés par --- avec spring.config.activate.on-profile.
---
## @step:problem — Un @Value par propriété
`ValueBasedSettings` lit la configuration de la box avec un `@Value` par propriété :

- Le préfixe `box.` est répété à chaque ligne, et une faute de frappe n'apparaît qu'au démarrage (ou pire, reste non résolue).
- `class-duration` arrive en `String` et doit être converti à la main.
- Personne ne vérifie que `max-athletes` a du sens.

> [!problem]
> La configuration d'un module est **un seul objet** : elle devrait être lue d'un coup, avec ses types et ses règles.
@describe: L'Environment remplit ValueBasedSettings, surligné en rouge, avec un @Value par propriété.

## @step:files — application.yml et où Boot le cherche
Spring Boot charge tout seul les fichiers **`application.properties`** ou **`application.yml`**. Il les cherche dans `classpath:/`, `classpath:/config/`, le répertoire courant et `./config/` (ceux hors du jar ont une priorité plus haute).

```yaml
box:
  name: CrossFit Norte
  max-athletes: 12
  class-duration: 60m
  plans: [monthly, ten-pack, drop-in]
  address:
    city: Madrid
```

Le YAML permet des hiérarchies et des listes sans répéter les préfixes. Pour ajouter d'autres fichiers, `spring.config.import=optional:file:./secrets.yml`.

> [!warning]
> Si le même emplacement contient un `application.properties` et un `application.yml` avec la même clé, c'est le `.properties` qui l'emporte.
@describe: Le fichier application.yml, hors du contexte et surligné avec l'Environment, est chargé au démarrage.

## @step:configuration-properties — @ConfigurationProperties
`BoxProperties` est un **record** annoté `@ConfigurationProperties(prefix = "box")`. Le **`Binder`** de Boot prend chaque propriété `box.*` et la verse dedans **par nom** :

- `box.name` → `name`, `box.max-athletes` → `maxAthletes`…
- Comme c'est un record, il se lie **par le constructeur** : un objet immuable. Une classe avec *setters* fonctionne aussi.
- Il est enregistré comme bean avec **`@ConfigurationPropertiesScan`** sur l'application (ou `@EnableConfigurationProperties(BoxProperties.class)`), et injecté comme n'importe quel autre : `BoxInfoService(BoxProperties box)`.

> [!exam]
> `@ConfigurationProperties` **seul** ne crée pas de bean. Et, contrairement à `@Value`, il n'accepte pas le SpEL.
@describe: L'Environment passe box.* au Binder, qui crée le BoxProperties ; les deux sont surlignés.

## @step:types — Types, listes et objets imbriqués
Le `Binder` convertit le texte dans le type de chaque champ :

- `int maxAthletes` ← `"12"`.
- `Duration classDuration` ← `"60m"` (aussi `PT45M`, `30s`, `2h`). Avec **`@DefaultValue("60m")`**, si la propriété manque.
- `List<String> plans` ← une liste YAML (ou `"a,b,c"`).
- `Address address` ← `box.address.*` : un objet **imbriqué**. Avec `@Valid`, ses champs sont validés aussi.

Il existe des convertisseurs pour `DataSize` (`10MB`), les enums, `Map`, etc. Le test vérifie chacun.
@describe: Le Binder remet à BoxProperties, surligné, la valeur "60m" déjà convertie en Duration.

## @step:relaxed — Relaxed binding
Boot accepte **plusieurs graphies** du même nom :

- `box.max-athletes` (*kebab-case*, la forme canonique, recommandée dans les fichiers).
- `box.maxAthletes` (*camelCase*), `box.max_athletes`.
- `BOX_MAXATHLETES` en **variable d'environnement** (majuscules, le point devient `_`, sans tirets).

Le test utilise `box.maxAthletes=25` et une durée ISO (`PT45M`), et les deux arrivent.

> [!exam]
> Le relaxed binding est propre à `@ConfigurationProperties`. Avec `@Value`, tu dois utiliser le nom dans sa forme canonique.
@describe: Le Binder, surligné, reçoit maxAthletes et le lie comme s'il s'agissait de max-athletes.

## @step:profiles — Les fichiers par profil
Avec le profil `prod` actif, Boot charge aussi **`application-prod.yml`**, qui **l'emporte** sur `application.yml` :

- `box.max-athletes` passe à 20.
- Le reste (`name`, `address`…) vient toujours de `application.yml`.

Le profil s'active avec `spring.profiles.active=prod` (dans un fichier, en `-D`, avec la variable `SPRING_PROFILES_ACTIVE` ou en argument) ou avec `@ActiveProfiles` dans les tests. Dans un seul YAML, tu peux séparer des documents avec `---` et `spring.config.activate.on-profile: prod`.
@describe: application-prod.yml, surligné, apporte max-athletes 20 à l'Environment et bat application.yml.

## @step:precedence — Qui gagne ? L'ordre dans Boot
Boot ordonne ses sources de propriétés. En résumé, de la priorité la **plus haute** à la plus basse :

1. Propriétés de test (`@TestPropertySource`, `@SpringBootTest(properties = …)`).
2. **Arguments de ligne de commande** (`--box.max-athletes=40`).
3. `SPRING_APPLICATION_JSON`.
4. **Propriétés système** Java (`-D`).
5. **Variables d'environnement**.
6. **Fichiers de config** : par profil hors du jar > par profil dans le jar > généraux hors du jar > généraux dans le jar.
7. `@PropertySource`.
8. Propriétés par défaut (`SpringApplication.setDefaultProperties`).

Le test le vérifie : `-D` (30) bat les deux fichiers YAML, et l'argument (40) bat tout.

> [!exam]
> Ce qui tombe le plus : la **ligne de commande** bat presque tout, et les fichiers de **profil** battent les généraux.
@describe: L'argument --box.max-athletes=40, surligné avec l'Environment, bat les fichiers YAML.

## @step:validation — Valider au démarrage
Avec **`@Validated`** sur la classe de propriétés et des annotations Bean Validation (`@NotBlank`, `@Min`, `@Max`…), le `Binder` valide pendant le binding. Avec `box.max-athletes=0`, l'application **ne démarre pas**, et l'erreur dit quelle propriété enfreint quelle règle : `box.maxAthletes`, « must be greater than or equal to 1 ».

> [!key-idea]
> Échouer au démarrage avec un message clair vaut bien mieux que découvrir la mauvaise valeur en production. Pour valider les objets imbriqués, `@Valid` sur le champ.
@describe: Le Binder demande à Bean Validation, surligné, de vérifier @Min(1) ; ça échoue et l'application ne démarre pas.

## @step:recap — Récapitulatif
- **Fichiers** : `application.properties`/`.yml` et `application-{profile}.yml`.
- **Ordre** : tests > ligne de commande > `-D` > environnement > fichiers (profil > général, hors du jar > dans le jar) > `@PropertySource`.
- **`@ConfigurationProperties(prefix)`** + `@ConfigurationPropertiesScan` : types, listes, objets imbriqués, `@DefaultValue`.
- **Relaxed binding** : `max-athletes` = `maxAthletes` = `BOX_MAXATHLETES`.
- **`@Validated`** : le démarrage échoue sur les valeurs invalides.

> [!key-idea]
> `@Value` pour une valeur isolée ; `@ConfigurationProperties` pour la configuration d'un module.
@describe: Vue finale : les fichiers et arguments à l'extérieur, et l'Environment, le Binder, BoxProperties avec sa validation et BoxInfoService dans le contexte.
