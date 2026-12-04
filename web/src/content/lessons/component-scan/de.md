---
title: Component Scanning
summary: Jede Zahlungsart der Box bedeutete, von Hand eine @Bean hinzuzufügen. Annotiere die Klassen, lass Spring sie finden, und lerne, mit @Primary, @Qualifier, Listen, Maps und optionalen Abhängigkeiten zwischen mehreren Kandidaten zu wählen.
minutes: 13
level: beginner
recap:
  intent: Mit `@ComponentScan` durchsucht Spring die angegebenen Packages und registriert jede mit `@Component` (oder einem Stereotyp) annotierte Klasse als Bean. Dann injiziert es nach Typ und löst bei mehreren Kandidaten den Gleichstand mit `@Primary`, `@Qualifier` oder dem Parameternamen.
  pieces:
    - "`@Component` und seine Stereotypen: `@Service`, `@Repository`, `@Controller`/`@RestController`, `@Configuration`"
    - "`@ComponentScan(basePackages, basePackageClasses, includeFilters, excludeFilters)`"
    - "`@Autowired`: an einem Konstruktor (bei nur einem optional), Setter oder Feld; `required = false`"
    - "`@Primary`: der Standardkandidat; `@Qualifier(\"name\")`: ein bestimmter Kandidat"
    - "`List<T>`, `Map<String, T>`, `Optional<T>`, `ObjectProvider<T>`: viele oder keine injizieren"
  remember:
    - Ohne `basePackages` werden das Package der annotierten Klasse und alle seine Unterpackages gescannt
    - "Der Standardname ist der Klassenname mit kleinem Anfangsbuchstaben: `CardPayment` → `cardPayment`"
    - "Auflösungsreihenfolge: nach Typ → `@Primary` → `@Qualifier` → Parameter- oder Feldname"
    - "`Map<String, T>` nutzt den Namen jeder Bean als Schlüssel"
    - "`@Repository` übersetzt zusätzlich Persistenz-Exceptions in `DataAccessException`"
    - "`@SpringBootApplication` enthält `@ComponentScan` auf dem Package der Hauptklasse"
  traps:
    - "Zwei Kandidaten ohne `@Primary` oder `@Qualifier` verhindern den Start: `UnsatisfiedDependencyException`, verursacht durch `NoUniqueBeanDefinitionException`"
    - "Eine Klasse außerhalb der gescannten Packages ist keine Bean, auch mit `@Component` nicht"
    - "`@Qualifier` schlägt `@Primary`: Wenn du einen bestimmten anforderst, bekommst du genau den"
    - "Eine fehlende Pflichtabhängigkeit wirft beim Start `NoSuchBeanDefinitionException`; nutze `Optional`, `required = false` oder `ObjectProvider`, wenn sie optional ist"
  related:
    - ioc-container
    - java-config
    - properties-profiles
