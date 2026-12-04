---
title: Propagation et rollback
summary: "Si une réservation échoue, l'enregistrement d'audit doit rester ; si les points de fidélité échouent, la réservation ne doit pas être perdue. Décide de ce qui se passe quand une méthode transactionnelle en appelle une autre grâce à la propagation, et affine le rollback avec rollbackFor et noRollbackFor."
minutes: 15
level: advanced
recap:
  intent: "La propagation décide de ce que fait une méthode `@Transactional` quand on l'appelle : rejoindre la transaction courante (`REQUIRED`), en ouvrir une nouvelle indépendante (`REQUIRES_NEW`), créer un savepoint (`NESTED`) ou exiger qu'il y ait, ou qu'il n'y ait pas, de transaction. `rollbackFor` et `noRollbackFor` changent les exceptions qui provoquent un rollback."
  pieces:
    - "`REQUIRED` (par défaut) : rejoint celle qui existe ou en crée une"
    - "`REQUIRES_NEW` : suspend celle qui existe et en crée une autre ; commit ou rollback de son côté"
    - "`NESTED` : un savepoint dans celle qui existe ; JDBC uniquement (`DataSourceTransactionManager`)"
    - "`SUPPORTS` (rejoint s'il y en a une), `NOT_SUPPORTED` (la suspend), `MANDATORY` (en exige une), `NEVER` (l'interdit)"
    - "`rollbackFor`/`rollbackForClassName` et `noRollbackFor`/`noRollbackForClassName`"
    - "`UnexpectedRollbackException`, `IllegalTransactionStateException`"
  remember:
    - "Avec `REQUIRED`, toutes les méthodes partagent **une seule transaction physique** : si l'une d'elles la marque pour rollback, tout est annulé"
    - "Avec `REQUIRES_NEW`, l'interne fait son commit **avant** de rendre la main ; même si l'externe échoue ensuite, le travail interne reste"
    - "`NESTED` annule seulement jusqu'au savepoint ; l'externe peut continuer et valider"
    - "`MANDATORY` sans transaction et `NEVER` avec une transaction lèvent `IllegalTransactionStateException`"
    - "`rollbackFor = Exception.class` fait aussi annuler sur les exceptions checked"
    - "La propagation a besoin du proxy elle aussi : elle ne s'applique qu'entre beans différents"
  traps:
    - "Capturer dans la méthode externe l'exception d'une méthode interne `REQUIRED` ne sauve pas la transaction : elle est déjà marquée *rollback-only* et le commit lève `UnexpectedRollbackException`"
    - "`this.requiresNewMethod()` depuis la même classe n'ouvre **pas** de nouvelle transaction"
    - "`REQUIRES_NEW` utilise une autre connexion ; avec un petit pool, il peut s'épuiser"
    - "`NESTED` avec JPA (`JpaTransactionManager`) n'est pas supporté par défaut"
  related:
    - transactions
    - aop-advice
    - spring-data-jpa
quiz:
  - q: BookingService.book() est @Transactional et appelle AuditService.log(), qui est @Transactional(propagation = REQUIRES_NEW). Après l'appel à log(), book() lève une RuntimeException. Que reste-t-il en base ?
    options:
      - Rien ; tout est annulé
      - L'enregistrement d'audit, car il a été validé dans sa propre transaction ; la réservation est annulée
      - La réservation et l'audit
      - Seulement la réservation
    answer: 1
    explain: REQUIRES_NEW suspend la transaction de book(), en ouvre une autre pour log() et la valide au retour. Le rollback ultérieur de la transaction externe n'affecte pas ce qui est déjà validé.
  - q: book() (REQUIRED) appelle addPoints() (REQUIRED), qui lève une RuntimeException ; book() la capture et continue. Que se passe-t-il quand book() se termine ?
    options:
      - La réservation est validée, car l'exception a été capturée
      - Spring lève UnexpectedRollbackException, car la transaction partagée a été marquée rollback-only
      - La réservation et les points sont validés
      - Tout se bloque jusqu'au timeout
    answer: 1
    explain: Les deux appels partagent une seule transaction physique. Quand l'exception traverse le proxy de addPoints(), celui-ci la marque rollback-only. La capturer ensuite n'y change rien et, au moment du commit, Spring le signale avec UnexpectedRollbackException.
  - q: Quelle propagation crée un savepoint dans la transaction existante, pour qu'un échec interne n'annule que jusqu'à ce point ?
    options:
      - REQUIRES_NEW
      - SUPPORTS
      - NESTED
      - MANDATORY
    answer: 2
    explain: NESTED utilise les savepoints JDBC. Si la méthode interne échoue, on revient au savepoint et l'externe peut continuer. Contrairement à REQUIRES_NEW, le travail interne n'est validé que si l'externe est validée.
  - q: Tu appelles une méthode avec propagation = MANDATORY depuis du code qui n'a aucune transaction ouverte. Que se passe-t-il ?
    options:
      - Spring ouvre une nouvelle transaction
      - Elle s'exécute sans transaction
      - Elle lève IllegalTransactionStateException
      - Elle lève UnexpectedRollbackException
    answer: 2
    explain: MANDATORY exige une transaction en cours. Son contraire, NEVER, lève la même exception s'il y en a une. SUPPORTS s'adapte, et NOT_SUPPORTED suspend celle qui existe.
  - q: Une méthode lève InvoiceException (checked). Comment faire annuler la transaction ?
    options:
      - Impossible ; les exceptions checked font toujours un commit
      - "@Transactional(rollbackFor = InvoiceException.class)"
      - "@Transactional(noRollbackFor = RuntimeException.class)"
      - "@Transactional(propagation = REQUIRES_NEW)"
    answer: 1
    explain: rollbackFor ajoute des exceptions (checked ou non) qui provoquent un rollback. noRollbackFor fait l'inverse, par exemple pour une RuntimeException « douce » qui ne doit rien annuler.
  - q: Dans BookingService, book() (REQUIRED) appelle this.selfAudit(), annotée @Transactional(propagation = REQUIRES_NEW). Ensuite, book() échoue. L'audit est-il conservé ?
    options:
      - Non ; l'appel via this ne passe pas par le proxy, donc selfAudit() s'exécute dans la transaction de book() et est annulée avec elle
      - Oui, REQUIRES_NEW crée toujours une nouvelle transaction
      - Oui, mais seulement avec CGLIB
      - Spring lève une exception quand il détecte l'appel interne
    answer: 0
    explain: "Les attributs de @Transactional, propagation comprise, sont appliqués par le proxy. Un appel interne ne passe pas par lui. Pour que cela fonctionne, selfAudit() doit vivre dans un autre bean."
