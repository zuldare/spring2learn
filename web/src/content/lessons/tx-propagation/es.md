---
title: Propagación y rollback
summary: Si una reserva falla, el registro de auditoría debería quedarse; si fallan los puntos de fidelidad, la reserva no debería perderse. Decide qué pasa cuando un método transaccional llama a otro con la propagación, y afina el rollback con rollbackFor y noRollbackFor.
minutes: 15
level: advanced
recap:
  intent: "La propagación decide qué hace un método `@Transactional` cuando le llaman: unirse a la transacción en curso (`REQUIRED`), abrir una nueva e independiente (`REQUIRES_NEW`), crear un punto de guardado (`NESTED`) o exigir que haya o no haya transacción. `rollbackFor` y `noRollbackFor` cambian qué excepciones deshacen."
  pieces:
    - "`REQUIRED` (por defecto): se une a la existente o crea una"
    - "`REQUIRES_NEW`: suspende la existente y crea otra; confirma o deshace por su cuenta"
    - "`NESTED`: punto de guardado (*savepoint*) dentro de la existente; solo con JDBC (`DataSourceTransactionManager`)"
    - "`SUPPORTS` (se une si la hay), `NOT_SUPPORTED` (la suspende), `MANDATORY` (exige una), `NEVER` (prohíbe una)"
    - "`rollbackFor`/`rollbackForClassName` y `noRollbackFor`/`noRollbackForClassName`"
    - "`UnexpectedRollbackException`, `IllegalTransactionStateException`"
  remember:
    - "Con `REQUIRED`, todos los métodos comparten **una transacción física**: si cualquiera la marca para rollback, se deshace todo"
    - "Con `REQUIRES_NEW`, el interno confirma **antes** de volver; aunque el externo falle después, lo interno se queda"
    - "`NESTED` deshace solo hasta el savepoint; el externo puede seguir y confirmar"
    - "`MANDATORY` sin transacción y `NEVER` con transacción lanzan `IllegalTransactionStateException`"
    - "`rollbackFor = Exception.class` hace que también deshagan las excepciones comprobadas"
    - "La propagación también necesita el proxy: solo se aplica entre beans distintos"
  traps:
    - "Capturar en el externo la excepción de un interno `REQUIRED` no salva la transacción: ya está marcada *rollback-only* y el commit lanza `UnexpectedRollbackException`"
    - "`this.metodoRequiresNew()` desde la misma clase **no** abre una transacción nueva"
    - "`REQUIRES_NEW` usa otra conexión; si el pool es pequeño, puede agotarse"
    - "`NESTED` con JPA (`JpaTransactionManager`) no está soportado por defecto"
  related:
    - transactions
    - aop-advice
    - spring-data-jpa
quiz:
  - q: BookingService.book() es @Transactional y llama a AuditService.log(), que es @Transactional(propagation = REQUIRES_NEW). Después de llamar a log(), book() lanza una RuntimeException. ¿Qué queda en la base de datos?
    options:
      - Nada; se deshace todo
      - El registro de auditoría, porque se confirmó en su propia transacción; la reserva se deshace
      - La reserva y la auditoría
      - Solo la reserva
    answer: 1
    explain: REQUIRES_NEW suspende la transacción de book(), abre otra para log() y la confirma al volver. El rollback posterior de la transacción externa no afecta a algo que ya se confirmó.
  - q: book() (REQUIRED) llama a addPoints() (REQUIRED), que lanza una RuntimeException; book() la captura y sigue. ¿Qué pasa al terminar book()?
    options:
      - Se confirma la reserva, porque la excepción se capturó
      - Spring lanza UnexpectedRollbackException, porque la transacción compartida quedó marcada como rollback-only
      - Se confirman la reserva y los puntos
      - Se queda bloqueada hasta el timeout
    answer: 1
    explain: Las dos llamadas comparten una única transacción física. Cuando la excepción atraviesa el proxy de addPoints(), este la marca como rollback-only. Capturarla después no lo deshace, y al intentar confirmar, Spring avisa con UnexpectedRollbackException.
  - q: ¿Qué propagación crea un savepoint dentro de la transacción existente, de forma que un fallo interno solo deshace hasta ese punto?
    options:
      - REQUIRES_NEW
      - SUPPORTS
      - NESTED
      - MANDATORY
    answer: 2
    explain: NESTED usa savepoints de JDBC. Si el método interno falla, se vuelve al savepoint y el externo puede seguir. A diferencia de REQUIRES_NEW, lo interno solo se confirma si el externo confirma.
  - q: Llamas a un método con propagation = MANDATORY desde un código que no tiene ninguna transacción abierta. ¿Qué ocurre?
    options:
      - Spring abre una transacción nueva
      - Se ejecuta sin transacción
      - Lanza IllegalTransactionStateException
      - Lanza UnexpectedRollbackException
    answer: 2
    explain: MANDATORY exige una transacción en curso. Su opuesto, NEVER, lanza la misma excepción si sí la hay. SUPPORTS se adapta, y NOT_SUPPORTED suspende la existente.
  - q: Un método lanza InvoiceException (comprobada). ¿Cómo consigues que se deshaga la transacción?
    options:
      - No se puede; las comprobadas siempre confirman
      - "@Transactional(rollbackFor = InvoiceException.class)"
      - "@Transactional(noRollbackFor = RuntimeException.class)"
      - "@Transactional(propagation = REQUIRES_NEW)"
    answer: 1
    explain: rollbackFor añade excepciones (comprobadas o no) que provocan rollback. noRollbackFor hace lo contrario, por ejemplo una RuntimeException «suave» que no debe deshacer nada.
  - q: En BookingService, book() (REQUIRED) llama a this.selfAudit(), que lleva @Transactional(propagation = REQUIRES_NEW). Luego book() falla. ¿Se conserva la auditoría?
    options:
      - No; la llamada por this no pasa por el proxy, así que selfAudit() se ejecuta dentro de la transacción de book() y se deshace con ella
      - Sí, REQUIRES_NEW siempre crea una transacción nueva
      - Sí, pero solo si se usa CGLIB
      - Spring lanza una excepción al detectar la llamada interna
    answer: 0
    explain: Los atributos de @Transactional, incluida la propagación, los aplica el proxy. Una llamada interna no pasa por él. Para que funcione, selfAudit() tiene que estar en otro bean.
