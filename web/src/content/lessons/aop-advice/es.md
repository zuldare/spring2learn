---
title: "AOP: tipos de advice"
summary: Un cobro en el box tiene un antes, un después si va bien, un después si falla y un «pase lo que pase». Cada momento tiene su advice. Aprende los cinco, en qué orden se ejecutan, qué puede hacer cada uno y cómo ordenar varios aspectos.
minutes: 14
level: intermediate
recap:
  intent: "Un advice es el código de un aspecto, y su tipo decide cuándo se ejecuta respecto al método: antes (`@Before`), al volver bien (`@AfterReturning`), al lanzar (`@AfterThrowing`), siempre (`@After`) o envolviéndolo (`@Around`). Solo `@Around` controla si el método se ejecuta y qué devuelve."
  pieces:
    - "`@Before`: antes; solo puede impedir la llamada lanzando una excepción"
    - "`@AfterReturning(pointcut = …, returning = \"r\")`: tras volver bien; ve el resultado"
    - "`@AfterThrowing(pointcut = …, throwing = \"ex\")`: tras lanzar; ve la excepción pero no la para"
    - "`@After`: siempre, como un `finally`"
    - "`@Around` + `ProceedingJoinPoint.proceed()`: envuelve la llamada, puede cambiar argumentos, resultado y excepciones"
    - "`@Order(n)` (u `Ordered`) en la clase del aspecto: precedencia entre aspectos"
  remember:
    - "Dentro de un aspecto la precedencia es `@Around` → `@Before` → `@After` → `@AfterReturning` → `@AfterThrowing`, pero `@After` se ejecuta **después** de `@AfterReturning`/`@AfterThrowing` (semántica de `finally`)"
    - "Menor valor de `@Order` = más precedencia = primero al entrar y último al salir"
    - "`@Around` debe devolver `Object` y **devolver el resultado de `proceed()`**"
    - "`@Around` puede llamar a `proceed()` cero, una o varias veces (reintentos) y con otros argumentos: `proceed(args)`"
    - "Los parámetros del advice se enlazan por nombre con `args(...)`, `returning`, `throwing`, `@annotation(param)`"
    - "Un `JoinPoint` puede ser el primer parámetro de cualquier advice; `ProceedingJoinPoint`, solo en `@Around`"
  traps:
    - "Si un `@Around` no devuelve lo que da `proceed()`, el que llama recibe `null` (o un error si el tipo es primitivo)"
    - "Si un `@Around` no llama a `proceed()`, el método real nunca se ejecuta"
    - "`@AfterThrowing` no se traga la excepción: sigue propagándose; para recuperarse hace falta `@Around`"
    - "El tipo del parámetro de `@AfterThrowing`/`@AfterReturning` filtra: si no coincide, el advice no se ejecuta"
    - "Si un `@Before` lanza, no se ejecutan ni el método ni los `@After*` de ese aspecto"
  related:
    - aop-concepts
    - transactions
    - tx-propagation
