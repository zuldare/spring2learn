---
title: "AOP : les types d'advice"
summary: Un paiement à la box a un avant, un après quand il réussit, un après quand il échoue et un « quoi qu'il arrive ». Chaque moment a son advice. Apprends les cinq, l'ordre dans lequel ils s'exécutent, ce que chacun peut faire et comment ordonner plusieurs aspects.
minutes: 14
level: intermediate
recap:
  intent: "Un advice est le code d'un aspect, et son type décide quand il s'exécute par rapport à la méthode : avant (`@Before`), après un retour normal (`@AfterReturning`), après une exception (`@AfterThrowing`), toujours (`@After`) ou en l'enveloppant (`@Around`). Seul `@Around` contrôle si la méthode s'exécute et ce qu'elle renvoie."
  pieces:
    - "`@Before` : avant ; ne peut empêcher l'appel qu'en levant une exception"
    - "`@AfterReturning(pointcut = …, returning = \"r\")` : après un retour normal ; voit le résultat"
    - "`@AfterThrowing(pointcut = …, throwing = \"ex\")` : après une exception ; voit l'exception mais ne l'arrête pas"
    - "`@After` : toujours, comme un `finally`"
    - "`@Around` + `ProceedingJoinPoint.proceed()` : enveloppe l'appel, peut changer les arguments, le résultat et les exceptions"
    - "`@Order(n)` (ou `Ordered`) sur la classe de l'aspect : précédence entre aspects"
  remember:
    - "Dans un même aspect, la précédence est `@Around` → `@Before` → `@After` → `@AfterReturning` → `@AfterThrowing`, mais `@After` s'exécute **après** `@AfterReturning`/`@AfterThrowing` (sémantique de `finally`)"
    - "Valeur de `@Order` plus basse = précédence plus haute = premier à l'entrée et dernier à la sortie"
    - "`@Around` doit renvoyer `Object` et **renvoyer le résultat de `proceed()`**"
    - "`@Around` peut appeler `proceed()` zéro, une ou plusieurs fois (retries) et avec d'autres arguments : `proceed(args)`"
    - "Les paramètres des advices sont liés par nom avec `args(...)`, `returning`, `throwing`, `@annotation(param)`"
    - "Un `JoinPoint` peut être le premier paramètre de n'importe quel advice ; `ProceedingJoinPoint`, seulement dans `@Around`"
  traps:
    - "Si un `@Around` ne renvoie pas ce que donne `proceed()`, l'appelant reçoit `null` (ou une erreur si le type est primitif)"
    - "Si un `@Around` n'appelle pas `proceed()`, la vraie méthode ne s'exécute jamais"
    - "`@AfterThrowing` n'avale pas l'exception : elle continue de se propager ; pour récupérer, il faut `@Around`"
    - "Le type du paramètre de `@AfterThrowing`/`@AfterReturning` filtre : s'il ne correspond pas, l'advice ne s'exécute pas"
    - "Si un `@Before` lève une exception, ni la méthode ni les advices `@After*` de cet aspect ne s'exécutent"
  related:
    - aop-concepts
    - transactions
    - tx-propagation
