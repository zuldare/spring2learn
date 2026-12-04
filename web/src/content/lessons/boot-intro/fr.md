---
title: "Spring Boot : starters et démarrage"
summary: Démarrer l'application de la box à la main, c'était créer le contexte, Tomcat et le DispatcherServlet dans le main. Découvre ce que Spring Boot fait pour toi, avec @SpringBootApplication, SpringApplication.run, les starters, les runners, les événements de démarrage et le jar exécutable.
minutes: 13
level: beginner
recap:
  intent: "Spring Boot, c'est Spring avec des choix par défaut (opinionated) : les *starters* apportent des dépendances cohérentes, l'auto-configuration crée les beans habituels selon ce qu'il y a dans le classpath et `SpringApplication.run` démarre le contexte et le serveur embarqué depuis un `main`. Le tout est packagé en jar exécutable."
  pieces:
    - "`@SpringBootApplication` = `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan`"
    - "`SpringApplication.run(App.class, args)` → `ConfigurableApplicationContext`"
    - "`SpringApplicationBuilder`, `setWebApplicationType(...)`, `spring.main.*`"
    - "Starters : `spring-boot-starter-webmvc`, `-data-jpa`, `-security`, `-actuator`, `-test`…"
    - "`spring-boot-starter-parent` (ou le BOM `spring-boot-dependencies`) et `spring-boot-maven-plugin`"
    - "`CommandLineRunner`, `ApplicationRunner`, `ApplicationReadyEvent`"
  remember:
    - "`@SpringBootConfiguration` est une `@Configuration` ; c'est pourquoi la classe principale peut déclarer des `@Bean`"
    - "`@ComponentScan` part du package de la classe principale : mets-la dans le package racine"
    - "`SpringApplication` choisit le type de contexte selon le classpath : servlet (Spring MVC), réactif (WebFlux) ou aucun"
    - "Un starter est une dépendance sans code qui en regroupe d'autres ; le *parent*/BOM fixe leurs versions, donc tu n'écris pas de `<version>`"
    - "Les runners s'exécutent une fois le contexte prêt, avant `ApplicationReadyEvent` ; leur ordre se fixe avec `@Order`"
    - "`CommandLineRunner` reçoit `String... args` ; `ApplicationRunner`, des `ApplicationArguments` déjà analysés (`--box=norte`)"
    - "`spring-boot-maven-plugin` repackage un **jar exécutable** (*fat jar*) avec les dépendances dans `BOOT-INF/lib` : `java -jar app.jar`"
  traps:
    - "Si la classe principale est dans un sous-package, les composants des packages voisins ne sont **pas** scannés"
    - "Spring Boot n'est pas un autre framework : c'est toujours Spring (même conteneur, mêmes annotations)"
    - "Ajouter `@EnableWebMvc` à ta configuration **désactive** l'auto-configuration Spring MVC de Boot"
    - "Pour déployer en WAR sur un serveur externe, il faut étendre `SpringBootServletInitializer`"
  related:
    - auto-configuration
    - boot-properties
    - component-scan
quiz:
  - q: Quelles trois annotations combine @SpringBootApplication ?
    options:
      - "@Configuration, @EnableWebMvc et @ComponentScan"
      - "@SpringBootConfiguration, @EnableAutoConfiguration et @ComponentScan"
      - "@SpringBootConfiguration, @EnableTransactionManagement et @EnableAutoConfiguration"
      - "@Component, @Bean et @Import"
    answer: 1
    explain: "@SpringBootConfiguration (une spécialisation de @Configuration), @EnableAutoConfiguration (active l'auto-configuration) et @ComponentScan (à partir du package de la classe)."
  - q: Qu'est-ce qu'un starter Spring Boot ?
    options:
      - Une dépendance qui regroupe un ensemble cohérent de dépendances pour une fonctionnalité (par exemple web, JPA ou sécurité)
      - Une classe qui démarre l'application
      - Un plugin Maven obligatoire
      - Un script de démarrage du système d'exploitation
    answer: 0
    explain: Les starters ne contiennent presque pas de code ; ce sont des descripteurs de dépendances. Avec spring-boot-starter-webmvc, tu obtiens Spring MVC, Jackson et Tomcat embarqué, et leurs versions sont fixées par le parent ou le BOM de Spring Boot.
  - q: Quand s'exécute un bean CommandLineRunner ?
    options:
      - Avant la création du contexte
      - Seulement quand on lance l'application en ligne de commande sans arguments
      - Après le refresh du contexte, pendant SpringApplication.run et avant ApplicationReadyEvent
      - À l'arrêt de l'application
    answer: 2
    explain: SpringApplication.run crée et rafraîchit le contexte (en démarrant le serveur), appelle les CommandLineRunner et ApplicationRunner dans l'ordre de @Order, puis publie ApplicationReadyEvent.
  - q: La classe @SpringBootApplication est dans com.box.app et un @Service est dans com.box.billing. Que se passe-t-il ?
    options:
      - Il est enregistré quand même ; Spring Boot scanne tout le classpath
      - Il n'est pas enregistré, car le scan part de com.box.app et ne descend que dans ses sous-packages
      - Il n'est enregistré que s'il a @Primary
      - L'application ne compile pas
    answer: 1
    explain: "@ComponentScan sans attributs utilise le package de la classe annotée. C'est pourquoi la classe principale doit se trouver dans le package racine (com.box), ou utiliser scanBasePackages."
  - q: Que produit spring-boot-maven-plugin au moment du packaging ?
    options:
      - Un jar simple sans dépendances
      - Toujours un WAR
      - Une image Docker obligatoire
      - Un jar exécutable avec les dépendances à l'intérieur (BOOT-INF/lib), lancé avec java -jar
    answer: 3
    explain: Le goal repackage crée un fat jar avec son propre lanceur (JarLauncher), qui charge tes classes et les dépendances imbriquées puis appelle ton main. Il peut aussi construire des images OCI avec build-image, mais c'est facultatif.
  - q: Avec spring-boot-starter-webmvc dans le classpath, comment démarrer l'application sans serveur web (par exemple, pour un batch) ?
    options:
      - "SpringApplicationBuilder(...).web(WebApplicationType.NONE), ou spring.main.web-application-type=none"
      - Impossible ; avec le starter, Tomcat démarre toujours
      - En supprimant @SpringBootApplication
      - En mettant toujours server.port=-1
    answer: 0
    explain: SpringApplication déduit le type à partir du classpath, mais tu peux le forcer. Avec NONE, on crée un ApplicationContext simple, sans serveur embarqué.