---
## @step:problem — L'audit coule avec la réservation
Chaque tentative de réservation doit être **auditée**, même quand elle échoue. `bookWithSharedAudit()` est `@Transactional` et appelle `audit.logRequired(...)` avant de vérifier les places disponibles.

Si le cours est complet, `ClassFullException` est levée, le proxy fait un rollback… et **l'enregistrement d'audit disparaît aussi**. Le test le vérifie : zéro réservation, zéro audit.

> [!problem]
> L'audit a rejoint la transaction de la réservation et partage son sort. Tu dois décider **comment les transactions se relient** quand une méthode transactionnelle en appelle une autre.
@describe: L'athlète envoie book(full) à BookingService, qui appelle logRequired() sur AuditService, surligné ; le ROLLBACK de la transaction #1 atteint la base et emporte les deux écritures.

## @step:required — REQUIRED : tous dans le même bateau
Un `@Transactional` sans attribut utilise **`propagation = REQUIRED`** :

- S'il y a **déjà** une transaction en cours, la méthode la **rejoint**.
- S'il n'y en a **pas**, elle en crée une nouvelle.

C'est pourquoi `logRequired()` écrit dans la transaction #1 de la réservation : il y a **une seule transaction physique**, et le commit ou le rollback affecte tout ce qui y a été fait.

> [!key-idea]
> `REQUIRED` est presque toujours ce que tu veux : un cas d'usage, une transaction. Le problème, c'est quand une partie **doit survivre** à l'échec du reste.
@describe: BookingService envoie BEGIN à la transaction #1, surlignée, et AuditService la rejoint : les deux écritures vont dans la même transaction.

## @step:requires-new — REQUIRES_NEW : une transaction à soi
Avec `@Transactional(propagation = Propagation.REQUIRES_NEW)` sur `logRequiresNew()` :

1. Spring **suspend** la transaction #1 de la réservation.
2. Il ouvre la **transaction #2** (avec une autre connexion), insère l'audit et **valide** au retour.
3. Il reprend la #1. Si la réservation échoue ensuite, seule la #1 est annulée.

Le test : zéro réservation, **un** audit.

> [!warning]
> Chaque `REQUIRES_NEW` occupe **une autre connexion du pool** pendant que l'externe attend, suspendue. Avec beaucoup de niveaux et un petit pool, tu peux l'épuiser.
@describe: BookingService appelle logRequiresNew() ; AuditService ouvre et valide la transaction #2, surlignée ; la transaction #1 est annulée de son côté.

## @step:rollback-only — Piège : capturer ne suffit pas
`bookIgnoringLoyalty()` insère la réservation et appelle `loyalty.addPoints()`, qui est `REQUIRED` et lève `LoyaltyDownException`. La réservation **capture** l'exception et continue, en se disant « on donnera les points plus tard ».

Mais quand l'exception sort du proxy de `addPoints()`, le proxy **marque la transaction partagée comme *rollback-only***. Quand `bookIgnoringLoyalty()` se termine et que son proxy tente le commit, Spring lève **`UnexpectedRollbackException`** et annule tout.

