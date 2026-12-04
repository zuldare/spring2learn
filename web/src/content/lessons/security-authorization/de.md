---
title: "Autorisierung: URLs und Methoden"
summary: Die Berechtigungen der Box waren über die Controller verstreute ifs, und eines war falsch. Lege in der Filterkette fest, welche Rolle was darf, verstehe hasRole gegenüber hasAuthority, schütze Methoden mit @PreAuthorize und @PostAuthorize und finde heraus, warum ein POST ohne CSRF-Token 403 liefert.
minutes: 15
level: intermediate
recap:
  intent: "Ist der Benutzer authentifiziert, entscheidet Spring Security, ob er auf jede Ressource zugreifen darf. Auf URL-Ebene mit Regeln in `authorizeHttpRequests`, die der Reihe nach ausgewertet werden; auf Methodenebene mit `@PreAuthorize`, `@PostAuthorize`, `@Secured` oder `@RolesAllowed`, angewendet über einen Proxy. Wird der Zugriff verweigert, lautet die Antwort 401 (nicht authentifiziert) oder 403 (nicht berechtigt)."
  pieces:
    - "`authorizeHttpRequests(auth -> auth.requestMatchers(...).hasRole(...)…anyRequest()…)`"
    - "`permitAll()`, `denyAll()`, `authenticated()`, `hasRole()`, `hasAnyRole()`, `hasAuthority()`, `hasAnyAuthority()`, `access(...)`"
    - "`@EnableMethodSecurity` (standardmäßig `prePostEnabled`; `securedEnabled`, `jsr250Enabled`)"
    - "`@PreAuthorize(\"SpEL\")`, `@PostAuthorize(\"… returnObject …\")`, `@Secured(\"ROLE_X\")`, `@RolesAllowed(\"X\")`"
    - "`AuthorizationFilter`, `ExceptionTranslationFilter`, `AccessDeniedException`"
    - "CSRF: `CsrfFilter`, `csrf(...)`; in Tests `.with(csrf())`"
  remember:
    - "URL-Regeln werden **von oben nach unten ausgewertet, und der erste Treffer gewinnt**: spezifisch vor allgemein"
    - "`anyRequest()` kommt **zuletzt**; danach lässt sich keine Regel mehr hinzufügen"
    - "`hasRole(\"ADMIN\")` prüft die Authority `ROLE_ADMIN`; `hasAuthority(\"ROLE_ADMIN\")` ist dasselbe, nur ausgeschrieben"
    - "`@PreAuthorize` unterstützt SpEL mit den Argumenten (`#athlete`) und `authentication`; `@PostAuthorize` zusätzlich `returnObject`"
    - "`@Secured` nutzt den vollen Authority-Namen (`ROLE_COACH`) und kein SpEL; `@RolesAllowed` (JSR-250) nutzt den Rollennamen"
    - "Nicht authentifiziert → 401; authentifiziert ohne Berechtigung → 403"
    - "CSRF ist standardmäßig aktiv: Zustandsändernde Methoden (POST, PUT, DELETE, PATCH) brauchen ein Token; GET nicht"
  traps:
    - "`hasRole(\"ROLE_ADMIN\")` scheitert: Spring ergänzt das Präfix und würde `ROLE_ROLE_ADMIN` suchen (tatsächlich wirft es schon bei der Konfiguration)"
    - "Steht `requestMatchers(\"/api/**\").authenticated()` vor einer spezifischeren Regel, wird diese überdeckt"
    - "Method Security arbeitet mit Proxies: Interne Aufrufe (`this`) und private Methoden werden nicht geprüft"
    - "`@PostAuthorize` führt die Methode **vor** der Prüfung aus: Seiteneffekte kann es nicht verhindern"
    - "CSRF abzuschalten ist nur bei zustandslosen APIs sinnvoll (keine Session und keine Authentifizierungs-Cookies)"
  related:
    - security-architecture
    - aop-concepts
    - rest-controllers
