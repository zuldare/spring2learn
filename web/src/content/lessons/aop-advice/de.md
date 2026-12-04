---
title: "AOP: Advice-Typen"
summary: Eine Zahlung in der Box hat ein Davor, ein Danach bei Erfolg, ein Danach bei Fehler und ein „was auch immer passiert“. Jeder Moment hat seinen Advice. Lerne die fünf kennen, die Reihenfolge, in der sie laufen, was jeder kann und wie man mehrere Aspekte ordnet.
minutes: 14
level: intermediate
recap:
  intent: "Ein Advice ist der Code eines Aspekts, und sein Typ entscheidet, wann er relativ zur Methode läuft: davor (`@Before`), nach normaler Rückkehr (`@AfterReturning`), nach einer Exception (`@AfterThrowing`), immer (`@After`) oder drumherum (`@Around`). Nur `@Around` steuert, ob die Methode läuft und was sie zurückgibt."
  pieces:
    - "`@Before`: davor; kann den Aufruf nur durch eine Exception verhindern"
    - "`@AfterReturning(pointcut = …, returning = \"r\")`: nach normaler Rückkehr; sieht das Ergebnis"
    - "`@AfterThrowing(pointcut = …, throwing = \"ex\")`: nach einer Exception; sieht sie, stoppt sie aber nicht"
    - "`@After`: immer, wie ein `finally`"
    - "`@Around` + `ProceedingJoinPoint.proceed()`: umschließt den Aufruf, kann Argumente, Ergebnis und Exceptions ändern"
    - "`@Order(n)` (oder `Ordered`) an der Aspektklasse: Vorrang zwischen Aspekten"
  remember:
    - "Innerhalb eines Aspekts ist der Vorrang `@Around` → `@Before` → `@After` → `@AfterReturning` → `@AfterThrowing`, aber `@After` läuft **nach** `@AfterReturning`/`@AfterThrowing` (`finally`-Semantik)"
    - "Kleinerer `@Order`-Wert = höherer Vorrang = zuerst hinein und zuletzt hinaus"
    - "`@Around` muss `Object` zurückgeben und **das Ergebnis von `proceed()` zurückgeben**"
    - "`@Around` kann `proceed()` null-, ein- oder mehrmals aufrufen (Retries) und mit anderen Argumenten: `proceed(args)`"
    - "Advice-Parameter werden per Name gebunden mit `args(...)`, `returning`, `throwing`, `@annotation(param)`"
    - "Ein `JoinPoint` kann erster Parameter jedes Advice sein; `ProceedingJoinPoint` nur in `@Around`"
  traps:
    - "Gibt ein `@Around` nicht zurück, was `proceed()` liefert, bekommt der Aufrufer `null` (oder einen Fehler bei primitivem Typ)"
    - "Ruft ein `@Around` `proceed()` nicht auf, läuft die echte Methode nie"
    - "`@AfterThrowing` schluckt die Exception nicht: Sie propagiert weiter; zum Abfangen braucht es `@Around`"
    - "Der Parametertyp von `@AfterThrowing`/`@AfterReturning` filtert: Passt er nicht, läuft der Advice nicht"
    - "Wirft ein `@Before`, laufen weder die Methode noch die `@After*`-Advices dieses Aspekts"
  related:
    - aop-concepts
    - transactions
    - tx-propagation