---
## @step:problem — Tout construire dans le main
Avant Spring Boot, démarrer l'application web de la box, c'était de la plomberie dans le `main` :

1. Créer un `AnnotationConfigWebApplicationContext` et enregistrer la configuration, avec `@EnableWebMvc`, Jackson, `DataSource`, transactions… le tout déclaré à la main.
2. Créer un **Tomcat**, régler le port et le connecteur.
3. Enregistrer le **`DispatcherServlet`** et le mapper sur `/`.
4. Démarrer et attendre.

Et en plus, choisir et aligner à la main les versions de dizaines de dépendances.

> [!problem]
> Presque toutes les applications Spring ont besoin des mêmes pièces, configurées presque de la même façon. Le répéter dans chaque projet, c'est du temps perdu et une source de bugs.
@describe: La commande java -jar appelle ManualBootstrap, surligné en rouge, qui crée Tomcat et le DispatcherServlet à la main.

## @step:annotation — @SpringBootApplication
Avec Spring Boot, la classe principale porte une annotation qui en réunit trois :

- **`@SpringBootConfiguration`** : c'est une `@Configuration` (tu peux y déclarer des `@Bean`) et elle marque la classe que `@SpringBootTest` cherchera.
- **`@EnableAutoConfiguration`** : active l'**auto-configuration** (leçon suivante).
- **`@ComponentScan`** : scanne **à partir du package de cette classe**, vers le bas.

Le test le vérifie avec `AnnotatedElementUtils` : la classe a les trois (et `@Configuration`, via `@SpringBootConfiguration`).

> [!exam]
> Mets la classe principale dans le **package racine**. Si elle est dans `com.box.app`, un `@Service` dans `com.box.billing` n'est pas trouvé.
@describe: SpringApplication reçoit la classe annotée @SpringBootApplication, surlignée, comme source de configuration principale.

## @step:run — SpringApplication.run
`SpringApplication.run(BoxApplication.class, args)` fait tout le démarrage :

1. Prépare l'`Environment` (propriétés, profils, arguments).
2. Choisit le **type de contexte** selon le classpath : avec Spring MVC, un contexte web servlet ; avec WebFlux, un réactif ; sans rien de web, un simple.
3. Crée et **rafraîchit** (refresh) le contexte : scan, auto-configuration et beans. S'il est web, il démarre le **serveur embarqué**.
4. Exécute les **runners** et publie `ApplicationReadyEvent`.
5. **Renvoie** le `ConfigurableApplicationContext`.

Le test démarre l'application avec `server.port=0` (un port libre) et vérifie que le contexte est un `WebServerApplicationContext` avec un vrai port.
@describe: La commande appelle run(args) sur SpringApplication ; l'auto-configuration entre en jeu et démarre le Tomcat embarqué. SpringApplication et Tomcat sont surlignés.

## @step:starters — Les starters et le parent
D'où viennent Tomcat, Jackson ou Hibernate ? Des **starters** : des dépendances **sans code** qui regroupent tout ce dont une fonctionnalité a besoin.

```xml
<parent>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-parent</artifactId>
  <version>4.0.9</version>
</parent>
<dependencies>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc</artifactId> <!-- pas de <version> -->
  </dependency>
</dependencies>
```

