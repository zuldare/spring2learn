---
title: JdbcTemplate
summary: "Lire le nom d'un athlète en JDBC brut demandait quinze lignes de plomberie. JdbcTemplate garde la plomberie pour lui et te laisse le SQL et le mapping. Découvre ses méthodes de requête, les trois types de callback et la traduction des exceptions."
minutes: 14
level: intermediate
recap:
  intent: "`JdbcTemplate` applique le pattern Template Method à JDBC : il ouvre et ferme la connexion, prépare le statement, parcourt le résultat et traduit les exceptions. Tu fournis seulement le SQL, les paramètres et, si besoin, un callback qui transforme les lignes en objets."
  pieces:
    - "`JdbcTemplate(DataSource)` : thread-safe, créé une seule fois et partagé (Spring Boot l'auto-configure)"
    - "`queryForObject(sql, Class, args…)` / `queryForObject(sql, RowMapper, args…)` : exactement une ligne"
    - "`query(sql, RowMapper, args…)` → `List<T>` ; `queryForList(sql)` → `List<Map<String, Object>>` ; `queryForMap(sql)` → `Map`"
    - "`update(sql, args…)` → lignes affectées (INSERT, UPDATE, DELETE) ; `batchUpdate(…)` ; `KeyHolder` pour les clés générées"
    - "Callbacks : `RowMapper<T>` (ligne → objet), `RowCallbackHandler` (ligne → rien), `ResultSetExtractor<T>` (résultat entier → un objet)"
    - "`NamedParameterJdbcTemplate` : paramètres `:name` et listes dans `IN (:list)`"
  remember:
    - "`JdbcTemplate` gère la connexion, le statement, le `ResultSet`, la fermeture des ressources et les exceptions ; tu n'écris pas de `try/finally`"
    - "Les paramètres s'écrivent `?` et se passent en varargs : cela protège contre l'injection SQL"
    - "`RowMapper` et `RowCallbackHandler` : Spring itère et t'appelle pour chaque ligne. `ResultSetExtractor` : c'est **toi** qui itères avec `rs.next()`"
    - "Les `SQLException` (checked, spécifiques au fournisseur) sont traduites dans la hiérarchie `DataAccessException` (unchecked, indépendante du fournisseur)"
    - "Exemples de la hiérarchie : `DuplicateKeyException`, `BadSqlGrammarException`, `EmptyResultDataAccessException`, `DataIntegrityViolationException`"
    - "`JdbcClient` (Spring 6.1+) est une API fluide construite sur les mêmes templates"
  traps:
    - "`queryForObject` avec 0 ligne lève `EmptyResultDataAccessException` ; avec plus d'une, `IncorrectResultSizeDataAccessException`. Il ne renvoie jamais `null` pour « introuvable »"
    - "`queryForList(sql, String.class)` sert pour une seule colonne ; pour plusieurs colonnes, utilise un `RowMapper` ou `queryForList(sql)` (maps)"
    - "`update()` renvoie un `int` (lignes affectées), pas la clé générée ; pour la clé, il te faut un `KeyHolder`"
    - "`DataAccessException` est **unchecked** : tu n'es pas obligé de la capturer"
  related:
    - transactions
    - spring-data-jpa
    - boot-test
