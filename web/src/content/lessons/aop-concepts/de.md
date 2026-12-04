---
title: "AOP: Konzepte und Pointcuts"
summary: Die Audit-Zeile war in jede Methode jedes Box-Service kopiert. Verschiebe sie in einen Aspekt, lerne das AOP-Vokabular, nach dem die Prüfung fragt, wie man Pointcut-Ausdrücke liest und warum ein JDK-Proxy nicht dasselbe ist wie ein CGLIB-Proxy.
minutes: 15
level: intermediate
recap:
  intent: Aspektorientierte Programmierung trennt Querschnittsbelange (Auditing, Security, Transaktionen, Metriken) vom Geschäftscode. Ein Aspekt sagt, was zu tun ist (Advice) und wo (Pointcut); Spring AOP wendet ihn zur Laufzeit an, indem es Beans in Proxies verpackt.
  pieces:
    - "`@Aspect` + `@Component`: die Klasse mit den Advices (ohne `@Component` findet der Scan sie nicht)"
    - "`@EnableAspectJAutoProxy`: aktiviert Aspekte in reinem Spring; Spring Boot macht das selbst"
    - "`@Pointcut(\"expression\")` an einer leeren Methode: ein wiederverwendbarer benannter Pointcut"
    - "Designatoren: `execution`, `within`, `@annotation`, `args`, `bean`, `this`, `target`, `@within`"
    - "`JoinPoint`: gibt Zugriff auf `getSignature()`, `getArgs()`, `getTarget()`, `getThis()`"
  remember:
    - "Vokabular: **Join Point** (ein Ausführungspunkt, in Spring immer eine Methodenausführung), **Pointcut** (Ausdruck, der Join Points auswählt), **Advice** (der ausgeführte Code), **Aspect** (Pointcut + Advice), **Target** (echtes Objekt), **Proxy** (Hülle), **Weaving** (Anwenden der Aspekte)"
    - "Spring AOP webt **zur Laufzeit** mit Proxies; volles AspectJ kann zur Compile- oder Ladezeit weben"
    - "`execution([modifiers] returnType [type.]method(params) [throws])`: `*` = beliebig in einem Segment; `..` = beliebig viele Parameter oder Unterpackages"
    - "Pointcuts werden mit `&&`, `||` und `!` kombiniert"
    - "Mit Interface erzeugt reines Spring einen **JDK-Proxy** (implementiert die Interfaces); ohne eines **CGLIB** (Unterklasse). Spring Boot nutzt standardmäßig immer CGLIB"
  traps:
    - "Interne Aufrufe (`this.method()`) laufen nicht über den Proxy: Der Advice wird nicht ausgeführt"
    - "`private`- oder `final`-Methoden (und `final`-Klassen bei CGLIB) lassen sich nicht abfangen"
    - "Mit JDK-Proxy ist die Bean nicht von der konkreten Klasse: `getBean(MembershipService.class)` scheitert; frag sie über das Interface an"
    - "`@Aspect` ist kein Stereotyp: Ohne `@Component` (oder eine `@Bean`) existiert der Aspekt nicht"
    - "Spring AOP fängt nur Spring-Beans ab; ein mit `new` erzeugtes Objekt hat keinen Proxy"
  related:
    - aop-advice
    - bean-lifecycle
    - transactions
