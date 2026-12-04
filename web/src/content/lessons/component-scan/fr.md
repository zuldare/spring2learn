---
title: Le component scanning
summary: Chaque moyen de paiement de la box obligeait à ajouter un @Bean à la main. Annote les classes, laisse Spring les trouver, et apprends à choisir parmi plusieurs candidats avec @Primary, @Qualifier, les listes, les maps et les dépendances optionnelles.
minutes: 13
level: beginner
recap:
  intent: Avec `@ComponentScan`, Spring parcourt les packages que tu lui indiques et enregistre comme bean chaque classe annotée avec `@Component` (ou un stéréotype). Ensuite il injecte par type et, quand il y a plusieurs candidats, les départage avec `@Primary`, `@Qualifier` ou le nom du paramètre.
  pieces:
    - "`@Component` et ses stéréotypes : `@Service`, `@Repository`, `@Controller`/`@RestController`, `@Configuration`"
    - "`@ComponentScan(basePackages, basePackageClasses, includeFilters, excludeFilters)`"
    - "`@Autowired` : sur un constructeur (facultatif s'il n'y en a qu'un), un setter ou un champ ; `required = false`"
    - "`@Primary` : le candidat par défaut ; `@Qualifier(\"name\")` : un candidat précis"
    - "`List<T>`, `Map<String, T>`, `Optional<T>`, `ObjectProvider<T>` : injecter plusieurs beans ou aucun"
  remember:
    - Sans `basePackages`, c'est le package de la classe annotée et tous ses sous-packages qui sont scannés
    - "Le nom par défaut est le nom de la classe avec une minuscule initiale : `CardPayment` → `cardPayment`"
    - "Ordre de résolution : par type → `@Primary` → `@Qualifier` → nom du paramètre ou du champ"
    - "`Map<String, T>` utilise le nom de chaque bean comme clé"
    - "`@Repository` ajoute la traduction des exceptions de persistance en `DataAccessException`"
    - "`@SpringBootApplication` inclut `@ComponentScan` sur le package de la classe principale"
  traps:
    - "Deux candidats sans `@Primary` ni `@Qualifier` cassent le démarrage : `UnsatisfiedDependencyException` causée par `NoUniqueBeanDefinitionException`"
    - "Une classe hors des packages scannés n'est pas un bean, même avec `@Component`"
    - "`@Qualifier` l'emporte sur `@Primary` : si tu en demandes un précis, c'est celui-là que tu obtiens"
    - "Une dépendance obligatoire manquante lève `NoSuchBeanDefinitionException` au démarrage ; utilise `Optional`, `required = false` ou `ObjectProvider` si elle est optionnelle"
  related:
    - ioc-container
    - java-config
    - properties-profiles
