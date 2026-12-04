---
title: Actuator
summary: Die Statusseite der Box sagte "OK", selbst wenn die Rudergeräte kaputt waren. Füge Actuator hinzu, entscheide, welche Endpoints du freigibst, schreibe einen Health Indicator, der die Geräte wirklich prüft, veröffentliche Infos und Metriken mit Micrometer und erstelle deinen eigenen Endpoint.
minutes: 13
level: intermediate
recap:
  intent: "Spring Boot Actuator fügt deiner Anwendung operative Endpoints hinzu (Health, Info, Metriken, Konfiguration, Beans, Logs…). Sie werden mit `spring-boot-starter-actuator` aktiviert, je nach Exposure-Einstellungen über HTTP oder JMX veröffentlicht und mit eigenen `HealthIndicator`s, `InfoContributor`s, Micrometer-Metriken und `@Endpoint`s erweitert."
  pieces:
    - "`spring-boot-starter-actuator`; Basispfad `/actuator`"
    - "Endpoints: `health`, `info`, `metrics`, `env`, `beans`, `conditions`, `configprops`, `loggers`, `mappings`, `threaddump`, `heapdump`, `prometheus`, `shutdown`"
    - "`management.endpoints.web.exposure.include` / `exclude`; `management.endpoint.<id>.enabled`"
    - "`HealthIndicator`, `Health.up()/down()`, `Status` (`UP`, `DOWN`, `OUT_OF_SERVICE`, `UNKNOWN`); `management.endpoint.health.show-details`"
    - "`InfoContributor`, Properties `info.*` mit `management.info.env.enabled=true`"
    - "Micrometer: `MeterRegistry`, `Counter`, `Timer`, `Gauge`, Tags"
    - "`@Endpoint(id = …)` + `@ReadOperation` (GET), `@WriteOperation` (POST), `@DeleteOperation` (DELETE)"
  remember:
    - "Über HTTP ist standardmäßig nur `health` freigegeben (exposed); den Rest musst du mit `management.endpoints.web.exposure.include` aufnehmen"
    - "Freigegeben und aktiviert sind zwei Dinge: Ein Endpoint kann aktiviert und nicht freigegeben sein (über HTTP antwortet er 404)"
    - "Health aggregiert alle `HealthIndicator`s: Ist einer `DOWN`, ist das Gesamtergebnis `DOWN` und die HTTP-Antwort **503**"
    - "Der Name der Health-Komponente kommt vom Bean ohne das Suffix `HealthIndicator`: `equipmentHealthIndicator` → `equipment`"
    - "`/actuator/metrics` listet die Namen; `/actuator/metrics/{name}?tag=key:value` filtert nach Tag"
    - "Für Kubernetes gibt es Health-Gruppen: `/actuator/health/liveness` und `/actuator/health/readiness`"
  traps:
    - "Alles freizugeben (`include=*`) in Produktion ohne Security verrät sensible Informationen (`env`, `heapdump`…)"
    - "`shutdown` ist standardmäßig deaktiviert: Er muss aktiviert **und** freigegeben werden"
    - "Seit Boot 2.6 erscheinen `info.*`-Properties nicht in `/actuator/info`, außer du setzt `management.info.env.enabled`"
    - "Health-Details werden standardmäßig nicht angezeigt (`show-details=never`); `when-authorized` zeigt sie nur berechtigten Benutzern"
  related:
    - boot-properties
    - auto-configuration
    - security-authorization
