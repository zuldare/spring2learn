---
title: Actuator
summary: La page de statut de la box disait « OK » même quand les rameurs étaient en panne. Ajoute Actuator, décide quels endpoints exposer, écris un health indicator qui vérifie vraiment le matériel, publie des infos et des métriques avec Micrometer et crée ton propre endpoint.
minutes: 13
level: intermediate
recap:
  intent: "Spring Boot Actuator ajoute à ton application des endpoints d'exploitation (santé, infos, métriques, configuration, beans, logs…). Ils s'activent avec `spring-boot-starter-actuator`, sont publiés en HTTP ou JMX selon les réglages d'exposition et s'étendent avec tes propres `HealthIndicator`, `InfoContributor`, métriques Micrometer et `@Endpoint`."
  pieces:
    - "`spring-boot-starter-actuator` ; chemin de base `/actuator`"
    - "Endpoints : `health`, `info`, `metrics`, `env`, `beans`, `conditions`, `configprops`, `loggers`, `mappings`, `threaddump`, `heapdump`, `prometheus`, `shutdown`"
    - "`management.endpoints.web.exposure.include` / `exclude` ; `management.endpoint.<id>.enabled`"
    - "`HealthIndicator`, `Health.up()/down()`, `Status` (`UP`, `DOWN`, `OUT_OF_SERVICE`, `UNKNOWN`) ; `management.endpoint.health.show-details`"
    - "`InfoContributor`, propriétés `info.*` avec `management.info.env.enabled=true`"
    - "Micrometer : `MeterRegistry`, `Counter`, `Timer`, `Gauge`, tags"
    - "`@Endpoint(id = …)` + `@ReadOperation` (GET), `@WriteOperation` (POST), `@DeleteOperation` (DELETE)"
  remember:
    - "En HTTP, seul `health` est exposé par défaut ; les autres doivent être inclus avec `management.endpoints.web.exposure.include`"
    - "Exposé et activé sont deux choses différentes : un endpoint peut être activé sans être exposé (il répond 404 en HTTP)"
    - "Health agrège tous les `HealthIndicator` : si l'un est `DOWN`, le total est `DOWN` et la réponse HTTP est **503**"
    - "Le nom du composant de santé vient du bean sans le suffixe `HealthIndicator` : `equipmentHealthIndicator` → `equipment`"
    - "`/actuator/metrics` liste les noms ; `/actuator/metrics/{name}?tag=key:value` filtre par tag"
    - "Il existe des groupes de santé pour Kubernetes : `/actuator/health/liveness` et `/actuator/health/readiness`"
  traps:
    - "Tout exposer (`include=*`) en production sans sécurité fait fuiter des informations sensibles (`env`, `heapdump`…)"
    - "`shutdown` est désactivé par défaut : il doit être activé **et** exposé"
    - "Depuis Boot 2.6, les propriétés `info.*` n'apparaissent pas dans `/actuator/info` sauf si tu mets `management.info.env.enabled`"
    - "Les détails de santé ne sont pas affichés par défaut (`show-details=never`) ; `when-authorized` ne les montre qu'aux utilisateurs autorisés"
  related:
    - boot-properties
    - auto-configuration
    - security-authorization