---
## @step:problem — La auditoría se va con la reserva
Cada intento de reserva debe quedar **auditado**, también si falla. `bookWithSharedAudit()` es `@Transactional` y llama a `audit.logRequired(...)` antes de comprobar el aforo.

Si la clase está llena, salta `ClassFullException`, el proxy hace rollback… y **el registro de auditoría desaparece también**. El test lo comprueba: cero reservas, cero auditorías.

> [!problem]
> La auditoría se ha unido a la transacción de la reserva y comparte su destino. Necesitas decidir **cómo se relacionan** las transacciones cuando un método transaccional llama a otro.
@describe: El atleta envía book(full) a BookingService, que llama a logRequired() en AuditService, resaltado; el ROLLBACK de la transacción #1 llega a la base de datos y se lleva las dos escrituras.

## @step:required — REQUIRED: todos en el mismo barco
`@Transactional` sin más usa **`propagation = REQUIRED`**:

- Si **ya hay** una transacción en curso, el método **se une** a ella.
- Si **no hay**, crea una nueva.

Por eso `logRequired()` escribe dentro de la transacción #1 de la reserva: hay **una sola transacción física**, y el commit o el rollback afecta a todo lo que se hizo en ella.

> [!key-idea]
> `REQUIRED` es lo que quieres casi siempre: un caso de uso, una transacción. El problema es cuando una parte **debe sobrevivir** al fallo del resto.
@describe: BookingService envía BEGIN a la transacción #1, resaltada, y AuditService se une a ella: las dos escrituras van en la misma transacción.

## @step:requires-new — REQUIRES_NEW: una transacción propia
Con `@Transactional(propagation = Propagation.REQUIRES_NEW)` en `logRequiresNew()`:

1. Spring **suspende** la transacción #1 de la reserva.
2. Abre la **transacción #2** (con otra conexión), inserta la auditoría y **confirma** al volver.
3. Reanuda la #1. Si después la reserva falla, solo se deshace la #1.

El test: cero reservas, **una** auditoría.

> [!warning]
> Cada `REQUIRES_NEW` ocupa **otra conexión** del pool mientras la externa espera suspendida. Con muchos niveles y un pool pequeño, puedes agotarlo.
@describe: BookingService llama a logRequiresNew(); AuditService abre y confirma la transacción #2, resaltada; la transacción #1 hace ROLLBACK por su cuenta.

## @step:rollback-only — Trampa: capturar no basta
`bookIgnoringLoyalty()` inserta la reserva y llama a `loyalty.addPoints()`, que es `REQUIRED` y lanza `LoyaltyDownException`. La reserva **captura** la excepción y sigue, pensando «ya daremos los puntos luego».

Pero al salir la excepción por el proxy de `addPoints()`, este **marca la transacción compartida como *rollback-only***. Cuando `bookIgnoringLoyalty()` termina y su proxy intenta confirmar, Spring lanza **`UnexpectedRollbackException`** y deshace todo.

