---
title: Actuator
summary: La página de estado del box decía «OK» aunque los remos estuvieran rotos. Añade Actuator, decide qué endpoints exponer, escribe un indicador de salud que de verdad mire el equipamiento, publica información y métricas con Micrometer y crea tu propio endpoint.
minutes: 13
level: intermediate
recap:
  intent: "Spring Boot Actuator añade endpoints de operación a tu aplicación (salud, información, métricas, configuración, beans, logs…). Se activan con `spring-boot-starter-actuator`, se publican por HTTP o JMX según la configuración de exposición y se amplían con tus propios `HealthIndicator`, `InfoContributor`, métricas de Micrometer y `@Endpoint`."
  pieces:
    - "`spring-boot-starter-actuator`; ruta base `/actuator`"
    - "Endpoints: `health`, `info`, `metrics`, `env`, `beans`, `conditions`, `configprops`, `loggers`, `mappings`, `threaddump`, `heapdump`, `prometheus`, `shutdown`"
    - "`management.endpoints.web.exposure.include` / `exclude`; `management.endpoint.<id>.enabled`"
    - "`HealthIndicator`, `Health.up()/down()`, `Status` (`UP`, `DOWN`, `OUT_OF_SERVICE`, `UNKNOWN`); `management.endpoint.health.show-details`"
    - "`InfoContributor`, propiedades `info.*` con `management.info.env.enabled=true`"
    - "Micrometer: `MeterRegistry`, `Counter`, `Timer`, `Gauge`, etiquetas (*tags*)"
    - "`@Endpoint(id = …)` + `@ReadOperation` (GET), `@WriteOperation` (POST), `@DeleteOperation` (DELETE)"
  remember:
    - "Por HTTP solo se expone `health` por defecto; el resto hay que incluirlo con `management.endpoints.web.exposure.include`"
    - "Exponer y habilitar son cosas distintas: un endpoint puede estar habilitado y no expuesto (responde 404 por HTTP)"
    - "La salud agrega todos los `HealthIndicator`: si uno está `DOWN`, el total es `DOWN` y la respuesta HTTP es **503**"
    - "El nombre del componente de salud sale del bean sin el sufijo `HealthIndicator`: `equipmentHealthIndicator` → `equipment`"
    - "`/actuator/metrics` lista los nombres; `/actuator/metrics/{nombre}?tag=clave:valor` filtra por etiqueta"
    - "Hay grupos de salud para Kubernetes: `/actuator/health/liveness` y `/actuator/health/readiness`"
  traps:
    - "Exponer todo (`include=*`) en producción sin seguridad filtra información sensible (`env`, `heapdump`…)"
    - "`shutdown` está deshabilitado por defecto: hay que habilitarlo **y** exponerlo"
    - "Las propiedades `info.*` no aparecen en `/actuator/info` desde Boot 2.6 si no activas `management.info.env.enabled`"
    - "Los detalles de salud no se muestran por defecto (`show-details=never`); `when-authorized` los enseña solo a usuarios autorizados"
  related:
    - boot-properties
    - auto-configuration
    - security-authorization
