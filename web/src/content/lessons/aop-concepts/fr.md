---
title: "AOP : concepts et pointcuts"
summary: La ligne d'audit était copiée dans chaque méthode de chaque service de la box. Déplace-la dans un aspect, apprends le vocabulaire AOP que demande l'examen, comment lire les expressions de pointcut, et pourquoi un proxy JDK n'est pas un proxy CGLIB.
minutes: 15
level: intermediate
recap:
  intent: La programmation orientée aspect (AOP) sépare les préoccupations transversales (audit, sécurité, transactions, métriques) du code métier. Un aspect dit quoi faire (advice) et où (pointcut) ; Spring AOP l'applique à l'exécution en enveloppant les beans dans des proxies.
  pieces:
    - "`@Aspect` + `@Component` : la classe qui contient les advices (sans `@Component`, le scan ne la trouve pas)"
    - "`@EnableAspectJAutoProxy` : active les aspects avec Spring seul ; Spring Boot le fait tout seul"
    - "`@Pointcut(\"expression\")` sur une méthode vide : un pointcut nommé réutilisable"
    - "Désignateurs : `execution`, `within`, `@annotation`, `args`, `bean`, `this`, `target`, `@within`"
    - "`JoinPoint` : donne accès à `getSignature()`, `getArgs()`, `getTarget()`, `getThis()`"
  remember:
    - "Vocabulaire : **join point** (un point d'exécution, dans Spring toujours l'exécution d'une méthode), **pointcut** (expression qui choisit des join points), **advice** (le code qui s'exécute), **aspect** (pointcut + advice), **target** (objet réel), **proxy** (enveloppe), **weaving** (application des aspects)"
    - "Spring AOP fait le weaving **à l'exécution** avec des proxies ; AspectJ complet peut le faire à la compilation ou au chargement"
    - "`execution([modifiers] returnType [type.]method(params) [throws])` : `*` = n'importe quoi dans un segment ; `..` = n'importe quel nombre de paramètres ou de sous-packages"
    - "Les pointcuts se combinent avec `&&`, `||` et `!`"
    - "Avec une interface, Spring seul crée un **proxy JDK** (implémente les interfaces) ; sans interface, **CGLIB** (sous-classe). Spring Boot utilise toujours CGLIB par défaut"
  traps:
    - "Les appels internes (`this.method()`) ne passent pas par le proxy : l'advice ne s'exécute pas"
    - "Les méthodes `private` ou `final` (et les classes `final` avec CGLIB) ne peuvent pas être interceptées"
    - "Avec un proxy JDK, le bean n'est pas de la classe concrète : `getBean(MembershipService.class)` échoue ; demande-le par son interface"
    - "`@Aspect` n'est pas un stéréotype : sans `@Component` (ou un `@Bean`), l'aspect n'existe pas"
    - "Spring AOP n'intercepte que les beans Spring ; un objet créé avec `new` n'a pas de proxy"
  related:
    - aop-advice
    - bean-lifecycle
    - transactions
quiz:
  - q: Dans la terminologie AOP, qu'est-ce qu'un pointcut ?
    options:
      - Le code qui s'exécute avant ou après la méthode
      - Une expression qui sélectionne les join points où s'applique un advice
      - L'objet réel derrière le proxy
      - Le processus d'application des aspects
    answer: 1
    explain: L'advice est le quoi (le code), le pointcut est le où (l'expression), l'aspect les réunit et le weaving est le processus qui les applique. Dans Spring AOP, les join points sont toujours des exécutions de méthodes.
  - q: "Quelles méthodes sélectionne execution(* com.box.service.*.*(..)) ?"
    options:
      - N'importe quelle méthode, avec n'importe quel type de retour et n'importe quels paramètres, de n'importe quelle classe du package com.box.service (sans sous-packages)
      - Seulement les méthodes sans paramètres de com.box.service
      - N'importe quelle méthode de com.box.service et de tous ses sous-packages
      - Seulement les méthodes qui renvoient void
    answer: 0
    explain: Le premier * est le type de retour ; service.* est n'importe quelle classe du package ; le * suivant est n'importe quelle méthode et (..) n'importe quel nombre de paramètres. Inclure les sous-packages demanderait service..*.*(..).
  - q: bookBoth() appelle this.book() deux fois. Un @Before s'applique à toutes les méthodes publiques du service. Combien de fois l'advice s'exécute-t-il quand le contrôleur appelle bookBoth() ?
    options:
      - Trois, une par méthode
      - Une, seulement pour bookBoth() ; les appels via this ne passent pas par le proxy
      - Jamais
      - Deux, seulement pour les appels à book()
    answer: 1
    explain: Le contrôleur parle au proxy, qui exécute l'advice et délègue à l'objet réel. Dans l'objet réel, this.book() est un simple appel Java qui ne repasse pas par le proxy.
  - q: Dans une application Spring sans Boot et avec @EnableAspectJAutoProxy, MembershipService implémente l'interface Renewals et un aspect l'intercepte. Que se passe-t-il avec getBean(MembershipService.class) ?
    options:
      - Il renvoie le proxy, car c'est une sous-classe de MembershipService
      - Il renvoie l'objet réel sans proxy
      - Il renvoie null
      - Il lève NoSuchBeanDefinitionException ; le proxy JDK implémente Renewals mais n'est pas un MembershipService
    answer: 3
    explain: Par défaut (proxyTargetClass = false), si le bean implémente une interface, Spring crée un proxy dynamique JDK, qui n'implémente que ces interfaces. Avec proxyTargetClass = true, ou dans Spring Boot, c'est CGLIB qui est utilisé et ça fonctionnerait.
  - q: Quelle affirmation sur Spring AOP est FAUSSE ?
    options:
      - Il applique les aspects à l'exécution au moyen de proxies
      - Il n'intercepte que les exécutions de méthodes des beans Spring
      - Il peut intercepter l'accès aux champs et l'exécution des constructeurs
      - Il utilise la syntaxe de pointcut d'AspectJ
    answer: 2
    explain: Intercepter des champs ou des constructeurs exige AspectJ complet (weaving à la compilation ou au chargement). Spring AOP utilise la syntaxe et les annotations d'AspectJ, mais seulement pour des exécutions de méthodes à travers un proxy.
  - q: Une classe est annotée avec @Aspect mais pas avec @Component, et aucun @Bean ne l'enregistre. Que se passe-t-il ?
    options:
      - Spring la détecte quand même lors du scan
      - L'aspect n'est pas appliqué, car ce n'est pas un bean
      - Le démarrage échoue
      - Il ne s'applique qu'aux beans du même package
    answer: 1
    explain: "@Aspect est traité par l'auto-proxy creator, mais seulement sur des beans existants. @Aspect n'est pas méta-annoté avec @Component, donc le scan l'ignore."
