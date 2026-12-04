---
title: Spring Data JPA
summary: "Chaque requête du box était une méthode écrite à la main avec l'EntityManager. Déclare une interface, laisse Spring Data l'implémenter, écris des requêtes rien qu'en nommant des méthodes, et comprends ce que Spring Boot fait en coulisses et ce qu'est le contexte de persistance."
minutes: 15
level: intermediate
recap:
  intent: "Avec Spring Data JPA, tu déclares une interface qui étend `JpaRepository<Entity, Id>` et Spring génère l'implémentation à l'exécution : CRUD, pagination, requêtes dérivées du nom de méthode et requêtes `@Query`. En dessous, JPA (Hibernate) mappe les entités sur les tables et l'`EntityManager` les suit dans chaque transaction."
  pieces:
    - "`@Entity`, `@Id`, `@GeneratedValue`, `@Column`, `@OneToMany`/`@ManyToOne`"
    - "`Repository` → `CrudRepository`/`ListCrudRepository` → `PagingAndSortingRepository` → `JpaRepository`"
    - "Requêtes dérivées : `findBy…`, `countBy…`, `existsBy…`, `deleteBy…`, `findTop3By…OrderBy…`, `IgnoreCase`, `Containing`, `Between`…"
    - "`@Query` (JPQL ou `nativeQuery = true`) + `@Param` ; `@Modifying` pour UPDATE/DELETE"
    - "`Pageable`, `PageRequest.of(page, size, Sort)`, `Page<T>`, `Sort`"
    - "`@DataJpaTest` et `TestEntityManager` pour tester la couche de persistance"
  remember:
    - "Le repository est un **proxy** généré (JDK) dont le travail est fait par `SimpleJpaRepository`"
    - "`findById` renvoie `Optional<T>` ; `save` insère si l'entité est nouvelle et fait un *merge* sinon"
    - "Les méthodes de `SimpleJpaRepository` sont déjà `@Transactional` (celles de lecture, `readOnly = true`)"
    - "Une entité lue dans une transaction est **managée** : ses modifications sont enregistrées au commit (*dirty checking*), sans appeler `save`"
    - "Spring Boot auto-configure le `DataSource`, l'`EntityManagerFactory` et le `JpaTransactionManager`, et scanne entités et repositories à partir du package de `@SpringBootApplication`"
    - "`spring.jpa.hibernate.ddl-auto` : `none`, `validate`, `update`, `create`, `create-drop` (par défaut pour les bases embarquées)"
  traps:
    - "Un nom de méthode qui ne correspond à aucune propriété de l'entité fait échouer le **démarrage** (`PropertyReferenceException`)"
    - "`@Modifying` est obligatoire sur une `@Query` UPDATE/DELETE, et il lui faut une transaction"
    - "Les requêtes `nativeQuery` utilisent les noms de tables et de colonnes ; les JPQL, les noms d'entités et de propriétés"
    - "En dehors de `@SpringBootApplication` (autre package racine), il te faut `@EnableJpaRepositories` et `@EntityScan`"
    - "`Page` lance une requête `count` supplémentaire ; si tu n'as pas besoin du total, utilise `Slice` ou `List`"
  related:
    - jdbc-template
    - transactions
    - boot-test