> [!exam]
> Question classique. Avec `REQUIRED`, la méthode interne n'a pas de transaction à elle : quand elle échoue, elle « empoisonne » celle de tout le monde. Solutions : ne pas lever d'exception depuis la méthode interne, utiliser `REQUIRES_NEW` ou `NESTED`, ou laisser l'exception se propager.
@describe: BookingService appelle addPoints(), qui échoue ; LoyaltyService, surligné, marque la transaction #1 comme rollback-only.

## @step:nested — NESTED : un savepoint
`NESTED` crée un **savepoint** dans la transaction courante :

- Si la méthode interne échoue, on revient **au savepoint** : seuls les points sont annulés.
- La transaction externe reste vivante et peut valider : la réservation est enregistrée.
- Si l'externe échoue ensuite, **tout** est annulé, y compris le travail interne (contrairement à `REQUIRES_NEW`).

> [!warning]
> `NESTED` a besoin des savepoints JDBC : il fonctionne avec `DataSourceTransactionManager`/`JdbcTransactionManager`, mais pas avec `JpaTransactionManager` par défaut ni avec JTA.
@describe: LoyaltyService, surligné, envoie SAVEPOINT à la transaction #1 : son échec n'annule que jusqu'à ce point.

## @step:strict — Les quatre autres propagations
| Propagation | Transaction existante | Pas de transaction |
|---|---|---|
| `REQUIRED` | la rejoint | en crée une |
| `REQUIRES_NEW` | la suspend et en crée une autre | en crée une |
| `NESTED` | savepoint à l'intérieur | en crée une |
| `SUPPORTS` | la rejoint | sans transaction |
| `NOT_SUPPORTED` | la suspend | sans transaction |
| `MANDATORY` | la rejoint | **`IllegalTransactionStateException`** |
| `NEVER` | **`IllegalTransactionStateException`** | sans transaction |

Le test appelle `issueReceipt()` (`MANDATORY`) depuis l'extérieur et ça échoue, puis depuis `bookAndIssueReceipt()`, dans une transaction, et ça marche. `exportReport()` (`NEVER`) échoue dans le cas inverse.
@describe: StrictServices, surligné, reçoit de BookingService un appel qui respecte MANDATORY et un autre qui enfreint NEVER.

## @step:rules — rollbackFor et noRollbackFor
Les règles par défaut (rollback sur `RuntimeException`/`Error`, commit sur les checked) s'ajustent avec :

- **`rollbackFor = InvoiceException.class`** : une exception checked qui **provoque** un rollback.
- **`noRollbackFor = SoftWarningException.class`** : une `RuntimeException` qui ne provoque **pas** de rollback (ici, un avertissement indiquant que la décharge n'est pas encore signée ; la réservation est enregistrée quand même).

Il existe aussi `rollbackForClassName` et `noRollbackForClassName`, avec le nom en texte. Un choix courant est `rollbackFor = Exception.class` pour que toute exception annule.

> [!exam]
> Les règles s'évaluent sur l'exception qui **sort du proxy**. Si tu la captures dans la méthode, elle ne compte pas.
@describe: InvoiceService, surligné à la place de BookingService, envoie rollbackFor à la transaction #1 : son exception checked provoque bien un rollback.

## @step:self-call — Piège : la propagation a aussi besoin du proxy
`bookWithSelfAudit()` appelle `this.selfAudit()`, qui a `REQUIRES_NEW`. On dirait que l'audit aura sa propre transaction…

Non : l'appel via `this` ne passe pas par le proxy, donc l'attribut **est ignoré**. `selfAudit()` écrit dans la transaction de la réservation et disparaît avec son rollback. Le test le prouve : zéro audit.

> [!key-idea]
> La propagation ne fonctionne qu'entre **beans différents**. C'est pourquoi l'audit vit dans son propre `AuditService`.
@describe: BookingService, surligné, n'a que la transaction #1 : l'appel interne n'a pas créé la seconde.

## @step:recap — Récapitulatif
- **`REQUIRED`** (par défaut) : rejoindre ou créer ; une seule transaction physique partagée.
- **`REQUIRES_NEW`** : suspendre et en créer une autre ; commit de son côté.
- **`NESTED`** : savepoint ; JDBC uniquement.
- **`SUPPORTS`, `NOT_SUPPORTED`, `MANDATORY`, `NEVER`** : selon qu'une transaction existe ou non.
- **`rollbackFor` / `noRollbackFor`** changent les règles par défaut.
- **Pièges** : capturer l'échec d'une interne `REQUIRED` → `UnexpectedRollbackException` ; `this` ignore la propagation.

> [!key-idea]
> Avant d'annoter, demande-toi : si ça échoue, qu'est-ce qui doit survivre ?
@describe: Vue finale : BookingService, AuditService et LoyaltyService avec les deux transactions physiques et la base.