> [!exam]
> Pregunta clásica. Con `REQUIRED`, el método interno no tiene transacción propia: cuando falla, «envenena» la de todos. Soluciones: no lanzar desde el interno, usar `REQUIRES_NEW` o `NESTED`, o dejar que la excepción se propague.
@describe: BookingService llama a addPoints(), que falla; LoyaltyService, resaltado, marca la transacción #1 como rollback-only.

## @step:nested — NESTED: un punto de guardado
`NESTED` crea un **savepoint** dentro de la transacción en curso:

- Si el método interno falla, se vuelve **al savepoint**: se deshacen solo los puntos.
- La transacción externa sigue viva y puede confirmar: la reserva se guarda.
- Si el externo falla después, se deshace **todo**, incluido lo del interno (a diferencia de `REQUIRES_NEW`).

> [!warning]
> `NESTED` necesita savepoints de JDBC: funciona con `DataSourceTransactionManager`/`JdbcTransactionManager`, pero no con `JpaTransactionManager` por defecto ni con JTA.
@describe: LoyaltyService, resaltado, envía SAVEPOINT a la transacción #1: su fallo solo deshace hasta ese punto.

## @step:strict — Las otras cuatro propagaciones
| Propagación | Hay transacción | No hay transacción |
|---|---|---|
| `REQUIRED` | se une | crea una |
| `REQUIRES_NEW` | la suspende y crea otra | crea una |
| `NESTED` | savepoint dentro | crea una |
| `SUPPORTS` | se une | sin transacción |
| `NOT_SUPPORTED` | la suspende | sin transacción |
| `MANDATORY` | se une | **`IllegalTransactionStateException`** |
| `NEVER` | **`IllegalTransactionStateException`** | sin transacción |

El test llama a `issueReceipt()` (`MANDATORY`) desde fuera y falla, y desde `bookAndIssueReceipt()`, dentro de una transacción, y funciona. `exportReport()` (`NEVER`) falla justo al revés.
@describe: StrictServices, resaltado, recibe de BookingService una llamada que cumple MANDATORY y otra que incumple NEVER.

## @step:rules — rollbackFor y noRollbackFor
Las reglas por defecto (rollback con `RuntimeException`/`Error`, commit con comprobadas) se ajustan con:

- **`rollbackFor = InvoiceException.class`**: una excepción comprobada que **sí** deshace.
- **`noRollbackFor = SoftWarningException.class`**: una `RuntimeException` que **no** deshace (aquí, un aviso de que falta firmar el *waiver*; la reserva se guarda igual).

También existen `rollbackForClassName` y `noRollbackForClassName`, con el nombre en texto. Una opción frecuente es `rollbackFor = Exception.class` para que deshaga cualquier excepción.

> [!exam]
> Las reglas se evalúan sobre la excepción que **sale del proxy**. Si la capturas dentro del método, no cuenta.
@describe: InvoiceService, resaltado en el lugar de BookingService, envía rollbackFor a la transacción #1: su excepción comprobada sí deshace.

## @step:self-call — Trampa: la propagación también necesita el proxy
`bookWithSelfAudit()` llama a `this.selfAudit()`, que lleva `REQUIRES_NEW`. Parece que la auditoría tendrá su propia transacción…

No: la llamada por `this` no pasa por el proxy, así que el atributo **se ignora**. `selfAudit()` escribe dentro de la transacción de la reserva y desaparece con su rollback. El test lo demuestra: cero auditorías.

> [!key-idea]
> La propagación solo funciona entre **beans distintos**. Por eso la auditoría vive en su propio `AuditService`.
@describe: BookingService, resaltado, solo tiene la transacción #1: la llamada interna no ha creado la segunda.

## @step:recap — Resumen
- **`REQUIRED`** (por defecto): unirse o crear; una transacción física compartida.
- **`REQUIRES_NEW`**: suspender y crear otra; confirma por su cuenta.
- **`NESTED`**: savepoint; solo JDBC.
- **`SUPPORTS`, `NOT_SUPPORTED`, `MANDATORY`, `NEVER`**: según haya o no transacción.
- **`rollbackFor` / `noRollbackFor`** cambian las reglas por defecto.
- **Trampas**: capturar un fallo de un `REQUIRED` interno → `UnexpectedRollbackException`; `this` ignora la propagación.

> [!key-idea]
> Antes de anotar, pregúntate: si esto falla, ¿qué tiene que sobrevivir?
@describe: Vista final: BookingService, AuditService y LoyaltyService con las dos transacciones físicas y la base de datos.
