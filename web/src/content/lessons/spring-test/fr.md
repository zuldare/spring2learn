---
title: Tester avec Spring
summary: "Chaque test du classement du box construisait son propre contexte Spring à la main. Distingue tests unitaires et tests d'intégration, laisse le TestContext de Spring créer, injecter et mettre en cache le contexte, et contrôle profils, propriétés, données SQL et rollback avec des annotations."
minutes: 14
level: intermediate
recap:
  intent: "Le *TestContext framework* de Spring gère l'`ApplicationContext` des tests d'intégration : il le crée à partir de la configuration que tu déclares, injecte les beans dans la classe de test, le **met en cache** pour le réutiliser entre classes ayant la même configuration et applique transactions, scripts SQL, profils et propriétés via des annotations."
  pieces:
    - "`@ExtendWith(SpringExtension.class)` + `@ContextConfiguration(classes = …)` = `@SpringJUnitConfig(…)`"
    - "`@SpringJUnitWebConfig` pour les contextes web (`WebApplicationContext`)"
    - "`@ActiveProfiles`, `@TestPropertySource(properties = …, locations = …)`"
    - "`@Sql(scripts, executionPhase)`, `@SqlConfig`, `@SqlGroup`"
    - "`@Transactional` dans les tests (rollback par défaut), `@Commit`, `@Rollback`, `@BeforeTransaction`/`@AfterTransaction`"
    - "`@DirtiesContext(classMode, methodMode)`"
  remember:
    - "Un test **unitaire** : une classe isolée, des dépendances mockées (Mockito), pas de Spring. Un test d'**intégration** : plusieurs vraies pièces ensemble, avec un contexte Spring"
    - "Le contexte est **mis en cache** et réutilisé entre classes de test ayant la même clé : classes de configuration, profils, propriétés, initializers…"
    - "Changer de profils ou de propriétés crée une **autre** entrée de cache (un autre contexte, plus lent)"
    - "`@DirtiesContext` marque le contexte comme sale : il est fermé et le test suivant en obtient un nouveau"
    - "Sans classes dans `@ContextConfiguration`, Spring cherche des classes imbriquées `static` annotées `@Configuration`"
    - "`@Sql` s'exécute par défaut **avant** chaque méthode, dans la transaction du test s'il y en a une"
    - "`@TestPropertySource` a une priorité supérieure à toutes les autres sources de propriétés"
  traps:
    - "Un test `@Transactional` annule ses modifications à la fin, y compris celles de `@Sql`"
    - "Trop de `@DirtiesContext` tue le cache et ralentit les tests"
    - "Un test qui a besoin de Spring pour vérifier une règle métier signale généralement qu'il manque un test unitaire"
    - "`@ContextConfiguration` seul ne suffit pas en JUnit 5 : il te faut la `SpringExtension` (ou `@SpringJUnitConfig`)"
  related:
    - boot-test
    - transactions
    - properties-profiles
quiz:
  - q: Qu'est-ce que @SpringJUnitConfig(LeaderboardConfig.class) ?
    options:
      - Un alias de @SpringBootTest
      - La combinaison de @ExtendWith(SpringExtension.class) et @ContextConfiguration(classes = LeaderboardConfig.class)
      - Une annotation JUnit 5 qui ne dépend pas de Spring
      - Un moyen de créer des mocks de tous les beans
    answer: 1
    explain: C'est une annotation composée. La SpringExtension branche le TestContext framework sur JUnit 5 et @ContextConfiguration indique quelle configuration charger. Elle ne démarre rien de Spring Boot.
  - q: Deux classes de test utilisent exactement la même configuration, les mêmes profils et les mêmes propriétés. Combien de contextes Spring crée-t-il ?
    options:
      - Un seul ; il est mis en cache et réutilisé
      - Deux, un par classe
      - Un par méthode de test
      - Cela dépend de l'ordre alphabétique
    answer: 0
    explain: Le TestContext framework garde les contextes dans un cache statique (par JVM) dont la clé inclut la configuration, les profils actifs, les propriétés de test, etc. Même clé, même contexte.
  - q: À quoi sert @DirtiesContext ?
    options:
      - À nettoyer la base de données après chaque test
      - À désactiver globalement le cache de contextes
      - À indiquer que le test a modifié le contexte, pour qu'il soit fermé et que le test suivant en utilise un nouveau
      - À annuler la transaction
    answer: 2
    explain: Si un test change l'état d'un bean singleton (ou du contexte), le suivant pourrait en être affecté. @DirtiesContext l'évite au prix de la recréation du contexte. Il s'applique à la classe ou à la méthode, avant ou après.
  - q: Une méthode de test porte @Sql("/fran-results.sql") et @Transactional. Que deviennent les lignes insérées par le script à la fin du test ?
    options:
      - Elles restent en base
      - Elles sont supprimées par un DELETE automatique
      - Le test échoue car @Sql et @Transactional sont incompatibles
      - Elles sont annulées, car le script s'exécute dans la transaction du test, qui fait un rollback
    answer: 3
    explain: Par défaut, @Sql s'exécute avant la méthode et dans la transaction gérée par le test. Au rollback, tout est annulé. Avec @Commit, elles seraient conservées.
  - q: Qu'est-ce qui caractérise un test unitaire par rapport à un test d'intégration ?
    options:
      - Un test unitaire utilise toujours @SpringBootTest
      - Un test unitaire vérifie une classe isolée, en remplaçant ses dépendances par des doublures (par exemple des mocks Mockito), sans démarrer Spring
      - Un test unitaire a besoin d'une vraie base de données
      - Il n'y a aucune différence dans Spring
    answer: 1
    explain: Les tests unitaires sont rapides et précis ; les tests d'intégration vérifient que les vraies pièces s'emboîtent (configuration, base de données, transactions). Il te faut les deux.
  - q: Une classe de test utilise @SpringJUnitConfig sans classes. D'où Spring tire-t-il la configuration ?
    options:
      - Des classes imbriquées statiques annotées @Configuration dans la classe de test
      - De application.properties
      - Il scanne tout le classpath
      - Ça échoue toujours
    answer: 0
    explain: Si @ContextConfiguration n'a ni classes ni locations, Spring cherche des classes de configuration imbriquées statiques. Pratique pour des tests avec une petite configuration à eux.
