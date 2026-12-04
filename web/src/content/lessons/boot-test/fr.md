---
title: Tester avec Spring Boot
summary: Pour tester une seule règle du contrôleur des abonnements, on démarrait toute l'application, passerelle bancaire réelle comprise. Choisis le bon test, @SpringBootTest ou des slices comme @WebMvcTest, remplace des beans avec @MockitoBean et teste avec MockMvc ou un vrai serveur.
minutes: 15
level: intermediate
recap:
  intent: "Spring Boot ajoute deux outils au-dessus du TestContext : `@SpringBootTest` charge toute l'application (en trouvant ta `@SpringBootApplication`), et les *test slices* (`@WebMvcTest`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`…) ne chargent qu'une seule couche. `@MockitoBean` remplace un bean du contexte par un mock Mockito."
  pieces:
    - "`@SpringBootTest(webEnvironment = MOCK | RANDOM_PORT | DEFINED_PORT | NONE)`"
    - "`@AutoConfigureMockMvc` + `MockMvc` ; `TestRestTemplate`/`RestTestClient` + `@LocalServerPort` pour un vrai serveur"
    - "Slices : `@WebMvcTest(Controller.class)`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`"
    - "`@MockitoBean` et `@MockitoSpyBean` (Spring Framework 6.2+) ; anciennement `@MockBean`/`@SpyBean`"
    - "`@TestConfiguration` : des beans en plus pour les tests, ignorés par le scan"
    - "`spring-boot-starter-test` : JUnit 5, AssertJ, Hamcrest, Mockito, JSONassert, JsonPath, Spring Test"
  remember:
    - "`@SpringBootTest` remonte les packages pour trouver la classe `@SpringBootConfiguration` et démarre le contexte complet avec l'auto-configuration"
    - "Le `webEnvironment` par défaut est `MOCK` : un contexte web mais **aucun serveur** ; tu testes avec `MockMvc`"
    - "`RANDOM_PORT` démarre un vrai serveur sur un port libre ; tu le lis avec `@LocalServerPort`"
    - "`@WebMvcTest` charge les contrôleurs, les `@ControllerAdvice`, les converters, les filtres et `MockMvc`, mais **pas** les `@Service` ni les `@Repository`"
    - "`@MockitoBean` ajoute ou remplace un bean par un mock ; il est réinitialisé après chaque test"
    - "Les slices et `@SpringBootTest` sont aussi mis en cache ; chaque `@MockitoBean` différent change la clé du cache"
  traps:
    - "Dans un `@WebMvcTest`, si le contrôleur a besoin d'un service et que tu ne le mockes pas, le contexte **ne démarre pas** (`NoSuchBeanDefinitionException`)"
    - "`@MockBean` est déprécié depuis Boot 3.4 et supprimé dans Boot 4 : l'équivalent est `@MockitoBean` (package `org.springframework.test.context.bean.override.mockito`)"
    - "Avec `MockMvc`, il n'y a ni serveur ni réseau : tester les ports, TLS ou les filtres du conteneur demande `RANDOM_PORT`"
    - "Un `@SpringBootTest` avec `RANDOM_PORT` et `@Transactional` n'annule **pas** (rollback) ce que fait le serveur (il tourne sur un autre thread)"
    - "Une `@TestConfiguration` imbriquée est détectée toute seule ; une de premier niveau doit être importée avec `@Import`"
  related:
    - spring-test
    - spring-mvc
    - spring-data-jpa