quiz:
  - q: ¿Qué tipo de advice puede impedir que se ejecute el método sin lanzar una excepción y devolver otro valor en su lugar?
    options:
      - "@Before"
      - "@AfterReturning"
      - "@Around"
      - "@After"
    answer: 2
    explain: Solo @Around decide si llama a proceed(). Puede no llamarlo y devolver otra cosa (por ejemplo, un valor de caché). @Before solo puede impedirlo lanzando una excepción.
  - q: "Un @Around hace `pjp.proceed();` pero termina con `return null;`. El método interceptado devuelve un String. ¿Qué recibe el que llama?"
    options:
      - El String original, Spring lo recupera solo
      - "null"
      - Una excepción en tiempo de compilación
      - Una cadena vacía
    answer: 1
    explain: El @Around es quien devuelve el valor al que llama. Si no devuelve el resultado de proceed(), ese resultado se pierde. Con un tipo primitivo, devolver null provoca una excepción en tiempo de ejecución.
  - q: El método lanza CardDeclinedException y hay un @AfterThrowing(throwing = "ex") con parámetro CardDeclinedException. ¿Qué pasa con la excepción?
    options:
      - El advice la captura y el que llama recibe null
      - El advice no se ejecuta, porque la excepción ya se ha lanzado
      - Spring la envuelve en una AopInvocationException
      - El advice se ejecuta y la excepción sigue propagándose hacia el que llama
    answer: 3
    explain: "@AfterThrowing es para reaccionar (registrar, alertar, traducir lanzando otra), no para recuperarse. Si quieres tragártela o devolver un valor por defecto, necesitas @Around."
  - q: Dentro de un mismo aspecto hay @Around, @Before, @AfterReturning y @After sobre el mismo método, que termina bien. ¿En qué orden se ejecutan?
    options:
      - "@Before → @Around → método → @After → @AfterReturning"
      - "@Around (entrada) → @Before → método → @AfterReturning → @After → @Around (salida)"
      - "@Around (entrada) → @Before → método → @After → @AfterReturning → @Around (salida)"
      - El orden no está definido dentro de un aspecto
    answer: 1
    explain: Desde Spring 5.2.7 el orden dentro de un aspecto es fijo. @After actúa como un finally, así que se ejecuta después de @AfterReturning (o de @AfterThrowing). El test del ejemplo comprueba este orden exacto.
  - q: OuterAspect tiene @Order(1) y PaymentAspect @Order(2), y los dos tienen un @Around sobre charge(). ¿Cuál se ejecuta primero al entrar?
    options:
      - OuterAspect, porque el valor más bajo tiene más precedencia y envuelve al otro
      - PaymentAspect, porque el valor más alto gana
      - El que se registró antes como bean
      - Los dos a la vez, en hilos distintos
    answer: 0
    explain: Más precedencia significa más exterior. El de @Order(1) entra el primero y sale el último, como las capas de una cebolla.
  - q: ¿En qué advice puedes declarar un parámetro ProceedingJoinPoint?
    options:
      - En cualquiera
      - Solo en @Around
      - Solo en @Before y @After
      - En ninguno; solo existe JoinPoint
    answer: 1
    explain: ProceedingJoinPoint añade proceed(), que solo tiene sentido cuando el advice envuelve la llamada. Los demás advices pueden recibir un JoinPoint normal para consultar firma, argumentos u objeto destino.
---
## @step:problem — Cuatro momentos alrededor de un cobro
Cobrar en el box tiene varias cosas alrededor de la lógica:

- **Antes**: validar que el importe es positivo.
- **Si va bien**: registrar el recibo enviado.
- **Si falla**: lanzar una alerta.
- **Pase lo que pase**: marcar la operación como terminada.

`ManualPaymentService` lo hace con un `if`, un `try`, un `catch` y un `finally` en el propio método. Y habría que repetirlo en cada método de cobro.

> [!problem]
> Cada «momento» del `try/catch/finally` es una preocupación transversal. AOP tiene un tipo de advice para cada uno.
@describe: El atleta envía POST payment a PaymentController, que llama a charge() en ManualPaymentService, resaltado en rojo.

## @step:before — @Before: antes del método
`@Before` se ejecuta **antes** de llamar al método real. Con `args(athlete, amount)` en el pointcut, Spring le pasa los argumentos **por nombre** como parámetros del advice.

Lo que puede y no puede hacer:

- Puede leer argumentos y lanzar una excepción. **Lanzar es la única forma de impedir la llamada**.
- No puede cambiar los argumentos ni el resultado.

> [!exam]
> Si el `@Before` lanza, el método no se ejecuta y tampoco los `@After`, `@AfterReturning` ni `@AfterThrowing` del mismo aspecto: la excepción sale antes de llegar a ellos. El test `aBeforeAdviceThatThrowsStopsTheCall` lo demuestra.
@describe: Delante de PaymentService está su proxy; debajo, @Before, resaltado, recibe del proxy los argumentos athlete y amount.

## @step:after — @AfterReturning, @AfterThrowing y @After
Tres advices para la salida:

- **`@AfterReturning(returning = "receipt")`**: solo si el método **vuelve con normalidad**. Recibe el resultado, pero no lo puede cambiar (bueno, puede mutarlo si el objeto es mutable).
- **`@AfterThrowing(throwing = "ex")`**: solo si el método **lanza**. El **tipo del parámetro filtra**: con `CardDeclinedException ex`, otras excepciones no lo activan. La excepción **sigue propagándose**.
- **`@After`**: **siempre**, vaya bien o mal, como un `finally`. No ve ni el resultado ni la excepción.

> [!warning]
> El nombre en `returning`/`throwing` tiene que coincidir con el del parámetro del método. Si no, el arranque falla.
@describe: @AfterReturning, @AfterThrowing y @After, resaltados a la derecha del proxy. El paquete receipt viaja del proxy a @AfterReturning.

## @step:around — @Around: el más potente
`@Around` **envuelve** la llamada. Recibe un `ProceedingJoinPoint` y decide:

- **Si** llama al método (`pjp.proceed()`), **cuántas veces** y **con qué argumentos** (`pjp.proceed(nuevosArgs)`).
- **Qué devuelve** al que llama: el resultado de `proceed()` u otro.
- **Qué hace con las excepciones**: dejarlas pasar, tragárselas o cambiarlas.