quiz:
  - q: Quel type d'advice peut empêcher la méthode de s'exécuter sans lever d'exception et renvoyer une autre valeur à la place ?
    options:
      - "@Before"
      - "@AfterReturning"
      - "@Around"
      - "@After"
    answer: 2
    explain: Seul @Around décide d'appeler ou non proceed(). Il peut s'en passer et renvoyer autre chose (une valeur en cache, par exemple). @Before ne peut l'empêcher qu'en levant une exception.
  - q: "Un @Around appelle `pjp.proceed();` mais se termine par `return null;`. La méthode interceptée renvoie un String. Que reçoit l'appelant ?"
    options:
      - Le String d'origine, Spring le récupère tout seul
      - "null"
      - Une erreur de compilation
      - Une chaîne vide
    answer: 1
    explain: C'est le @Around qui renvoie la valeur à l'appelant. S'il ne renvoie pas le résultat de proceed(), ce résultat est perdu. Avec un type primitif, renvoyer null provoque une exception à l'exécution.
  - q: La méthode lève CardDeclinedException et il y a un @AfterThrowing(throwing = "ex") avec un paramètre CardDeclinedException. Que devient l'exception ?
    options:
      - L'advice l'attrape et l'appelant reçoit null
      - L'advice ne s'exécute pas, car l'exception a déjà été levée
      - Spring l'enveloppe dans une AopInvocationException
      - L'advice s'exécute et l'exception continue de se propager jusqu'à l'appelant
    answer: 3
    explain: "@AfterThrowing sert à réagir (logger, alerter, traduire en en levant une autre), pas à récupérer. Pour l'avaler ou renvoyer une valeur par défaut, il faut @Around."
  - q: Dans un même aspect, il y a @Around, @Before, @AfterReturning et @After sur la même méthode, qui se termine normalement. Dans quel ordre s'exécutent-ils ?
    options:
      - "@Before → @Around → méthode → @After → @AfterReturning"
      - "@Around (entrée) → @Before → méthode → @AfterReturning → @After → @Around (sortie)"
      - "@Around (entrée) → @Before → méthode → @After → @AfterReturning → @Around (sortie)"
      - L'ordre n'est pas défini au sein d'un aspect
    answer: 1
    explain: Depuis Spring 5.2.7, l'ordre au sein d'un aspect est fixe. @After se comporte comme un finally, donc il s'exécute après @AfterReturning (ou @AfterThrowing). Le test de l'exemple vérifie cet ordre exact.
  - q: OuterAspect a @Order(1) et PaymentAspect @Order(2), et tous deux ont un @Around sur charge(). Lequel s'exécute en premier à l'entrée ?
    options:
      - OuterAspect, car la valeur la plus basse a la précédence la plus haute et enveloppe l'autre
      - PaymentAspect, car la valeur la plus haute gagne
      - Celui qui a été enregistré en premier comme bean
      - Les deux en même temps, sur des threads différents
    answer: 0
    explain: Précédence plus haute signifie plus à l'extérieur. Celui avec @Order(1) entre en premier et sort en dernier, comme les couches d'un oignon.
  - q: Dans quel advice peux-tu déclarer un paramètre ProceedingJoinPoint ?
    options:
      - Dans n'importe lequel
      - Seulement dans @Around
      - Seulement dans @Before et @After
      - Dans aucun ; seul JoinPoint existe
    answer: 1
    explain: ProceedingJoinPoint ajoute proceed(), qui n'a de sens que si l'advice enveloppe l'appel. Les autres types d'advice peuvent prendre un simple JoinPoint pour consulter la signature, les arguments ou l'objet cible.
---
## @step:problem — Quatre moments autour d'un paiement
Encaisser à la box implique plusieurs choses autour de la logique :

- **Avant** : vérifier que le montant est positif.
- **Si ça marche** : enregistrer l'envoi du reçu.
- **Si ça échoue** : lever une alerte.
- **Quoi qu'il arrive** : marquer l'opération comme terminée.

`ManualPaymentService` le fait avec un `if`, un `try`, un `catch` et un `finally` dans la méthode elle-même. Et il faudrait le répéter dans chaque méthode de paiement.

> [!problem]
> Chaque « moment » du `try/catch/finally` est une préoccupation transversale. L'AOP a un type d'advice pour chacun.
@describe: L'athlète envoie POST payment à PaymentController, qui appelle charge() sur ManualPaymentService, surligné en rouge.

## @step:before — @Before : avant la méthode
`@Before` s'exécute **avant** l'appel de la vraie méthode. Avec `args(athlete, amount)` dans le pointcut, Spring passe les arguments **par nom** comme paramètres de l'advice.

Ce qu'il peut faire et ce qu'il ne peut pas faire :

- Il peut lire les arguments et lever une exception. **Lever une exception est le seul moyen d'empêcher l'appel**.
- Il ne peut changer ni les arguments ni le résultat.

> [!exam]
> Si le `@Before` lève une exception, la méthode ne s'exécute pas, pas plus que les `@After`, `@AfterReturning` ou `@AfterThrowing` de cet aspect : l'exception sort avant de les atteindre. Le test `aBeforeAdviceThatThrowsStopsTheCall` le prouve.
@describe: Le proxy se trouve devant PaymentService ; en dessous, @Before, surligné, reçoit du proxy les arguments athlete et amount.

## @step:after — @AfterReturning, @AfterThrowing et @After
Trois types d'advice pour la sortie :