- `spring-boot-starter-webmvc` apporte Spring MVC, Jackson et Tomcat embarqué ; `-data-jpa`, Hibernate et Spring Data ; `-security`, `-actuator`, `-test`…
- Le **parent** (ou l'import du BOM `spring-boot-dependencies`) fixe des versions compatibles de tout : c'est pourquoi tu n'écris pas de `<version>`. Il configure aussi le compilateur, les ressources et le plugin de Boot.

> [!spring]
> Dans Spring Boot 4, le starter web servlet s'appelle `spring-boot-starter-webmvc` ; dans les versions précédentes, `spring-boot-starter-web`. Même idée.
@describe: Les starters du pom, hors du contexte et surlignés, placent les jars dans le classpath ; l'auto-configuration les voit et agit.

## @step:runners — Du code au démarrage : les runners
Pour faire quelque chose au démarrage (charger des données, vérifier quelque chose, lancer un processus), déclare un bean de type :

- **`CommandLineRunner`** : reçoit les arguments tels quels, `String... args`.
- **`ApplicationRunner`** : reçoit des **`ApplicationArguments`** déjà analysés : `args.getOptionValues("box")` pour `--box=norte`.

Ils s'exécutent une fois le contexte **prêt** (tous les beans créés, serveur démarré), dans `run()`, dans l'ordre de **`@Order`**. Le test le vérifie : `seed: 2 args` puis `open: box=[norte]`.
@describe: SpringApplication appelle run(args) sur les runners, surlignés, une fois le contexte prêt.

## @step:events — Les événements de démarrage
Pendant le démarrage, `SpringApplication` publie des événements. Les plus utiles :

- **`ApplicationStartedEvent`** : contexte rafraîchi, **avant** les runners.
- **`ApplicationReadyEvent`** : **après** les runners. L'application est prête à recevoir du trafic.
- **`ApplicationFailedEvent`** : le démarrage a échoué.

`StartupHooks` écoute `ApplicationReadyEvent` avec `@EventListener` et enregistre `ready`, qui apparaît dans le log **après** les deux runners.

> [!exam]
> L'ordre à retenir : contexte rafraîchi → `ApplicationStartedEvent` → runners → `ApplicationReadyEvent`.
@describe: SpringApplication publie ApplicationReadyEvent, surligné, après avoir exécuté les runners.

## @step:customize — Personnaliser le démarrage
`SpringApplication` se règle avant de démarrer, avec **`SpringApplicationBuilder`** ou avec les propriétés `spring.main.*` :

- `.web(WebApplicationType.NONE)` : aucun serveur, même avec Spring MVC dans le classpath (pratique pour des batchs ou des outils).
- `.properties(...)`, `.profiles(...)`, bannière (`spring.main.banner-mode=off`), démarrage paresseux (`spring.main.lazy-initialization`)…

Le second test démarre la même application sans serveur : le contexte n'est **pas** un `WebServerApplicationContext`.
@describe: La commande demande web(NONE) à SpringApplication, surligné : l'application démarre sans Tomcat.

## @step:jar — Le jar exécutable
`spring-boot-maven-plugin` (goal `repackage`) transforme le jar simple en **jar exécutable** (*fat jar*) :

```text
box.jar
├── META-INF/MANIFEST.MF     Main-Class: org.springframework.boot.loader.launch.JarLauncher
├── BOOT-INF/classes/        tes classes et ressources
└── BOOT-INF/lib/            toutes les dépendances, en jars imbriqués
```

`java -jar box.jar` démarre le **`JarLauncher`** de Spring Boot, qui construit un classpath à partir des jars imbriqués et appelle ton `main`. Pas besoin de serveur d'applications : Tomcat est à l'intérieur.

> [!exam]
> Pour déployer en **WAR** sur un Tomcat externe, package en `war` et étends `SpringBootServletInitializer`. Le plugin peut aussi construire des images de conteneur avec `spring-boot:build-image`.
@describe: java -jar box.jar, surligné, démarre le JarLauncher, qui appelle main, qui appelle SpringApplication.

## @step:recap — Récapitulatif
- **`@SpringBootApplication`** = `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan` (à partir du package racine).
- **`SpringApplication.run`** : environnement → type de contexte → refresh (et serveur) → runners → `ApplicationReadyEvent`.
- **Starters** + **parent/BOM** : des dépendances cohérentes, sans versions.
- **`CommandLineRunner`/`ApplicationRunner`** avec `@Order` ; les **événements** de démarrage.
- **Fat jar** avec `spring-boot-maven-plugin` : `java -jar`.

> [!key-idea]
> Spring Boot ne remplace pas Spring : il le configure pour toi avec des valeurs par défaut sensées que tu peux changer.
@describe: Vue finale : la commande, SpringApplication, la classe principale, l'auto-configuration et Tomcat en ligne ; les starters au-dessus, les runners et l'événement ready en dessous.