quiz:
  - q: "Tu déclares `interface AthleteRepository extends JpaRepository<Athlete, Long>` sans l'implémenter. Qu'injecte Spring ?"
    options:
      - Rien ; ça échoue faute d'implémentation
      - Un proxy généré à l'exécution qui délègue à SimpleJpaRepository
      - Une classe générée à la compilation par un plugin
      - Un EntityManager
    answer: 1
    explain: Spring Data crée un proxy de l'interface au démarrage. Les méthodes héritées sont prises en charge par SimpleJpaRepository et les méthodes dérivées ou @Query sont traduites en requêtes.
  - q: Quelle requête génère `List<Athlete> findByDivisionOrderByNameAsc(String division)` ?
    options:
      - "select a from Athlete a where a.division = ?1 order by a.name asc"
      - "select a from Athlete a order by a.division, a.name"
      - "select a from Athlete a where a.name = ?1"
      - Aucune ; il faut @Query
    answer: 0
    explain: Spring Data lit le nom de la méthode. findBy marque le début des critères, Division est la propriété et OrderByNameAsc le tri. Le nom doit correspondre à de vraies propriétés ; sinon, le démarrage échoue.
  - q: Tu as @Query("update Athlete a set a.division = :to where a.division = :from"). Que manque-t-il pour que ça fonctionne ?
    options:
      - Rien
      - nativeQuery = true
      - "@Modifying, et l'exécuter dans une transaction"
      - "@Lock"
    answer: 2
    explain: Sans @Modifying, Spring Data traite la requête comme un select et échoue. De plus, une écriture a besoin d'une transaction active, par exemple un service @Transactional.
  - q: Dans une méthode @Transactional, tu lis un athlète avec findById et appelles setName("Leonardo"), sans appeler save. Que se passe-t-il à la fin ?
    options:
      - Rien ; sans save, ce n'est pas enregistré
      - C'est enregistré ; l'entité est managée par le contexte de persistance et Hibernate détecte le changement lors du flush avant le commit
      - Une exception est levée pour avoir modifié une entité sans la sauvegarder
      - C'est enregistré seulement si l'entité a @Version
    answer: 1
    explain: Dans une transaction, les entités chargées sont managées. Au flush (avant le commit), Hibernate compare leur état à l'original et émet les UPDATE nécessaires. C'est le dirty checking.
  - q: Que renvoie findByDivision("RX", PageRequest.of(0, 1)) s'il y a 2 athlètes RX ?
    options:
      - Une liste avec les deux
      - Une Page vide, car les pages commencent à 1
      - Un Optional
      - Une Page avec 1 élément, getTotalElements() = 2 et getTotalPages() = 2
    answer: 3
    explain: Les pages commencent à 0. Une Page contient le contenu de la page et les totaux, pour lesquels Spring Data lance une requête count supplémentaire.
  - q: Que fait @DataJpaTest ?
    options:
      - Il démarre toute l'application avec le serveur web
      - Il ne démarre que la couche JPA (entités, repositories, base embarquée) et fait un rollback à la fin de chaque test
      - Il crée des mocks pour chaque repository
      - Il valide seulement les entités, sans base de données
    answer: 1
    explain: C'est une test slice. Il charge ce dont JPA a besoin, utilise une base embarquée s'il y en a une dans le classpath et rend chaque test transactionnel avec rollback. Les services et contrôleurs ne sont pas chargés (si tu en as besoin, @Import).
---
## @step:problem — Une méthode par requête
`JpaAthleteDao` utilise l'`EntityManager` de JPA pour parler à la base : `find` pour chercher par id, `createQuery` avec du JPQL pour filtrer, `persist` pour enregistrer…

Ça marche, mais chaque entité a besoin de **son propre DAO** avec les mêmes méthodes (find, count, delete, pagination…) réécrites, et chaque nouvelle requête est une méthode de plus avec son JPQL, ses paramètres et son `getResultList()`.

> [!problem]
> 80 % de ces méthodes sont identiques pour toutes les entités. Et les 20 % restants suivent un schéma si clair (« chercher par X trié par Y ») qu'ils pourraient presque s'écrire tout seuls.
@describe: AthleteService appelle findByDivision() sur JpaAthleteDao, surligné en rouge, qui envoie createQuery() à l'EntityManager relié à la base.

## @step:entity — L'entité : une classe, une table
JPA mappe les classes sur des tables avec des annotations :

