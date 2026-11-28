---
title: Tests con Spring
summary: Cada test de la clasificación del box creaba su propio contexto de Spring a mano. Distingue tests unitarios de integración, deja que el TestContext de Spring cree, inyecte y cachee el contexto, y controla perfiles, propiedades, datos SQL y rollback desde anotaciones.
minutes: 14
level: intermediate
recap:
  intent: "El *TestContext framework* de Spring gestiona el `ApplicationContext` de los tests de integración: lo crea a partir de la configuración que declaras, inyecta beans en la clase de test, lo **cachea** para reutilizarlo entre clases con la misma configuración y aplica transacciones, scripts SQL, perfiles y propiedades mediante anotaciones."
  pieces:
    - "`@ExtendWith(SpringExtension.class)` + `@ContextConfiguration(classes = …)` = `@SpringJUnitConfig(…)`"
    - "`@SpringJUnitWebConfig` para contextos web (`WebApplicationContext`)"
    - "`@ActiveProfiles`, `@TestPropertySource(properties = …, locations = …)`"
    - "`@Sql(scripts, executionPhase)`, `@SqlConfig`, `@SqlGroup`"
    - "`@Transactional` en tests (rollback por defecto), `@Commit`, `@Rollback`, `@BeforeTransaction`/`@AfterTransaction`"
    - "`@DirtiesContext(classMode, methodMode)`"
  remember:
    - "Test **unitario**: una clase aislada, dependencias simuladas (Mockito), sin Spring. Test de **integración**: varias piezas reales juntas, con contexto de Spring"
    - "El contexto se **cachea** y se reutiliza entre clases de test con la misma clave: clases de configuración, perfiles, propiedades, inicializadores…"
    - "Cambiar perfiles o propiedades crea **otra** entrada en la caché (otro contexto, más lento)"
    - "`@DirtiesContext` marca el contexto como sucio: se cierra y el siguiente test obtiene uno nuevo"
    - "Sin clases en `@ContextConfiguration`, Spring busca clases `static` anidadas anotadas con `@Configuration`"
    - "`@Sql` se ejecuta por defecto **antes** de cada método, dentro de la transacción del test si la hay"
    - "`@TestPropertySource` tiene más prioridad que el resto de fuentes de propiedades"
  traps:
    - "Un test con `@Transactional` deshace los cambios al terminar, también los del `@Sql`"
    - "`@DirtiesContext` en exceso mata la caché y dispara el tiempo de los tests"
    - "Un test que necesita arrancar Spring para probar una regla de negocio suele indicar que falta un test unitario"
    - "`@ContextConfiguration` solo no basta en JUnit 5: hace falta la `SpringExtension` (o usar `@SpringJUnitConfig`)"
  related:
    - boot-test
    - transactions
    - properties-profiles
quiz:
  - q: ¿Qué es @SpringJUnitConfig(LeaderboardConfig.class)?
    options:
      - Un alias de @SpringBootTest
      - La combinación de @ExtendWith(SpringExtension.class) y @ContextConfiguration(classes = LeaderboardConfig.class)
      - Una anotación de JUnit 5 que no depende de Spring
      - Una forma de crear mocks de todos los beans
    answer: 1
    explain: Es una anotación compuesta. La SpringExtension integra el TestContext framework con JUnit 5 y @ContextConfiguration dice qué configuración cargar. No arranca nada de Spring Boot.
  - q: Dos clases de test usan exactamente la misma configuración, perfiles y propiedades. ¿Cuántos contextos crea Spring?
    options:
      - Uno; se cachea y se reutiliza
      - Dos, uno por clase
      - Uno por método de test
      - Depende del orden alfabético
    answer: 0
    explain: El TestContext framework guarda los contextos en una caché estática (por JVM) cuya clave incluye la configuración, los perfiles activos, las propiedades de test, etc. Misma clave, mismo contexto.
  - q: ¿Para qué sirve @DirtiesContext?
    options:
      - Para limpiar la base de datos después de cada test
      - Para desactivar la caché de contextos globalmente
      - Para indicar que el test ha modificado el contexto, de forma que se cierre y el siguiente test use uno nuevo
      - Para hacer rollback de la transacción
    answer: 2
    explain: Si un test cambia el estado de un bean singleton (o el contexto), el siguiente podría verse afectado. @DirtiesContext lo evita a costa de recrear el contexto. Se puede aplicar a la clase o al método, antes o después.
  - q: Un método de test lleva @Sql("/fran-results.sql") y @Transactional. ¿Qué pasa con las filas insertadas por el script al terminar el test?
    options:
      - Se quedan en la base de datos
      - Se borran con un DELETE automático
      - El test falla porque @Sql y @Transactional son incompatibles
      - Se deshacen, porque el script se ejecuta dentro de la transacción del test, que hace rollback
    answer: 3
    explain: Por defecto, @Sql se ejecuta antes del método y dentro de la transacción gestionada por el test. Al hacer rollback, se deshace todo. Con @Commit se conservarían.
  - q: ¿Qué caracteriza a un test unitario frente a uno de integración?
    options:
      - El unitario siempre usa @SpringBootTest
      - El unitario prueba una clase aislada, sustituyendo sus dependencias por dobles (por ejemplo mocks de Mockito), sin arrancar Spring
      - El unitario necesita una base de datos real
      - No hay diferencia en Spring
    answer: 1
    explain: Los unitarios son rápidos y precisos; los de integración comprueban que las piezas reales encajan (configuración, base de datos, transacciones). Necesitas los dos.
  - q: Una clase de test usa @SpringJUnitConfig sin indicar clases. ¿De dónde saca Spring la configuración?
    options:
      - De las clases static anidadas anotadas con @Configuration dentro de la clase de test
      - De application.properties
      - Escanea todo el classpath
      - Falla siempre
    answer: 0
    explain: Si @ContextConfiguration no tiene classes ni locations, Spring busca clases de configuración anidadas estáticas. Es útil para tests con una configuración pequeña y propia.