quiz:
  - q: Añades spring-boot-starter-actuator sin más configuración. ¿Qué endpoint responde por HTTP?
    options:
      - Todos
      - Solo /actuator/health (además de la página /actuator)
      - health e info
      - Ninguno hasta que añadas @EnableActuator
    answer: 1
    explain: Por seguridad, la exposición web por defecto incluye solo health. Para publicar otros, management.endpoints.web.exposure.include=health,info,metrics (o * con cuidado).
  - q: Un HealthIndicator propio devuelve Health.down(). ¿Qué responde /actuator/health?
    options:
      - 503 Service Unavailable con status DOWN
      - 200 con status DOWN
      - 500 Internal Server Error
      - "404"
    answer: 0
    explain: El estado agregado se mapea a un código HTTP. DOWN y OUT_OF_SERVICE dan 503 por defecto, para que balanceadores y orquestadores dejen de enviar tráfico a la instancia.
  - q: Has puesto info.app.name=box en application.properties, pero /actuator/info sale vacío. ¿Qué falta?
    options:
      - Reiniciar dos veces
      - Un @Bean de tipo Info
      - management.info.env.enabled=true (y que info esté expuesto)
      - Usar YAML en lugar de properties
    answer: 2
    explain: Desde Boot 2.6 el contribuidor que publica las propiedades info.* está desactivado por defecto. También puedes aportar información con un InfoContributor propio o con build-info y git-info.
  - q: ¿Qué hace Counter.builder("box.bookings").tag("wod", wod).register(registry).increment()?
    options:
      - Escribe una línea en el log
      - Crea un endpoint nuevo
      - Guarda la reserva en la base de datos
      - Registra (o recupera) un contador de Micrometer con esa etiqueta y le suma uno; aparece en /actuator/metrics/box.bookings
    answer: 3
    explain: Micrometer es la fachada de métricas de Spring Boot. Las etiquetas permiten filtrar (?tag=wod:Fran) y los registros (Prometheus, Datadog…) exportan las mismas métricas sin cambiar el código.
  - q: ¿Con qué anotaciones creas un endpoint propio de Actuator con lectura y escritura?
    options:
      - "@RestController y @GetMapping"
      - "@Endpoint(id = \"boxstatus\") con métodos @ReadOperation y @WriteOperation"
      - "@ActuatorEndpoint y @Get"
      - "@Component y @Scheduled"
    answer: 1
    explain: Un @Endpoint es independiente de la tecnología, así que se publica por HTTP (GET para @ReadOperation, POST para @WriteOperation, DELETE para @DeleteOperation) y por JMX. Como todos, hay que exponerlo.
  - q: /actuator/beans responde 404 aunque el endpoint existe. ¿Por qué?
    options:
      - Porque está habilitado pero no expuesto por HTTP
      - Porque no hay beans
      - Porque requiere Spring Security
      - Porque beans solo existe en Spring Boot 2
    answer: 0
    explain: Habilitar (que el endpoint exista) y exponer (que sea accesible por una tecnología) son dos ajustes distintos. Sin incluirlo en management.endpoints.web.exposure.include, por HTTP es como si no estuviera.
---
## @step:problem — Un «OK» que miente
El balanceador pregunta a `/legacy/status` si la instancia está bien, y `StatusController` siempre responde `{"status": "OK"}` con un 200.

Aunque se rompan los remos, aunque la base de datos no responda, aunque la memoria esté a punto de agotarse. Y no hay forma de ver métricas, configuración o logs sin entrar en la máquina.

> [!problem]
> Una aplicación en producción necesita contar cómo está **de verdad**, con un formato que entiendan los balanceadores, los orquestadores y los sistemas de monitorización.
@describe: El balanceador envía GET /legacy/status a StatusController, resaltado en rojo, que responde OK pase lo que pase.

## @step:endpoints — Spring Boot Actuator
Añadir **`spring-boot-starter-actuator`** trae una colección de **endpoints de operación** bajo `/actuator`:

- `health`: estado de la aplicación y sus dependencias.
- `info`: información arbitraria (versión, build, git…).
- `metrics`: métricas de Micrometer (JVM, HTTP, tus propias métricas).
- `env`, `configprops`, `beans`, `conditions`, `mappings`, `loggers` (incluso para cambiar niveles en caliente), `threaddump`, `heapdump`, `prometheus`, `shutdown`…

`GET /actuator` devuelve una página de descubrimiento con enlaces (`_links`) a los endpoints expuestos.
@describe: El balanceador envía GET /actuator al punto de entrada de Actuator, resaltado, del que cuelgan los endpoints health, info y metrics.

## @step:exposure — Habilitar y exponer
Dos conceptos distintos:

- **Habilitado**: el endpoint existe. Casi todos lo están; `shutdown` no.
- **Expuesto**: se puede llegar a él por una tecnología (HTTP o JMX). **Por HTTP, solo `health` está expuesto por defecto.**

```properties
management.endpoints.web.exposure.include=health,info,metrics,boxstatus
management.endpoint.health.show-details=always
```

Por eso, en el test, `/actuator/beans` responde **404**: existe, pero no está expuesto.

> [!warning]
> `include=*` expone `env`, `heapdump` o `configprops`, que pueden revelar secretos. En producción, expón lo justo y protégelo con Spring Security (`EndpointRequest.toAnyEndpoint()`), o sirve Actuator en otro puerto con `management.server.port`.
@describe: Actuator y los endpoints health, info y metrics están resaltados: son los únicos expuestos por HTTP.

## @step:health — Un indicador de salud propio
`/actuator/health` **agrega** todos los beans `HealthIndicator`: Boot trae indicadores para la base de datos, el disco, Redis… y tú añades los tuyos.

`EquipmentHealthIndicator` mira los remos: con 2 o más funcionando devuelve `Health.up()`, si no `Health.down()`, siempre con el detalle `workingRowers`.

El componente se llama como el bean sin el sufijo: `equipmentHealthIndicator` → **`equipment`**.

