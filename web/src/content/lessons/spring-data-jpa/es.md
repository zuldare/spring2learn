---
title: Spring Data JPA
summary: Cada consulta del box era un método escrito a mano con EntityManager. Declara una interfaz, deja que Spring Data la implemente, escribe consultas con solo nombrar métodos y entiende qué hace Spring Boot por debajo y qué es el contexto de persistencia.
minutes: 15
level: intermediate
recap:
  intent: "Con Spring Data JPA declaras una interfaz que extiende `JpaRepository<Entidad, Id>` y Spring genera la implementación en tiempo de ejecución: CRUD, paginación, consultas derivadas del nombre del método y consultas `@Query`. Por debajo, JPA (Hibernate) mapea las entidades a tablas y el `EntityManager` las sigue dentro de cada transacción."
  pieces:
    - "`@Entity`, `@Id`, `@GeneratedValue`, `@Column`, `@OneToMany`/`@ManyToOne`"
    - "`Repository` → `CrudRepository`/`ListCrudRepository` → `PagingAndSortingRepository` → `JpaRepository`"
    - "Consultas derivadas: `findBy…`, `countBy…`, `existsBy…`, `deleteBy…`, `findTop3By…OrderBy…`, `IgnoreCase`, `Containing`, `Between`…"
    - "`@Query` (JPQL o `nativeQuery = true`) + `@Param`; `@Modifying` para UPDATE/DELETE"
    - "`Pageable`, `PageRequest.of(página, tamaño, Sort)`, `Page<T>`, `Sort`"
    - "`@DataJpaTest` y `TestEntityManager` para probar la capa de persistencia"
  remember:
    - "El repositorio es un **proxy** generado (JDK) cuyo trabajo hace `SimpleJpaRepository`"
    - "`findById` devuelve `Optional<T>`; `save` inserta si es nueva y hace *merge* si no"
    - "Los métodos de `SimpleJpaRepository` ya son `@Transactional` (los de lectura, `readOnly = true`)"
    - "Una entidad leída dentro de una transacción está **gestionada**: sus cambios se guardan al confirmar (*dirty checking*), sin llamar a `save`"
    - "Spring Boot autoconfigura `DataSource`, `EntityManagerFactory`, `JpaTransactionManager` y busca entidades y repositorios desde el paquete de `@SpringBootApplication`"
    - "`spring.jpa.hibernate.ddl-auto`: `none`, `validate`, `update`, `create`, `create-drop` (por defecto en bases embebidas)"
  traps:
    - "Un nombre de método que no casa con una propiedad de la entidad hace fallar el **arranque** (`PropertyReferenceException`)"
    - "`@Modifying` es obligatorio en un `@Query` de UPDATE/DELETE, y necesita transacción"
    - "Las consultas `nativeQuery` usan nombres de tabla y columna; las JPQL, de entidad y propiedad"
    - "Fuera de `@SpringBootApplication` (otro paquete raíz) hacen falta `@EnableJpaRepositories` y `@EntityScan`"
    - "`Page` hace una consulta extra de `count`; si no necesitas el total, usa `Slice` o `List`"
  related:
    - jdbc-template
    - transactions
    - boot-test
quiz:
  - q: "Declaras `interface AthleteRepository extends JpaRepository<Athlete, Long>` sin implementarla. ¿Qué inyecta Spring?"
    options:
      - Nada; falla porque no hay implementación
      - Un proxy generado en tiempo de ejecución que delega en SimpleJpaRepository
      - Una clase generada en tiempo de compilación por un plugin
      - Un EntityManager
    answer: 1
    explain: Spring Data crea un proxy de la interfaz al arrancar. Los métodos heredados los resuelve SimpleJpaRepository y los derivados o @Query los traduce a consultas.
  - q: ¿Qué consulta genera el método `List<Athlete> findByDivisionOrderByNameAsc(String division)`?
    options:
      - "select a from Athlete a where a.division = ?1 order by a.name asc"
      - "select a from Athlete a order by a.division, a.name"
      - "select a from Athlete a where a.name = ?1"
      - Ninguna; hay que anotarlo con @Query
    answer: 0
    explain: Spring Data lee el nombre del método. findBy marca el inicio de los criterios, Division es la propiedad y OrderByNameAsc la ordenación. El nombre tiene que casar con propiedades reales; si no, el arranque falla.
  - q: Tienes @Query("update Athlete a set a.division = :to where a.division = :from"). ¿Qué falta para que funcione?
    options:
      - Nada
      - nativeQuery = true
      - "@Modifying, y ejecutarlo dentro de una transacción"
      - "@Lock"
    answer: 2
    explain: Sin @Modifying, Spring Data trata la consulta como un select y falla. Además, una escritura necesita una transacción activa, por ejemplo un servicio @Transactional.
  - q: En un método @Transactional lees un atleta con findById y llamas a setName("Leonardo"), sin llamar a save. ¿Qué pasa al terminar?
    options:
      - Nada; sin save no se guarda
      - Se guarda; la entidad está gestionada por el contexto de persistencia y Hibernate detecta el cambio al hacer flush antes del commit
      - Lanza una excepción por modificar una entidad sin guardar
      - Se guarda solo si la entidad tiene @Version
    answer: 1
    explain: Dentro de una transacción, las entidades cargadas están gestionadas. Al hacer flush (antes del commit), Hibernate compara su estado con el original y genera los UPDATE necesarios. Es el dirty checking.
  - q: ¿Qué devuelve findByDivision("RX", PageRequest.of(0, 1)) si hay 2 atletas RX?
    options:
      - Una lista con los 2
      - Un Page vacío, porque las páginas empiezan en 1
      - Un Optional
      - Un Page con 1 elemento, getTotalElements() = 2 y getTotalPages() = 2
    answer: 3
    explain: Las páginas empiezan en 0. Page incluye el contenido de la página y los totales, para lo que Spring Data lanza una consulta extra de count.
  - q: ¿Qué hace @DataJpaTest?
    options:
      - Arranca toda la aplicación con el servidor web
      - Arranca solo la capa JPA (entidades, repositorios, base de datos embebida) y hace rollback al final de cada test
      - Crea mocks de todos los repositorios
      - Solo valida las entidades sin base de datos
    answer: 1
    explain: Es un test slice. Carga lo necesario para JPA, usa una base de datos embebida si la hay en el classpath y cada test es transaccional con rollback. Los servicios y controladores no se cargan (si los necesitas, @Import).