quiz:
  - q: Du fügst spring-boot-starter-actuator ohne weitere Konfiguration hinzu. Welcher Endpoint antwortet über HTTP?
    options:
      - Alle
      - Nur /actuator/health (plus die Seite /actuator)
      - health und info
      - Keiner, bis du @EnableActuator hinzufügst
    answer: 1
    explain: Aus Sicherheitsgründen enthält die Standard-Web-Exposure nur health. Um weitere zu veröffentlichen, management.endpoints.web.exposure.include=health,info,metrics (oder * mit Vorsicht).
  - q: Ein eigener HealthIndicator liefert Health.down(). Was antwortet /actuator/health?
    options:
      - 503 Service Unavailable mit Status DOWN
      - 200 mit Status DOWN
      - 500 Internal Server Error
      - "404"
    answer: 0
    explain: Der aggregierte Status wird auf einen HTTP-Code abgebildet. DOWN und OUT_OF_SERVICE ergeben standardmäßig 503, damit Load Balancer und Orchestratoren keinen Traffic mehr an die Instanz schicken.
  - q: Du setzt info.app.name=box in application.properties, aber /actuator/info ist leer. Was fehlt?
    options:
      - Zweimal neu starten
      - Ein @Bean vom Typ Info
      - management.info.env.enabled=true (und dass info freigegeben ist)
      - YAML statt Properties zu verwenden
    answer: 2
    explain: Seit Boot 2.6 ist der Contributor, der info.*-Properties veröffentlicht, standardmäßig aus. Informationen kannst du auch mit einem eigenen InfoContributor oder mit build-info und git-info beisteuern.
  - q: Was bewirkt Counter.builder("box.bookings").tag("wod", wod).register(registry).increment()?
    options:
      - Es schreibt eine Logzeile
      - Es erstellt einen neuen Endpoint
      - Es speichert die Buchung in der Datenbank
      - Es registriert (oder holt) einen Micrometer-Counter mit diesem Tag und erhöht ihn um eins; er erscheint unter /actuator/metrics/box.bookings
    answer: 3
    explain: Micrometer ist die Metrik-Fassade von Spring Boot. Tags erlauben Filter (?tag=wod:Fran), und Registries (Prometheus, Datadog…) exportieren dieselben Metriken ohne Codeänderungen.
  - q: Mit welchen Annotationen erstellst du einen eigenen Actuator-Endpoint mit Lese- und Schreiboperationen?
    options:
      - "@RestController und @GetMapping"
      - "@Endpoint(id = \"boxstatus\") mit Methoden @ReadOperation und @WriteOperation"
      - "@ActuatorEndpoint und @Get"
      - "@Component und @Scheduled"
    answer: 1
    explain: Ein @Endpoint ist technologieunabhängig und wird daher über HTTP (GET für @ReadOperation, POST für @WriteOperation, DELETE für @DeleteOperation) und über JMX veröffentlicht. Wie jeder Endpoint muss er freigegeben werden.
  - q: /actuator/beans antwortet 404, obwohl der Endpoint existiert. Warum?
    options:
      - Weil er aktiviert, aber nicht über HTTP freigegeben ist
      - Weil es keine Beans gibt
      - Weil er Spring Security verlangt
      - Weil beans nur in Spring Boot 2 existiert
    answer: 0
    explain: Aktivieren (der Endpoint existiert) und Freigeben (er ist über eine Technologie erreichbar) sind zwei getrennte Einstellungen. Ohne Aufnahme in management.endpoints.web.exposure.include ist er über HTTP so gut wie nicht vorhanden.
---
## @step:problem — Ein "OK", das lügt
Der Load Balancer fragt `/legacy/status`, ob es der Instanz gut geht, und `StatusController` antwortet immer `{"status": "OK"}` mit 200.

Auch wenn die Rudergeräte kaputt sind, die Datenbank nicht antwortet oder der Speicher bald ausgeht. Und Metriken, Konfiguration oder Logs siehst du nur, wenn du dich auf der Maschine einloggst.

> [!problem]
> Eine Anwendung in Produktion muss sagen, wie es ihr **wirklich** geht, in einem Format, das Load Balancer, Orchestratoren und Monitoring-Systeme verstehen.
@describe: Der Load Balancer schickt GET /legacy/status an den rot hervorgehobenen StatusController, der in jedem Fall OK antwortet.

