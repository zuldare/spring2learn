---
title: Transacciones
summary: Renovar la cuota del box son dos escrituras, ampliar la membresía y cobrar del monedero, y van juntas o no van. Deja que @Transactional abra, confirme y deshaga por ti, y aprende qué excepciones deshacen, qué atributos tiene y cómo se prueba.
minutes: 15
level: intermediate
recap:
  intent: "Una transacción agrupa varias operaciones en una unidad atómica: o se confirman todas o ninguna. En Spring la declaras con `@Transactional`; un proxy abre la transacción a través del `PlatformTransactionManager`, llama a tu método y confirma, o deshace si sale una excepción no comprobada."
  pieces:
    - "`PlatformTransactionManager`: la abstracción (`DataSourceTransactionManager`/`JdbcTransactionManager`, `JpaTransactionManager`, `JtaTransactionManager`)"
    - "`@EnableTransactionManagement`: activa `@Transactional` en Spring a secas; Spring Boot lo hace solo"
    - "`@Transactional` en método o clase: `readOnly`, `isolation`, `timeout`, `propagation`, `rollbackFor`, `noRollbackFor`"
    - "`TransactionTemplate` y `TransactionStatus.setRollbackOnly()`: transacciones programáticas"
    - "En tests, `@Transactional` hace rollback al acabar; `@Commit` o `@Rollback(false)` para confirmar"
  remember:
    - "ACID: atomicidad, consistencia, aislamiento y durabilidad"
    - "Por defecto se hace rollback con `RuntimeException` y `Error`; con excepciones **comprobadas** se hace **commit**"
    - "`@Transactional` funciona con un **proxy**: solo intercepta llamadas que llegan desde fuera, a métodos públicos"
    - "`@Transactional` en la clase aplica a todos sus métodos públicos; en un método, gana al de la clase"
    - "Niveles de aislamiento: `READ_UNCOMMITTED`, `READ_COMMITTED`, `REPEATABLE_READ`, `SERIALIZABLE` y `DEFAULT` (el de la base de datos)"
    - "Fenómenos que evitan: lecturas sucias, lecturas no repetibles y lecturas fantasma"
    - "Los repositorios usan la conexión de la transacción en curso: el gestor la ata al hilo"
  traps:
    - "Una excepción comprobada **no** deshace la transacción: lo escrito se confirma (salvo `rollbackFor`)"
    - "`this.metodo()` dentro de la misma clase se salta el proxy: no hay transacción"
    - "`@Transactional` en un método `private` (o en una clase sin proxy) se ignora"
    - "`readOnly = true` es una **pista** para el gestor y el driver; no impide escribir en todos los casos"
    - "Capturar la excepción dentro del método transaccional y no relanzarla hace que se confirme"
  related:
    - tx-propagation
    - jdbc-template
    - aop-concepts
quiz:
  - q: Un método @Transactional lanza una IOException (comprobada) después de dos UPDATE. ¿Qué pasa con los cambios?
    options:
      - Se deshacen, como con cualquier excepción
      - Se confirman, porque por defecto solo RuntimeException y Error provocan rollback
      - Spring lanza UnexpectedRollbackException
      - Se quedan pendientes hasta la siguiente transacción
    answer: 1
    explain: Es la regla por defecto (heredada de EJB). Si quieres deshacer también con excepciones comprobadas, usa @Transactional(rollbackFor = IOException.class) o rollbackFor = Exception.class.
  - q: ¿Qué hace realmente posible que @Transactional funcione en un bean de Spring?
    options:
      - Un agente de Java que modifica el bytecode al cargar la clase
      - Un proxy que envuelve el bean y delega la apertura y cierre de la transacción en el PlatformTransactionManager
      - El driver JDBC, que lee la anotación
      - Un hilo aparte que vigila los métodos
    answer: 1
    explain: Por defecto Spring usa AOP con proxies. El proxy pide al gestor que abra la transacción, llama a tu método y confirma o deshace. Por eso las llamadas internas y los métodos privados no son transaccionales.
  - q: renewTwice() no es @Transactional y llama dos veces a this.renew(), que sí lo es. La segunda llamada falla. ¿Qué queda en la base de datos?
    options:
      - Nada; Spring deshace las dos renovaciones
      - Solo la primera renovación
      - La primera renovación completa y también la primera escritura de la segunda, porque no hubo transacción
      - Spring lanza un error al arrancar por la llamada interna
    answer: 2
    explain: this.renew() es una llamada Java normal que no pasa por el proxy, así que no hay transacción y cada sentencia se confirma sola (auto-commit). El test del ejemplo lo demuestra.
  - q: ¿Qué nivel de aislamiento evita las lecturas sucias, las no repetibles y las fantasma?
    options:
      - READ_UNCOMMITTED
      - READ_COMMITTED
      - REPEATABLE_READ
      - SERIALIZABLE
    answer: 3
    explain: READ_COMMITTED evita las lecturas sucias; REPEATABLE_READ, además, las no repetibles; SERIALIZABLE evita también las fantasma, a costa de concurrencia. DEFAULT usa el nivel por defecto de la base de datos.
  - q: Un test con @SpringBootTest y @Transactional inserta una fila. ¿Qué pasa con ella al terminar el test?
    options:
      - Se confirma, como en producción
      - Se deshace automáticamente; para confirmarla hay que usar @Commit o @Rollback(false)
      - Depende de si el test pasa o falla
      - El test no compila, @Transactional no vale en tests
    answer: 1
    explain: El TestContext de Spring abre una transacción por test y, por defecto, la deshace al final. Así cada test empieza con los mismos datos.
  - q: En una aplicación Spring Boot con spring-boot-starter-jdbc, ¿hace falta poner @EnableTransactionManagement para que @Transactional funcione?
    options:
      - No; la autoconfiguración de Boot activa la gestión de transacciones y crea el PlatformTransactionManager
      - Sí, siempre
      - Solo si usas JPA
      - Solo en los tests
    answer: 0
    explain: Spring Boot detecta un DataSource y registra un JdbcTransactionManager (un DataSourceTransactionManager) y la infraestructura de @Transactional. En Spring a secas sí necesitas @EnableTransactionManagement y declarar el gestor.