quiz:
  - q: Was ist in der AOP-Terminologie ein Pointcut?
    options:
      - Der Code, der vor oder nach der Methode läuft
      - Ein Ausdruck, der die Join Points auswählt, an denen ein Advice greift
      - Das echte Objekt hinter dem Proxy
      - Der Vorgang, Aspekte anzuwenden
    answer: 1
    explain: Der Advice ist das Was (der Code), der Pointcut das Wo (der Ausdruck), der Aspekt vereint beide und Weaving ist der Vorgang, sie anzuwenden. In Spring AOP sind Join Points immer Methodenausführungen.
  - q: "Welche Methoden wählt execution(* com.box.service.*.*(..)) aus?"
    options:
      - Jede Methode, mit beliebigem Rückgabetyp und beliebigen Parametern, jeder Klasse im Package com.box.service (ohne Unterpackages)
      - Nur parameterlose Methoden in com.box.service
      - Jede Methode in com.box.service und allen seinen Unterpackages
      - Nur Methoden, die void liefern
    answer: 0
    explain: Der erste * ist der Rückgabetyp; service.* ist jede Klasse im Package; der nächste * ist jede Methode und (..) beliebig viele Parameter. Um Unterpackages einzuschließen, bräuchte es service..*.*(..).
  - q: bookBoth() ruft zweimal this.book() auf. Ein @Before greift auf alle öffentlichen Methoden des Service. Wie oft läuft der Advice, wenn der Controller bookBoth() aufruft?
    options:
      - Dreimal, einmal pro Methode
      - Einmal, nur für bookBoth(); Aufrufe über this laufen nicht über den Proxy
      - Nie
      - Zweimal, nur für die book()-Aufrufe
    answer: 1
    explain: Der Controller spricht mit dem Proxy, der den Advice ausführt und an das echte Objekt delegiert. Im echten Objekt ist this.book() ein normaler Java-Aufruf, der nicht wieder über den Proxy läuft.
  - q: In einer Spring-Anwendung ohne Boot und mit @EnableAspectJAutoProxy implementiert MembershipService das Interface Renewals und ein Aspekt fängt ihn ab. Was passiert bei getBean(MembershipService.class)?
    options:
      - Es liefert den Proxy, weil er eine Unterklasse von MembershipService ist
      - Es liefert das echte Objekt ohne Proxy
      - Es liefert null
      - Es wirft NoSuchBeanDefinitionException; der JDK-Proxy implementiert Renewals, ist aber kein MembershipService
    answer: 3
    explain: Standardmäßig (proxyTargetClass = false) erzeugt Spring, wenn die Bean ein Interface implementiert, einen JDK Dynamic Proxy, der nur diese Interfaces implementiert. Mit proxyTargetClass = true, oder in Spring Boot, wird CGLIB genutzt und es würde funktionieren.
  - q: Welche Aussage über Spring AOP ist FALSCH?
    options:
      - Es webt Aspekte zur Laufzeit mithilfe von Proxies
      - Es fängt nur Methodenausführungen von Spring-Beans ab
      - Es kann Feldzugriffe und Konstruktorausführungen abfangen
      - Es nutzt die Pointcut-Syntax von AspectJ
    answer: 2
    explain: Um Felder oder Konstruktoren abzufangen, braucht es volles AspectJ (Weaving zur Compile- oder Ladezeit). Spring AOP nutzt Syntax und Annotationen von AspectJ, aber nur für Methodenausführungen über einen Proxy.
  - q: Eine Klasse ist mit @Aspect annotiert, aber nicht mit @Component, und keine @Bean registriert sie. Was passiert?
    options:
      - Spring erkennt sie beim Scannen trotzdem
      - Der Aspekt wird nicht angewendet, weil er keine Bean ist
      - Der Start scheitert
      - Er greift nur bei Beans im selben Package
    answer: 1
    explain: "@Aspect wird vom Auto-Proxy-Creator verarbeitet, aber nur bei existierenden Beans. @Aspect ist nicht mit @Component meta-annotiert, also ignoriert der Scan sie."
---
## @step:problem — Dieselbe Zeile in jeder Methode
Auditing: Die Box will jede Operation ihrer Services protokollieren (wer gebucht, wer storniert, wer verlängert hat). Die erste Version fügt **am Anfang jeder Methode** eine Zeile `audit.add(...)` ein.

Das funktioniert, aber diese Zeile wiederholt sich in `book`, in `cancel`, in `MembershipService`, in `PaymentService` … und sie ist mit der Geschäftslogik vermischt.

> [!problem]
> Auditing ist ein **Querschnittsbelang** (cross-cutting concern): Er zieht sich durch viele Klassen, die sonst nichts gemeinsam haben. Wie Security, Transaktionen oder Metriken.
@describe: Der Athlet schickt POST booking an den Controller, der book() auf dem rot markierten LoggingBookingService aufruft: Auditing ist mit der Geschäftslogik vermischt.