---
## @step:problem — Un contexto hecho a mano en cada test
`ManualContextTest` prueba la clasificación del box así:

1. Crea un `AnnotationConfigApplicationContext` a mano.
2. Activa el perfil, registra la configuración y lo arranca.
3. Busca el servicio con `getBean`.
4. Lo cierra al terminar.

Funciona, pero se repite en cada test y, sobre todo, **arranca un contexto nuevo cada vez**. Con cientos de tests, el tiempo se dispara.

> [!problem]
> Montar y desmontar el contexto no es lo que quieres probar. Y la mayoría de tests podrían compartir el mismo contexto.
@describe: JUnit llama a un contexto creado a mano, resaltado en rojo, que se construye, arranca y cierra en cada test.

## @step:unit — Primero: ¿necesitas Spring?
No todos los tests necesitan contexto. **`LeaderboardServiceUnitTest`** prueba `LeaderboardService` **aislado**:

- El repositorio es un **mock de Mockito**: `mock(ResultRepository.class)`.
- `when(...).thenReturn(...)` prepara respuestas; `verify(..., never())` comprueba interacciones.
- `new LeaderboardService(mock, clock, 3)`: Java puro, milisegundos.

Gracias a la inyección por constructor, la clase se prueba sin Spring. Esto es un **test unitario**. Un **test de integración** comprueba que varias piezas reales encajan: la configuración, la base de datos, las transacciones. Para eso sí hace falta Spring.

> [!key-idea]
> Muchos unitarios rápidos para la lógica; menos tests de integración para el cableado. El examen pregunta por la diferencia.
@describe: JUnit llama a podium("Fran") en LeaderboardService, que consulta a un mock de ResultRepository; los dos están resaltados y no hay contexto de Spring.

## @step:junit-config — @SpringJUnitConfig y la SpringExtension
Para los de integración, el **TestContext framework** de Spring hace el trabajo:

- **`@ExtendWith(SpringExtension.class)`** conecta Spring con JUnit 5.
- **`@ContextConfiguration(classes = LeaderboardConfig.class)`** dice qué configuración cargar.
- **`@SpringJUnitConfig(LeaderboardConfig.class)`** junta las dos.

El `TestContextManager` crea el contexto (o lo saca de la caché) y **inyecta** en la clase de test lo que pidas con `@Autowired`, como en cualquier bean.

> [!exam]
> En JUnit 5, `@ContextConfiguration` sola **no** hace nada: falta la extensión. Para web existe `@SpringJUnitWebConfig`. Nada de esto es Spring Boot: funciona con Spring a secas.
@describe: JUnit pasa @SpringJUnitConfig a la SpringExtension, que pide al TestContextManager preparar el test; los dos están resaltados.

## @step:cache — La caché de contextos
Arrancar un contexto es caro, así que el framework los **cachea** (en memoria, durante toda la ejecución de la JVM de tests):