---
## @step:problem — Dos escrituras que van juntas
Renovar la cuota de Leo son **dos escrituras**: sumar meses a su membresía y restar el precio de su monedero. Si la segunda falla (no tiene saldo), la primera **no puede quedarse**.

`ManualTxRenewalService` lo resuelve a mano: pide una transacción al `PlatformTransactionManager`, hace las dos escrituras, confirma y, si algo falla, deshace.

> [!problem]
> Dos líneas de negocio envueltas en `getTransaction`, `commit`, `rollback` y un `try/catch`. Y lo mismo en cada servicio que escriba en la base de datos.
@describe: El controlador llama a renew() en ManualTxRenewalService, resaltado en rojo, que pide getTransaction() al gestor de transacciones conectado a la base de datos.

## @step:tx-manager — PlatformTransactionManager: la abstracción
Spring separa **qué** quieres (una transacción) de **cómo** se hace con cada tecnología. La pieza es `PlatformTransactionManager`, con implementaciones para cada caso:

- `DataSourceTransactionManager` / `JdbcTransactionManager`: JDBC (lo que usa este ejemplo).
- `JpaTransactionManager`: JPA/Hibernate.
- `JtaTransactionManager`: transacciones distribuidas (JTA).

El gestor desactiva el *auto-commit* de la conexión, la **ata al hilo** actual (así `JdbcTemplate` y los repositorios usan la misma) y al final hace `commit` o `rollback`.

> [!spring]
> En Spring a secas necesitas declarar un gestor como `@Bean` y poner `@EnableTransactionManagement`. **Spring Boot lo hace solo** al ver un `DataSource`: el test comprueba que hay un `JdbcTransactionManager` y que el servicio es un proxy.
@describe: El gestor de transacciones, resaltado, envía setAutoCommit(false) a la base de datos. Arriba, el flujo controlador, proxy y RenewalService; abajo, los dos repositorios.

## @step:transactional — @Transactional: declarativo
Con `@Transactional` en `renew()`, el servicio se queda solo con su lógica. Lo demás lo hace un **proxy** (el mismo mecanismo de la lección de AOP):

1. El controlador llama a `renew()` en el proxy.
2. El proxy pide al gestor que abra una transacción.
3. Llama a tu método.
4. Si termina bien, **commit**; si lanza una `RuntimeException` o un `Error`, **rollback**.

`@Transactional` vale en un método o en la clase (aplica a todos sus métodos públicos); si está en los dos, gana el del método.

> [!warning]
> Las trampas del proxy de AOP aplican aquí: `this.renew()` desde la misma clase **no** abre transacción, y en métodos `private` la anotación se ignora. El test `selfInvocationRunsWithoutATransaction` lo demuestra.
@describe: El proxy de RenewalService y el propio servicio, resaltados: el servicio ya solo contiene las dos escrituras.

## @step:request — Una renovación sin saldo
Leo tiene 50 € e intenta renovar un mes (79 €):

1. El proxy abre la transacción (`BEGIN`).
2. `extend()` suma un mes a su membresía.
3. `debit()` no encuentra saldo suficiente y lanza `InsufficientFundsException`, que es una `RuntimeException`.
4. El proxy ve la excepción y hace **`ROLLBACK`**: el mes sumado desaparece.

