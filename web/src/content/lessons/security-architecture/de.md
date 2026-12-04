---
title: "Spring Security: Architektur und Authentifizierung"
summary: Der Coach-Bereich der Box prüfte Benutzername und Passwort in jedem Endpoint von Hand, mit dem Passwort im Klartext. Sieh dir an, wie eine Filterkette jeden Request abfängt, wie jemand mit AuthenticationManager, UserDetailsService und PasswordEncoder authentifiziert wird und wo seine Identität gespeichert ist.
minutes: 15
level: intermediate
recap:
  intent: "Spring Security schützt eine Webanwendung mit einer Kette von Servlet-Filtern, die vor deinen Controllern läuft. Ein Authentifizierungsfilter extrahiert die Credentials und übergibt sie an den `AuthenticationManager`, der sie mit einem `AuthenticationProvider` prüft (Benutzer aus einem `UserDetailsService`, Passwörter mit einem `PasswordEncoder`). Das Ergebnis, eine `Authentication`, landet im `SecurityContextHolder` des Threads."
  pieces:
    - "`DelegatingFilterProxy` → `FilterChainProxy` (Bean `springSecurityFilterChain`) → `SecurityFilterChain` (eine oder mehrere)"
    - "`SecurityFilterChain` als `@Bean`, konfiguriert mit `HttpSecurity`"
    - "`AuthenticationManager` → `ProviderManager` → `AuthenticationProvider` (`DaoAuthenticationProvider`)"
    - "`UserDetailsService.loadUserByUsername()`, `UserDetails`, `User.withUsername(...).roles(...)`"
    - "`PasswordEncoder`: `BCryptPasswordEncoder`, `DelegatingPasswordEncoder` (`{bcrypt}…`)"
    - "`SecurityContextHolder` → `SecurityContext` → `Authentication` (Principal, Credentials, Authorities)"
  remember:
    - "**Authentifizierung** (authentication): wer du bist. **Autorisierung** (authorization): was du darfst"
    - "Nicht authentifiziert → **401 Unauthorized**; authentifiziert, aber nicht berechtigt → **403 Forbidden**"
    - "Die Security-Filter greifen **vor** dem `DispatcherServlet`"
    - "`roles(\"COACH\")` erzeugt die Authority `ROLE_COACH`"
    - "`SecurityContextHolder` nutzt standardmäßig ein `ThreadLocal`: Die `Authentication` gehört zum Request-Thread"
    - "Nach der Authentifizierung werden die Credentials aus der `Authentication` gelöscht (`eraseCredentials`)"
    - "Spring Boot ohne Konfiguration: alles geschützt, *Form Login* und *HTTP Basic* und ein `user` mit einem im Log generierten Passwort"
  traps:
    - "Speichere nie Passwörter im Klartext: `NoOpPasswordEncoder` ist nur für Tests"
    - "Derselbe Text zweimal mit BCrypt codiert ergibt verschiedene Hashes (zufälliges Salt): Vergleiche mit `matches()`, nicht mit `equals()`"
    - "`loadUserByUsername` muss `UsernameNotFoundException` werfen, nicht `null` zurückgeben"
    - "`WebSecurityConfigurerAdapter` gibt es nicht mehr (in Spring Security 6 entfernt): Du deklarierst `SecurityFilterChain`-Beans"
    - "`@WithMockUser` überspringt die Authentifizierung: Es testet weder deinen `UserDetailsService` noch deine Passwörter"
  related:
    - security-authorization
    - spring-mvc
    - boot-test