Por eso es el que usan las transacciones, la caché o las métricas. El ejemplo mide el tiempo con un `try/finally` alrededor de `proceed()`.

> [!exam]
> Dos fallos clásicos: **no devolver** el resultado de `proceed()` (el que llama recibe `null`) y **no llamar** a `proceed()` (el método no se ejecuta). La regla: usa el advice menos potente que te sirva; `@Around` solo cuando de verdad necesitas envolver.
@describe: @Around, resaltado a la izquierda, recibe proceed() del proxy: es el advice que decide si y cómo continúa la llamada.

## @step:success — Un cobro que va bien
`POST /api/payments?athlete=Ana&amount=79`. El test compara la traza con el orden exacto:

`outer in` → `around in` → `before` → **`target`** → `afterReturning` → `after` → `around out` → `outer out`.

Fíjate en dos cosas:

- Dentro de un aspecto, `@Around` entra antes que `@Before`.
- `@After` va **después** de `@AfterReturning`. Desde Spring 5.2.7, dentro de un aspecto la precedencia es `@Around`, `@Before`, `@After`, `@AfterReturning`, `@AfterThrowing`, pero `@After`, al ser un *finally*, se ejecuta en último lugar a la salida.
@describe: Los paquetes recorren la cadena: POST payment al controlador, charge() al proxy y del proxy al target, y receipt hacia @AfterReturning.

## @step:failure — Un cobro que falla
Zoe tiene la tarjeta bloqueada y el método lanza `CardDeclinedException`:

`outer in` → `around in` → `before` → `target` → **`afterThrowing`** → `after` → `around out` → `outer out`.

No hay `afterReturning`, y la excepción **llega hasta el controlador**, que responde 402. `@AfterThrowing` solo ha mirado.

> [!key-idea]
> `@AfterThrowing` para reaccionar; `@Around` (con `try/catch`) para recuperarse.
@describe: @AfterThrowing y @After, resaltados: el paquete CardDeclined viaja del proxy a @AfterThrowing y la excepción sigue su camino.

## @step:order — Varios aspectos: @Order
`OuterAspect` también tiene un `@Around` sobre `charge()`. Con varios aspectos sobre el mismo método, el orden lo marca **`@Order`** en la clase del aspecto (o implementar `Ordered`):

- **Menor valor = más precedencia** = más exterior: entra **el primero** y sale **el último**.
- Sin `@Order`, el orden entre aspectos **no está definido**.

> [!exam]
> `@Order` va en la **clase** del aspecto, no en los métodos de advice. Para ordenar dos advices del mismo tipo con precisión, sepáralos en aspectos distintos.
@describe: El aspecto exterior con @Order(1), resaltado a la izquierda, recibe el paquete @Order(1) del proxy: envuelve a todos los demás advices.

## @step:retry — @Around llama a proceed() varias veces
La pasarela de pago es inestable: las dos primeras llamadas de cada tres agotan el tiempo de espera. `RetryAspect` lo arregla sin tocar `GatewayClient`:

- Llama a `proceed()` dentro de un bucle.
- Si salta `TransientGatewayException`, lo vuelve a intentar, hasta 3 veces.
- Al tercer fallo, relanza la excepción.

El que llama a `send()` recibe `ok` y no se entera de los dos fallos. El test lo comprueba contando 3 llamadas reales.

> [!spring]
> Es lo que hace `@Retryable` (Spring Retry, y desde Spring Framework 7 también `@Retryable` en el núcleo) con un `@Around` por dentro.
@describe: En el proxy de GatewayClient, RetryAspect, resaltado, llama a proceed() tres veces; la pasarela responde timeout, timeout y ok.

## @step:recap — Resumen
- **`@Before`**: antes; impide la llamada solo lanzando.
- **`@AfterReturning`**: tras volver bien, ve el resultado. **`@AfterThrowing`**: tras lanzar, ve la excepción y no la para. **`@After`**: siempre.
- **`@Around`**: envuelve; decide si, cuántas veces y qué devuelve. Siempre `return pjp.proceed()`.
- **Orden**: en un aspecto, `Around` → `Before` → método → `AfterReturning`/`AfterThrowing` → `After`. Entre aspectos, `@Order` (menor = más exterior).

> [!key-idea]
> Elige el advice más débil que resuelva tu problema: es más difícil equivocarse con él.
@describe: Vista final: controlador, proxy y PaymentService arriba; debajo, los seis advices, los de entrada a la izquierda y los de salida a la derecha.