quiz:
  - q: "AppConfig liegt in com.box und trägt @ComponentScan ohne Attribute. Welche Packages werden gescannt?"
    options:
      - Nur com.box, ohne Unterpackages
      - com.box und alle seine Unterpackages
      - Der gesamte Classpath
      - Keine; basePackages ist Pflicht
    answer: 1
    explain: Ohne basePackages oder basePackageClasses nimmt Spring das Package der annotierten Klasse und steigt durch alle Unterpackages ab. Deshalb liegt die @SpringBootApplication-Klasse meist im Root-Package.
  - q: CashPayment und BizumPayment implementieren PaymentMethod, keine ist @Primary, und ein Konstruktor verlangt `PaymentMethod method`. Was passiert?
    options:
      - Spring injiziert die zuerst registrierte
      - Spring injiziert null
      - Der Context startet nicht; die Ursache ist NoUniqueBeanDefinitionException
      - Spring injiziert einen Proxy, der an beide delegiert
    answer: 2
    explain: Injection nach Typ braucht einen Kandidaten. Bei zweien sucht Spring nach @Primary, dann nach @Qualifier und schließlich nach einer Bean, deren Name zum Parameter passt. Hier heißt der Parameter method und keine Bean hat diesen Namen, also scheitert es.
  - q: CardPayment ist @Primary. Ein Parameter ist mit @Qualifier("cashPayment") annotiert. Was bekommt er?
    options:
      - CardPayment, weil @Primary immer gewinnt
      - CashPayment; @Qualifier ist spezifischer als @Primary
      - Einen Fehler wegen eines Konflikts zwischen @Primary und @Qualifier
      - Eine Liste mit beiden
    answer: 1
    explain: "@Primary ist der Standard, wenn nichts anderes verlangt wird. @Qualifier fordert eine bestimmte Bean an und hat Vorrang."
  - q: Was enthält eine von Spring injizierte `Map<String, PaymentMethod>`?
    options:
      - Die PaymentMethod-Beans, mit dem Namen jeder Bean als Schlüssel
      - Die PaymentMethod-Beans, mit ihrem Klassennamen als Schlüssel
      - Nur die @Primary-Bean, unter dem Schlüssel "primary"
      - Nichts; Spring kann keine Maps injizieren
    answer: 0
    explain: Mit List<T> bekommst du alle Beans dieses Typs (nach @Order sortiert, falls vorhanden) und mit Map<String, T> dieselben Beans, indiziert nach Bean-Namen. Das ist die Basis vieler zur Laufzeit wählbarer Strategien.
  - q: Welche dieser Annotationen ist NICHT mit @Component meta-annotiert?
    options:
      - "@Service"
      - "@Repository"
      - "@Configuration"
      - "@Bean"
    answer: 3
    explain: "@Service, @Repository, @Controller und @Configuration sind Stereotypen von @Component und werden vom Scan erfasst. @Bean steht an Methoden, nicht an Klassen, und hat mit dem Scanning nichts zu tun."
  - q: Du willst ein LoyaltyProgram injizieren, das es eventuell nicht gibt. Welche Option funktioniert NICHT?
    options:
      - Ein Parameter Optional<LoyaltyProgram>
      - "@Autowired(required = false) an einem Setter"
      - Ein Parameter ObjectProvider<LoyaltyProgram>
      - Ein einfacher Parameter LoyaltyProgram; Spring übergibt null, wenn es keine Bean gibt
    answer: 3
    explain: Eine einfache Abhängigkeit ist Pflicht. Ohne Bean scheitert der Start mit NoSuchBeanDefinitionException (verpackt in UnsatisfiedDependencyException). Für optionale gibt es Optional, required = false, ObjectProvider oder @Nullable.
---
## @step:problem — Eine @Bean pro Klasse
Die Box akzeptiert Karte, Bargeld und Bizum. Mit deinem bisherigen Wissen ist jede Zahlungsart eine `@Bean`-Methode in einer Konfigurationsklasse, `ManualPaymentConfig`.

Das funktioniert, aber jede neue Zahlungsart heißt, **zwei Stellen anzufassen**: die Klasse schreiben und daran denken, sie zu registrieren. Und die Konfigurationsklasse wächst mit Methoden, die nur `new` aufrufen.

> [!problem]
> Wenn die `@Bean` nichts beiträgt (sie ruft nur den Konstruktor auf), ist sie reine Zeremonie. Am besten würde die Klasse selbst sagen: „Ich bin eine Bean.“
@describe: ManualPaymentConfig, rot markiert, erzeugt die drei Zahlungs-Beans mit @Bean: cardPayment, cashPayment und bizum.

## @step:scan — @Component + @ComponentScan
Dreh es um: Annotiere jede Klasse mit `@Component` und lass Spring sie mit `@ComponentScan` suchen.

- `basePackages` sagt, wo gesucht wird. Lässt du es weg, werden **das Package der annotierten Klasse und alle seine Unterpackages** gescannt.
- `excludeFilters` / `includeFilters` verfeinern die Suche nach Annotation, Typ, regulärem Ausdruck, AspectJ oder eigenem Filter. Hier hat `LegacyPayment` zwar `@Component`, aber ein Filter lässt sie außen vor.
- Der Bean-Name ist der Klassenname mit kleinem Anfangsbuchstaben (`cardPayment`), außer du vergibst einen: `@Component("bizum")`.

