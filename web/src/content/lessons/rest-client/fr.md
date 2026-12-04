---
title: Appeler des API REST
summary: "Le box a besoin du WOD du jour fourni par un service externe, et la première version ouvrait des connexions HTTP à la main. Découvre RestTemplate, sur lequel porte l'examen, et RestClient, son successeur fluide, comment ils gèrent les erreurs HTTP et comment les tester sans réseau avec MockRestServiceServer."
minutes: 13
level: intermediate
recap:
  intent: "`RestTemplate` et `RestClient` sont les clients HTTP synchrones de Spring : ils construisent la requête, convertissent les objets depuis et vers le JSON avec les mêmes `HttpMessageConverter` que Spring MVC et transforment les statuts 4xx/5xx en exceptions. `RestTemplate` a une méthode nommée par opération ; `RestClient` (Spring 6.1+), une API fluide."
  pieces:
    - "`RestTemplate` : `getForObject`, `getForEntity`, `postForObject`, `postForEntity`, `postForLocation`, `put`, `delete`, `exchange`, `execute`"
    - "`RestClient` : `get()/post()/put()/delete()` → `.uri(...)` → `.retrieve()` → `.body(T)` / `.toEntity(T)` / `.toBodilessEntity()`"
    - "`ParameterizedTypeReference<List<Wod>>` : types génériques dans la réponse"
    - "`HttpClientErrorException` (4xx), `HttpServerErrorException` (5xx), toutes deux des `RestClientResponseException`"
    - "`RestTemplateBuilder` et `RestClient.Builder` : construits par Spring Boot, déjà configurés"
    - "`@RestClientTest` + `MockRestServiceServer` : tester le client sans réseau"
  remember:
    - "`getForObject` ne renvoie que le corps ; `getForEntity`, une `ResponseEntity` avec statut et en-têtes"
    - "`postForLocation` renvoie l'en-tête `Location` (une `URI`)"
    - "`exchange` est la méthode générale : verbe, `HttpEntity` (corps et en-têtes) et type de réponse"
    - "Les variables de template (`/wods/{name}`) sont remplies à partir des arguments supplémentaires ou d'une `Map`"
    - "`RestTemplate` est en **mode maintenance** : il n'est pas supprimé, mais les nouvelles options sont `RestClient` (synchrone) ou `WebClient` (réactif)"
    - "Injecte le **builder** de Spring Boot, n'appelle pas `new RestTemplate()` : tu hérites ainsi des converters, timeouts et personnalisations"
  traps:
    - "Avec `RestTemplate`, un 404 lève `HttpClientErrorException.NotFound` ; il ne renvoie pas `null`"
    - "Pour `List<Wod>`, il te faut `ParameterizedTypeReference` (ou un tableau `Wod[]`) ; `List.class` perd le type générique"
    - "`put` et `delete` de `RestTemplate` renvoient `void` ; pour lire la réponse, utilise `exchange`"
    - "Avec `rootUri`/`baseUrl`, les attentes de `MockRestServiceServer` utilisent le chemin relatif"
  related:
    - rest-controllers
    - boot-test
    - auto-configuration
quiz:
  - q: Quelle méthode de RestTemplate te donne le code de statut et les en-têtes en plus du corps ?
    options:
      - getForObject
      - getForEntity
      - headForHeaders
      - postForLocation
    answer: 1
    explain: Les méthodes …ForEntity renvoient une ResponseEntity<T> avec statut, en-têtes et corps. Les …ForObject ne renvoient que le corps converti.
  - q: "rest.getForObject(\"/wods/{name}\", Wod.class, \"Nope\") reçoit un 404. Que se passe-t-il ?"
    options:
      - Il renvoie null
      - Il renvoie un Wod vide
      - Il lève HttpClientErrorException (plus précisément HttpClientErrorException.NotFound)
      - Il lève HttpServerErrorException
    answer: 2
    explain: Le DefaultResponseErrorHandler de RestTemplate transforme les 4xx en HttpClientErrorException et les 5xx en HttpServerErrorException. Tu peux le changer avec ton propre ResponseErrorHandler.
  - q: Tu veux recevoir une List<Wod>. Qu'utilises-tu avec RestTemplate ?
    options:
      - getForObject(url, List.class)
      - exchange(url, HttpMethod.GET, null, new ParameterizedTypeReference<List<Wod>>() {})
      - getForObject(url, List<Wod>.class)
      - Ce n'est pas possible
    answer: 1
    explain: À cause du type erasure, List.class ne sait pas que les éléments sont des Wod et Jackson créerait des maps. ParameterizedTypeReference conserve le type générique complet. Demander un Wod[] fonctionne aussi.
  - q: Que renvoie postForLocation ?
    options:
      - Le corps de la réponse
      - Le code de statut
      - Rien (void)
      - L'URI de l'en-tête Location
    answer: 3
    explain: C'est la méthode prévue pour un POST qui crée une ressource et répond 201 avec Location. Pour le corps, postForObject ; pour tout, postForEntity.
  - q: Quelle affirmation sur RestClient est correcte ?
    options:
      - Il est réactif et renvoie Mono/Flux
      - C'est un client synchrone avec une API fluide (Spring 6.1+), qui utilise la même infrastructure que RestTemplate
      - Il remplace MockMvc dans les tests
      - Il ne fonctionne qu'avec XML
    answer: 1
    explain: RestClient est le successeur synchrone de RestTemplate. WebClient est le réactif. Tous deux partagent les converters et le style fluide.
  - q: Que fait @RestClientTest(WodClient.class) ?
    options:
      - Il ne démarre que ce dont le client a besoin (Jackson, builders) et met en place un MockRestServiceServer qui répond à la place du vrai service
      - Il démarre toute l'application avec un vrai serveur
      - Il génère le client à partir d'une interface
      - Il envoie des requêtes au vrai service en mode test
    answer: 0
    explain: C'est une test slice pour les clients REST. MockRestServiceServer intercepte les requêtes, vérifie que ce sont celles attendues et renvoie les réponses préparées, sans réseau.