---
## @step:problem — Un contexte fait main dans chaque test
`ManualContextTest` teste le classement du box ainsi :

1. Il crée un `AnnotationConfigApplicationContext` à la main.
2. Il active le profil, enregistre la configuration et le démarre.
3. Il récupère le service avec `getBean`.
4. Il le ferme à la fin.

Ça marche, mais c'est répété dans chaque test et, surtout, ça **démarre un nouveau contexte à chaque fois**. Avec des centaines de tests, le temps explose.

> [!problem]
> Construire et détruire le contexte n'est pas ce que tu veux tester. Et la plupart des tests pourraient partager le même contexte.
@describe: JUnit appelle un contexte fait main, surligné en rouge, qui est construit, démarré et fermé dans chaque test.

## @step:unit — D'abord : as-tu besoin de Spring ?
Tous les tests n'ont pas besoin d'un contexte. **`LeaderboardServiceUnitTest`** teste `LeaderboardService` **de façon isolée** :

- Le repository est un **mock Mockito** : `mock(ResultRepository.class)`.
- `when(...).thenReturn(...)` prépare les réponses ; `verify(..., never())` vérifie les interactions.
- `new LeaderboardService(mock, clock, 3)` : du Java pur, quelques millisecondes.

Grâce à l'injection par constructeur, la classe se teste sans Spring. C'est un **test unitaire**. Un **test d'intégration** vérifie que plusieurs vraies pièces s'emboîtent : configuration, base de données, transactions. Là, tu as besoin de Spring.

> [!key-idea]
> Beaucoup de tests unitaires rapides pour la logique ; moins de tests d'intégration pour le câblage. L'examen pose des questions sur la différence.
@describe: JUnit appelle podium("Fran") sur LeaderboardService, qui interroge un mock de ResultRepository ; tous deux sont surlignés et il n'y a pas de contexte Spring.

## @step:junit-config — @SpringJUnitConfig et la SpringExtension
Pour les tests d'intégration, c'est le **TestContext framework** de Spring qui travaille :

- **`@ExtendWith(SpringExtension.class)`** connecte Spring à JUnit 5.
- **`@ContextConfiguration(classes = LeaderboardConfig.class)`** indique quelle configuration charger.
- **`@SpringJUnitConfig(LeaderboardConfig.class)`** combine les deux.

Le `TestContextManager` crée le contexte (ou le prend dans le cache) et **injecte** dans la classe de test ce que tu demandes avec `@Autowired`, comme dans n'importe quel bean.

> [!exam]
> En JUnit 5, `@ContextConfiguration` seul ne fait **rien** : il manque l'extension. Pour le web, il existe `@SpringJUnitWebConfig`. Rien de tout cela n'est du Spring Boot : ça marche avec Spring classique.
@describe: JUnit passe @SpringJUnitConfig à la SpringExtension, qui demande au TestContextManager de préparer le test ; tous deux sont surlignés.

