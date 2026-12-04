---
title: Contrôleurs REST
summary: "L'ancienne API de réservations répondait 200 à tout et cachait les erreurs dans le corps. Reconstruis-la en REST avec @RestController, @RequestBody, ResponseEntity et les bons codes de statut, valide les entrées et centralise les erreurs dans un @RestControllerAdvice."
minutes: 15
level: intermediate
recap:
  intent: "Une API REST expose des ressources sur des URL et utilise les verbes et les codes de statut HTTP selon leur sens. Dans Spring, un `@RestController` reçoit le corps avec `@RequestBody` (converti par un `HttpMessageConverter`), renvoie des objets ou une `ResponseEntity` et laisse les erreurs à `@ExceptionHandler` et `@RestControllerAdvice`."
  pieces:
    - "`@RestController`, `@RequestMapping(produces, consumes)`, `@GetMapping`/`@PostMapping`/`@PutMapping`/`@PatchMapping`/`@DeleteMapping`"
    - "`@RequestBody` + `HttpMessageConverter` (Jackson) : JSON ↔ objets"
    - "`ResponseEntity<T>` : statut, en-têtes et corps (`created(uri)`, `ok()`, `noContent()`, `notFound()`)"
    - "`@ResponseStatus` sur une méthode ou sur une classe d'exception"
    - "`@Valid` + Bean Validation (`@NotBlank`, `@Size`…) → `MethodArgumentNotValidException`"
    - "`@ExceptionHandler`, `@RestControllerAdvice`, `ProblemDetail` (RFC 9457)"
  remember:
    - "Verbes : GET lit (sûr et idempotent), POST crée (ni sûr ni idempotent), PUT remplace (idempotent), PATCH modifie en partie, DELETE supprime (idempotent)"
    - "Codes : 200 OK, 201 Created (+ en-tête `Location`), 204 No Content, 400, 401, 403, 404, 405, 406, 409, 415, 500"
    - "`@RequestBody` exige un corps ; avec `@Valid`, les erreurs de validation donnent 400"
    - "`produces` est comparé à `Accept` (pas de correspondance → 406) ; `consumes`, à `Content-Type` (pas de correspondance → 415)"
    - "Un `@ExceptionHandler` dans un contrôleur ne couvre que ce contrôleur ; dans un `@RestControllerAdvice`, tous"
    - "`ServletUriComponentsBuilder.fromCurrentRequest()` construit l'URI pour `Location`"
  traps:
    - "Sans `@Valid` (ou `@Validated`), les annotations de validation du DTO ne sont **pas vérifiées**"
    - "Une méthode `void` sans `@ResponseStatus` répond 200, pas 204"
    - "`@ResponseStatus` sur une exception ne s'applique que si aucun `@ExceptionHandler` ne la traite avant"
    - "PUT devrait envoyer la ressource entière ; pour des modifications partielles, PATCH"
  related:
    - spring-mvc
    - rest-client
    - boot-test
quiz:
  - q: Que doit renvoyer un POST qui crée une réservation avec succès ?
    options:
      - 200 OK sans en-têtes
      - 201 Created, avec l'en-tête Location pointant vers la nouvelle ressource
      - 204 No Content
      - 302 Found
    answer: 1
    explain: 201 indique qu'une ressource a été créée, et Location indique où elle se trouve. Dans Spring, ResponseEntity.created(uri).body(resource).
  - q: Un DTO a @NotBlank sur athlete, mais le paramètre du contrôleur est `@RequestBody BookingRequest request`, sans @Valid. Un athlete vide arrive. Que se passe-t-il ?
    options:
      - 400 Bad Request
      - La requête est traitée normalement ; sans @Valid (ou @Validated), la validation ne s'exécute pas
      - 500 Internal Server Error
      - Spring rejette le corps avec 415
    answer: 1
    explain: Les annotations Bean Validation ne font que déclarer des règles. Il faut @Valid sur le paramètre pour que Spring les vérifie ; si elles échouent, il lève MethodArgumentNotValidException, traduite en 400.
  - q: Le client envoie Accept application/xml et la méthode ne produit que du JSON. Quel code Spring répond-il ?
    options:
      - "400"
      - "404"
      - 406 Not Acceptable
      - 415 Unsupported Media Type
    answer: 2
    explain: 406 signifie « je ne peux pas produire ce que tu demandes dans Accept ». 415 est l'inverse, « je ne comprends pas le Content-Type du corps que tu m'envoies ».
  - q: Où mettrais-tu un @ExceptionHandler pour qu'il traduise BookingNotFoundException en 404 pour tous les contrôleurs ?
    options:
      - Dans une classe @RestControllerAdvice
      - Dans chaque contrôleur
      - Dans l'exception elle-même, comme méthode statique
      - Dans application.properties
    answer: 0
    explain: Un @ExceptionHandler dans un contrôleur ne couvre que ce contrôleur. @ControllerAdvice/@RestControllerAdvice l'applique à tous (ou à ceux que tu filtres avec basePackages ou assignableTypes).
  - q: Lequel de ces verbes HTTP n'est PAS idempotent ?
    options:
      - GET
      - PUT
      - DELETE
      - POST
    answer: 3
    explain: Répéter un PUT ou un DELETE laisse le serveur dans le même état qu'une seule exécution. Répéter un POST crée une autre ressource. GET, en plus d'être idempotent, est sûr (il ne modifie rien).
  - q: Que fait @ResponseStatus(HttpStatus.CONFLICT) sur une classe d'exception ?
    options:
      - Il empêche l'exception d'être levée
      - Si l'exception sort d'un handler et que personne ne la traite, Spring répond 409
      - Il t'oblige à la capturer
      - C'est uniquement de la documentation
    answer: 1
    explain: ResponseStatusExceptionResolver lit l'annotation et fixe le code. C'est la façon la plus courte d'associer une exception métier à un statut HTTP, même si un @ExceptionHandler donne plus de contrôle sur le corps.