quiz:
  - q: Welcher Advice-Typ kann verhindern, dass die Methode läuft, ohne eine Exception zu werfen, und stattdessen einen anderen Wert zurückgeben?
    options:
      - "@Before"
      - "@AfterReturning"
      - "@Around"
      - "@After"
    answer: 2
    explain: Nur @Around entscheidet, ob proceed() aufgerufen wird. Er kann es weglassen und etwas anderes zurückgeben (zum Beispiel einen gecachten Wert). @Before kann es nur durch eine Exception verhindern.
  - q: "Ein @Around ruft `pjp.proceed();` auf, endet aber mit `return null;`. Die abgefangene Methode liefert einen String. Was bekommt der Aufrufer?"
    options:
      - Den ursprünglichen String, Spring stellt ihn selbst wieder her
      - "null"
      - Einen Compile-Fehler
      - Einen leeren String
    answer: 1
    explain: Der @Around ist es, der den Wert an den Aufrufer zurückgibt. Gibt er das Ergebnis von proceed() nicht zurück, geht es verloren. Bei einem primitiven Typ verursacht die Rückgabe von null eine Exception zur Laufzeit.
  - q: Die Methode wirft CardDeclinedException und es gibt einen @AfterThrowing(throwing = "ex") mit einem CardDeclinedException-Parameter. Was passiert mit der Exception?
    options:
      - Der Advice fängt sie ab und der Aufrufer bekommt null
      - Der Advice läuft nicht, weil die Exception schon geworfen wurde
      - Spring verpackt sie in eine AopInvocationException
      - Der Advice läuft und die Exception propagiert weiter zum Aufrufer
    answer: 3
    explain: "@AfterThrowing dient zum Reagieren (loggen, alarmieren, übersetzen durch Werfen einer anderen), nicht zum Abfangen. Um sie zu schlucken oder einen Standardwert zurückzugeben, brauchst du @Around."
  - q: Innerhalb eines Aspekts gibt es @Around, @Before, @AfterReturning und @After auf derselben Methode, die normal endet. In welcher Reihenfolge laufen sie?
    options:
      - "@Before → @Around → Methode → @After → @AfterReturning"
      - "@Around (hinein) → @Before → Methode → @AfterReturning → @After → @Around (hinaus)"
      - "@Around (hinein) → @Before → Methode → @After → @AfterReturning → @Around (hinaus)"
      - Die Reihenfolge innerhalb eines Aspekts ist undefiniert
    answer: 1
    explain: Seit Spring 5.2.7 ist die Reihenfolge innerhalb eines Aspekts festgelegt. @After verhält sich wie ein finally, läuft also nach @AfterReturning (oder @AfterThrowing). Der Test im Beispiel prüft genau diese Reihenfolge.
  - q: OuterAspect hat @Order(1) und PaymentAspect @Order(2), und beide haben einen @Around auf charge(). Welcher läuft beim Hineingehen zuerst?
    options:
      - OuterAspect, weil der kleinere Wert höheren Vorrang hat und den anderen umschließt
      - PaymentAspect, weil der größere Wert gewinnt
      - Der, der zuerst als Bean registriert wurde
      - Beide gleichzeitig, in verschiedenen Threads
    answer: 0
    explain: Höherer Vorrang heißt weiter außen. Der mit @Order(1) geht zuerst hinein und kommt zuletzt heraus, wie die Schichten einer Zwiebel.
  - q: In welchem Advice kannst du einen ProceedingJoinPoint-Parameter deklarieren?
    options:
      - In jedem
      - Nur in @Around
      - Nur in @Before und @After
      - In keinem; es gibt nur JoinPoint
    answer: 1
    explain: ProceedingJoinPoint fügt proceed() hinzu, was nur Sinn ergibt, wenn der Advice den Aufruf umschließt. Die anderen Advice-Typen können einen einfachen JoinPoint nehmen, um Signatur, Argumente oder Zielobjekt anzusehen.
---
## @step:problem — Vier Momente rund um eine Zahlung
Das Kassieren in der Box hat einiges rund um die Logik:

- **Davor**: prüfen, dass der Betrag positiv ist.
- **Bei Erfolg**: den verschickten Beleg protokollieren.
- **Bei Fehler**: einen Alarm auslösen.
- **Was auch immer passiert**: die Operation als beendet markieren.

`ManualPaymentService` macht das mit einem `if`, einem `try`, einem `catch` und einem `finally` in der Methode selbst. Und das müsste sich in jeder Zahlungsmethode wiederholen.