---
## @step:problem — Un método por consulta
`JpaAthleteDao` usa el `EntityManager` de JPA para hablar con la base de datos: `find` para buscar por id, `createQuery` con JPQL para filtrar, `persist` para guardar…

Funciona, pero cada entidad necesita **su DAO** con los mismos métodos (buscar, contar, borrar, paginar…) escritos otra vez, y cada consulta nueva es otro método con su JPQL, sus parámetros y su `getResultList()`.

> [!problem]
> El 80 % de estos métodos son iguales en todas las entidades. Y el otro 20 % sigue un patrón tan claro (`buscar por X ordenado por Y`) que casi se podría escribir solo.
@describe: AthleteService llama a findByDivision() en JpaAthleteDao, resaltado en rojo, que envía createQuery() al EntityManager conectado a la base de datos.

## @step:entity — La entidad: una clase, una tabla
JPA mapea clases a tablas con anotaciones:

- **`@Entity`**: la clase es una entidad persistente (tabla `athlete`).
- **`@Id`** + **`@GeneratedValue`**: la clave primaria, generada por la base de datos (`IDENTITY`).
- **`@Column`**: detalles de la columna (`nullable`, `unique`, `length`).
- **`@OneToMany(mappedBy = "athlete")`** / **`@ManyToOne`**: relaciones. El lado `@ManyToOne` (`WodResult.athlete`) tiene la clave ajena.
- Un **constructor sin argumentos** (puede ser `protected`): JPA lo necesita para crear instancias.

> [!spring]
> Con `spring.jpa.hibernate.ddl-auto=create-drop` (lo que Spring Boot usa por defecto con una base de datos embebida), Hibernate crea las tablas a partir de las entidades al arrancar.
@describe: La entidad Athlete, resaltada en ámbar, junto al EntityManager, que crea la tabla athlete en la base de datos.

## @step:repository — Una interfaz y Spring Data hace el resto
`AthleteRepository` es solo una **interfaz** que extiende `JpaRepository<Athlete, Long>` (tipo de entidad y tipo de id). No la implementas.

Al arrancar, Spring Data crea un **proxy** de esa interfaz. Las llamadas heredadas (`save`, `findById`, `findAll`, `count`, `deleteById`, `existsById`…) las resuelve **`SimpleJpaRepository`**, que usa el `EntityManager` por ti.

La jerarquía:

- `Repository`: marcador, sin métodos.
- `CrudRepository` / `ListCrudRepository`: CRUD (`Iterable` o `List`).
- `PagingAndSortingRepository`: `findAll(Pageable)` y `findAll(Sort)`.
- `JpaRepository`: todo lo anterior más `flush`, `saveAndFlush`, borrados en lote…

> [!exam]
> `findById` devuelve `Optional<T>`. `save` sirve para insertar y para actualizar (si la entidad no es nueva, hace *merge*). Los métodos de `SimpleJpaRepository` ya llevan `@Transactional`.
@describe: El proxy de AthleteRepository y SimpleJpaRepository, resaltados: el proxy le pasa save() y count().

## @step:derived — Consultas derivadas del nombre
Declara un método con un nombre que siga las reglas y Spring Data **genera la consulta**:

- `findByName(String)` → `where a.name = ?`
- `findByDivisionOrderByNameAsc(String)` → `where a.division = ? order by a.name asc`
- `countByDivision`, `existsByNameIgnoreCase`, `deleteBy…`
- `findByNameContainingIgnoreCase` → `like %…%` sin distinguir mayúsculas
- `findTop3ByWodOrderBySecondsAsc` → los 3 mejores tiempos

Otras palabras clave: `And`, `Or`, `Between`, `LessThan`, `GreaterThanEqual`, `IsNull`, `In`, `StartingWith`, `Not`, `First`/`Top`…

