---
title: Transactions
summary: "Renouveler un abonnement au box, ce sont deux écritures, prolonger l'abonnement et débiter le portefeuille, et elles passent ensemble ou pas du tout. Laisse @Transactional démarrer, valider et annuler pour toi, et découvre quelles exceptions provoquent un rollback, quels attributs il propose et comment le tester."
minutes: 15
level: intermediate
recap:
  intent: "Une transaction regroupe plusieurs opérations en une unité atomique : soit tout est validé, soit rien. Dans Spring, tu la déclares avec `@Transactional` ; un proxy démarre la transaction via le `PlatformTransactionManager`, appelle ta méthode et fait le commit, ou le rollback si une exception unchecked en sort."
  pieces:
    - "`PlatformTransactionManager` : l'abstraction (`DataSourceTransactionManager`/`JdbcTransactionManager`, `JpaTransactionManager`, `JtaTransactionManager`)"
    - "`@EnableTransactionManagement` : active `@Transactional` en Spring classique ; Spring Boot le fait tout seul"
    - "`@Transactional` sur une méthode ou une classe : `readOnly`, `isolation`, `timeout`, `propagation`, `rollbackFor`, `noRollbackFor`"
    - "`TransactionTemplate` et `TransactionStatus.setRollbackOnly()` : transactions programmatiques"
    - "Dans les tests, `@Transactional` fait un rollback à la fin ; `@Commit` ou `@Rollback(false)` pour valider"
  remember:
    - "ACID : atomicité, cohérence, isolation et durabilité"
    - "Par défaut, le rollback a lieu sur `RuntimeException` et `Error` ; sur les exceptions **checked**, il y a **commit**"
    - "`@Transactional` fonctionne via un **proxy** : il n'intercepte que les appels venant de l'extérieur, vers des méthodes publiques"
    - "`@Transactional` sur la classe s'applique à toutes ses méthodes publiques ; sur une méthode, il remplace celui de la classe"
    - "Niveaux d'isolation : `READ_UNCOMMITTED`, `READ_COMMITTED`, `REPEATABLE_READ`, `SERIALIZABLE` et `DEFAULT` (celui de la base)"
    - "Phénomènes qu'ils évitent : lectures sales (dirty reads), lectures non répétables (non-repeatable reads) et lectures fantômes (phantom reads)"
    - "Les repositories utilisent la connexion de la transaction courante : le manager la lie au thread"
  traps:
    - "Une exception checked n'annule **pas** la transaction : ce qui a été écrit est validé (sauf avec `rollbackFor`)"
    - "`this.method()` dans la même classe contourne le proxy : pas de transaction"
    - "`@Transactional` sur une méthode `private` (ou une classe sans proxy) est ignoré"
    - "`readOnly = true` est une **indication** pour le manager et le driver ; elle n'empêche pas les écritures dans tous les cas"
    - "Capturer l'exception dans la méthode transactionnelle sans la relancer provoque un commit"
  related:
    - tx-propagation
    - jdbc-template
    - aop-concepts
quiz:
  - q: Une méthode @Transactional lève une IOException (checked) après deux UPDATE. Que deviennent les modifications ?
    options:
      - Elles sont annulées, comme avec n'importe quelle exception
      - Elles sont validées, car par défaut seules RuntimeException et Error provoquent un rollback
      - Spring lève UnexpectedRollbackException
      - Elles restent en attente jusqu'à la transaction suivante
    answer: 1
    explain: C'est la règle par défaut (héritée d'EJB). Pour annuler aussi sur les exceptions checked, utilise @Transactional(rollbackFor = IOException.class) ou rollbackFor = Exception.class.
  - q: Qu'est-ce qui fait réellement fonctionner @Transactional sur un bean Spring ?
    options:
      - Un agent Java qui modifie le bytecode au chargement de la classe
      - Un proxy qui enveloppe le bean et délègue le début et la fin de la transaction au PlatformTransactionManager
      - Le driver JDBC, qui lit l'annotation
      - Un thread séparé qui surveille les méthodes
    answer: 1
    explain: Par défaut, Spring utilise l'AOP par proxy. Le proxy demande au manager de démarrer la transaction, appelle ta méthode et fait le commit ou le rollback. C'est pourquoi les appels internes et les méthodes privées ne sont pas transactionnels.
  - q: renewTwice() n'est pas @Transactional et appelle deux fois this.renew(), qui l'est. Le second appel échoue. Que reste-t-il en base ?
    options:
      - Rien ; Spring annule les deux renouvellements
      - Seulement le premier renouvellement
      - Le premier renouvellement en entier et aussi la première écriture du second, car il n'y avait pas de transaction
      - Spring échoue au démarrage à cause de l'appel interne
    answer: 2
    explain: this.renew() est un simple appel Java qui ne passe pas par le proxy ; il n'y a donc pas de transaction et chaque instruction est validée seule (auto-commit). Le test de l'exemple le prouve.
  - q: Quel niveau d'isolation évite les lectures sales, non répétables et fantômes ?
    options:
      - READ_UNCOMMITTED
      - READ_COMMITTED
      - REPEATABLE_READ
      - SERIALIZABLE
    answer: 3
    explain: READ_COMMITTED évite les lectures sales ; REPEATABLE_READ évite aussi les non répétables ; SERIALIZABLE évite en plus les fantômes, au prix de la concurrence. DEFAULT utilise le niveau par défaut de la base.
  - q: Un test avec @SpringBootTest et @Transactional insère une ligne. Que devient-elle à la fin du test ?
    options:
      - Elle est validée, comme en production
      - Elle est annulée automatiquement ; pour la valider, il faut @Commit ou @Rollback(false)
      - Cela dépend de la réussite ou de l'échec du test
      - Le test ne compile pas, @Transactional n'est pas valide dans les tests
    answer: 1
    explain: Le TestContext de Spring ouvre une transaction par test et, par défaut, l'annule à la fin. Ainsi, chaque test démarre avec les mêmes données.
  - q: Dans une application Spring Boot avec spring-boot-starter-jdbc, as-tu besoin de @EnableTransactionManagement pour que @Transactional fonctionne ?
    options:
      - Non ; l'auto-configuration de Boot active la gestion des transactions et crée le PlatformTransactionManager
      - Oui, toujours
      - Seulement si tu utilises JPA
      - Seulement dans les tests
    answer: 0
    explain: Spring Boot détecte un DataSource et enregistre un JdbcTransactionManager (un DataSourceTransactionManager) ainsi que l'infrastructure de @Transactional. En Spring classique, il te faut bien @EnableTransactionManagement et déclarer le manager.