quiz:
  - q: Que charge @WebMvcTest(MembershipController.class) ?
    options:
      - Toute l'application, services et repositories compris
      - Ce contrôleur et l'infrastructure Spring MVC (advice, converters, filtres, MockMvc), mais ni services ni repositories
      - Seulement les repositories
      - Un vrai Tomcat
    answer: 1
    explain: C'est une test slice de la couche web. Les dépendances du contrôleur (services) doivent être fournies en @MockitoBean ou importées ; s'il en manque, le contexte ne démarre pas.
  - q: Quel est le webEnvironment par défaut de @SpringBootTest ?
    options:
      - RANDOM_PORT
      - DEFINED_PORT
      - MOCK, un contexte web sans vrai serveur
      - NONE
    answer: 2
    explain: Avec MOCK (par défaut), on crée un WebApplicationContext avec un environnement servlet simulé. Pour tester en vrai HTTP, il faut RANDOM_PORT ou DEFINED_PORT.
  - q: Que fait @MockitoBean PaymentGateway payments dans une classe @SpringBootTest ?
    options:
      - Il crée un mock qui n'existe que dans la classe de test
      - Il désactive le PaymentGateway
      - Il crée un spy du bean réel
      - Il enregistre un mock Mockito comme bean du contexte, en remplaçant le PaymentGateway existant, pour que les beans qui l'utilisent reçoivent le mock
    answer: 3
    explain: Contrairement à Mockito.mock(), @MockitoBean agit sur le contexte Spring. Pour un spy qui enveloppe le bean réel, il y a @MockitoSpyBean.
  - q: Dans Spring Boot 4, quelle annotation remplace @MockBean ?
    options:
      - "@Mock"
      - "@MockitoBean"
      - "@InjectMocks"
      - "@TestBean"
    answer: 1
    explain: "@MockBean et @SpyBean ont été dépréciés dans Spring Boot 3.4 et supprimés dans Boot 4. Leurs remplaçants, @MockitoBean et @MockitoSpyBean, vivent dans Spring Framework (spring-test). @TestBean existe aussi, mais il remplace le bean par celui que renvoie une méthode factory, pas par un mock. Dans les examens basés sur Boot 2–3, tu verras encore @MockBean."
  - q: Tu veux tester l'API avec de vraies requêtes HTTP contre le serveur embarqué. Que mets-tu en place ?
    options:
      - "@SpringBootTest(webEnvironment = RANDOM_PORT) avec TestRestTemplate (ou RestTestClient) et @LocalServerPort"
      - "@WebMvcTest"
      - "@DataJpaTest"
      - "@SpringBootTest avec MockMvc"
    answer: 0
    explain: RANDOM_PORT démarre le serveur sur un port libre. TestRestTemplate pointe déjà vers localhost:{port}, donc tu utilises des chemins relatifs.
  - q: À quoi sert @TestConfiguration ?
    options:
      - À remplacer application.properties dans les tests
      - À déclarer des beans en plus (ou qui en remplacent d'autres) uniquement pour les tests, sans que le component scan de l'application la détecte
      - À marquer une classe comme test d'intégration
      - À désactiver l'auto-configuration
    answer: 1
    explain: Une @TestConfiguration imbriquée dans le test s'applique toute seule ; une de premier niveau s'ajoute avec @Import. Pour remplacer un bean du même type, @Primary ou un @Bean du même nom (si l'overriding est autorisé).
---
## @step:problem — Toute l'application pour tester une seule chose
`EverythingTest` veut vérifier le renouvellement d'un abonnement. Pour ça, il démarre **toute l'application** avec `@SpringBootTest`… y compris `BankPaymentGateway`, qui essaie de parler à la banque et échoue.

Deux problèmes :

- Le test dépend d'un **système externe** : il échoue sans réseau, ou pire, il débite vraiment.
- Pour vérifier une règle du contrôleur, il démarre tout, même ce dont il n'a pas besoin.

> [!problem]
> Un bon test contrôle ses dépendances externes et ne charge que ce qu'il teste.
@describe: JUnit appelle renew("Ana") sur MembershipService, qui appelle charge() sur la vraie passerelle bancaire, surlignée en rouge, et échoue.

## @step:spring-boot-test — @SpringBootTest + MockMvc
`@SpringBootTest` est le test d'intégration « complet » de Spring Boot :

- Il remonte, depuis le package du test, jusqu'à la classe annotée `@SpringBootConfiguration` (ta `@SpringBootApplication`).
- Il démarre le contexte **avec l'auto-configuration**, comme en production.
- `webEnvironment = MOCK` (par défaut) : un contexte web, mais **aucun vrai serveur**.

Avec **`@AutoConfigureMockMvc`**, tu obtiens un `MockMvc` pour envoyer des requêtes au `DispatcherServlet` sans réseau : `mvc.perform(post(...)).andExpect(status().isOk())`.
@describe: Dans le contexte de test, JUnit lance perform(post) avec MockMvc ; le contexte et MockMvc sont surlignés.

## @step:mockito-bean — @MockitoBean : remplacer un bean
Pour éviter d'appeler la banque, **`@MockitoBean PaymentGateway payments`** :

- Crée un mock Mockito et **l'enregistre comme bean**, à la place de `BankPaymentGateway`.
- Le vrai `MembershipService` reçoit le mock.
- `given(payments.charge(eq("Ana"), any())).willReturn(true)` prépare la réponse.
- Le mock est **réinitialisé** après chaque test.

> [!exam]
> `@MockBean` (Spring Boot) est **déprécié depuis Boot 3.4 et supprimé dans Boot 4**. Son remplaçant est `@MockitoBean`, qui vit dans Spring Framework (`org.springframework.test.context.bean.override.mockito`). Pour espionner un bean réel, `@MockitoSpyBean`. Si ton examen est l'ancienne version, tu verras `@MockBean` : l'idée est la même.
@describe: La requête traverse le vrai MockMvc, le contrôleur et le service jusqu'à la passerelle, désormais un @MockitoBean, surlignée, qui répond true.

## @step:web-slice — @WebMvcTest : seulement la couche web
Souvent, tu veux seulement tester le **contrôleur** : routes, paramètres, JSON, codes de statut. **`@WebMvcTest(MembershipController.class)`** ne charge que la couche web :

- Ce contrôleur, les `@ControllerAdvice`, les converters (Jackson), les filtres et un `MockMvc`.
- Il ne charge **pas** les `@Service`, les `@Repository` ni les `@Component` ordinaires.

C'est bien plus rapide que `@SpringBootTest`. Il existe une *slice* par couche : `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`…
@describe: Seuls MockMvc et MembershipController, surlignés, sont dans le contexte de test ; JUnit envoie GET /api/memberships/Ana.

## @step:mock-service — Dans une slice, les dépendances sont des mocks
`MembershipController` a besoin d'un `MembershipService`, mais la slice web ne le charge pas. Si tu ne fais rien, le contexte **ne démarre pas** : `NoSuchBeanDefinitionException`.

C'est pourquoi le test déclare **`@MockitoBean MembershipService memberships`** et lui dit quoi renvoyer dans chaque cas : un abonnement, un `Optional.empty()` pour le 404 ou une exception pour le 402. Avec `verify(memberships).renew("Leo")`, il vérifie que le contrôleur a appelé le service.

> [!exam]
> « Mon `@WebMvcTest` ne démarre pas » signifie presque toujours qu'il manque un `@MockitoBean` pour une des dépendances du contrôleur.
@describe: Le contrôleur appelle le @MockitoBean du service, surligné, qui répond ce qui a été préparé avec given(...).willReturn(...).

## @step:real-server — Un vrai serveur : RANDOM_PORT
Pour tester en **vrai HTTP** (filtres du conteneur, sérialisation complète, le port…) :

- `@SpringBootTest(webEnvironment = RANDOM_PORT)` démarre le **Tomcat embarqué** sur un port libre (`DEFINED_PORT` utilise `server.port`).
- `@LocalServerPort int port` te donne le port choisi.
- **`TestRestTemplate`** (avec `@AutoConfigureTestRestTemplate` dans Boot 4) pointe déjà vers `http://localhost:{port}`, donc tu utilises des chemins relatifs. Dans Boot 4, tu as aussi `RestTestClient`.

> [!warning]
> Avec un vrai serveur, la requête est traitée sur **un autre thread**. Un `@Transactional` sur le test n'englobe pas ce que fait le serveur : pas de rollback automatique.
@describe: JUnit utilise TestRestTemplate, surligné, qui envoie la requête en HTTP au port du serveur embarqué et atteint le contrôleur.

## @step:test-configuration — @TestConfiguration : des beans réservés aux tests
Dans `RealServerTest`, la banque n'est pas un mock mais un **fake** écrit à la main : il accepte les paiements de moins de 100 €. Il est déclaré dans une classe **`@TestConfiguration`** :

- Elle ajoute des beans au contexte de test (ici avec `@Primary`, pour l'emporter sur `BankPaymentGateway`).
- Le component scan de l'application ne la détecte **pas** : elle ne pollue ni les autres tests ni l'application.
- Imbriquée et `static`, elle s'applique toute seule ; de premier niveau, ajoute-la avec `@Import`.
@describe: Le service appelle la fausse banque de la @TestConfiguration, surlignée, qui l'emporte sur la vraie passerelle grâce à @Primary.

## @step:slices — Les autres slices : @JsonTest et compagnie
Chaque couche a sa *slice*, qui ne charge que ses propres pièces :

| Slice | Charge |
|---|---|
| `@WebMvcTest` | contrôleurs, advice, converters, `MockMvc` |
| `@DataJpaTest` | entités, repositories, BD embarquée, rollback |
| `@JdbcTest` | `DataSource`, `JdbcTemplate`, scripts, rollback |
| `@JsonTest` | Jackson tel que configuré par Boot, `JacksonTester` |
| `@RestClientTest` | clients REST et `MockRestServiceServer` |

`MembershipJsonTest` utilise `@JsonTest` et un **`JacksonTester`** pour vérifier que la date sort sous la forme `"2026-12-28"` et que le JSON redevient le même objet.

> [!spring]
> `spring-boot-starter-test` apporte JUnit 5, AssertJ, Hamcrest, Mockito, JSONassert, JsonPath et Spring Test : tout ce qu'utilisent ces exemples.
@describe: JUnit utilise JacksonTester, surligné, pour écrire et lire du JSON dans un contexte qui ne contient que ce dont Jackson a besoin.

## @step:recap — Récapitulatif
- **`@SpringBootTest`** : application complète ; `MOCK` (par défaut, avec `MockMvc`) ou `RANDOM_PORT` (vrai serveur, `TestRestTemplate`, `@LocalServerPort`).
- **Slices** (`@WebMvcTest`, `@DataJpaTest`, `@JdbcTest`, `@JsonTest`, `@RestClientTest`) : une seule couche, plus rapide.
- **`@MockitoBean`** remplace des beans par des mocks (anciennement `@MockBean`) ; **`@MockitoSpyBean`** les espionne.
- **`@TestConfiguration`** : des beans réservés aux tests.
- Si une slice ne démarre pas, il manque un mock pour une dépendance.

> [!key-idea]
> Choisis le plus petit test qui vérifie ce que tu veux : unitaire, slice ou `@SpringBootTest`, dans cet ordre.
@describe: Vue finale : le vrai MockMvc, le contrôleur et le service, et la passerelle remplacée par un mock dans le contexte de test.