> [!problem]
> Jeder „Moment“ des `try/catch/finally` ist ein Querschnittsbelang. AOP hat für jeden einen Advice-Typ.
@describe: Der Athlet schickt POST payment an PaymentController, der charge() auf dem rot markierten ManualPaymentService aufruft.

## @step:before — @Before: vor der Methode
`@Before` läuft, **bevor** die echte Methode aufgerufen wird. Mit `args(athlete, amount)` im Pointcut übergibt Spring die Argumente **per Name** als Advice-Parameter.

Was er kann und was nicht:

- Er kann Argumente lesen und eine Exception werfen. **Werfen ist der einzige Weg, den Aufruf zu verhindern**.
- Er kann weder die Argumente noch das Ergebnis ändern.

> [!exam]
> Wirft der `@Before`, läuft die Methode nicht, und auch `@After`, `@AfterReturning` oder `@AfterThrowing` dieses Aspekts nicht: Die Exception geht hinaus, bevor sie sie erreicht. Der Test `aBeforeAdviceThatThrowsStopsTheCall` beweist es.
@describe: Der Proxy steht vor PaymentService; darunter bekommt der markierte @Before die Argumente athlete und amount vom Proxy.

## @step:after — @AfterReturning, @AfterThrowing und @After
Drei Advice-Typen für den Rückweg:

- **`@AfterReturning(returning = "receipt")`**: nur, wenn die Methode **normal zurückkehrt**. Er bekommt das Ergebnis, kann es aber nicht ersetzen (verändern schon, wenn das Objekt veränderlich ist).
- **`@AfterThrowing(throwing = "ex")`**: nur, wenn die Methode **wirft**. Der **Parametertyp filtert**: Mit `CardDeclinedException ex` lösen andere Exceptions ihn nicht aus. Die Exception **propagiert weiter**.
- **`@After`**: **immer**, Erfolg oder Fehler, wie ein `finally`. Er sieht weder das Ergebnis noch die Exception.

> [!warning]
> Der Name in `returning`/`throwing` muss zum Namen des Methodenparameters passen. Sonst scheitert der Start.
@describe: @AfterReturning, @AfterThrowing und @After, markiert rechts vom Proxy. Das Paket receipt wandert vom Proxy zu @AfterReturning.

## @step:around — @Around: der mächtigste
`@Around` **umschließt** den Aufruf. Er bekommt einen `ProceedingJoinPoint` und entscheidet:

- **Ob** er die Methode aufruft (`pjp.proceed()`), **wie oft** und **mit welchen Argumenten** (`pjp.proceed(newArgs)`).
- **Was er** dem Aufrufer **zurückgibt**: das Ergebnis von `proceed()` oder etwas anderes.
- **Was mit Exceptions passiert**: durchlassen, schlucken oder austauschen.

Deshalb nutzen ihn Transaktionen, Caching und Metriken. Das Beispiel misst die Dauer des Aufrufs mit einem `try/finally` um `proceed()`.

> [!exam]
> Zwei klassische Fehler: das Ergebnis von `proceed()` **nicht zurückgeben** (der Aufrufer bekommt `null`) und `proceed()` **nicht aufrufen** (die Methode läuft nicht). Die Regel: Nimm den schwächsten Advice, der die Aufgabe erfüllt; `@Around` nur, wenn du wirklich umschließen musst.
@describe: @Around, links markiert, bekommt proceed() vom Proxy: Er ist der Advice, der entscheidet, ob und wie der Aufruf weitergeht.

## @step:success — Eine Zahlung, die klappt
`POST /api/payments?athlete=Ana&amount=79`. Der Test vergleicht den Trace mit der exakten Reihenfolge:

`outer in` → `around in` → `before` → **`target`** → `afterReturning` → `after` → `around out` → `outer out`.

Achte auf zwei Dinge:

- Innerhalb eines Aspekts geht `@Around` vor `@Before` hinein.
- `@After` kommt **nach** `@AfterReturning`. Seit Spring 5.2.7 ist der Vorrang innerhalb eines Aspekts `@Around`, `@Before`, `@After`, `@AfterReturning`, `@AfterThrowing`, aber `@After` läuft als *finally* beim Hinausgehen zuletzt.
@describe: Pakete wandern die Kette entlang: POST payment zum Controller, charge() zum Proxy und vom Proxy zum Target, und receipt Richtung @AfterReturning.

## @step:failure — Eine Zahlung, die scheitert
Zoes Karte ist gesperrt und die Methode wirft `CardDeclinedException`:

`outer in` → `around in` → `before` → `target` → **`afterThrowing`** → `after` → `around out` → `outer out`.

Es gibt kein `afterReturning`, und die Exception **erreicht den Controller**, der mit 402 antwortet. `@AfterThrowing` hat nur zugeschaut.

> [!key-idea]
> `@AfterThrowing` zum Reagieren; `@Around` (mit `try/catch`) zum Abfangen.
@describe: @AfterThrowing und @After, markiert: Das Paket CardDeclined wandert vom Proxy zu @AfterThrowing, und die Exception geht weiter ihren Weg.

## @step:order — Mehrere Aspekte: @Order
`OuterAspect` hat ebenfalls einen `@Around` auf `charge()`. Bei mehreren Aspekten auf derselben Methode legt **`@Order`** an der Aspektklasse die Reihenfolge fest (oder das Implementieren von `Ordered`):

- **Kleinerer Wert = höherer Vorrang** = weiter außen: Er geht **zuerst** hinein und kommt **zuletzt** heraus.
- Ohne `@Order` ist die Reihenfolge zwischen Aspekten **undefiniert**.

> [!exam]
> `@Order` gehört an die **Klasse** des Aspekts, nicht an die Advice-Methoden. Um zwei Advices desselben Typs genau zu ordnen, steck sie in getrennte Aspekte.
@describe: Der äußere Aspekt mit @Order(1), links markiert, bekommt das Paket @Order(1) vom Proxy: Er umschließt alle anderen Advices.

## @step:retry — @Around ruft proceed() mehrmals auf
Das Zahlungs-Gateway ist wackelig: Von je drei Aufrufen laufen die ersten zwei in einen Timeout. `RetryAspect` löst das, ohne `GatewayClient` anzufassen:

- Er ruft `proceed()` in einer Schleife auf.
- Wird `TransientGatewayException` geworfen, versucht er es erneut, bis zu 3-mal.
- Beim dritten Fehlschlag wirft er die Exception weiter.

Wer `send()` aufruft, bekommt `ok` und erfährt nie von den zwei Fehlschlägen. Der Test prüft das, indem er 3 echte Aufrufe zählt.

> [!spring]
> Genau das macht `@Retryable` (Spring Retry, und seit Spring Framework 7 auch ein `@Retryable` im Core), mit einem `@Around` im Inneren.
@describe: Im Proxy von GatewayClient ruft der markierte RetryAspect dreimal proceed() auf; das Gateway antwortet timeout, timeout und ok.

## @step:recap — Zusammenfassung
- **`@Before`**: davor; verhindert den Aufruf nur durch Werfen.
- **`@AfterReturning`**: nach normaler Rückkehr, sieht das Ergebnis. **`@AfterThrowing`**: nach einer Exception, sieht sie und stoppt sie nicht. **`@After`**: immer.
- **`@Around`**: umschließt; entscheidet, ob, wie oft und was zurückgegeben wird. Immer `return pjp.proceed()`.
- **Reihenfolge**: innerhalb eines Aspekts `Around` → `Before` → Methode → `AfterReturning`/`AfterThrowing` → `After`. Zwischen Aspekten `@Order` (kleiner = weiter außen).

> [!key-idea]
> Wähle den schwächsten Advice, der dein Problem löst: Bei ihm kann man am wenigsten falsch machen.
@describe: Endansicht: Controller, Proxy und PaymentService oben; darunter die sechs Advices, die eingehenden links und die ausgehenden rechts.