---
## @step:problem — La même ligne dans chaque méthode
L'audit : la box veut enregistrer chaque opération de ses services (qui a réservé, qui a annulé, qui a renouvelé). La première version ajoute une ligne `audit.add(...)` **au début de chaque méthode**.

Ça fonctionne, mais cette ligne se répète dans `book`, dans `cancel`, dans `MembershipService`, dans `PaymentService`… et elle se mélange à la logique métier.

> [!problem]
> L'audit est une **préoccupation transversale** (cross-cutting concern) : elle traverse de nombreuses classes qui n'ont rien d'autre en commun. Comme la sécurité, les transactions ou les métriques.
@describe: L'athlète envoie POST booking au contrôleur, qui appelle book() sur LoggingBookingService, surligné en rouge : l'audit est mélangé à la logique métier.

## @step:vocabulary — Le vocabulaire de l'AOP
L'AOP déplace ce code ailleurs. Avant tout code, le vocabulaire (il tombe à l'examen presque mot pour mot) :

- **Join point** : un point de l'exécution où tu peux intervenir. Dans Spring AOP, toujours **l'exécution d'une méthode**.
- **Pointcut** : une expression qui **choisit** des join points (« toutes les méthodes publiques des services »).
- **Advice** : le **code** qui s'exécute à ces points, et quand (avant, après, autour).
- **Aspect** : le module qui réunit pointcuts et advices.
- **Target** : l'objet réel, `BookingService`, qui n'a plus que de la logique métier.
- **Proxy** : l'objet que Spring place devant le target pour exécuter les advices.
- **Weaving** : le processus d'application des aspects. Spring le fait **à l'exécution, avec des proxies**.

> [!key-idea]
> Advice = quoi et quand. Pointcut = où. Aspect = les deux ensemble.
@describe: Dans le contexte, le contrôleur, le proxy BookingService et le target BookingService ; en dessous, AuditAspect. Le proxy et l'aspect sont surlignés.

## @step:aspect — Un aspect avec @Aspect
`AuditAspect` est une classe ordinaire avec deux annotations :

- **`@Aspect`** : elle contient des advices.
- **`@Component`** : elle doit être un bean. `@Aspect` n'est **pas** un stéréotype, donc sans `@Component` (ou un `@Bean`) le scan ne l'enregistre pas.

Sa méthode `audit(JoinPoint jp)` porte **`@Before(...)`** : elle s'exécutera avant chaque méthode qui correspond au pointcut. Le `JoinPoint` lui dit quelle méthode (`getSignature()`) et avec quels arguments (`getArgs()`).

> [!spring]
> Avec Spring seul, il te faut **`@EnableAspectJAutoProxy`** sur une classe de configuration. Spring Boot l'active tout seul dès qu'il trouve AspectJ dans le classpath (ici, `spring-boot-starter-aspectj`).
@describe: AuditAspect, surligné, envoie add() à AuditLog. Au-dessus, le flux contrôleur, proxy et BookingService.

## @step:pointcuts — Les pointcuts nommés
Tu peux écrire l'expression dans `@Before`, mais mieux vaut la **nommer** avec `@Pointcut` sur une méthode vide et la réutiliser :

- `serviceLayer()` : `execution(public * com.spring2learn.box.aop.service.*Service.*(..))`.
- `tracked()` : `@annotation(com.spring2learn.box.aop.Tracked)`, toute méthode portant cette annotation.
- `serviceCallFor(athlete)` : combine avec `&&` et **lie** le premier argument avec `args(athlete, ..)`.