## @step:endpoints — Spring Boot Actuator
**`spring-boot-starter-actuator`** bringt eine Sammlung **operativer Endpoints** unter `/actuator` mit:

- `health`: der Zustand der Anwendung und ihrer Abhängigkeiten.
- `info`: beliebige Informationen (Version, Build, Git…).
- `metrics`: Micrometer-Metriken (JVM, HTTP, eigene Metriken).
- `env`, `configprops`, `beans`, `conditions`, `mappings`, `loggers` (sogar um Log-Level im laufenden Betrieb zu ändern), `threaddump`, `heapdump`, `prometheus`, `shutdown`…

`GET /actuator` liefert eine Discovery-Seite mit Links (`_links`) zu den freigegebenen Endpoints.
@describe: Der Load Balancer schickt GET /actuator an den hervorgehobenen Einstiegspunkt von Actuator, an dem die Endpoints health, info und metrics hängen.

## @step:exposure — Aktivieren und freigeben
Zwei verschiedene Konzepte:

- **Aktiviert** (enabled): Der Endpoint existiert. Das sind fast alle; `shutdown` nicht.
- **Freigegeben** (exposed): Er ist über eine Technologie erreichbar (HTTP oder JMX). **Über HTTP ist standardmäßig nur `health` freigegeben.**

```properties
management.endpoints.web.exposure.include=health,info,metrics,boxstatus
management.endpoint.health.show-details=always
```

Deshalb antwortet `/actuator/beans` im Test mit **404**: Er existiert, ist aber nicht freigegeben.

> [!warning]
> `include=*` gibt `env`, `heapdump` oder `configprops` frei, die Geheimnisse verraten können. Gib in Produktion nur frei, was du brauchst, und schütze es mit Spring Security (`EndpointRequest.toAnyEndpoint()`), oder betreibe Actuator mit `management.server.port` auf einem anderen Port.
@describe: Actuator und die Endpoints health, info und metrics sind hervorgehoben: Nur sie sind über HTTP freigegeben.

## @step:health — Ein eigener Health Indicator
`/actuator/health` **aggregiert** alle `HealthIndicator`-Beans: Boot bringt Indicators für Datenbank, Speicherplatz, Redis… mit, und du fügst eigene hinzu.

`EquipmentHealthIndicator` schaut sich die Rudergeräte an: Funktionieren 2 oder mehr, liefert er `Health.up()`, sonst `Health.down()`, immer mit dem Detail `workingRowers`.

Die Komponente heißt wie das Bean ohne Suffix: `equipmentHealthIndicator` → **`equipment`**.

> [!spring]
> Mögliche Status: `UP`, `DOWN`, `OUT_OF_SERVICE` und `UNKNOWN`. Für Kubernetes gibt es die Gruppen `liveness` und `readiness` (`/actuator/health/readiness`).
@describe: Der Endpoint health ruft health() auf dem hervorgehobenen EquipmentHealthIndicator auf, der prüft, wie viele Rudergeräte funktionieren.

## @step:health-status — DOWN heißt 503
Mit 6 Rudergeräten antwortet `/actuator/health` mit **200** und `"status": "UP"` und, da `show-details=always`, mit den Details jeder Komponente.

Bleibt nur 1 Rudergerät übrig, wird der Indicator `DOWN`, der **aggregierte Status** wird `DOWN`, und die HTTP-Antwort ist **503 Service Unavailable**. Der Load Balancer schickt keinen Traffic mehr an diese Instanz, ohne das JSON zu lesen.

> [!exam]
> `DOWN` und `OUT_OF_SERVICE` → 503; `UP` und `UNKNOWN` → 200. Details werden je nach `show-details` angezeigt: `never` (Standard), `when-authorized` oder `always`.
@describe: Mit kaputten Rudergeräten liefert der hervorgehobene Endpoint health dem Load Balancer 503 DOWN.