- **`@Entity`** : la classe est une entité persistante (table `athlete`).
- **`@Id`** + **`@GeneratedValue`** : la clé primaire, générée par la base (`IDENTITY`).
- **`@Column`** : détails de la colonne (`nullable`, `unique`, `length`).
- **`@OneToMany(mappedBy = "athlete")`** / **`@ManyToOne`** : les relations. Le côté `@ManyToOne` (`WodResult.athlete`) porte la clé étrangère.
- Un **constructeur sans argument** (il peut être `protected`) : JPA en a besoin pour créer des instances.

> [!spring]
> Avec `spring.jpa.hibernate.ddl-auto=create-drop` (ce que Spring Boot utilise par défaut avec une base embarquée), Hibernate crée les tables à partir des entités au démarrage.
@describe: L'entité Athlete, surlignée en ambre, à côté de l'EntityManager, qui crée la table athlete dans la base.

## @step:repository — Une interface, et Spring Data fait le reste
`AthleteRepository` n'est qu'une **interface** qui étend `JpaRepository<Athlete, Long>` (type de l'entité et type de l'id). Tu ne l'implémentes pas.

Au démarrage, Spring Data crée un **proxy** de cette interface. Les appels hérités (`save`, `findById`, `findAll`, `count`, `deleteById`, `existsById`…) sont pris en charge par **`SimpleJpaRepository`**, qui utilise l'`EntityManager` pour toi.

La hiérarchie :

- `Repository` : un marqueur, sans méthodes.
- `CrudRepository` / `ListCrudRepository` : CRUD (`Iterable` ou `List`).
- `PagingAndSortingRepository` : `findAll(Pageable)` et `findAll(Sort)`.
- `JpaRepository` : tout ce qui précède plus `flush`, `saveAndFlush`, suppressions par lot…

> [!exam]
> `findById` renvoie `Optional<T>`. `save` sert à insérer comme à mettre à jour (si l'entité n'est pas nouvelle, il fait un *merge*). Les méthodes de `SimpleJpaRepository` portent déjà `@Transactional`.
@describe: Le proxy AthleteRepository et SimpleJpaRepository, surlignés : le proxy lui transmet save() et count().

## @step:derived — Requêtes dérivées du nom
Déclare une méthode dont le nom suit les règles et Spring Data **génère la requête** :

- `findByName(String)` → `where a.name = ?`
- `findByDivisionOrderByNameAsc(String)` → `where a.division = ? order by a.name asc`
- `countByDivision`, `existsByNameIgnoreCase`, `deleteBy…`
- `findByNameContainingIgnoreCase` → `like %…%` insensible à la casse
- `findTop3ByWodOrderBySecondsAsc` → les 3 meilleurs temps

Autres mots-clés : `And`, `Or`, `Between`, `LessThan`, `GreaterThanEqual`, `IsNull`, `In`, `StartingWith`, `Not`, `First`/`Top`…

> [!exam]
> Le nom est validé **au démarrage**. Si tu écris `findByDivison` (une faute de frappe), l'application ne démarre pas : `PropertyReferenceException`, "No property 'divison' found".
@describe: AthleteService envoie findByName("Ana") au proxy, surligné, et SimpleJpaRepository traduit le nom en JPQL pour l'EntityManager.

## @step:query — @Query : quand le nom ne suffit pas
Pour des requêtes plus complexes, **`@Query`** :

- **JPQL** (par défaut) : s'écrit avec des **entités et propriétés**, pas des tables : `select a from Athlete a where size(a.results) >= :min`.
- **SQL natif** : `nativeQuery = true`, avec des noms de **tables et colonnes**.
- Paramètres par nom (`:min` + `@Param("min")`) ou par position (`?1`).
- **`@Modifying`** pour `UPDATE`/`DELETE` ; renvoie les lignes affectées et **a besoin d'une transaction**.

> [!warning]
> Un `UPDATE` en masse avec `@Modifying` va directement en base et ne **met pas à jour** les entités déjà chargées dans le contexte de persistance. Pour les rafraîchir, `@Modifying(clearAutomatically = true)`.
@describe: Le proxy et l'EntityManager, surlignés : la requête @Query arrive à l'EntityManager telle qu'elle est écrite.