## @step:vocabulary — Das AOP-Vokabular
AOP verlagert diesen Code an einen anderen Ort. Vor jedem Code das Vokabular (es kommt in der Prüfung fast wörtlich vor):

- **Join Point**: ein Punkt in der Ausführung, an dem du eingreifen kannst. In Spring AOP immer **eine Methodenausführung**.
- **Pointcut**: ein Ausdruck, der Join Points **auswählt** („alle öffentlichen Methoden der Services“).
- **Advice**: der **Code**, der an diesen Punkten läuft, und wann (davor, danach, drumherum).
- **Aspect**: das Modul, das Pointcuts und Advices zusammenbringt.
- **Target**: das echte Objekt, `BookingService`, das jetzt nur noch Geschäftslogik enthält.
- **Proxy**: das Objekt, das Spring vor das Target stellt, um die Advices auszuführen.
- **Weaving**: der Vorgang, Aspekte anzuwenden. Spring macht das **zur Laufzeit, mit Proxies**.

> [!key-idea]
> Advice = was und wann. Pointcut = wo. Aspect = beides zusammen.
@describe: Im Context der Controller, der Proxy von BookingService und das Target BookingService; darunter AuditAspect. Proxy und Aspekt sind markiert.

## @step:aspect — Ein Aspekt mit @Aspect
`AuditAspect` ist eine ganz normale Klasse mit zwei Annotationen:

- **`@Aspect`**: Sie enthält Advices.
- **`@Component`**: Sie muss eine Bean sein. `@Aspect` ist **kein** Stereotyp, ohne `@Component` (oder eine `@Bean`) registriert der Scan sie also nicht.

Ihre Methode `audit(JoinPoint jp)` trägt **`@Before(...)`**: Sie läuft vor jeder Methode, die zum Pointcut passt. Der `JoinPoint` sagt ihr, welche Methode (`getSignature()`) und mit welchen Argumenten (`getArgs()`).

> [!spring]
> In reinem Spring brauchst du **`@EnableAspectJAutoProxy`** an einer Konfigurationsklasse. Spring Boot aktiviert es selbst, sobald es AspectJ im Classpath findet (hier `spring-boot-starter-aspectj`).
@describe: AuditAspect, markiert, schickt add() an AuditLog. Darüber der Ablauf Controller, Proxy und BookingService.

## @step:pointcuts — Benannte Pointcuts
Du kannst den Ausdruck in `@Before` schreiben, aber besser ist es, ihn mit `@Pointcut` an einer leeren Methode zu **benennen** und wiederzuverwenden:

- `serviceLayer()`: `execution(public * com.spring2learn.box.aop.service.*Service.*(..))`.
- `tracked()`: `@annotation(com.spring2learn.box.aop.Tracked)`, jede Methode mit dieser Annotation.
- `serviceCallFor(athlete)`: kombiniert mit `&&` und **bindet** das erste Argument mit `args(athlete, ..)`.

Advices verweisen mit ihrem vollen Namen darauf: `@Before("com.spring2learn.box.aop.aspect.BoxPointcuts.serviceLayer()")`.
@describe: BoxPointcuts, markiert, schickt serviceLayer() an AuditAspect: Der Aspekt nutzt den benannten Pointcut.

## @step:expressions — Einen execution-Ausdruck lesen
Die Anatomie: `execution(modifiers? return declaring-type?.method(params) throws?)`. Mit `?` markierte Teile sind optional.

- `*` = beliebig in **einem** Segment (ein Typ, ein Name, ein Package).
- `..` = **beliebig viele**: Parameter in `(..)`, Unterpackages in `com.box..*`.
- `(String, String)` verlangt genau diese Parameter; `(String)` passt nicht auf eine Methode mit zwei Parametern.

Weitere gängige Designatoren: `within(package..*)` (alles in einem Package), `@annotation(Annotation)`, `bean(*Service)` (per Bean-Name, nur Spring), `args(...)`, `this(Type)` (der Proxy) und `target(Type)` (das echte Objekt).