> [!exam]
> El nombre se valida **al arrancar**. Si escribes `findByDivison` (con una errata), la aplicación no arranca: `PropertyReferenceException`, «No property 'divison' found».
@describe: AthleteService envía findByName("Ana") al proxy, resaltado, y SimpleJpaRepository traduce el nombre a JPQL para el EntityManager.

## @step:query — @Query: cuando el nombre no basta
Para consultas más complejas, **`@Query`**:

- **JPQL** (por defecto): se escribe con **entidades y propiedades**, no tablas: `select a from Athlete a where size(a.results) >= :min`.
- **SQL nativo**: `nativeQuery = true`, con nombres de **tabla y columna**.
- Parámetros por nombre (`:min` + `@Param("min")`) o por posición (`?1`).
- **`@Modifying`** para `UPDATE`/`DELETE`; devuelve las filas afectadas y **necesita una transacción**.

> [!warning]
> Un `UPDATE` en bloque con `@Modifying` va directo a la base de datos y **no actualiza** las entidades que ya estén cargadas en el contexto de persistencia. Para refrescarlas, `@Modifying(clearAutomatically = true)`.
@describe: El proxy y el EntityManager, resaltados: la consulta @Query llega al EntityManager tal como está escrita.

## @step:paging — Paginación y ordenación
Añade un parámetro **`Pageable`** y devuelve un **`Page<T>`**:

- `PageRequest.of(0, 1, Sort.by("name").descending())`: página 0 (**empiezan en 0**), tamaño 1, por nombre descendente.
- `Page` trae el contenido y los totales (`getTotalElements()`, `getTotalPages()`), para lo que Spring Data lanza una consulta extra de `count`.
- Si no necesitas el total, devuelve `Slice<T>` o `List<T>`.
- `findAll(Sort.by("name"))` ordena sin paginar.
@describe: AthleteService envía PageRequest.of(0, 1) al proxy de AthleteRepository, resaltado.

## @step:dirty-checking — El contexto de persistencia
`AthleteService.rename()` es `@Transactional`: lee el atleta, cambia el nombre… y **no llama a `save`**. Aun así, el cambio se guarda. ¿Por qué?

Dentro de una transacción, el `EntityManager` mantiene un **contexto de persistencia**: las entidades que carga quedan **gestionadas**. Antes del commit hace *flush*: compara cada entidad gestionada con su estado original y genera los `UPDATE` necesarios. Es el ***dirty checking***.

El test lo comprueba con `TestEntityManager`: `flush()` para enviar los cambios y `clear()` para olvidar la caché y leer de verdad de la base de datos.

> [!exam]
> Fuera de una transacción (o tras `clear()`), las entidades están **desconectadas** (*detached*) y sus cambios no se guardan solos: hay que llamar a `save` (merge).
@describe: AthleteService, el EntityManager y la entidad, resaltados: setName() cambia la entidad gestionada y el UPDATE sale hacia la base de datos al confirmar.

## @step:boot — Lo que Spring Boot hace por ti
Con `spring-boot-starter-data-jpa` y un driver en el classpath, Spring Boot:

- Crea el **`DataSource`** (aquí un H2 en memoria).
- Crea la **`EntityManagerFactory`** con Hibernate y el **`JpaTransactionManager`**.
- Busca **entidades** y **repositorios** a partir del paquete de la clase `@SpringBootApplication` (equivale a `@EntityScan` y `@EnableJpaRepositories`).
- Aplica propiedades como `spring.jpa.hibernate.ddl-auto`, `spring.jpa.show-sql` o `spring.jpa.open-in-view`.

Para los tests, **`@DataJpaTest`** arranca solo esa capa, con base de datos embebida y **rollback** al final de cada test. El primer test comprueba además que el repositorio es un proxy y que su clase destino es `SimpleJpaRepository`.

> [!exam]
> Si tus repositorios o entidades están **fuera** del paquete de la clase principal, añade `@EnableJpaRepositories(basePackages = …)` y `@EntityScan(…)`.
@describe: El contexto, el proxy del repositorio y el EntityManager, resaltados: piezas que Spring Boot autoconfigura.

## @step:recap — Resumen
- **`@Entity`** mapea clases a tablas; JPA necesita `@Id` y un constructor sin argumentos.
- **`JpaRepository<T, ID>`**: una interfaz y Spring genera el proxy (`SimpleJpaRepository`).
- **Consultas derivadas** por nombre, validadas al arrancar; **`@Query`** para JPQL o SQL nativo; **`@Modifying`** para escrituras.
- **`Pageable`/`Page`/`Sort`** para paginar y ordenar.
- **Dirty checking**: entidades gestionadas se guardan solas al confirmar.
- **Boot** autoconfigura todo; **`@DataJpaTest`** prueba la capa.

> [!key-idea]
> Escribe solo lo que es propio de tu dominio: la interfaz y sus nombres de método. El resto ya está escrito.
@describe: Vista final: controlador, servicio y proxy del repositorio arriba; SimpleJpaRepository, la entidad y el EntityManager debajo, conectados a la base de datos.