> [!spring]
> `@SpringBootApplication` enthält bereits `@ComponentScan` auf dem eigenen Package. Deshalb gehört die Hauptklasse ins Root-Package: Alles darunter wird automatisch erkannt.
@describe: Ansicht des Context: BoxScanConfig, markiert, findet cardPayment und lässt LegacyPayment (rot) außen vor. Darunter CheckoutService, MembershipRepository, das Interface PaymentMethod und die drei Zahlungsarten.

## @step:stereotypes — Stereotypen: @Service, @Repository, @Controller
`@Component` hat „Nachnamen“, die die Schicht angeben:

- `@Service` für Geschäftslogik (`CheckoutService`).
- `@Repository` für den Datenzugriff (`MembershipRepository`). Es aktiviert außerdem die **Exception-Übersetzung**: Treiber- oder JPA-Exceptions werden in Springs `DataAccessException`-Hierarchie umgewandelt.
- `@Controller` / `@RestController` fürs Web.
- `@Configuration` ist ebenfalls eine `@Component`, deshalb findet das Scanning Konfigurationsklassen.

> [!exam]
> Fürs Scanning sind alle vier dasselbe wie `@Component`. Der einzige „funktionale“ Unterschied, nach dem die Prüfung fragt, ist die Exception-Übersetzung von `@Repository` (erledigt von einem `PersistenceExceptionTranslationPostProcessor`).
@describe: MembershipRepository und CheckoutService sind markiert. Ein Paket @Repository wandert von BoxScanConfig zum Repository.

## @step:ambiguous — Zwei Kandidaten, kein Sieger
`Receipts` verlangt in seinem Konstruktor **eine** `PaymentMethod`, aber der Context hat zwei: Bargeld und Bizum. Spring löst Abhängigkeiten **nach Typ** auf, und hier reicht der Typ nicht.

Der Context startet nicht: `UnsatisfiedDependencyException`, mit der Ursache `NoUniqueBeanDefinitionException`.

Bevor es aufgibt, probiert Spring in dieser Reihenfolge:

1. Gibt es genau einen Kandidaten dieses Typs? Fertig.
2. Ist einer davon `@Primary`?
3. Trägt die Injektionsstelle `@Qualifier`?
4. Gibt es eine Bean mit demselben Namen wie der Parameter oder das Feld?

> [!exam]
> Schritt 4 vergisst man leicht: `ByParameterName(PaymentMethod cashPayment)` funktioniert, weil der Parameter wie eine Bean heißt (Spring Boot kompiliert mit `-parameters`, der Name ist also verfügbar).
@describe: Receipts, rot, verlangt vom Interface eine PaymentMethod; cashPayment und bizum, ebenfalls markiert, sind zwei Kandidaten für denselben Platz.

## @step:primary — @Primary: der Standardkandidat
`CardPayment` trägt `@Primary`. Ab jetzt bekommt jeder, der **eine** `PaymentMethod` ohne weitere Angabe verlangt, die Karte. `CheckoutService` nutzt sie als Standardzahlungsart.

`@Primary` funktioniert auch an einer `@Bean`-Methode. Pro Typ kann es nur eine `@Primary` geben; bei zweien bist du wieder bei der Mehrdeutigkeit.

> [!key-idea]
> `@Primary` entscheidet, **wer** die Bean **anbietet**. `@Qualifier` dagegen entscheidet, **wer** sie **anfordert**.
@describe: cardPayment und CheckoutService sind markiert. Ein Paket @Primary erreicht den Service von PaymentMethod aus.

## @step:qualifier — @Qualifier, Listen und Maps
Schau dir den Konstruktor von `CheckoutService` an, der mehrere Dinge desselben Typs verlangt:

- `PaymentMethod defaultMethod`: die `@Primary`, die Karte.
- `@Qualifier("cashPayment") PaymentMethod cash`: eine bestimmte, per Name. **`@Qualifier` schlägt `@Primary`.**
- `List<PaymentMethod> all`: **alle** Beans dieses Typs (sortiert mit `@Order` oder `Ordered`, falls vorhanden).
- `Map<String, PaymentMethod> byName`: alle, mit dem **Bean-Namen** als Schlüssel. So wählt `pay("Leo", "bizum", …)` zur Laufzeit.

Da die Klasse **nur einen Konstruktor** hat, braucht es kein `@Autowired`. Bei mehreren Konstruktoren markierst du den, den Spring nutzen soll.

> [!warning]
> `@Autowired` funktioniert auch an Settern und Feldern. Field Injection ist bequem, versteckt aber Abhängigkeiten und schließt `final` aus; in der Prüfung lautet die „empfohlene“ Antwort Konstruktor.
@describe: CheckoutService und PaymentMethod sind markiert. Ein Paket List · Map wandert vom Interface zum Service: Er bekommt alle Zahlungsarten.

## @step:optional — Optionale Abhängigkeiten
`LoyaltyProgram` ist ein Interface, das noch niemand implementiert. Würde `CheckoutService` es als einfachen Parameter verlangen, scheiterte der Start mit `NoSuchBeanDefinitionException`.

Für Dinge, die fehlen können, hast du mehrere Optionen:

- `Optional<LoyaltyProgram>`: kommt leer an, wenn es keine Bean gibt (das nutzt das Beispiel).
- `@Autowired(required = false)` an einem Setter oder Feld: wird nicht aufgerufen bzw. bleibt `null`.
- `ObjectProvider<LoyaltyProgram>`: du löst es bei Bedarf auf, mit `getIfAvailable()`.
- `@Nullable` am Parameter.

> [!exam]
> An einem Konstruktor oder einer Methode mit mehreren Parametern gilt `required` **für alle gleichzeitig**. Um nur einen optional zu machen, nutze `Optional`, `@Nullable` oder `ObjectProvider` an diesem Parameter.
@describe: Das Interface LoyaltyProgram? erscheint, gelb markiert; ein leeres Paket wandert zu CheckoutService, weil keine Bean es implementiert.

## @step:request — Eine Zahlung, von Anfang bis Ende
Der Athlet zahlt 15 € mit Bizum: `POST /api/checkout?athlete=Leo&method=bizum&amount=15`.

`CheckoutService` prüft im Repository, ob Leo Mitglied ist, sucht `"bizum"` in der Map und ruft `charge()` auf. Ohne `method` würde er den Standard nehmen, die `@Primary`-Karte.

Der Test prüft das alles mit einem Context, der nur `BoxScanConfig` und `CheckoutService` lädt: die `@Primary`, den `@Qualifier`, die Liste mit drei Einträgen, die Map nach Namen und das leere `Optional`.
@describe: Der Athlet schickt method=bizum an den markierten CheckoutService, und der Aufruf charge() geht über das Interface PaymentMethod an die gewählte Zahlungsart.

## @step:recap — Zusammenfassung
- **`@Component`** (oder `@Service`, `@Repository`, `@Controller`, `@Configuration`) + **`@ComponentScan`** = Beans, ohne `@Bean` zu schreiben.
- Das Scanning beginnt, wenn nichts anderes angegeben ist, im Package der annotierten Klasse und wird mit Filtern verfeinert.
- **Auflösung**: Typ → `@Primary` → `@Qualifier` → Parametername. Löst nichts den Gleichstand, scheitert der Start.
- **Viele**: `List<T>` und `Map<String, T>`. **Keine**: `Optional`, `required = false`, `ObjectProvider`.

> [!key-idea]
> Das Scanning findet die Beans; Typen, `@Primary` und `@Qualifier` entscheiden, wie sie verdrahtet werden.
@describe: Endansicht: BoxScanConfig, CheckoutService, MembershipRepository, das Interface PaymentMethod und seine drei Implementierungen im Context.