El test lo comprueba: la excepción llega al que llama, y la membresía sigue en 0 meses y el monedero en 50 €.
@describe: Los paquetes recorren el flujo: renew(Leo) al proxy, BEGIN al gestor, extend() al repositorio de membresías y debit() fallido al del monedero; al final vuelve ROLLBACK al gestor. El proxy y WalletRepository están resaltados.

## @step:checked — Trampa: las excepciones comprobadas confirman
`renewWithInvoice()` hace las dos escrituras y después lanza `InvoiceException`, una excepción **comprobada**. ¿Rollback?

**No.** La regla por defecto (heredada de EJB) es:

- `RuntimeException` y `Error` → **rollback**.
- Excepciones comprobadas → **commit** de lo que se haya hecho.

El test confirma que Ana tiene un mes más y 79 € menos, aunque el método lanzó una excepción. Para cambiarlo, `@Transactional(rollbackFor = InvoiceException.class)`, que verás en la siguiente lección.

> [!exam]
> Es la trampa más preguntada de transacciones, junto con la autollamada. Otra variante: si **capturas** la excepción dentro del método y no la relanzas, el proxy no se entera y confirma.
@describe: RenewalService, resaltado, ha lanzado una excepción comprobada y aun así el paquete COMMIT llega al gestor.

## @step:attributes — readOnly, isolation, timeout
`@Transactional` tiene atributos para ajustar la transacción:

- **`readOnly = true`**: una **pista** de que no habrá escrituras. El gestor y el driver pueden optimizar (Hibernate evita el *dirty checking*), pero no es una prohibición garantizada.
- **`isolation`**: qué pueden ver las transacciones concurrentes. `READ_UNCOMMITTED` (permite lecturas sucias), `READ_COMMITTED` (evita las sucias), `REPEATABLE_READ` (evita además las no repetibles), `SERIALIZABLE` (evita también las fantasma). `DEFAULT` usa el de la base de datos.
- **`timeout`**: segundos antes de deshacer la transacción.
- **`propagation`**, **`rollbackFor`** y **`noRollbackFor`**: en la siguiente lección.

> [!exam]
> Asocia cada nivel con lo que **evita**: sucia → no repetible → fantasma, en ese orden. Más aislamiento implica menos concurrencia.
@describe: El proxy y el gestor, resaltados, intercambian los atributos readOnly e isolation de la transacción.

## @step:programmatic — TransactionTemplate: programática
A veces quieres la transacción en un trozo de código concreto o decidir el rollback sin lanzar una excepción. Para eso está **`TransactionTemplate`** (Spring Boot lo autoconfigura):

- `tx.execute(status -> { … })` abre la transacción, ejecuta la lambda y confirma.
- Si la lambda lanza una excepción no comprobada, deshace.
- `status.setRollbackOnly()` marca la transacción para **rollback sin lanzar nada**: `tryRenew()` devuelve `false` y deshace el mes que ya había sumado.

> [!key-idea]
> Declarativa (`@Transactional`) para el 95 % de los casos. Programática cuando necesitas control fino dentro de un método.
@describe: TransactionTemplate, resaltado en lugar del proxy, envía execute() al gestor y setRollbackOnly() hacia el servicio.

## @step:testing — Transacciones en los tests
Un test anotado con `@Transactional` (con `@SpringBootTest`, `@DataJpaTest`, `@JdbcTest`…) se ejecuta dentro de una transacción que se **deshace al terminar**. Cada test empieza con los mismos datos.

- `TestTransaction.isActive()` y `isFlaggedForRollback()` lo muestran.
- Para que un test **confirme**, `@Commit` o `@Rollback(false)`.
- `@JdbcTest` y `@DataJpaTest` ya son transaccionales de serie.

> [!warning]
> Si el test es transaccional, el servicio se une a la transacción del test y **no verás** su commit o rollback real. Por eso `RenewalServiceTest` no lleva `@Transactional` y limpia los datos en un `@BeforeEach`.
@describe: Solo quedan el gestor, los repositorios y la base de datos; el gestor, resaltado, envía ROLLBACK after test a la base de datos.

## @step:recap — Resumen
- **`PlatformTransactionManager`** abstrae la tecnología; Boot lo crea y activa `@Transactional`.
- **`@Transactional`** = proxy: abre, llama, confirma o deshace.
- **Rollback por defecto**: `RuntimeException` y `Error`; comprobadas → commit.
- **Atributos**: `readOnly`, `isolation`, `timeout` (y `propagation`/`rollbackFor`, en la siguiente).
- **Programática**: `TransactionTemplate`, `setRollbackOnly()`.
- **Tests transaccionales**: rollback al acabar.

> [!key-idea]
> Si una transacción no se comporta como esperas, revisa tres cosas: ¿pasó por el proxy?, ¿qué tipo de excepción salió?, ¿alguien la capturó?
@describe: Vista final: controlador, proxy y RenewalService arriba; el gestor de transacciones y los dos repositorios debajo, conectados a la base de datos.