quiz:
  - q: Was ist der Unterschied zwischen Authentifizierung und Autorisierung?
    options:
      - Es sind Synonyme
      - Authentifizierung prüft, wer du bist; Autorisierung, was du darfst
      - Die Autorisierung kommt immer zuerst
      - Authentifizierung gibt es nur in Webanwendungen
    answer: 1
    explain: Zuerst wird die Identität festgestellt (Authentifizierung), dann wird über den Zugriff auf jede Ressource entschieden (Autorisierung). Scheitert das Erste, gibt es 401, scheitert das Zweite, 403.
  - q: Welche Rolle spielt der DelegatingFilterProxy?
    options:
      - Er prüft Passwörter
      - Er ist ein im Container registrierter Servlet-Filter, der an ein Spring-Bean delegiert, den FilterChainProxy, damit Security-Filter Beans sein können
      - Er speichert den Benutzer in der Session
      - Er ersetzt das DispatcherServlet
    answer: 1
    explain: Der Servlet-Container kennt keine Spring-Beans. DelegatingFilterProxy schlägt die Brücke zum Bean springSecurityFilterChain (einem FilterChainProxy), der wiederum die zum Request passende SecurityFilterChain wählt.
  - q: Welches Interface implementierst du, um Spring Security zu sagen, wie ein Benutzer anhand seines Namens geladen wird?
    options:
      - AuthenticationManager
      - PasswordEncoder
      - UserDetailsService
      - SecurityFilterChain
    answer: 2
    explain: UserDetailsService.loadUserByUsername liefert ein UserDetails (Benutzername, codiertes Passwort, Authorities). DaoAuthenticationProvider nutzt es zusammen mit dem PasswordEncoder, um den Login zu prüfen.
  - q: Du rufst encoder.encode("wod123") zweimal mit BCrypt auf. Was bekommst du?
    options:
      - Beide Male denselben Hash
      - Einen Fehler, weil man nicht zweimal codieren kann
      - Das Klartext-Passwort mit dem Präfix {bcrypt}
      - Zwei verschiedene Hashes, weil jeder ein zufälliges Salt enthält; matches() validiert beide
    answer: 3
    explain: BCrypt bettet das Salt in den Hash selbst ein. Deshalb vergleichst du nicht mit equals, sondern mit encoder.matches(plainText, hash).
  - q: Ein Request ohne Credentials erreicht einen Endpoint, der Authentifizierung verlangt. Was antwortet Spring Security?
    options:
      - 403 Forbidden
      - 401 Unauthorized (bei HTTP Basic zusammen mit dem Header WWW-Authenticate)
      - 404 Not Found
      - "500"
    answer: 1
    explain: Weiß es nicht, wer du bist, ist es 401. Der ExceptionTranslationFilter löst den AuthenticationEntryPoint aus, der bei HTTP Basic mit 401 und WWW-Authenticate antwortet. 403 gilt für einen authentifizierten Benutzer ohne Berechtigung.
  - q: Wo speichert Spring Security die Authentication des Benutzers des aktuellen Requests?
    options:
      - Im SecurityContext des SecurityContextHolder, der standardmäßig ein ThreadLocal nutzt
      - In einer statischen Variable, die sich alle Requests teilen
      - In der Datenbank
      - Im Bean UserDetailsService
    answer: 0
    explain: Jeder Request-Thread hat seinen eigenen SecurityContext. Du liest ihn mit SecurityContextHolder.getContext().getAuthentication() oder lässt dir von Spring MVC die Authentication oder den Principal injizieren (@AuthenticationPrincipal).
---
## @step:problem — Passwörter in jedem Endpoint
Der Coach-Bereich der Box begann mit `ManualAuthController`: Jeder Endpoint liest den Header `Authorization`, decodiert ihn aus Base64, trennt Benutzername und Passwort und vergleicht sie… **mit einem Klartext-Passwort** im Code.

- Das wiederholt sich in jedem Endpoint (und es reicht, es in einem zu vergessen).
- Die Passwörter sind nicht geschützt.
- Es vermischt Security mit Box-Logik.

> [!problem]
> Security ist ein Querschnittsthema, und ein heikles: Du willst sie nicht neu erfinden. Sie muss **vor** dem Controller greifen.
@describe: Die Athletin schickt den Header Authorization direkt an den rot hervorgehobenen ManualAuthController, der ihn von Hand decodiert und vergleicht.

## @step:filters — Eine Filterkette vor allem anderen
Spring Security klinkt sich mit **Servlet-Filtern** in die Anwendung ein, die vor dem `DispatcherServlet` laufen:

1. **`DelegatingFilterProxy`**: ein im Container (Tomcat) registrierter Filter, der **an ein Spring-Bean** namens `springSecurityFilterChain` **delegiert**. Er ist die Brücke zwischen dem Container, der Spring nicht kennt, und den Beans.
2. **`FilterChainProxy`**: dieses Bean. Es wählt, welche **`SecurityFilterChain`** für den Request gilt (es kann mehrere geben, etwa eine für `/api/**` und eine für die Webseiten).
3. Die **`SecurityFilterChain`**: die geordnete Liste der Security-Filter. Der Test listet einige auf: `SecurityContextHolderFilter`, `BasicAuthenticationFilter`, `ExceptionTranslationFilter` und `AuthorizationFilter`.

> [!key-idea]
> Vor den Filtern zwei Begriffe: **Authentifizierung** (wer du bist) und **Autorisierung** (was du darfst). Der **Principal** ist der Benutzer, die **Credentials** sein Passwort und die **Authorities** seine Berechtigungen.
@describe: Der Request GET /api/me läuft durch den DelegatingFilterProxy, der an den FilterChainProxy delegiert und dieser an die SecurityFilterChain; alle drei sind hervorgehoben.

## @step:filter-chain — Die Kette konfigurieren: ein SecurityFilterChain-Bean
Die Kette wird mit einem **`@Bean SecurityFilterChain`** konfiguriert, das aus `HttpSecurity` gebaut wird:

- `authorizeHttpRequests(...)`: `/api/public/**` ist offen (`permitAll()`), der Rest verlangt Authentifizierung.
- `httpBasic(withDefaults())`: fügt den *HTTP-Basic*-Filter hinzu.
- `csrf(...)`: siehst du in der nächsten Lektion.

> [!exam]
> In der älteren Prüfung siehst du `extends WebSecurityConfigurerAdapter` mit `configure(HttpSecurity)`. Diese Klasse ist seit Spring Security 6 **entfernt**: Heute deklarierst du `SecurityFilterChain`-Beans. Und ohne eigenes Bean **schützt Spring Boot alles**, mit Form Login, HTTP Basic und einem `user`, dessen Passwort im Log erscheint.
@describe: Der FilterChainProxy reicht den Request an die hervorgehobene SecurityFilterChain weiter, deren Konfiguration entscheidet, welche Pfade offen sind und wie authentifiziert wird.

## @step:manager — AuthenticationManager und seine Provider
Der `BasicAuthenticationFilter` holt Benutzername und Passwort aus dem Header, packt sie in ein (noch **nicht authentifiziertes**) `UsernamePasswordAuthenticationToken` und übergibt es dem **`AuthenticationManager`**:

- Die übliche Implementierung ist **`ProviderManager`**, der eine Liste von **`AuthenticationProvider`**s durchgeht und den ersten nutzt, der diesen Token-Typ *unterstützt*.
- Für Benutzername und Passwort ist das **`DaoAuthenticationProvider`**.
- Stimmt alles, liefert er eine **authentifizierte** `Authentication` zurück, mit Authorities und **ohne Credentials** (sie werden gelöscht). Sonst wirft er `BadCredentialsException`.
@describe: Die SecurityFilterChain schickt authenticate(token) an ProviderManager, der es an DaoAuthenticationProvider weitergibt; beide sind hervorgehoben.

## @step:user-details — UserDetailsService: Wer ist marta?
`DaoAuthenticationProvider` weiß nicht, wo deine Benutzer liegen. Das sagt ihm ein **`UserDetailsService`**, ein Interface mit einer einzigen Methode:

`UserDetails loadUserByUsername(String username)`

`MemberUserDetailsService` hält sie im Speicher (im echten Leben in der Datenbank). Jedes `UserDetails` trägt den Namen, das **codierte Passwort** und die **Authorities**: `roles("COACH")` erzeugt die Authority `ROLE_COACH`.

> [!warning]
> Existiert der Benutzer nicht, wirf **`UsernameNotFoundException`**; gib nie `null` zurück. Spring bringt außerdem `InMemoryUserDetailsManager` und `JdbcUserDetailsManager` einsatzbereit mit.
@describe: DaoAuthenticationProvider bittet den hervorgehobenen UserDetailsService um loadUserByUsername("marta").