quiz:
  - q: Tu ajoutes spring-boot-starter-actuator sans autre configuration. Quel endpoint répond en HTTP ?
    options:
      - Tous
      - Seulement /actuator/health (plus la page /actuator)
      - health et info
      - Aucun tant que tu n'ajoutes pas @EnableActuator
    answer: 1
    explain: Par sécurité, l'exposition web par défaut n'inclut que health. Pour en publier d'autres, management.endpoints.web.exposure.include=health,info,metrics (ou * avec prudence).
  - q: Un HealthIndicator personnalisé renvoie Health.down(). Que répond /actuator/health ?
    options:
      - 503 Service Unavailable avec le statut DOWN
      - 200 avec le statut DOWN
      - 500 Internal Server Error
      - "404"
    answer: 0
    explain: Le statut agrégé correspond à un code HTTP. DOWN et OUT_OF_SERVICE donnent 503 par défaut, pour que les load balancers et les orchestrateurs arrêtent d'envoyer du trafic à l'instance.
  - q: Tu mets info.app.name=box dans application.properties, mais /actuator/info est vide. Que manque-t-il ?
    options:
      - Redémarrer deux fois
      - Un @Bean de type Info
      - management.info.env.enabled=true (et que info soit exposé)
      - Utiliser du YAML au lieu de properties
    answer: 2
    explain: Depuis Boot 2.6, le contributor qui publie les propriétés info.* est désactivé par défaut. Tu peux aussi fournir des informations avec ton propre InfoContributor ou avec build-info et git-info.
  - q: Que fait Counter.builder("box.bookings").tag("wod", wod).register(registry).increment() ?
    options:
      - Il écrit une ligne de log
      - Il crée un nouvel endpoint
      - Il enregistre la réservation en base de données
      - Il enregistre (ou récupère) un compteur Micrometer avec ce tag et ajoute un ; il apparaît sous /actuator/metrics/box.bookings
    answer: 3
    explain: Micrometer est la façade de métriques de Spring Boot. Les tags permettent de filtrer (?tag=wod:Fran) et les registries (Prometheus, Datadog…) exportent les mêmes métriques sans changer le code.
  - q: Quelles annotations créent ton propre endpoint Actuator avec des opérations de lecture et d'écriture ?
    options:
      - "@RestController et @GetMapping"
      - "@Endpoint(id = \"boxstatus\") avec des méthodes @ReadOperation et @WriteOperation"
      - "@ActuatorEndpoint et @Get"
      - "@Component et @Scheduled"
    answer: 1
    explain: "Un @Endpoint est indépendant de la technologie : il est publié en HTTP (GET pour @ReadOperation, POST pour @WriteOperation, DELETE pour @DeleteOperation) et en JMX. Comme tout endpoint, il doit être exposé."
  - q: /actuator/beans répond 404 alors que l'endpoint existe. Pourquoi ?
    options:
      - Parce qu'il est activé mais pas exposé en HTTP
      - Parce qu'il n'y a pas de beans
      - Parce qu'il exige Spring Security
      - Parce que beans n'existe que dans Spring Boot 2
    answer: 0
    explain: Activer (l'endpoint existe) et exposer (il est joignable via une technologie) sont deux réglages distincts. Sans l'inclure dans management.endpoints.web.exposure.include, en HTTP c'est comme s'il n'existait pas.
---
## @step:problem — Un « OK » qui ment
Le load balancer demande à `/legacy/status` si l'instance va bien, et `StatusController` répond toujours `{"status": "OK"}` avec un 200.

Même si les rameurs tombent en panne, même si la base de données ne répond pas, même si la mémoire est sur le point de manquer. Et impossible de voir les métriques, la configuration ou les logs sans se connecter à la machine.

> [!problem]
> Une application en production doit dire comment elle va **vraiment**, dans un format que comprennent les load balancers, les orchestrateurs et les systèmes de monitoring.
@describe: Le load balancer envoie GET /legacy/status à StatusController, surligné en rouge, qui répond OK quoi qu'il arrive.

## @step:endpoints — Spring Boot Actuator
Ajouter **`spring-boot-starter-actuator`** apporte une série d'**endpoints d'exploitation** sous `/actuator` :

- `health` : l'état de l'application et de ses dépendances.
- `info` : des informations libres (version, build, git…).
- `metrics` : les métriques Micrometer (JVM, HTTP, tes propres métriques).
- `env`, `configprops`, `beans`, `conditions`, `mappings`, `loggers` (même pour changer les niveaux à chaud), `threaddump`, `heapdump`, `prometheus`, `shutdown`…

`GET /actuator` renvoie une page de découverte avec des liens (`_links`) vers les endpoints exposés.
@describe: Le load balancer envoie GET /actuator au point d'entrée d'Actuator, surligné, d'où partent les endpoints health, info et metrics.

## @step:exposure — Activer et exposer
Deux concepts différents :

- **Activé** (enabled) : l'endpoint existe. Presque tous le sont ; `shutdown` non.
- **Exposé** (exposed) : on peut l'atteindre via une technologie (HTTP ou JMX). **En HTTP, seul `health` est exposé par défaut.**

```properties
management.endpoints.web.exposure.include=health,info,metrics,boxstatus
management.endpoint.health.show-details=always
```

C'est pourquoi, dans le test, `/actuator/beans` répond **404** : il existe, mais il n'est pas exposé.

> [!warning]
> `include=*` expose `env`, `heapdump` ou `configprops`, qui peuvent révéler des secrets. En production, n'expose que le nécessaire et protège-le avec Spring Security (`EndpointRequest.toAnyEndpoint()`), ou sers Actuator sur un autre port avec `management.server.port`.
@describe: Actuator et les endpoints health, info et metrics sont surlignés : ce sont les seuls exposés en HTTP.

## @step:health — Un health indicator personnalisé
`/actuator/health` **agrège** tous les beans `HealthIndicator` : Boot fournit des indicateurs pour la base de données, l'espace disque, Redis… et tu ajoutes les tiens.

`EquipmentHealthIndicator` regarde les rameurs : avec 2 ou plus en état de marche, il renvoie `Health.up()`, sinon `Health.down()`, toujours avec le détail `workingRowers`.

Le composant prend le nom du bean sans le suffixe : `equipmentHealthIndicator` → **`equipment`**.

> [!spring]
> Statuts possibles : `UP`, `DOWN`, `OUT_OF_SERVICE` et `UNKNOWN`. Pour Kubernetes, il existe les groupes `liveness` et `readiness` (`/actuator/health/readiness`).
@describe: L'endpoint health appelle health() sur EquipmentHealthIndicator, surligné, qui vérifie combien de rameurs fonctionnent.

## @step:health-status — DOWN signifie 503
Avec 6 rameurs, `/actuator/health` répond **200** avec `"status": "UP"` et, comme `show-details=always`, les détails de chaque composant.

S'il ne reste qu'1 rameur, l'indicateur passe à `DOWN`, le **statut agrégé** passe à `DOWN` et la réponse HTTP est **503 Service Unavailable**. Le load balancer arrête d'envoyer du trafic à cette instance sans même lire le JSON.

> [!exam]
> `DOWN` et `OUT_OF_SERVICE` → 503 ; `UP` et `UNKNOWN` → 200. Les détails s'affichent selon `show-details` : `never` (par défaut), `when-authorized` ou `always`.
@describe: Avec les rameurs en panne, l'endpoint health, surligné, renvoie 503 DOWN au load balancer.

## @step:info — /actuator/info
`/actuator/info` rassemble ce que fournissent les **`InfoContributor`** :

- `BoxInfoContributor` ajoute un bloc `box` avec le nom et l'heure d'ouverture.
- Les propriétés **`info.*`** (`info.app.name`, `info.app.version`) apparaissent si tu actives `management.info.env.enabled=true`.
- Avec `spring-boot-maven-plugin` (goal `build-info`) ou le plugin git, aussi la version du build et le commit.

> [!exam]
> Depuis Boot 2.6, les propriétés `info.*` ne sont **pas** publiées sauf si tu actives `management.info.env.enabled`. Et `info` n'est pas non plus exposé en HTTP par défaut.
@describe: L'endpoint info, surligné, demande à BoxInfoContributor de contribute().

## @step:metrics — Des métriques avec Micrometer
Actuator utilise **Micrometer**, une façade de métriques (comme SLF4J pour les logs). Boot enregistre déjà les métriques de la JVM, du CPU, du HTTP, du pool de connexions…, et tu ajoutes les tiennes via le **`MeterRegistry`** :

- **`Counter`** : compte des choses (`box.bookings`, avec le tag `wod`).
- **`Timer`** : combien de temps prend quelque chose et à quelle fréquence (`box.booking.time`).
- **`Gauge`** : une valeur qui monte et descend (les places libres, par exemple).

`/actuator/metrics/box.bookings?tag=wod:Fran` renvoie le compteur de Fran : 2 après deux réservations.

> [!spring]
> Avec `micrometer-registry-prometheus` dans le classpath, l'endpoint `prometheus` apparaît : les mêmes métriques, au format que lit Prometheus. Ton code ne change pas.
@describe: BookingService ajoute un à box.bookings dans le MeterRegistry, tous deux surlignés, et l'endpoint metrics l'interroge en filtrant par le tag wod.

## @step:custom — Ton propre endpoint
Avec **`@Endpoint(id = "boxstatus")`**, tu crées un endpoint Actuator :

- **`@ReadOperation`** → `GET /actuator/boxstatus`.
- **`@WriteOperation`** → `POST`, avec les paramètres dans un corps JSON (`{"rowers": 4}`).
- **`@DeleteOperation`** → `DELETE`.

Il est indépendant de la technologie : le même endpoint est publié en HTTP et en JMX, avec les mêmes réglages d'exposition et de sécurité que les autres.

> [!exam]
> Un nouvel `@Endpoint` n'est **pas** exposé en HTTP tant que tu ne l'inclus pas dans `management.endpoints.web.exposure.include`. Pour les endpoints uniquement web, il existe `@WebEndpoint`.
@describe: Actuator envoie GET et POST à l'endpoint personnalisé boxstatus, surligné.

## @step:recap — Récapitulatif
- **`spring-boot-starter-actuator`** → des endpoints sous `/actuator`.
- **Activé ≠ exposé** ; en HTTP, seulement `health` par défaut (`management.endpoints.web.exposure.include`).
- **Health** : `HealthIndicator` personnalisés, statut agrégé, `DOWN` → 503, `show-details`.
- **Info** : `InfoContributor` et `info.*` (avec `management.info.env.enabled`).
- **Métriques** : Micrometer (`Counter`, `Timer`, `Gauge`, tags).
- **`@Endpoint`** + `@ReadOperation`/`@WriteOperation`/`@DeleteOperation`.

> [!key-idea]
> Actuator rend ton application exploitable : elle dit comment elle va, ce qu'elle fait et comment elle est configurée.
@describe: Vue finale : Actuator avec ses endpoints, l'endpoint personnalisé, le health indicator, l'info contributor, le MeterRegistry et, en dessous, les rameurs et BookingService.