---
## @step:problem — Tout est un 200
L'ancienne API (`NaiveBookingController`) a deux mauvaises habitudes :

- **Des verbes dans l'URL** : `/legacy/getBooking/2`, `/legacy/cancelBooking/2`…
- **Toujours 200** : si la réservation n'existe pas, elle répond `200 OK` avec `{"ok": false, "error": "not found"}`.

Un client HTTP, un cache ou une *gateway* voit un 200 et croit que tout s'est bien passé. Chaque client doit lire le corps pour savoir s'il y a eu une erreur.

> [!problem]
> HTTP a déjà des verbes pour les actions et des codes pour les résultats. Si tu ne les utilises pas, chaque client doit apprendre tes conventions.
@describe: Le client envoie GET /getBooking/2 et NaiveBookingController, surligné en rouge, renvoie un 200 qui dit not found.

## @step:resource — Ressources et verbes avec @RestController
En REST, les URL nomment des **ressources** et les **verbes HTTP** disent quoi en faire :

| Requête | Signification |
|---|---|
| `GET /api/bookings` | la collection |
| `GET /api/bookings/1` | une réservation |
| `POST /api/bookings` | en créer une |
| `PUT /api/bookings/1` | la remplacer entièrement |
| `DELETE /api/bookings/1` | la supprimer |

`BookingController` est un **`@RestController`** (`@Controller` + `@ResponseBody`). `@RequestMapping(path = "/api/bookings", produces = "application/json")` fixe le préfixe et indique que **toutes** les réponses sont en JSON.
@describe: Le client envoie GET /api/bookings/1 ; le DispatcherServlet appelle one(1) sur BookingController, surligné.

## @step:request-body — @RequestBody : du JSON à l'objet
Pour créer, le client envoie le JSON dans le **corps**. `@RequestBody BookingRequest request` demande au `DispatcherServlet` de le convertir :