quiz:
  - q: "Que se passe-t-il avec jdbc.queryForObject(\"SELECT name FROM athlete WHERE id = ?\", String.class, 99) s'il n'existe aucun athlète d'id 99 ?"
    options:
      - Il renvoie null
      - Il renvoie une chaîne vide
      - Il lève EmptyResultDataAccessException
      - Il lève SQLException
    answer: 2
    explain: "queryForObject exige exactement une ligne. Avec zéro, il lève EmptyResultDataAccessException et avec plus d'une, IncorrectResultSizeDataAccessException (sa superclasse). Pour « peut ne pas exister », capture l'exception ou utilise query(...) et vérifie si la liste est vide."
  - q: Tu dois parcourir toutes les lignes pour construire une seule Map avec le meilleur temps de chaque athlète. Quel callback convient le mieux ?
    options:
      - RowMapper
      - ResultSetExtractor
      - RowCallbackHandler
      - PreparedStatementSetter
    answer: 1
    explain: ResultSetExtractor reçoit le ResultSet entier, tu itères avec rs.next() et tu renvoies un seul objet. RowMapper transforme chaque ligne en objet (et le résultat est une liste) ; RowCallbackHandler traite chaque ligne sans rien renvoyer.
  - q: Que renvoie jdbc.update("UPDATE athlete SET division = ? WHERE division = ?", "RX", "SCALED") ?
    options:
      - Le nombre de lignes modifiées
      - La liste des ids modifiés
      - true si une ligne a changé
      - Rien (void)
    answer: 0
    explain: update() renvoie un int avec les lignes affectées. Il fonctionne pour INSERT, UPDATE et DELETE. Pour obtenir une clé auto-générée, on utilise la variante avec un KeyHolder.
  - q: Tu insères un athlète dont le nom existe déjà et la colonne est UNIQUE. Quelle exception vois-tu avec JdbcTemplate ?
    options:
      - java.sql.SQLIntegrityConstraintViolationException, checked
      - DuplicateKeyException, une DataAccessException unchecked
      - Aucune, JdbcTemplate ignore l'erreur
      - IllegalStateException
    answer: 1
    explain: JdbcTemplate traduit les SQLException dans la hiérarchie DataAccessException grâce à un SQLExceptionTranslator (à partir des codes d'erreur du fournisseur). Ainsi, ton code ne dépend pas de la base de données et n'est pas obligé de capturer des exceptions checked.
  - q: Quelle est la différence entre RowMapper et RowCallbackHandler ?
    options:
      - Aucune
      - RowCallbackHandler ne fonctionne qu'avec une seule ligne
      - RowMapper t'oblige à appeler rs.next()
      - RowMapper renvoie un objet par ligne (et query renvoie une liste) ; RowCallbackHandler traite chaque ligne et ne renvoie rien
    answer: 3
    explain: Dans les deux cas, c'est Spring qui itère. RowMapper.mapRow(rs, rowNum) renvoie T ; RowCallbackHandler.processRow(rs) est void et sert, par exemple, à écrire directement dans un fichier sans tout charger en mémoire.
  - q: Quelle affirmation sur JdbcTemplate est correcte ?
    options:
      - Il faut en créer un nouveau pour chaque requête, car il garde un état de connexion
      - Il est thread-safe et se crée généralement une seule fois, en injectant un DataSource
      - Il ne fonctionne qu'avec H2
      - Il t'oblige à capturer SQLException dans chaque méthode
    answer: 1
    explain: JdbcTemplate ne garde aucun état par requête ; il demande une connexion au DataSource à chaque opération et la libère. C'est pourquoi on l'enregistre comme bean singleton (Spring Boot le fait pour toi) et on le partage.
---
## @step:problem — Quinze lignes pour lire un nom
`RawJdbcAthleteDao` lit le nom d'un athlète en JDBC brut. La requête tient en une ligne ; le reste, c'est de la **plomberie** :

1. Demander une connexion au `DataSource`.
2. Préparer le statement et **lier** le paramètre.
3. Exécuter et **parcourir** le `ResultSet`.
4. Tout fermer, même en cas d'erreur.
5. Capturer la `SQLException`, qui est **checked** et en plus spécifique au fournisseur.

> [!problem]
> Chaque DAO répète les étapes 1, 2, 4 et 5. D'une requête à l'autre, seuls changent le SQL, les paramètres et la façon dont une ligne devient un objet.
@describe: Le contrôleur appelle findName() sur RawJdbcAthleteDao, surligné en rouge, qui demande getConnection() au DataSource ; le DataSource est relié à la base H2.

## @step:template — JdbcTemplate : toi, tu écris le SQL
`JdbcTemplate`, c'est le pattern **Template Method** appliqué à JDBC : l'algorithme fixe (connexion, statement, exécution, fermeture, exceptions) est son affaire ; la partie variable (SQL, paramètres, mapping) est la tienne.

- **Spring Boot** crée le `DataSource` (ici une base H2 en mémoire initialisée avec `schema.sql` et `data.sql`) et un `JdbcTemplate` prêt à injecter.
- `queryForObject(sql, Integer.class)` renvoie **une valeur** d'une seule ligne : le `COUNT(*)`.
- Les paramètres s'écrivent `?` et se passent à la fin, en *varargs*. Ne concatène jamais de valeurs dans le SQL.

> [!key-idea]
> `JdbcTemplate` est thread-safe : il est créé une seule fois (c'est un bean singleton) et partagé par tous les repositories.
@describe: JdbcTemplate apparaît, surligné entre AthleteRepository et le DataSource. Le repository lui envoie queryForObject() et le template demande la connexion.

## @step:row-mapper — RowMapper : de la ligne à l'objet
Pour des lignes entières, tu fournis un **`RowMapper<T>`** : une fonction `(rs, rowNum) -> T` qui transforme **la ligne courante** en objet. Spring parcourt le résultat et t'appelle une fois par ligne.

- `query(sql, ATHLETE, "RX")` renvoie une `List<Athlete>`.
- `queryForObject(sql, ATHLETE, id)` renvoie un seul `Athlete`.
- Sans mapper, `queryForList(sql)` renvoie une `List<Map<String, Object>>` (colonne → valeur) et `queryForMap(sql)`, une seule map.

> [!warning]
> Les noms de colonnes renvoyés par la base peuvent être en majuscules (c'est le cas de H2 : `NAME`). Dans un `RowMapper`, tu utilises `rs.getString("name")`, qui ignore la casse.
@describe: RowMapper apparaît, surligné sous JdbcTemplate, qui lui envoie mapRow(rs, n) pour chaque ligne.

## @step:single-row — Piège : queryForObject veut exactement une ligne
`queryForObject` promet **exactement une ligne** :

- **0 ligne** → `EmptyResultDataAccessException`.
- **2 ou plus** → `IncorrectResultSizeDataAccessException`.

Il ne renvoie pas `null` pour « introuvable ». C'est pourquoi `divisionOf()` capture l'exception et renvoie `Optional.empty()`, et `findById()` utilise `query(...)` et garde le premier élément de la liste.

> [!exam]
> Une question très fréquente. Retiens aussi que `EmptyResultDataAccessException` est une sous-classe de `IncorrectResultSizeDataAccessException`, et toutes deux de `DataAccessException`.
@describe: Le repository envoie à JdbcTemplate, surligné, une requête à 0 ou 2 lignes : queryForObject lève une exception dans les deux cas.

## @step:update — update() : insérer, modifier, supprimer
Pour écrire, tu utilises **`update`**, qui renvoie **combien de lignes** ont été touchées :

- `update("UPDATE athlete SET division = ? WHERE division = ?", "RX", "SCALED")` → `2`.
- Pour obtenir l'**id auto-généré** d'un `INSERT`, tu passes un `PreparedStatementCreator` avec `RETURN_GENERATED_KEYS` et un **`KeyHolder`**.
- Pour beaucoup de lignes d'un coup, `batchUpdate(sql, listOfArgs)` les envoie par lot.

> [!spring]
> `@JdbcTest` ne démarre que ce dont JDBC a besoin (DataSource embarqué, `JdbcTemplate`, scripts SQL) et fait un **rollback** à la fin de chaque test, pour que l'athlète inséré ne pollue pas le suivant.
@describe: Un POST athlete arrive au contrôleur ; le repository envoie update() à JdbcTemplate et la ligne INSERT atteint la base. Le repository et H2 sont surlignés.

## @step:callbacks — Trois callbacks, trois usages
En plus de `RowMapper`, `JdbcTemplate` accepte deux autres callbacks :

| Callback | Qui itère | Renvoie | Pour |
|---|---|---|---|
| `RowMapper<T>` | Spring | un `T` par ligne → `List<T>` | transformer des lignes en objets |
| `RowCallbackHandler` | Spring | rien (`void`) | traiter ligne par ligne : écrire un CSV, compter… |
| `ResultSetExtractor<T>` | **toi** (`rs.next()`) | un seul `T` | agréger tout le résultat en un objet (une map, un arbre) |

`bestTimes()` utilise un extractor pour garder le meilleur temps de chaque athlète dans une `Map`, et `exportCsv()` un callback handler qui écrit chaque ligne.
@describe: ResultSetExtractor et RowCallbackHandler, surlignés, reçoivent extractData(rs) et processRow(rs) de JdbcTemplate.

## @step:exceptions — Traduction des exceptions
Quand la base proteste, `JdbcTemplate` capture la `SQLException` et la **traduit** avec un `SQLExceptionTranslator`, à partir des codes d'erreur du fournisseur :

- Nom en double (`UNIQUE`) → `DuplicateKeyException`.
- SQL mal formé → `BadSqlGrammarException`.
- Autres violations → `DataIntegrityViolationException`, etc.

Toutes héritent de **`DataAccessException`**, qui est **unchecked** et **indépendante du fournisseur**. Ton code n'est lié ni à H2, ni à PostgreSQL, ni à Oracle, et n'est pas obligé d'écrire des `catch`. C'est la même hiérarchie qu'utilisent JPA et Spring Data (grâce à `@Repository`).
@describe: SQLExceptionTranslator, surligné en rouge, reçoit une SQLException de JdbcTemplate et la transforme en DataAccessException.

## @step:named — Paramètres nommés
Avec beaucoup de `?`, il est facile de se tromper d'ordre. **`NamedParameterJdbcTemplate`** utilise `:name` et un `SqlParameterSource` ou une `Map` :

- `WHERE name IN (:names)` avec une liste s'étend tout seul en `(?, ?, …)`.
- Spring Boot l'auto-configure aussi.

> [!spring]
> Depuis Spring 6.1, il existe **`JdbcClient`**, une API fluide construite sur les mêmes templates : `jdbcClient.sql("SELECT … WHERE id = :id").param("id", 1).query(Athlete.class).optional()`. Pour l'examen, `JdbcTemplate` reste l'essentiel.
@describe: NamedParameterJdbcTemplate, surligné à la place du template, reçoit :names du repository.

## @step:recap — Récapitulatif
- **`JdbcTemplate`** = Template Method sur JDBC : connexion, statement, itération, fermeture et exceptions.
- **Requêtes** : `queryForObject` (exactement une ligne), `query` + `RowMapper` (liste), `queryForList`/`queryForMap` (maps).
- **Écritures** : `update` (lignes affectées), `KeyHolder`, `batchUpdate`.
- **Callbacks** : `RowMapper`, `RowCallbackHandler`, `ResultSetExtractor`.
- **Exceptions** : `SQLException` → `DataAccessException`, unchecked et neutre.

> [!key-idea]
> Tu écris le SQL et le mapping ; tout ce que chaque DAO répétait, le template s'en charge.
@describe: Vue finale : contrôleur, repository, JdbcTemplate, DataSource et H2 alignés, avec RowMapper et RowCallbackHandler sous le template.