---
## @step:problem — Deux écritures qui vont ensemble
Renouveler l'abonnement de Leo, ce sont **deux écritures** : ajouter des mois à son abonnement et retirer le prix de son portefeuille. Si la seconde échoue (solde insuffisant), la première **ne peut pas rester**.

`ManualTxRenewalService` le règle à la main : il demande une transaction au `PlatformTransactionManager`, fait les deux écritures, valide et, si quelque chose échoue, annule.

> [!problem]
> Deux lignes de logique métier enveloppées dans `getTransaction`, `commit`, `rollback` et un `try/catch`. Et pareil dans chaque service qui écrit en base.
@describe: Le contrôleur appelle renew() sur ManualTxRenewalService, surligné en rouge, qui demande getTransaction() au transaction manager, relié à la base.

## @step:tx-manager — PlatformTransactionManager : l'abstraction
Spring sépare **ce que** tu veux (une transaction) de **comment** chaque technologie le fait. La pièce clé est `PlatformTransactionManager`, avec une implémentation pour chaque cas :

- `DataSourceTransactionManager` / `JdbcTransactionManager` : JDBC (ce qu'utilise cet exemple).
- `JpaTransactionManager` : JPA/Hibernate.
- `JtaTransactionManager` : transactions distribuées (JTA).

Le manager désactive l'*auto-commit* de la connexion, **la lie au thread courant** (pour que `JdbcTemplate` et les repositories utilisent la même) et à la fin appelle `commit` ou `rollback`.

> [!spring]
> En Spring classique, tu dois déclarer un manager en `@Bean` et ajouter `@EnableTransactionManagement`. **Spring Boot le fait tout seul** quand il voit un `DataSource` : le test vérifie qu'il existe un `JdbcTransactionManager` et que le service est un proxy.
@describe: Le transaction manager, surligné, envoie setAutoCommit(false) à la base. En haut, le flux contrôleur, proxy et RenewalService ; en bas, les deux repositories.

## @step:transactional — @Transactional : déclaratif
Avec `@Transactional` sur `renew()`, le service ne garde que sa logique. Le reste est fait par un **proxy** (le même mécanisme que dans la leçon sur l'AOP) :

1. Le contrôleur appelle `renew()` sur le proxy.
2. Le proxy demande au manager de démarrer une transaction.
3. Il appelle ta méthode.
4. Si elle se termine, **commit** ; si elle lève une `RuntimeException` ou une `Error`, **rollback**.

`@Transactional` se pose sur une méthode ou sur la classe (et s'applique alors à toutes ses méthodes publiques) ; si les deux l'ont, celui de la méthode l'emporte.

> [!warning]
> Les pièges des proxies AOP s'appliquent ici : `this.renew()` depuis la même classe ne démarre **pas** de transaction, et sur les méthodes `private` l'annotation est ignorée. Le test `selfInvocationRunsWithoutATransaction` le prouve.
@describe: Le proxy de RenewalService et le service lui-même, surlignés : le service ne contient plus que les deux écritures.

## @step:request — Un renouvellement sans assez d'argent
Leo a 50 € et essaie de renouveler un mois (79 €) :

1. Le proxy démarre la transaction (`BEGIN`).
2. `extend()` ajoute un mois à son abonnement.
3. `debit()` ne trouve pas un solde suffisant et lève `InsufficientFundsException`, une `RuntimeException`.
4. Le proxy voit l'exception et fait un **rollback** : le mois ajouté disparaît.

Le test le vérifie : l'exception arrive à l'appelant, l'abonnement reste à 0 mois et le portefeuille à 50 €.
@describe: Des paquets parcourent le flux : renew(Leo) vers le proxy, BEGIN vers le manager, extend() vers le repository des abonnements et un debit() en échec vers celui du portefeuille ; enfin, ROLLBACK revient au manager. Le proxy et WalletRepository sont surlignés.

## @step:checked — Piège : les exceptions checked font un commit
`renewWithInvoice()` fait les deux écritures puis lève `InvoiceException`, une exception **checked**. Rollback ?

**Non.** La règle par défaut (héritée d'EJB) est :

- `RuntimeException` et `Error` → **rollback**.
- Exceptions checked → **commit** de ce qui a été fait.

Le test confirme qu'Ana a un mois de plus et 79 € de moins, alors que la méthode a levé une exception. Pour changer cela, `@Transactional(rollbackFor = InvoiceException.class)`, que tu verras dans la prochaine leçon.

> [!exam]
> C'est le piège le plus demandé sur les transactions, avec l'auto-invocation. Autre variante : si tu **captures** l'exception dans la méthode sans la relancer, le proxy n'en sait rien et fait un commit.
@describe: RenewalService, surligné, a levé une exception checked et pourtant le paquet COMMIT arrive au manager.

## @step:attributes — readOnly, isolation, timeout
`@Transactional` a des attributs pour régler la transaction :

- **`readOnly = true`** : une **indication** qu'il n'y aura pas d'écritures. Le manager et le driver peuvent optimiser (Hibernate saute le *dirty checking*), mais ce n'est pas une interdiction garantie.
- **`isolation`** : ce que les transactions concurrentes peuvent voir. `READ_UNCOMMITTED` (autorise les lectures sales), `READ_COMMITTED` (évite les sales), `REPEATABLE_READ` (évite aussi les non répétables), `SERIALIZABLE` (évite en plus les fantômes). `DEFAULT` utilise celui de la base.
- **`timeout`** : secondes avant que la transaction soit annulée.
- **`propagation`**, **`rollbackFor`** et **`noRollbackFor`** : dans la prochaine leçon.

> [!exam]
> Associe chaque niveau à ce qu'il **évite** : sale → non répétable → fantôme, dans cet ordre. Plus d'isolation, c'est moins de concurrence.
@describe: Le proxy et le manager, surlignés, échangent les attributs readOnly et isolation de la transaction.

## @step:programmatic — TransactionTemplate : programmatique
Parfois, tu veux la transaction autour d'un bout de code précis, ou décider du rollback sans lever d'exception. C'est à ça que sert **`TransactionTemplate`** (Spring Boot l'auto-configure) :

- `tx.execute(status -> { … })` démarre la transaction, exécute la lambda et valide.
- Si la lambda lève une exception unchecked, il fait un rollback.
- `status.setRollbackOnly()` marque la transaction pour un **rollback sans rien lever** : `tryRenew()` renvoie `false` et annule le mois déjà ajouté.

> [!key-idea]
> Déclaratif (`@Transactional`) dans 95 % des cas. Programmatique quand tu as besoin d'un contrôle fin dans une méthode.
@describe: TransactionTemplate, surligné à la place du proxy, envoie execute() au manager et setRollbackOnly() vers le service.

## @step:testing — Les transactions dans les tests
Un test annoté `@Transactional` (avec `@SpringBootTest`, `@DataJpaTest`, `@JdbcTest`…) s'exécute dans une transaction **annulée à la fin**. Chaque test démarre avec les mêmes données.

- `TestTransaction.isActive()` et `isFlaggedForRollback()` le montrent.
- Pour qu'un test **valide**, `@Commit` ou `@Rollback(false)`.
- `@JdbcTest` et `@DataJpaTest` sont transactionnels d'office.

> [!warning]
> Si le test est transactionnel, le service rejoint la transaction du test et tu **ne verras pas** son vrai commit ou rollback. C'est pourquoi `RenewalServiceTest` n'a pas `@Transactional` et réinitialise les données dans un `@BeforeEach`.
@describe: Il ne reste que le manager, les repositories et la base ; le manager, surligné, envoie ROLLBACK after test à la base.

## @step:recap — Récapitulatif
- **`PlatformTransactionManager`** abstrait la technologie ; Boot le crée et active `@Transactional`.
- **`@Transactional`** = proxy : démarre, appelle, valide ou annule.
- **Rollback par défaut** : `RuntimeException` et `Error` ; checked → commit.
- **Attributs** : `readOnly`, `isolation`, `timeout` (et `propagation`/`rollbackFor`, ensuite).
- **Programmatique** : `TransactionTemplate`, `setRollbackOnly()`.
- **Tests transactionnels** : rollback à la fin.

> [!key-idea]
> Si une transaction ne se comporte pas comme prévu, vérifie trois choses : est-on passé par le proxy ? quel type d'exception est sorti ? quelqu'un l'a-t-il capturée ?
@describe: Vue finale : contrôleur, proxy et RenewalService en haut ; le transaction manager et les deux repositories en bas, reliés à la base.