Les advices les référencent par leur nom complet : `@Before("com.spring2learn.box.aop.aspect.BoxPointcuts.serviceLayer()")`.
@describe: BoxPointcuts, surligné, envoie serviceLayer() à AuditAspect : l'aspect utilise le pointcut nommé.

## @step:expressions — Lire une expression execution
L'anatomie : `execution(modifiers? return declaring-type?.method(params) throws?)`. Les parties marquées `?` sont optionnelles.

- `*` = n'importe quoi dans **un** segment (un type, un nom, un package).
- `..` = **n'importe quel nombre** : de paramètres dans `(..)`, de sous-packages dans `com.box..*`.
- `(String, String)` exige exactement ces paramètres ; `(String)` ne correspond pas à une méthode à deux paramètres.

Autres désignateurs courants : `within(package..*)` (tout ce qu'il y a dans un package), `@annotation(Annotation)`, `bean(*Service)` (par nom de bean, Spring uniquement), `args(...)`, `this(Type)` (le proxy) et `target(Type)` (l'objet réel).

> [!exam]
> Le test vérifie chaque expression avec `AspectJExpressionPointcut.matches(...)`. À l'examen, on te donnera des expressions de ce genre en te demandant si une méthode donnée correspond. Fais attention au type de retour, aux packages (`.*` contre `..*`) et aux paramètres.
@describe: BoxPointcuts reste surligné pendant que le code montre quelles méthodes correspondent à chaque expression.

## @step:request — La requête passe par le proxy
Suis `POST /api/bookings` :

1. Le contrôleur appelle `book()`… sur le **proxy** (c'est ce que Spring lui a injecté).
2. Le proxy voit que `book` correspond à `serviceLayer()` et exécute le **`@Before`** : la ligne est enregistrée.
3. Le proxy appelle `book()` sur le **target**, qui renvoie la réservation.

Le test confirme le résultat, la ligne d'audit et que le bean est un proxy **CGLIB** : `BookingService` n'implémente aucune interface, donc Spring crée une sous-classe.
@describe: Des paquets parcourent la chaîne : POST booking vers le contrôleur, book() vers le proxy, @Before vers AuditAspect et book() du proxy vers le target BookingService.

## @step:self-invocation — Piège : this contourne le proxy
`bookBoth()` appelle `this.book()` deux fois. Depuis le contrôleur, le proxy intercepte `bookBoth()` et l'advice s'exécute **une fois**.

Mais les deux appels internes ont lieu **dans le target** : `this` est l'objet réel, pas le proxy, donc l'advice **ne s'exécute pas** pour eux.

> [!exam]
> C'est le piège numéro un de l'AOP (et de `@Transactional`, `@Cacheable`, `@Async`…). Les méthodes `private` et `final` ne sont pas interceptées non plus, ni les objets créés avec `new` hors du conteneur.
@describe: Le paquet bookBoth() va du proxy à BookingService, surligné : les appels internes à book() restent dans le target.

## @step:jdk-cglib — Proxy JDK ou proxy CGLIB
`MembershipService`, lui, implémente une interface, `Renewals`. Avec Spring seul (`proxyTargetClass = false`, la valeur par défaut de `@EnableAspectJAutoProxy`) :

- Avec une interface → **proxy dynamique JDK** : un nouvel objet qui **implémente les mêmes interfaces** mais n'étend pas ta classe.
- Sans interface → **CGLIB** : une **sous-classe** de ta classe.

Conséquence : `getBean(MembershipService.class)` **échoue** (le proxy n'est pas un `MembershipService`) et tu dois le demander en tant que `Renewals`. En outre, le `JoinPoint` indique la méthode de l'interface (`Renewals.renew`).

> [!exam]
> Spring Boot fixe `spring.aop.proxy-target-class=true` par défaut : **toujours CGLIB**, avec ou sans interface. C'est pour ça que dans Boot tu peux injecter la classe concrète (`BootProxyTest` le vérifie).
@describe: Le contrôleur envoie renew() au proxy JDK, surligné avec l'interface Renewals : le proxy et MembershipService implémentent Renewals, mais le proxy n'est pas un MembershipService.

## @step:recap — Récapitulatif
- **L'AOP** sépare les préoccupations transversales : aspect = pointcut (où) + advice (quoi et quand).
- **Spring AOP** = des proxies à l'exécution, uniquement pour les exécutions de méthodes des beans.
- **`@Aspect` + `@Component`**, et `@EnableAspectJAutoProxy` hors de Boot.
- **`execution(...)`** : `*` un segment, `..` n'importe quel nombre.
- **Pièges** : `this`, `private`/`final`, et proxy JDK (Spring) contre CGLIB (Boot).

> [!key-idea]
> Si quelque chose de « magique » ne se produit pas quand ta méthode est appelée, demande-toi d'abord si l'appel est passé par le proxy.
@describe: Vue finale : contrôleur, proxy et BookingService en haut ; AuditAspect avec ses pointcuts et l'AuditLog en dessous.