> [!exam]
> Der Test prüft jeden Ausdruck mit `AspectJExpressionPointcut.matches(...)`. In der Prüfung bekommst du solche Ausdrücke und wirst gefragt, ob eine bestimmte Methode passt. Achte auf den Rückgabetyp, die Packages (`.*` gegenüber `..*`) und die Parameter.
@describe: BoxPointcuts bleibt markiert, während der Code zeigt, welche Methoden zu jedem Ausdruck passen.

## @step:request — Der Request läuft über den Proxy
Verfolge `POST /api/bookings`:

1. Der Controller ruft `book()` auf … auf dem **Proxy** (den hat Spring injiziert).
2. Der Proxy sieht, dass `book` zu `serviceLayer()` passt, und führt den **`@Before`** aus: Die Zeile wird protokolliert.
3. Der Proxy ruft `book()` auf dem **Target** auf, das die Buchung zurückgibt.

Der Test bestätigt das Ergebnis, die Audit-Zeile und dass die Bean ein **CGLIB**-Proxy ist: `BookingService` implementiert kein Interface, also erzeugt Spring eine Unterklasse.
@describe: Pakete wandern die Kette entlang: POST booking zum Controller, book() zum Proxy, @Before Richtung AuditAspect und book() vom Proxy zum Target BookingService.

## @step:self-invocation — Falle: this umgeht den Proxy
`bookBoth()` ruft zweimal `this.book()` auf. Vom Controller aus fängt der Proxy `bookBoth()` ab, und der Advice läuft **einmal**.

Aber die beiden internen Aufrufe passieren **im Target**: `this` ist das echte Objekt, nicht der Proxy, also läuft der Advice für sie **nicht**.

> [!exam]
> Das ist die AOP-Falle Nummer eins (und die von `@Transactional`, `@Cacheable`, `@Async` …). Auch `private`- und `final`-Methoden werden nicht abgefangen, ebenso wenig Objekte, die außerhalb des Containers mit `new` erzeugt werden.
@describe: Das Paket bookBoth() geht vom Proxy zum markierten BookingService: Die internen book()-Aufrufe bleiben im Target.

## @step:jdk-cglib — JDK-Proxy oder CGLIB-Proxy
`MembershipService` implementiert sehr wohl ein Interface, `Renewals`. In reinem Spring (`proxyTargetClass = false`, der Standard von `@EnableAspectJAutoProxy`):

- Mit Interface → **JDK Dynamic Proxy**: ein neues Objekt, das **dieselben Interfaces implementiert**, aber deine Klasse nicht erweitert.
- Ohne → **CGLIB**: eine **Unterklasse** deiner Klasse.

Folge: `getBean(MembershipService.class)` **scheitert** (der Proxy ist kein `MembershipService`) und du musst ihn als `Renewals` anfordern. Außerdem meldet der `JoinPoint` die Interface-Methode (`Renewals.renew`).

> [!exam]
> Spring Boot setzt standardmäßig `spring.aop.proxy-target-class=true`: **immer CGLIB**, mit oder ohne Interface. Deshalb kannst du in Boot die konkrete Klasse injizieren (`BootProxyTest` prüft das).
@describe: Der Controller schickt renew() an den JDK-Proxy, markiert zusammen mit dem Interface Renewals: Proxy und MembershipService implementieren Renewals, aber der Proxy ist kein MembershipService.

## @step:recap — Zusammenfassung
- **AOP** trennt Querschnittsbelange: Aspekt = Pointcut (wo) + Advice (was und wann).
- **Spring AOP** = Proxies zur Laufzeit, nur Methodenausführungen von Beans.
- **`@Aspect` + `@Component`**, und außerhalb von Boot `@EnableAspectJAutoProxy`.
- **`execution(...)`**: `*` ein Segment, `..` beliebig viele.
- **Fallen**: `this`, `private`/`final` und JDK-Proxy (Spring) gegenüber CGLIB (Boot).

> [!key-idea]
> Wenn beim Aufruf deiner Methode etwas „Magisches“ nicht passiert, frag dich zuerst, ob der Aufruf über den Proxy lief.
@describe: Endansicht: Controller, Proxy und BookingService oben; AuditAspect mit seinen Pointcuts und das AuditLog darunter.