## @step:cache — Le cache de contextes
Démarrer un contexte coûte cher, alors le framework les **met en cache** (en mémoire, pendant toute l'exécution de la JVM de test) :

- La **clé**, c'est la configuration complète : classes, profils actifs, propriétés de test, initializers, customizers…
- Une autre classe de test avec **la même clé** obtient **le même contexte**, déjà démarré.

`FirstCachedTest` et `SecondCachedTest` utilisent la même configuration. Un bean compte combien de fois il a été créé et les deux tests voient `1`.

> [!warning]
> Chaque combinaison différente de profils ou de propriétés crée une **autre** entrée de cache. Regroupe tes tests par configuration pour ne pas démarrer plus de contextes que nécessaire.
@describe: Le cache de contextes, surligné, renvoie le contexte #1 déjà créé : même clé, il est réutilisé.

## @step:dirties — @DirtiesContext : jeter le contexte
Si un test **modifie** l'état du contexte (un singleton qui garde des données, une propriété changée…), les suivants pourraient en être affectés. **`@DirtiesContext`** marque le contexte comme sale : il est fermé et retiré du cache, et le test suivant en obtient **un nouveau**.

Dans `DirtiesContextTest`, la première méthode écrit dans un bean partagé et porte `@DirtiesContext` ; la seconde obtient un bean vide et le compteur de contextes vaut `2`.

Il se pose sur la classe ou la méthode, et tu choisis quand (`classMode`, `methodMode` : avant ou après).

> [!exam]
> `@DirtiesContext` est l'outil pour l'état partagé, mais chaque usage coûte un démarrage de contexte. Utilise-le avec parcimonie.
@describe: Le contexte #2 apparaît, surligné : après @DirtiesContext, le cache en crée un nouveau.

## @step:profiles — @ActiveProfiles et @TestPropertySource
Deux annotations pour ajuster le contexte de test :

- **`@ActiveProfiles("test")`** : active des profils. Ici, il choisit l'horloge fixe (`@Profile("test")`), pour que le titre ne dépende pas de la date du jour.
- **`@TestPropertySource(properties = "leaderboard.size=2")`** : ajoute des propriétés avec **la priorité la plus haute**. Il accepte aussi `locations = "classpath:test.properties"`.

Les deux font partie de la **clé du cache** : un test avec d'autres profils ou propriétés utilise un autre contexte.
@describe: Le TestContextManager envoie au cache, surligné, la clé formée des classes, profils et propriétés.

## @step:sql — @Sql et rollback
Pour préparer des données, **`@Sql("/fran-results.sql")`** exécute un script **avant** la méthode (avec `executionPhase = AFTER_TEST_METHOD`, après).

Avec **`@Transactional`** sur le test, le script et tout ce que fait le test vont dans une transaction **annulée** à la fin. C'est pourquoi le second test trouve la table vide.

> [!spring]
> Pour la transaction du test, le framework utilise le `PlatformTransactionManager` du contexte (ici, un `DataSourceTransactionManager` déclaré dans `LeaderboardConfig`). `@Commit` ou `@Rollback(false)` la valident.
@describe: Le script fran-results.sql, surligné, insère des données dans le contexte #1 et, à la fin du test, un ROLLBACK a lieu.

## @step:nested — Configuration imbriquée
`DirtiesContextTest` porte `@SpringJUnitConfig` **sans classes**. D'où vient la configuration ?

De la classe **imbriquée `static`** annotée `@Configuration`. Si `@ContextConfiguration` ne nomme ni `classes` ni `locations`, Spring cherche des configurations imbriquées dans la classe de test. Pratique pour des tests avec une petite configuration à eux.

> [!exam]
> La classe imbriquée doit être **`static`**. Et si tu nommes des `classes`, les imbriquées sont ignorées.
@describe: Le TestContextManager, surligné, reçoit la configuration d'une classe statique imbriquée dans le test lui-même.

## @step:recap — Récapitulatif
- **Unitaire** (Mockito, sans Spring) face à **intégration** (vrai contexte).
- **`@SpringJUnitConfig`** = `SpringExtension` + `@ContextConfiguration` ; les beans sont injectés dans le test.
- **Cache de contextes** par clé (classes, profils, propriétés…) ; **`@DirtiesContext`** l'invalide.
- **`@ActiveProfiles`**, **`@TestPropertySource`** (priorité la plus haute).
- **`@Sql`** + **`@Transactional`** → données préparées et rollback.
- Sans classes : **configuration imbriquée `static`**.

> [!key-idea]
> Un bon test d'intégration s'écrit avec des annotations ; le TestContext framework s'occupe du cycle de vie du contexte.
@describe: Vue finale : JUnit, la SpringExtension, le TestContextManager et le cache avec ses deux contextes ; en dessous, le test unitaire avec son mock et le script SQL.