quiz:
  - q: "AppConfig se trouve dans com.box et porte @ComponentScan sans attributs. Quels packages sont scannés ?"
    options:
      - Seulement com.box, sans les sous-packages
      - com.box et tous ses sous-packages
      - Tout le classpath
      - Aucun ; basePackages est obligatoire
    answer: 1
    explain: Sans basePackages ni basePackageClasses, Spring prend le package de la classe annotée et descend dans tous ses sous-packages. C'est pour ça que la classe @SpringBootApplication se place généralement dans le package racine.
  - q: CashPayment et BizumPayment implémentent PaymentMethod, aucun n'est @Primary, et un constructeur demande `PaymentMethod method`. Que se passe-t-il ?
    options:
      - Spring injecte celui enregistré en premier
      - Spring injecte null
      - Le contexte ne démarre pas ; la cause est NoUniqueBeanDefinitionException
      - Spring injecte un proxy qui délègue aux deux
    answer: 2
    explain: Injecter par type exige un seul candidat. Avec deux, Spring cherche @Primary, puis @Qualifier, et enfin un bean dont le nom correspond au paramètre. Ici le paramètre s'appelle method et aucun bean ne porte ce nom, donc ça échoue.
  - q: CardPayment est @Primary. Un paramètre est annoté avec @Qualifier("cashPayment"). Que reçoit-il ?
    options:
      - CardPayment, parce que @Primary gagne toujours
      - CashPayment ; @Qualifier est plus précis que @Primary
      - Une erreur due au conflit entre @Primary et @Qualifier
      - Une liste avec les deux
    answer: 1
    explain: "@Primary est la valeur par défaut quand rien d'autre n'est demandé. @Qualifier demande un bean précis et a la priorité."
  - q: Que contient une `Map<String, PaymentMethod>` injectée par Spring ?
    options:
      - Les beans PaymentMethod, avec pour clé le nom de chaque bean
      - Les beans PaymentMethod, avec pour clé le nom de leur classe
      - Seulement le bean @Primary, sous la clé "primary"
      - Rien ; Spring ne sait pas injecter de maps
    answer: 0
    explain: Avec List<T>, tu obtiens tous les beans de ce type (triés par @Order s'ils en ont) et avec Map<String, T>, les mêmes beans indexés par nom de bean. C'est la base de nombreuses stratégies sélectionnables à l'exécution.
  - q: Laquelle de ces annotations n'est PAS méta-annotée avec @Component ?
    options:
      - "@Service"
      - "@Repository"
      - "@Configuration"
      - "@Bean"
    answer: 3
    explain: "@Service, @Repository, @Controller et @Configuration sont des stéréotypes de @Component et sont détectées par le scan. @Bean se place sur des méthodes, pas sur des classes, et n'a rien à voir avec le scan."
  - q: Tu veux injecter un LoyaltyProgram qui peut ne pas exister. Quelle option ne fonctionne PAS ?
    options:
      - Un paramètre Optional<LoyaltyProgram>
      - "@Autowired(required = false) sur un setter"
      - Un paramètre ObjectProvider<LoyaltyProgram>
      - Un simple paramètre LoyaltyProgram ; Spring passe null s'il n'y a pas de bean
    answer: 3
    explain: Une dépendance simple est obligatoire. Sans bean, le démarrage échoue avec NoSuchBeanDefinitionException (enveloppée dans UnsatisfiedDependencyException). Pour les dépendances optionnelles, il y a Optional, required = false, ObjectProvider ou @Nullable.
---
## @step:problem — Un @Bean par classe
La box accepte la carte, les espèces et Bizum. Avec ce que tu sais, chaque moyen de paiement est une méthode `@Bean` dans une classe de configuration, `ManualPaymentConfig`.

Ça fonctionne, mais chaque nouveau moyen de paiement oblige à **toucher deux endroits** : écrire la classe et penser à l'enregistrer. Et la classe de configuration grossit avec des méthodes qui ne font qu'appeler `new`.

> [!problem]
> Quand le `@Bean` n'apporte rien (il appelle juste le constructeur), c'est de la cérémonie. L'idéal serait que la classe dise elle-même « je suis un bean ».
@describe: ManualPaymentConfig, surligné en rouge, crée les trois beans de paiement avec @Bean : cardPayment, cashPayment et bizum.

## @step:scan — @Component + @ComponentScan
Inverse la logique : annote chaque classe avec `@Component` et demande à Spring de les chercher avec `@ComponentScan`.

- `basePackages` dit où chercher. Si tu l'omets, c'est **le package de la classe annotée et tous ses sous-packages** qui sont scannés.
- `excludeFilters` / `includeFilters` affinent la recherche par annotation, type, expression régulière, AspectJ ou filtre personnalisé. Ici, `LegacyPayment` a `@Component` mais un filtre l'écarte.
- Le nom du bean est le nom de la classe avec une minuscule initiale (`cardPayment`), sauf si tu en donnes un : `@Component("bizum")`.

> [!spring]
> `@SpringBootApplication` inclut déjà `@ComponentScan` sur son propre package. C'est pour ça que la classe principale va dans le package racine : tout ce qui est en dessous est détecté automatiquement.
@describe: Vue du contexte : BoxScanConfig, surligné, trouve cardPayment et écarte LegacyPayment, en rouge. En dessous, CheckoutService, MembershipRepository, l'interface PaymentMethod et les trois moyens de paiement.

## @step:stereotypes — Les stéréotypes : @Service, @Repository, @Controller
`@Component` a des « noms de famille » qui indiquent la couche :

- `@Service` pour la logique métier (`CheckoutService`).
- `@Repository` pour l'accès aux données (`MembershipRepository`). Il active aussi la **traduction des exceptions** : les exceptions du driver ou de JPA sont converties dans la hiérarchie `DataAccessException` de Spring.
- `@Controller` / `@RestController` pour le web.
- `@Configuration` est aussi un `@Component`, c'est pourquoi le scan trouve les classes de configuration.

> [!exam]
> Pour le scan, les quatre équivalent à `@Component`. La seule différence « fonctionnelle » demandée à l'examen est la traduction des exceptions de `@Repository` (assurée par un `PersistenceExceptionTranslationPostProcessor`).
@describe: MembershipRepository et CheckoutService sont surlignés. Un paquet @Repository voyage de BoxScanConfig vers le repository.

## @step:ambiguous — Deux candidats, pas de gagnant
`Receipts` demande **un** `PaymentMethod` dans son constructeur, mais le contexte en a deux : espèces et Bizum. Spring résout les dépendances **par type**, et ici le type ne suffit pas.

Le contexte ne démarre pas : `UnsatisfiedDependencyException`, avec pour cause racine `NoUniqueBeanDefinitionException`.

Avant d'abandonner, Spring essaie dans cet ordre :

1. Y a-t-il un seul candidat de ce type ? C'est réglé.
2. L'un d'eux est-il `@Primary` ?
3. Le point d'injection porte-t-il `@Qualifier` ?
4. Existe-t-il un bean portant le même nom que le paramètre ou le champ ?

> [!exam]
> L'étape 4 s'oublie facilement : `ByParameterName(PaymentMethod cashPayment)` fonctionne parce que le paramètre porte le nom d'un bean (Spring Boot compile avec `-parameters`, donc le nom est disponible).
@describe: Receipts, en rouge, demande un PaymentMethod à l'interface ; cashPayment et bizum, surlignés eux aussi, sont deux candidats pour la même place.

## @step:primary — @Primary : le candidat par défaut
`CardPayment` porte `@Primary`. Dès lors, quiconque demande **un** `PaymentMethod` sans plus de précision reçoit la carte. `CheckoutService` l'utilise comme moyen de paiement par défaut.

`@Primary` fonctionne aussi sur une méthode `@Bean`. Il ne peut y avoir qu'un seul `@Primary` par type ; avec deux, on revient à l'ambiguïté.

> [!key-idea]
> `@Primary` est décidé par **celui qui offre** le bean. `@Qualifier`, lui, est décidé par **celui qui le demande**.
@describe: cardPayment et CheckoutService sont surlignés. Un paquet @Primary atteint le service depuis PaymentMethod.

## @step:qualifier — @Qualifier, listes et maps
Regarde le constructeur de `CheckoutService`, qui demande plusieurs choses du même type :

- `PaymentMethod defaultMethod` : le `@Primary`, la carte.
- `@Qualifier("cashPayment") PaymentMethod cash` : un précis, par nom. **`@Qualifier` l'emporte sur `@Primary`.**
- `List<PaymentMethod> all` : **tous** les beans de ce type (triés avec `@Order` ou `Ordered` s'ils en ont).
- `Map<String, PaymentMethod> byName` : tous, avec pour clé le **nom du bean**. Ainsi, `pay("Leo", "bizum", …)` choisit à l'exécution.

Comme la classe a **un seul constructeur**, `@Autowired` n'est pas nécessaire. Avec plusieurs constructeurs, tu marques celui que Spring doit utiliser.

> [!warning]
> `@Autowired` fonctionne aussi sur les setters et les champs. L'injection par champ est pratique mais cache les dépendances et exclut `final` ; à l'examen, la réponse « recommandée » est le constructeur.
@describe: CheckoutService et PaymentMethod sont surlignés. Un paquet List · Map voyage de l'interface vers le service : il reçoit tous les moyens de paiement.

## @step:optional — Les dépendances optionnelles
`LoyaltyProgram` est une interface que personne n'implémente encore. Si `CheckoutService` la demandait en simple paramètre, le démarrage échouerait avec `NoSuchBeanDefinitionException`.

Pour ce qui peut manquer, tu as plusieurs options :

- `Optional<LoyaltyProgram>` : arrive vide quand il n'y a pas de bean (c'est ce qu'utilise l'exemple).
- `@Autowired(required = false)` sur un setter ou un champ : il n'est pas appelé, ou reste `null`.
- `ObjectProvider<LoyaltyProgram>` : tu le résous au besoin, avec `getIfAvailable()`.
- `@Nullable` sur le paramètre.

> [!exam]
> Sur un constructeur ou une méthode à plusieurs paramètres, `required` s'applique **à tous à la fois**. Pour en rendre un seul optionnel, utilise `Optional`, `@Nullable` ou `ObjectProvider` sur ce paramètre.
@describe: L'interface LoyaltyProgram? apparaît, surlignée en orange ; un paquet vide voyage vers CheckoutService car aucun bean ne l'implémente.

## @step:request — Un paiement, de bout en bout
L'athlète paie 15 € avec Bizum : `POST /api/checkout?athlete=Leo&method=bizum&amount=15`.

`CheckoutService` vérifie dans le repository que Leo est membre, cherche `"bizum"` dans la map et appelle `charge()`. Sans `method`, il utiliserait la valeur par défaut, la carte `@Primary`.

Le test vérifie tout cela avec un contexte qui ne charge que `BoxScanConfig` et `CheckoutService` : le `@Primary`, le `@Qualifier`, la liste de trois, la map par nom et l'`Optional` vide.
@describe: L'athlète envoie method=bizum à CheckoutService, surligné, et l'appel charge() repart via l'interface PaymentMethod vers le moyen de paiement choisi.

## @step:recap — Récapitulatif
- **`@Component`** (ou `@Service`, `@Repository`, `@Controller`, `@Configuration`) + **`@ComponentScan`** = des beans sans écrire de `@Bean`.
- Le scan part du package de la classe annotée, sauf indication contraire, et s'affine avec des filtres.
- **Résolution** : type → `@Primary` → `@Qualifier` → nom du paramètre. Si rien ne départage, le démarrage échoue.
- **Plusieurs** : `List<T>` et `Map<String, T>`. **Aucun** : `Optional`, `required = false`, `ObjectProvider`.

> [!key-idea]
> Le scan trouve les beans ; les types, `@Primary` et `@Qualifier` décident comment ils sont câblés.
@describe: Vue finale : BoxScanConfig, CheckoutService, MembershipRepository, l'interface PaymentMethod et ses trois implémentations dans le contexte.