quiz:
  - q: "Du hast .requestMatchers(\"/api/**\").authenticated() und darunter .requestMatchers(\"/api/admin/**\").hasRole(\"ADMIN\"). Ein authentifizierter ATHLETE ruft /api/admin/stats auf. Was passiert?"
    options:
      - 403, weil die Admin-Regel es verbietet
      - Es geht durch, weil die erste passende Regel /api/** ist und sie nur Authentifizierung verlangt
      - Spring sortiert die Regeln nach Spezifität um
      - 500 wegen widersprüchlicher Regeln
    answer: 1
    explain: Die Regeln werden in Deklarationsreihenfolge ausgewertet, und der erste Treffer gilt. Deshalb kommen spezifische Pfade vor allgemeinen und anyRequest() zuletzt.
  - q: Welche Authority prüft hasRole("COACH")?
    options:
      - COACH
      - ROLE_COACH
      - COACH_ROLE
      - Keine; Rollen und Authorities haben nichts miteinander zu tun
    answer: 1
    explain: Eine Rolle ist eine Authority mit dem Präfix ROLE_. hasRole("COACH") entspricht hasAuthority("ROLE_COACH"). Genauso erzeugt User.withUsername(...).roles("COACH") die Authority ROLE_COACH.
  - q: "Was erlaubt @PreAuthorize(\"hasRole('COACH') or #athlete == authentication.name\") bei history(String athlete)?"
    options:
      - Nur Coaches
      - Jedem authentifizierten Benutzer
      - "Niemandem; #athlete ist ungültig"
      - Coaches und der Athletin selbst, wenn sie ihre eigene Historie ansieht
    answer: 3
    explain: "@PreAuthorize wertet SpEL aus, bevor die Methode läuft, mit Zugriff auf die Argumente per Name (#athlete) und auf die aktuelle Authentication. Ist der Ausdruck false, wirft es AccessDeniedException."
  - q: Was ist nötig, damit @PreAuthorize in einer Spring-Boot-Anwendung wirkt?
    options:
      - Nichts, es ist immer aktiv
      - "@EnableMethodSecurity an einer Konfigurationsklasse"
      - "@EnableWebSecurity an jedem Controller"
      - "@Secured an der Klasse"
    answer: 1
    explain: "@EnableMethodSecurity aktiviert Method Security (standardmäßig prePostEnabled = true). Für @Secured brauchst du securedEnabled = true und für @RolesAllowed jsr250Enabled = true. Ältere Versionen nutzten @EnableGlobalMethodSecurity."
  - q: Ein authentifizierter Benutzer mit Rolle COACH macht mit MockMvc einen POST ohne .with(csrf()), und der CSRF-Schutz ist aktiv. Was ist die Antwort?
    options:
      - "200"
      - "401"
      - "403"
      - "405"
    answer: 2
    explain: Der CsrfFilter weist zustandsändernde Requests ohne gültiges CSRF-Token mit 403 ab. GET, HEAD, OPTIONS und TRACE werden nicht geprüft.
  - q: Was unterscheidet @PostAuthorize von @PreAuthorize?
    options:
      - "@PostAuthorize wird nach dem Ausführen der Methode geprüft und kann returnObject nutzen"
      - "@PostAuthorize funktioniert nur in Controllern"
      - Nichts; es sind Synonyme
      - "@PostAuthorize unterstützt kein SpEL"
    answer: 0
    explain: Es dient dazu, anhand des Ergebnisses zu entscheiden (etwa, dass das Ergebnis dem Benutzer gehört). Vorsicht, die Methode ist schon gelaufen, also verhindert es keine Seiteneffekte.
---
## @step:problem — Berechtigungen aus ifs
`IfBasedWodController` prüft Berechtigungen in jeder Methode mit `request.isUserInRole(...)`:

- `publish` verlangt `COACH`. Gut.
- `delete` verlangt **ebenfalls** `COACH`… aber WODs löschen sollte nur `ADMIN` dürfen. Jemand hat das `if` kopiert und nicht angepasst.

> [!problem]
> Über den Code verstreute Zugriffsregeln sind schwer zu prüfen und leicht falsch. Du willst sie alle zusammen an einem Ort sehen und sie greifen lassen, bevor der Controller erreicht wird.
@describe: Die Athletin mit Rolle COACH schickt DELETE wod an den rot hervorgehobenen IfBasedWodController, der sie wegen eines falsch kopierten if durchlässt.

## @step:url-rules — URL-Regeln: Der erste Treffer gewinnt
In der `SecurityFilterChain` deklariert `authorizeHttpRequests` die Regeln, und der **`AuthorizationFilter`** wendet sie auf jeden Request an:

- `/api/public/**` → `permitAll()`.
- `DELETE /api/wods/**` → `hasRole("ADMIN")`.
- `POST /api/wods/**` → `hasRole("COACH")`.
- `/api/admin/**` → `hasAuthority("ROLE_ADMIN")`.
- Alles andere → `authenticated()`.

Sie werden **von oben nach unten** ausgewertet, und **der erste Treffer gewinnt**. Deshalb kommt das Spezifische zuerst und `anyRequest()` zuletzt (Spring lässt danach keine Regeln mehr zu).

> [!exam]
> Typische Fangfrage: Eine allgemeine Regel (`/api/**`) vor einer spezifischen (`/api/admin/**`) bewirkt, dass die spezifische **nie** greift.
@describe: Der hervorgehobene AuthorizationFilter empfängt POST /api/wods und fragt den SecurityContext, ob der Benutzer ROLE_COACH hat.

## @step:roles — Rollen und Authorities
Für Spring Security ist alles eine **Authority** (`GrantedAuthority`): Strings wie `ROLE_ADMIN` oder `wods:write`. Eine **Rolle** ist eine Authority mit dem Präfix **`ROLE_`**:

- `hasRole("ADMIN")` prüft `ROLE_ADMIN` (Spring ergänzt das Präfix).
- `hasAuthority("ROLE_ADMIN")` prüft genau diesen String.
- `hasAnyRole("COACH", "ADMIN")`, `hasAnyAuthority(...)`, `denyAll()` und `access(...)` für eigene Regeln.

> [!exam]
> `hasRole("ROLE_ADMIN")` ist falsch: Es würde `ROLE_ROLE_ADMIN` suchen (Spring lehnt es tatsächlich beim Start ab). Und `roles("COACH")` an einem `User` erzeugt die Authority `ROLE_COACH`.
@describe: Der hervorgehobene SecurityContext erhält die Prüfung hasRole("ADMIN"), was der Suche nach der Authority ROLE_ADMIN entspricht.

## @step:denied — 401 oder 403
Verweigert der `AuthorizationFilter` den Zugriff, wirft er `AccessDeniedException`. Der **`ExceptionTranslationFilter`** macht daraus eine Antwort:

- Ist der Benutzer **anonym**, startet er die Authentifizierung (`AuthenticationEntryPoint`): **401**, bei HTTP Basic.
- Ist er **authentifiziert**, aber nicht berechtigt, `AccessDeniedHandler`: **403**.

Der Test spielt es durch: anonym auf `/api/wods` → 401; `ana` (ATHLETE) veröffentlicht → 403; `marta` (COACH) veröffentlicht → 200, löscht aber → 403; `root` (ADMIN) löscht → 200.
@describe: Der AuthorizationFilter schickt AccessDenied an den hervorgehobenen ExceptionTranslationFilter, der mit 403 antwortet (oder 401, wenn der Benutzer anonym ist).

## @step:pre-authorize — Method Security: @PreAuthorize
URL-Regeln wissen nichts über Daten. "Eine Athletin darf **ihre eigene** Historie sehen, ein Coach die aller" erfordert einen Blick auf die Argumente. Dafür gibt es **Method Security**:

- **`@EnableMethodSecurity`** aktiviert sie (standardmäßig mit `@PreAuthorize`/`@PostAuthorize`).
- `@PreAuthorize("hasRole('COACH') or #athlete == authentication.name")` wertet SpEL **vor** dem Ausführen von `history(athlete)` aus: `#athlete` ist das Argument und `authentication` der aktuelle Benutzer.

Das funktioniert über einen **Proxy** um `ResultService` (derselbe AOP-Mechanismus). Ist der Ausdruck false: `AccessDeniedException` → 403.

> [!warning]
> Es gelten die Proxy-Fallen: Interne Aufrufe über `this` und `private`-Methoden werden nicht geprüft.
@describe: Der Controller ruft history("leo") auf dem hervorgehobenen ResultService-Proxy auf, der im SecurityContext prüft, ob das Argument zum Namen des Benutzers passt.

## @step:post-authorize — @PostAuthorize, @Secured und @RolesAllowed
Weitere Methoden-Annotationen:

- **`@PostAuthorize("returnObject.athlete() == authentication.name or hasRole('COACH')")`**: prüft **nach** dem Ausführen, anhand des **Ergebnisses**. Nützlich für "du darfst nur deine eigenen Ergebnisse sehen". Vorsicht: Die Methode ist schon gelaufen.
- **`@Secured("ROLE_COACH")`**: die ältere Spring-Annotation. **Voller** Authority-Name und kein SpEL. Braucht `securedEnabled = true`.
- **`@RolesAllowed("ADMIN")`**: der Standard JSR-250. **Rollen**name (das Präfix wird ergänzt). Braucht `jsr250Enabled = true`.

> [!exam]
> In der älteren Prüfung siehst du `@EnableGlobalMethodSecurity(prePostEnabled = true)`. Der Nachfolger ist `@EnableMethodSecurity`, bei dem `prePostEnabled` schon aktiv ist.
@describe: Der ResultService-Proxy reicht result(2) an den echten Service weiter und prüft das zurückgegebene Objekt, bevor er es herausgibt; beide sind hervorgehoben.

## @step:own-data — Jede Athletin nur ihre eigenen Daten
`MethodSecurityTest` ruft den Service direkt auf, ohne Web, mit `@WithMockUser(username = "ana", roles = "ATHLETE")`:

- `history("ana")` funktioniert; `history("leo")` wirft `AccessDeniedException`.
- `result(1)` (von Ana) funktioniert; `result(2)` (von Leo) wirft die Exception **nach** dem Ausführen.
- `countAll()` (`@Secured("ROLE_COACH")`) wirft ebenfalls.

Ist gar kein Benutzer im Kontext, führt Method Security die Methode nicht einmal aus: `AuthenticationCredentialsNotFoundException`.
@describe: Der Controller ruft den hervorgehobenen ResultService-Proxy als ana auf: Nur die Aufrufe zu ihren eigenen Daten kommen durch.

## @step:csrf — CSRF: das überraschende 403
Mit aktivem CSRF (Standard) braucht ein **zustandsändernder** Request (POST, PUT, DELETE, PATCH) ein gültiges **CSRF-Token**. Ohne Token antwortet der **`CsrfFilter`** mit **403**, selbst wenn der Benutzer die richtige Rolle hat.

- Das schützt davor, dass eine andere Website den Browser eines eingeloggten Benutzers Requests mit dessen Cookies schicken lässt.
- In Tests: `.with(csrf())` fügt ein gültiges Token hinzu.
- GET, HEAD, OPTIONS und TRACE werden nicht geprüft (sie sollten nichts ändern).

> [!exam]
> Es abzuschalten (`csrf(c -> c.disable())`) ist bei einer **zustandslosen API** vernünftig (keine Session oder Authentifizierungs-Cookies, Tokens in Headern). In einer Webanwendung mit Session lass es an.
@describe: Ein POST ohne Token erreicht den hervorgehobenen CsrfFilter, der ihn mit 403 abweist, bevor er auf Rollen schaut.

## @step:recap — Zusammenfassung
- **URL**: `authorizeHttpRequests`, der Reihe nach, der erste Treffer gewinnt; `anyRequest()` zuletzt.
- **Rollen** = Authorities mit `ROLE_`: `hasRole("X")` = `hasAuthority("ROLE_X")`.
- **401** anonym, **403** nicht berechtigt (`ExceptionTranslationFilter`).
- **Methoden**: `@EnableMethodSecurity` + `@PreAuthorize` (SpEL, Argumente), `@PostAuthorize` (`returnObject`), `@Secured`, `@RolesAllowed`; über einen Proxy.
- **CSRF** standardmäßig aktiv: POST ohne Token → 403.

> [!key-idea]
> URL-Regeln für "wer darf hier rein"; Methodenregeln für "wer darf diese Daten anfassen".
@describe: Gesamtansicht: oben die Filterkette, der AuthorizationFilter, der Controller und der ResultService-Proxy; unten der CsrfFilter, der ExceptionTranslationFilter, der SecurityContext und der echte Service.