- Un **`HttpMessageConverter`** est choisi selon le `Content-Type`. Avec `application/json`, Jackson transforme le JSON en *record* `BookingRequest`.
- `consumes = "application/json"` restreint ce que la méthode accepte.
- `@Valid` demande en plus de **valider** les contraintes du DTO (tu le verras à l'étape de validation).

> [!key-idea]
> Le même mécanisme fonctionne dans l'autre sens : l'objet que tu renvoies est transformé en JSON par le même `HttpMessageConverter`.
@describe: Un POST avec du JSON arrive au DispatcherServlet, qui passe le corps au converter Jackson, surligné, pour le transformer en record.

## @step:created — ResponseEntity : 201 et Location
À la création, la bonne réponse est **`201 Created`** avec un en-tête **`Location`** pointant vers la nouvelle ressource. Renvoyer seulement l'objet donnerait un 200.

**`ResponseEntity<T>`** te permet de contrôler le statut, les en-têtes et le corps :

- `ResponseEntity.created(location).body(created)` → 201 + `Location` + JSON.
- Autres formes : `ok(body)`, `noContent().build()`, `notFound().build()`, `status(HttpStatus.ACCEPTED).header(...).body(...)`.

`ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")` construit `http://…/api/bookings/1` à partir de la requête courante.
@describe: BookingController enregistre la réservation avec add() dans BookingStore, tous deux surlignés, et la réponse 201 avec Location revient au client.

## @step:status — @ResponseStatus : des codes sans ResponseEntity
Quand tu n'as pas besoin d'en-têtes, `@ResponseStatus` fixe le code :

- Sur la **méthode** : `@DeleteMapping` + `@ResponseStatus(NO_CONTENT)` → **204** sans corps. Sans l'annotation, une méthode `void` répond **200**.
- Sur l'**exception** : `ClassFullException` porte `@ResponseStatus(CONFLICT)` ; si elle sort d'un handler et que personne ne la traite, la réponse est **409**.

Côté verbes : **PUT** remplace toute la ressource et est **idempotent** (le répéter ne change rien de plus). **PATCH** en modifie une partie. **POST** n'est pas idempotent : le répéter crée une autre ressource.

> [!exam]
> Tableau à retenir : GET (sûr, idempotent), PUT et DELETE (idempotents), POST et PATCH (en général, ni l'un ni l'autre).
@describe: BookingController, surligné, renvoie 204 à l'annulation et 409 quand le cours est complet.

## @step:validation — @Valid et Bean Validation
`BookingRequest` déclare des règles avec Bean Validation : `@NotBlank` et `@Size(max = 80)` sur `athlete`, `@NotBlank` sur `wod`.

Avec **`@Valid`** sur le paramètre, Spring les vérifie **avant** d'appeler la méthode. Si l'une échoue, il lève `MethodArgumentNotValidException` et la réponse est **400**. Le test envoie un `athlete` vide et vérifie le 400 et le détail du champ.

> [!exam]
> Sans `@Valid` (ou `@Validated`), les annotations du DTO **ne font rien**. Il te faut aussi une implémentation de Bean Validation dans le classpath : `spring-boot-starter-validation` apporte Hibernate Validator.
@describe: Le DispatcherServlet demande à Bean Validation, surligné, de valider le corps ; @Valid échoue et la requête n'atteint jamais le contrôleur.

## @step:advice — @RestControllerAdvice : les erreurs au même endroit
Pour ne pas répéter la gestion des erreurs dans chaque contrôleur :

- **`@ExceptionHandler(BookingNotFoundException.class)`** transforme une exception en réponse. Dans un contrôleur, il ne couvre que ce contrôleur.
- Dans une classe **`@RestControllerAdvice`** (`@ControllerAdvice` + `@ResponseBody`), les handlers couvrent **tous** les contrôleurs.
- **`ProblemDetail`** est le format d'erreur standard (RFC 9457, `application/problem+json`) : `status`, `title`, `detail` et toutes les propriétés que tu ajoutes (ici, `fields` avec les erreurs de validation).

> [!spring]
> Avec `spring.mvc.problemdetails.enabled=true`, Spring Boot utilise aussi `ProblemDetail` pour les exceptions propres à Spring MVC (400, 405, 415…).
@describe: Une BookingNotFoundException va du DispatcherServlet à ApiErrors, l'advice surligné, qui la transforme en 404 avec ProblemDetail.

## @step:negotiation — Négociation de contenu : 406, 415 et 405
Le `DispatcherServlet` compare la requête à ce que déclare la méthode :

- Le **`Content-Type`** du corps face à `consumes`. Un POST en `text/plain` → **415 Unsupported Media Type**.
- **`Accept`** face à `produces` (et aux converters disponibles). Demander `application/xml` à une API qui ne fait que du JSON → **406 Not Acceptable**.
- Le chemin existe mais pas pour ce verbe (`DELETE /api/bookings`) → **405 Method Not Allowed**.

> [!exam]
> Ne confonds pas 406 et 415 : **415**, c'est « je ne comprends pas ce que tu m'**envoies** » ; **406**, « je ne peux pas te **donner** ce que tu demandes ».
@describe: Le DispatcherServlet et le converter, surlignés, renvoient 415, 406 ou 405 au client quand la requête ne correspond pas à ce qui est déclaré.

## @step:recap — Récapitulatif
- **REST** : des ressources dans les URL, les verbes HTTP pour les actions, les codes pour les résultats.
- **`@RestController`** + `@RequestBody` (Jackson) pour le JSON en entrée et en sortie.
- **`ResponseEntity`** pour le statut et les en-têtes (201 + `Location`) ; **`@ResponseStatus`** pour les codes fixes (204, 409).
- **`@Valid`** + Bean Validation → 400.
- **`@RestControllerAdvice`** + `@ExceptionHandler` + `ProblemDetail` pour des erreurs uniformes.
- **415 / 406 / 405** découlent tout seuls de `consumes`, `produces` et des verbes.

> [!key-idea]
> Un bon client HTTP devrait comprendre ton API sans lire le corps : le code de statut lui dit déjà ce qui s'est passé.
@describe: Vue finale : le client, le DispatcherServlet, BookingController et BookingStore en haut ; le converter, la validation et l'advice en bas.