## @step:info — /actuator/info
`/actuator/info` sammelt, was die **`InfoContributor`**s beisteuern:

- `BoxInfoContributor` fügt einen Block `box` mit Name und Öffnungszeit hinzu.
- Die **`info.*`**-Properties (`info.app.name`, `info.app.version`) erscheinen, wenn du `management.info.env.enabled=true` aktivierst.
- Mit `spring-boot-maven-plugin` (Goal `build-info`) oder dem Git-Plugin auch die Build-Version und der Commit.

> [!exam]
> Seit Boot 2.6 werden `info.*`-Properties **nicht** veröffentlicht, außer du aktivierst `management.info.env.enabled`. Und auch `info` ist über HTTP standardmäßig nicht freigegeben.
@describe: Der hervorgehobene Endpoint info bittet BoxInfoContributor um contribute().

## @step:metrics — Metriken mit Micrometer
Actuator nutzt **Micrometer**, eine Metrik-Fassade (wie SLF4J fürs Logging). Boot registriert bereits Metriken für JVM, CPU, HTTP, Connection Pool…, und du fügst eigene über die **`MeterRegistry`** hinzu:

- **`Counter`**: zählt Dinge (`box.bookings`, mit dem Tag `wod`).
- **`Timer`**: wie lange etwas dauert und wie oft (`box.booking.time`).
- **`Gauge`**: ein Wert, der steigt und fällt (etwa freie Plätze).

`/actuator/metrics/box.bookings?tag=wod:Fran` liefert den Counter für Fran: 2 nach zwei Buchungen.

> [!spring]
> Mit `micrometer-registry-prometheus` auf dem Classpath erscheint der Endpoint `prometheus`: dieselben Metriken im Format, das Prometheus liest. Dein Code ändert sich nicht.
@describe: BookingService erhöht box.bookings in der MeterRegistry, beide hervorgehoben, und der Endpoint metrics fragt den Wert gefiltert nach dem Tag wod ab.

## @step:custom — Dein eigener Endpoint
Mit **`@Endpoint(id = "boxstatus")`** erstellst du einen Actuator-Endpoint:

- **`@ReadOperation`** → `GET /actuator/boxstatus`.
- **`@WriteOperation`** → `POST`, mit den Parametern in einem JSON-Body (`{"rowers": 4}`).
- **`@DeleteOperation`** → `DELETE`.

Er ist technologieunabhängig: Derselbe Endpoint wird über HTTP und JMX veröffentlicht, mit denselben Exposure- und Security-Einstellungen wie die anderen.

> [!exam]
> Ein neuer `@Endpoint` ist über HTTP **nicht** freigegeben, bis du ihn in `management.endpoints.web.exposure.include` aufnimmst. Für reine Web-Endpoints gibt es `@WebEndpoint`.
@describe: Actuator schickt GET und POST an den hervorgehobenen eigenen Endpoint boxstatus.

## @step:recap — Zusammenfassung
- **`spring-boot-starter-actuator`** → Endpoints unter `/actuator`.
- **Aktiviert ≠ freigegeben**; über HTTP standardmäßig nur `health` (`management.endpoints.web.exposure.include`).
- **Health**: eigene `HealthIndicator`s, aggregierter Status, `DOWN` → 503, `show-details`.
- **Info**: `InfoContributor` und `info.*` (mit `management.info.env.enabled`).
- **Metriken**: Micrometer (`Counter`, `Timer`, `Gauge`, Tags).
- **`@Endpoint`** + `@ReadOperation`/`@WriteOperation`/`@DeleteOperation`.

> [!key-idea]
> Actuator macht deine Anwendung betreibbar: Sie sagt, wie es ihr geht, was sie tut und wie sie konfiguriert ist.
@describe: Gesamtansicht: Actuator mit seinen Endpoints, der eigene Endpoint, der Health Indicator, der Info Contributor, die MeterRegistry und darunter die Rudergeräte und BookingService.