> [!spring]
> Estados posibles: `UP`, `DOWN`, `OUT_OF_SERVICE` y `UNKNOWN`. Para Kubernetes existen los grupos `liveness` y `readiness` (`/actuator/health/readiness`).
@describe: El endpoint health llama a health() en EquipmentHealthIndicator, resaltado, que consulta cuántos remos funcionan.

## @step:health-status — DOWN significa 503
Con 6 remos, `/actuator/health` responde **200** con `"status": "UP"` y, como `show-details=always`, los detalles de cada componente.

Si quedan 1 remo, el indicador pasa a `DOWN`, el **estado agregado** pasa a `DOWN` y la respuesta HTTP es **503 Service Unavailable**. El balanceador deja de enviar tráfico a esta instancia sin leer el JSON.

> [!exam]
> `DOWN` y `OUT_OF_SERVICE` → 503; `UP` y `UNKNOWN` → 200. Los detalles se ven según `show-details`: `never` (por defecto), `when-authorized` o `always`.
@describe: Con los remos rotos, el endpoint health, resaltado, devuelve 503 DOWN al balanceador.

## @step:info — /actuator/info
`/actuator/info` junta lo que aportan los **`InfoContributor`**:

- `BoxInfoContributor` añade un bloque `box` con el nombre y el horario.
- Las propiedades **`info.*`** (`info.app.name`, `info.app.version`) aparecen si activas `management.info.env.enabled=true`.
- Con `spring-boot-maven-plugin` (objetivo `build-info`) o el plugin de git, también la versión del build y el commit.

> [!exam]
> Desde Boot 2.6, las propiedades `info.*` **no** se publican si no activas `management.info.env.enabled`. Y `info` tampoco está expuesto por HTTP por defecto.
@describe: El endpoint info, resaltado, pide contribute() a BoxInfoContributor.

## @step:metrics — Métricas con Micrometer
Actuator usa **Micrometer**, una fachada de métricas (como SLF4J para los logs). Boot registra ya métricas de JVM, CPU, HTTP, pools de conexiones…, y tú añades las tuyas con el **`MeterRegistry`**:

- **`Counter`**: cuenta cosas (`box.bookings`, con la etiqueta `wod`).
- **`Timer`**: cuánto tarda algo y cuántas veces (`box.booking.time`).
- **`Gauge`**: un valor que sube y baja (por ejemplo, plazas libres).

`/actuator/metrics/box.bookings?tag=wod:Fran` devuelve el contador de Fran: 2 tras dos reservas.

> [!spring]
> Con `micrometer-registry-prometheus` en el classpath aparece el endpoint `prometheus`: las mismas métricas, en el formato que lee Prometheus. Tu código no cambia.
@describe: BookingService suma uno a box.bookings en el MeterRegistry, los dos resaltados, y el endpoint metrics lo consulta filtrando por la etiqueta wod.

## @step:custom — Tu propio endpoint
Con **`@Endpoint(id = "boxstatus")`** creas un endpoint de Actuator:

- **`@ReadOperation`** → `GET /actuator/boxstatus`.
- **`@WriteOperation`** → `POST`, con los parámetros en un JSON (`{"rowers": 4}`).
- **`@DeleteOperation`** → `DELETE`.

Es independiente de la tecnología: el mismo endpoint se publica por HTTP y por JMX, con la misma configuración de exposición y seguridad que los demás.

> [!exam]
> Un `@Endpoint` nuevo **no** está expuesto por HTTP hasta que lo incluyes en `management.endpoints.web.exposure.include`. Para endpoints solo web existe `@WebEndpoint`.
@describe: Actuator envía GET y POST al endpoint propio boxstatus, resaltado.

## @step:recap — Resumen
- **`spring-boot-starter-actuator`** → endpoints bajo `/actuator`.
- **Habilitar ≠ exponer**; por HTTP solo `health` por defecto (`management.endpoints.web.exposure.include`).
- **Salud**: `HealthIndicator` propios, estado agregado, `DOWN` → 503, `show-details`.
- **Info**: `InfoContributor` e `info.*` (con `management.info.env.enabled`).
- **Métricas**: Micrometer (`Counter`, `Timer`, `Gauge`, etiquetas).
- **`@Endpoint`** + `@ReadOperation`/`@WriteOperation`/`@DeleteOperation`.

> [!key-idea]
> Actuator convierte tu aplicación en algo que se puede operar: dice cómo está, qué hace y cómo está configurada.
@describe: Vista final: Actuator con sus endpoints, el endpoint propio, el indicador de salud, el contribuidor de info, el MeterRegistry y, abajo, los remos y BookingService.