- La **clave** es la configuración completa: clases, perfiles activos, propiedades de test, inicializadores, *customizers*…
- Otra clase de test con **la misma clave** recibe **el mismo contexto**, ya arrancado.

`FirstCachedTest` y `SecondCachedTest` usan la misma configuración. Un bean cuenta cuántas veces se creó y los dos tests ven `1`.

> [!warning]
> Cada combinación distinta de perfiles o propiedades crea **otra** entrada en la caché. Agrupa tus tests por configuración para no arrancar contextos de más.
@describe: La caché de contextos, resaltada, devuelve el contexto #1 ya creado: misma clave, se reutiliza.

## @step:dirties — @DirtiesContext: tirar el contexto
Si un test **modifica** el estado del contexto (un singleton con datos, una propiedad cambiada…), los siguientes podrían verse afectados. **`@DirtiesContext`** marca el contexto como sucio: se cierra y se saca de la caché, y el siguiente test recibe **uno nuevo**.

En `DirtiesContextTest`, el primer método escribe en un bean compartido y lleva `@DirtiesContext`; el segundo recibe un bean vacío y el contador de contextos es `2`.

Se puede poner en la clase o en el método, y elegir cuándo (`classMode`, `methodMode`: antes o después).

> [!exam]
> `@DirtiesContext` es la herramienta para el estado compartido, pero cada uso cuesta un arranque de contexto. Úsalo poco.
@describe: Aparece el contexto #2, resaltado: después de @DirtiesContext, la caché crea uno nuevo.

## @step:profiles — @ActiveProfiles y @TestPropertySource
Dos anotaciones para ajustar el contexto del test:

- **`@ActiveProfiles("test")`**: activa perfiles. Aquí elige el reloj fijo (`@Profile("test")`), para que el título no dependa de la fecha de hoy.
- **`@TestPropertySource(properties = "leaderboard.size=2")`**: añade propiedades con **la máxima prioridad**. También acepta `locations = "classpath:test.properties"`.

Las dos forman parte de la **clave de la caché**: un test con otros perfiles u otras propiedades usa otro contexto.
@describe: El TestContextManager envía a la caché, resaltada, la clave formada por las clases, los perfiles y las propiedades.

## @step:sql — @Sql y rollback
Para preparar datos, **`@Sql("/fran-results.sql")`** ejecuta un script **antes** del método (con `executionPhase = AFTER_TEST_METHOD`, después).

Con **`@Transactional`** en el test, el script y todo lo que haga el test van en una transacción que se **deshace** al terminar. Por eso el segundo test encuentra la tabla vacía.

> [!spring]
> Para la transacción del test, el framework usa el `PlatformTransactionManager` del contexto (aquí, un `DataSourceTransactionManager` declarado en `LeaderboardConfig`). `@Commit` o `@Rollback(false)` la confirman.
@describe: El script fran-results.sql, resaltado, inserta datos en el contexto #1 y, al acabar el test, se hace ROLLBACK.

## @step:nested — Configuración anidada
`DirtiesContextTest` lleva `@SpringJUnitConfig` **sin clases**. ¿De dónde sale la configuración?

De la clase **`static` anidada** anotada con `@Configuration`. Si `@ContextConfiguration` no indica `classes` ni `locations`, Spring busca configuraciones anidadas en la clase de test. Es cómodo para tests con una configuración pequeña y exclusiva.

> [!exam]
> La clase anidada tiene que ser **`static`**. Y si indicas `classes`, las anidadas se ignoran.
@describe: El TestContextManager, resaltado, recibe la configuración de una clase static anidada en el propio test.

## @step:recap — Resumen
- **Unitario** (Mockito, sin Spring) frente a **integración** (contexto real).
- **`@SpringJUnitConfig`** = `SpringExtension` + `@ContextConfiguration`; los beans se inyectan en el test.
- **Caché de contextos** por clave (clases, perfiles, propiedades…); **`@DirtiesContext`** la invalida.
- **`@ActiveProfiles`**, **`@TestPropertySource`** (máxima prioridad).
- **`@Sql`** + **`@Transactional`** → datos preparados y rollback.
- Sin clases: **configuración `static` anidada**.

> [!key-idea]
> Un buen test de integración se escribe con anotaciones; el TestContext framework se encarga del ciclo de vida del contexto.
@describe: Vista final: JUnit, la SpringExtension, el TestContextManager y la caché con sus dos contextos; abajo, el test unitario con su mock y el script SQL.