- **`@AfterReturning(returning = "receipt")`** : seulement si la méthode **se termine normalement**. Il reçoit le résultat mais ne peut pas le remplacer (il peut le modifier si l'objet est mutable).
- **`@AfterThrowing(throwing = "ex")`** : seulement si la méthode **lève une exception**. Le **type du paramètre filtre** : avec `CardDeclinedException ex`, les autres exceptions ne le déclenchent pas. L'exception **continue de se propager**.
- **`@After`** : **toujours**, succès ou échec, comme un `finally`. Il ne voit ni le résultat ni l'exception.

> [!warning]
> Le nom dans `returning`/`throwing` doit correspondre au nom du paramètre de la méthode. Sinon, le démarrage échoue.
@describe: @AfterReturning, @AfterThrowing et @After, surlignés à droite du proxy. Le paquet receipt voyage du proxy vers @AfterReturning.

## @step:around — @Around : le plus puissant
`@Around` **enveloppe** l'appel. Il reçoit un `ProceedingJoinPoint` et décide :

- **S'il** appelle la méthode (`pjp.proceed()`), **combien de fois** et **avec quels arguments** (`pjp.proceed(newArgs)`).
- **Ce qu'il renvoie** à l'appelant : le résultat de `proceed()` ou autre chose.
- **Ce qu'il fait des exceptions** : les laisser passer, les avaler ou les changer.

C'est pour ça que les transactions, le cache et les métriques l'utilisent. L'exemple chronomètre l'appel avec un `try/finally` autour de `proceed()`.

> [!exam]
> Deux erreurs classiques : **ne pas renvoyer** le résultat de `proceed()` (l'appelant reçoit `null`) et **ne pas appeler** `proceed()` (la méthode ne s'exécute pas). La règle : utilise l'advice le moins puissant qui fait le travail ; `@Around` seulement quand tu as vraiment besoin d'envelopper.
@describe: @Around, surligné à gauche, reçoit proceed() du proxy : c'est l'advice qui décide si et comment l'appel continue.

## @step:success — Un paiement qui réussit
`POST /api/payments?athlete=Ana&amount=79`. Le test compare la trace avec l'ordre exact :

`outer in` → `around in` → `before` → **`target`** → `afterReturning` → `after` → `around out` → `outer out`.

Remarque deux choses :

- Au sein d'un aspect, `@Around` entre avant `@Before`.
- `@After` vient **après** `@AfterReturning`. Depuis Spring 5.2.7, la précédence au sein d'un aspect est `@Around`, `@Before`, `@After`, `@AfterReturning`, `@AfterThrowing`, mais `@After`, étant un *finally*, s'exécute en dernier à la sortie.
@describe: Des paquets parcourent la chaîne : POST payment vers le contrôleur, charge() vers le proxy et du proxy vers le target, et receipt vers @AfterReturning.

## @step:failure — Un paiement qui échoue
La carte de Zoe est bloquée et la méthode lève `CardDeclinedException` :

`outer in` → `around in` → `before` → `target` → **`afterThrowing`** → `after` → `around out` → `outer out`.

Il n'y a pas d'`afterReturning`, et l'exception **atteint le contrôleur**, qui répond 402. `@AfterThrowing` s'est contenté d'observer.

> [!key-idea]
> `@AfterThrowing` pour réagir ; `@Around` (avec `try/catch`) pour récupérer.
@describe: @AfterThrowing et @After, surlignés : le paquet CardDeclined voyage du proxy vers @AfterThrowing et l'exception poursuit son chemin.

## @step:order — Plusieurs aspects : @Order
`OuterAspect` a aussi un `@Around` sur `charge()`. Avec plusieurs aspects sur la même méthode, l'ordre est fixé par **`@Order`** sur la classe de l'aspect (ou en implémentant `Ordered`) :

- **Valeur plus basse = précédence plus haute** = plus à l'extérieur : il entre **en premier** et sort **en dernier**.
- Sans `@Order`, l'ordre entre aspects n'est **pas défini**.

> [!exam]
> `@Order` se place sur la **classe** de l'aspect, pas sur les méthodes d'advice. Pour ordonner précisément deux advices du même type, mets-les dans des aspects séparés.
@describe: L'aspect externe avec @Order(1), surligné à gauche, reçoit le paquet @Order(1) du proxy : il enveloppe tous les autres advices.

## @step:retry — @Around appelle proceed() plusieurs fois
La passerelle de paiement est capricieuse : sur trois appels, les deux premiers tombent en timeout. `RetryAspect` règle ça sans toucher à `GatewayClient` :

- Il appelle `proceed()` dans une boucle.
- Si `TransientGatewayException` est levée, il réessaie, jusqu'à 3 fois.
- Au troisième échec, il relance l'exception.

Celui qui appelle `send()` reçoit `ok` et n'apprend jamais les deux échecs. Le test le vérifie en comptant 3 appels réels.

> [!spring]
> C'est ce que fait `@Retryable` (Spring Retry et, depuis Spring Framework 7, aussi un `@Retryable` dans le core), avec un `@Around` à l'intérieur.
@describe: Dans le proxy de GatewayClient, RetryAspect, surligné, appelle proceed() trois fois ; la passerelle répond timeout, timeout et ok.

## @step:recap — Récapitulatif
- **`@Before`** : avant ; n'empêche l'appel qu'en levant une exception.
- **`@AfterReturning`** : après un retour normal, voit le résultat. **`@AfterThrowing`** : après une exception, la voit et ne l'arrête pas. **`@After`** : toujours.
- **`@Around`** : enveloppe ; décide si, combien de fois et quoi renvoyer. Toujours `return pjp.proceed()`.
- **Ordre** : au sein d'un aspect, `Around` → `Before` → méthode → `AfterReturning`/`AfterThrowing` → `After`. Entre aspects, `@Order` (plus bas = plus à l'extérieur).

> [!key-idea]
> Choisis l'advice le plus faible qui résout ton problème : il est plus difficile de se tromper.
@describe: Vue finale : contrôleur, proxy et PaymentService en haut ; en dessous, les six advices, ceux d'entrée à gauche et ceux de sortie à droite.