## @step:paging — Pagination et tri
Ajoute un paramètre **`Pageable`** et renvoie une **`Page<T>`** :

- `PageRequest.of(0, 1, Sort.by("name").descending())` : page 0 (**les pages commencent à 0**), taille 1, par nom décroissant.
- `Page` apporte le contenu et les totaux (`getTotalElements()`, `getTotalPages()`), pour lesquels Spring Data lance une requête `count` supplémentaire.
- Si tu n'as pas besoin du total, renvoie `Slice<T>` ou `List<T>`.
- `findAll(Sort.by("name"))` trie sans paginer.
@describe: AthleteService envoie PageRequest.of(0, 1) au proxy AthleteRepository, surligné.

## @step:dirty-checking — Le contexte de persistance
`AthleteService.rename()` est `@Transactional` : il lit l'athlète, change le nom… et **n'appelle pas `save`**. Pourtant, la modification est enregistrée. Pourquoi ?

Dans une transaction, l'`EntityManager` maintient un **contexte de persistance** (persistence context) : les entités qu'il charge deviennent **managées**. Avant le commit, il fait un *flush* : il compare chaque entité managée à son état d'origine et émet les `UPDATE` nécessaires. C'est le ***dirty checking***.

Le test le vérifie avec `TestEntityManager` : `flush()` pour envoyer les modifications et `clear()` pour vider le cache et vraiment relire depuis la base.

> [!exam]
> Hors transaction (ou après `clear()`), les entités sont **détachées** (detached) et leurs modifications ne s'enregistrent pas toutes seules : il faut appeler `save` (merge).
@describe: AthleteService, l'EntityManager et l'entité, surlignés : setName() modifie l'entité managée et l'UPDATE part en base au commit.

## @step:boot — Ce que Spring Boot fait pour toi
Avec `spring-boot-starter-data-jpa` et un driver dans le classpath, Spring Boot :

- Crée le **`DataSource`** (ici une H2 en mémoire).
- Crée l'**`EntityManagerFactory`** avec Hibernate et le **`JpaTransactionManager`**.
- Scanne les **entités** et les **repositories** à partir du package de la classe `@SpringBootApplication` (équivalent à `@EntityScan` et `@EnableJpaRepositories`).
- Applique des propriétés comme `spring.jpa.hibernate.ddl-auto`, `spring.jpa.show-sql` ou `spring.jpa.open-in-view`.

Pour les tests, **`@DataJpaTest`** ne démarre que cette couche, avec une base embarquée et un **rollback** à la fin de chaque test. Le premier test vérifie aussi que le repository est un proxy dont la classe cible est `SimpleJpaRepository`.

> [!exam]
> Si tes repositories ou tes entités vivent **en dehors** du package de la classe principale, ajoute `@EnableJpaRepositories(basePackages = …)` et `@EntityScan(…)`.
@describe: Le contexte, le proxy du repository et l'EntityManager, surlignés : des pièces que Spring Boot auto-configure.

## @step:recap — Récapitulatif
- **`@Entity`** mappe les classes sur des tables ; JPA a besoin de `@Id` et d'un constructeur sans argument.
- **`JpaRepository<T, ID>`** : une interface, et Spring génère le proxy (`SimpleJpaRepository`).
- **Requêtes dérivées** du nom, validées au démarrage ; **`@Query`** pour du JPQL ou du SQL natif ; **`@Modifying`** pour les écritures.
- **`Pageable`/`Page`/`Sort`** pour paginer et trier.
- **Dirty checking** : les entités managées s'enregistrent toutes seules au commit.
- **Boot** auto-configure tout ; **`@DataJpaTest`** teste la couche.

> [!key-idea]
> N'écris que ce qui est propre à ton domaine : l'interface et les noms de ses méthodes. Le reste est déjà écrit.
@describe: Vue finale : contrôleur, service et proxy du repository en haut ; SimpleJpaRepository, l'entité et l'EntityManager en bas, reliés à la base.