## @step:encoder — PasswordEncoder: Hashes statt Passwörter
Der Provider vergleicht das empfangene Passwort mit dem gespeicherten über einen **`PasswordEncoder`**:

- `encode(raw)` erzeugt einen **gesalzenen Hash**; `matches(raw, hash)` prüft ihn.
- BCrypt steckt in jeden Hash ein **zufälliges Salt**: Denselben Text zweimal zu codieren ergibt verschiedene Hashes. Deshalb vergleichst du mit `matches`, nie mit `equals`.
- **`DelegatingPasswordEncoder`** stellt den Algorithmus voran: `{bcrypt}$2a$…`. So kannst du den Algorithmus wechseln, ohne alte Passwörter kaputtzumachen.

> [!exam]
> `PasswordEncoderFactories.createDelegatingPasswordEncoder()` nutzt standardmäßig BCrypt. `NoOpPasswordEncoder` (Klartext) existiert, ist aber deprecated und nur für Tests geeignet.
@describe: DaoAuthenticationProvider schickt matches(raw, hash) an den hervorgehobenen PasswordEncoder.

## @step:security-context — SecurityContextHolder: Wer ist da?
Ist der Benutzer authentifiziert, speichert der Filter die `Authentication` im **`SecurityContext`**, innerhalb des **`SecurityContextHolder`**. Standardmäßig ist das ein **`ThreadLocal`**: Jeder Request-Thread hat seinen eigenen.

In deinem Code liest du ihn auf drei Arten aus, und alle drei liefern **dasselbe Objekt**:

- `SecurityContextHolder.getContext().getAuthentication()`.
- Ein Parameter `Authentication` (oder `Principal`) in der Controller-Methode.
- `@AuthenticationPrincipal UserDetails user` für den Principal selbst.

> [!warning]
> Startest du Arbeit in anderen Threads (`@Async`, Executors), **wandert der Kontext nicht von selbst mit**: Du musst ihn weitergeben, etwa mit `DelegatingSecurityContextExecutor`.
@describe: Die SecurityFilterChain speichert die Authentication im hervorgehobenen SecurityContextHolder, und BoxController liest sie mit getAuthentication() aus.

## @step:request — Der vollständige Request
Alles zusammen: Der Test deckt vier Fälle mit `MockMvc` und `httpBasic(...)` aus `spring-security-test` ab:

- `/api/public/timetable` ohne Credentials → **200** (`permitAll`).
- `/api/me` ohne Credentials → **401**: Es weiß nicht, wer du bist.
- `/api/me` mit falschem Passwort → **401**.
- `/api/me` als `marta` → **200**, mit `ROLE_COACH`.

Und mit **`@WithMockUser(username = "ana", roles = "ATHLETE")`** startet der Test mit einem fertigen `SecurityContext`, **ohne die Authentifizierung zu durchlaufen**. Praktisch, um Autorisierung zu testen, aber deine Benutzer und Passwörter testet es nicht.
@describe: GET /api/me mit Basic marta durchläuft die hervorgehobene Filterkette und erreicht den Controller mit 200; ohne Credentials endet es bei 401.

## @step:recap — Zusammenfassung
- **Filter**: `DelegatingFilterProxy` → `FilterChainProxy` → `SecurityFilterChain`, vor dem `DispatcherServlet`.
- **Konfiguration**: ein `@Bean SecurityFilterChain` mit `HttpSecurity` (tschüss `WebSecurityConfigurerAdapter`).
- **Authentifizierung**: `AuthenticationManager` (`ProviderManager`) → `DaoAuthenticationProvider` → `UserDetailsService` + `PasswordEncoder`.
- **Ergebnis**: eine `Authentication` im `SecurityContextHolder` (`ThreadLocal`).
- **401** = nicht authentifiziert; **403** = nicht berechtigt (nächste Lektion).

> [!key-idea]
> Dein Controller sieht nie ein Passwort: Wenn der Request ihn erreicht, weiß Spring Security bereits, wer der Benutzer ist.
@describe: Gesamtansicht: oben die Filterkette, darunter der AuthenticationManager mit seinem Provider, der UserDetailsService und der PasswordEncoder, rechts der SecurityContextHolder.