---
## @step:problem — Du HTTP à la main
Le box affiche le WOD du jour sur son écran, et il vient d'un service externe, le *whiteboard*. La première version utilise `HttpURLConnection` :

- elle ouvre la connexion et fixe la méthode et les en-têtes à la main,
- elle vérifie le code de statut à la main,
- elle lit le *stream*… et se retrouve avec une `String` JSON qu'il faut encore convertir.

> [!problem]
> Le même code de plomberie à chaque appel, aucune conversion en objets et des erreurs HTTP gérées n'importe comment.
@describe: WodController appelle todayAsJson() sur UrlConnectionWodClient, surligné en rouge, qui ouvre la connexion vers la Whiteboard API, hors du contexte.

## @step:rest-template — RestTemplate : lire
`RestTemplate` est le client HTTP classique de Spring (et celui de l'examen). Il applique le pattern *template* : connexion, converters et erreurs sont son affaire ; toi, tu demandes la ressource.

- **`getForObject("/wods/today", Wod.class)`** : fait un GET et transforme le JSON en `Wod` avec le `HttpMessageConverter` de Jackson.
- **`getForEntity(...)`** : la même chose mais avec une `ResponseEntity<Wod>` (statut, en-têtes et corps).
- Variables de template : `getForObject("/wods/{name}", Wod.class, name)`.

Le client est construit avec le **`RestTemplateBuilder`** fourni par Spring Boot, déjà configuré avec les converters ; `rootUri(...)` fixe l'URL de base.
@describe: LegacyWodClient, avec RestTemplate, envoie GET /wods/today à la Whiteboard API et le converter, surligné, transforme le JSON en Wod.

## @step:write — RestTemplate : écrire et exchange
Pour les autres verbes :

- **`postForObject`** (corps de la réponse), **`postForEntity`** (tout) et **`postForLocation`** (seulement l'en-tête `Location`).
- **`put(url, body, vars)`** et **`delete(url, vars)`**, qui renvoient `void`.
- **`exchange(url, method, HttpEntity, type)`** : la méthode générale, avec des en-têtes personnalisés et n'importe quel verbe.

Pour les types génériques comme `List<Wod>`, il te faut **`ParameterizedTypeReference`** : `List.class` perd le type des éléments à cause du type erasure de Java.
@describe: LegacyWodClient, surligné, envoie POST, PUT et DELETE à la Whiteboard API.

## @step:errors — Les erreurs HTTP comme exceptions
Par défaut, le `ResponseErrorHandler` de `RestTemplate` transforme les statuts d'erreur en exceptions :

- **4xx** → `HttpClientErrorException` (avec des sous-classes : `NotFound`, `BadRequest`, `Unauthorized`…).
- **5xx** → `HttpServerErrorException`.
- Toutes deux étendent `RestClientResponseException`, qui donne accès au statut et au corps.

Le test répond 404 et 500 avec `MockRestServiceServer` et vérifie les deux exceptions.

> [!exam]
> Un 404 ne renvoie **pas** `null` : il lève une exception. Si tu veux un autre comportement, enregistre ton propre `ResponseErrorHandler` sur le builder.
@describe: Les handlers de statut, surlignés, reçoivent un 404 et le transforment en exception.

## @step:rest-client — RestClient : l'API fluide
Depuis Spring 6.1, **`RestClient`** est le successeur synchrone de `RestTemplate`, avec une API fluide :

`rest.get().uri("/wods/today").accept(JSON).retrieve().body(Wod.class)`

- `retrieve()` envoie la requête ; ensuite, tu choisis ce que tu veux : `body(T)`, `toEntity(T)` (avec statut et en-têtes) ou `toBodilessEntity()`.
- `post().contentType(JSON).body(wod)` transforme l'objet en JSON.
- Mêmes converters, mêmes erreurs (`RestClientResponseException`) et `ParameterizedTypeReference` pour les génériques.

> [!spring]
> `RestTemplate` est en **mode maintenance** : il fonctionne toujours, mais les nouvelles options sont `RestClient` (synchrone) ou `WebClient` (réactif). Pour l'examen, maîtrise les méthodes de `RestTemplate`.
@describe: WodController appelle today() sur WodClient, avec RestClient et surligné, qui envoie get().retrieve() à la Whiteboard API.

## @step:on-status — onStatus : tes propres exceptions
Avec `RestClient`, tu peux décider quoi faire de chaque statut sans toucher au handler global :

`.retrieve().onStatus(status -> status.isSameCodeAs(NOT_FOUND), (req, res) -> { throw new WodNotFoundException(name); })`

Ainsi, le reste de l'application voit une exception du domaine (`WodNotFoundException`) au lieu d'une exception HTTP générique.
@describe: WodClient envoie onStatus(404) aux handlers de statut, tous surlignés, pour lever sa propre exception.

## @step:builder — Les builders de Spring Boot
Regarde les constructeurs : les clients **n'appellent pas `new RestTemplate()` ni `RestClient.create()`** ; ils reçoivent un **builder** de Spring Boot :

- `RestClient.Builder` et `RestTemplateBuilder` arrivent déjà configurés avec les `HttpMessageConverter` (Jackson…) et avec ce qu'ajoutent les beans `RestClientCustomizer`/`RestTemplateCustomizer` de l'application (timeouts, en-têtes, métriques).
- Le `RestClient.Builder` est un bean de scope **prototype** : chaque client en reçoit une copie et peut changer son `baseUrl` sans affecter les autres.

> [!warning]
> Un `new RestTemplate()` fait à la main n'a aucune des personnalisations de Boot ni les métriques d'Actuator, et `@RestClientTest` ne l'intercepte **pas**.
@describe: Le contexte, WodClient et les converters, surlignés : le builder arrive déjà configuré par Spring Boot.

## @step:testing — Tester sans réseau : MockRestServiceServer
**`@RestClientTest(WodClient.class)`** est une *test slice* qui ne démarre que le client, Jackson et les builders, et met en place un **`MockRestServiceServer`** qui intercepte les requêtes :

1. `server.expect(requestTo(...))` déclare la requête attendue (et, avec `andExpect(method(POST))`, `content().json(...)`…, sa forme).
2. `.andRespond(withSuccess(json, APPLICATION_JSON))` prépare la réponse (aussi `withCreatedEntity`, `withResourceNotFound`, `withServerError`…).
3. `server.verify()` vérifie que chaque requête attendue a bien été faite.

> [!exam]
> `MockRestServiceServer` teste le **client** (ton code appelle un autre service). `MockMvc` teste le **serveur** (quelqu'un appelle tes contrôleurs). Ne les confonds pas.
@describe: Dans le contexte de test, MockRestServiceServer, surligné, prend la place de la Whiteboard API et répond à la requête attendue de WodClient.

## @step:recap — Récapitulatif
- **`RestTemplate`** : `getForObject`/`getForEntity`, `postForObject`/`postForEntity`/`postForLocation`, `put`, `delete`, `exchange`.
- **`RestClient`** : `get().uri().retrieve().body()`, `onStatus` pour des erreurs personnalisées.
- **Erreurs** : 4xx → `HttpClientErrorException`, 5xx → `HttpServerErrorException`.
- **Génériques** : `ParameterizedTypeReference`.
- Les **builders** de Spring Boot, jamais `new` ; **`@RestClientTest` + `MockRestServiceServer`** pour tester.

> [!key-idea]
> Les clients REST de Spring réutilisent les pièces de Spring MVC (converters, `ResponseEntity`), mais de l'autre côté de la connexion.
@describe: Vue finale : WodController et WodClient dans le contexte, la Whiteboard API à l'extérieur, et en dessous les converters et les handlers de statut.
