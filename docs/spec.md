# spring2learn — Especificación

> **Spring, step by step, to certification.**
> Curso visual e interactivo para preparar la certificación *Spring Certified Professional*, construido con el mismo motor y las mismas decisiones que [patterns2learn](https://github.com/zuldare/patterns2learn).

- **Estado:** versión 1 completa, 2026-11-28 (modo noche; ver [DECISIONES.md](../DECISIONES.md) y [DUDAS.md](../DUDAS.md))
- **Convención de diagramas:** UML con Mermaid dentro del Markdown.

---

## 1. Visión

Cada objetivo del examen es una **lección por pasos** con un diagrama isométrico animado. Al lado, el **código Java real** de una aplicación Spring Boot resalta las líneas de cada paso. Al final, un cuestionario, una chuleta imprimible y, para todo el curso, un simulacro de examen.

**Público:** desarrolladores Java que usan Spring y quieren certificarse. No se explica Java desde cero.

**Negocio y licencia:** gratis, MIT, donaciones opcionales; sin cuentas ni backend.

## 2. Alcance

### 2.1 Catálogo: las seis secciones del examen

| Sección (`Category`) | Lecciones (slug) |
|---|---|
| Spring Core (`core`) | `ioc-container`, `java-config`, `component-scan`, `bean-scopes`, `properties-profiles`, `bean-lifecycle`, `aop-concepts`, `aop-advice` |
| Gestión de datos (`data`) | `jdbc-template`, `transactions`, `tx-propagation`, `spring-data-jpa` |
| Spring MVC y REST (`web`) | `spring-mvc`, `rest-controllers`, `rest-client` |
| Testing (`testing`) | `spring-test`, `boot-test` |
| Seguridad (`security`) | `security-architecture`, `security-authorization` |
| Spring Boot (`boot`) | `boot-intro`, `auto-configuration`, `boot-properties`, `actuator` |

El catálogo vive en `web/src/lib/catalog.ts`; el orden es el de estudio recomendado.

### 2.2 Secciones del sitio

- **Lecciones:** `/{lang}/lessons/{slug}/`.
- **Chuletas:** `/{lang}/lessons/{slug}/cheatsheet/`, imprimibles en uno o dos A4.
- **Simulacro:** `/{lang}/exam/`, 50 preguntas al azar del conjunto de cuestionarios (138), 100 minutos, aprobado orientativo del 75 %, nota por sección y repaso de fallos.
- **Portada:** plan de estudio por secciones y árbol del curso.

## 3. Anatomía de una lección

Arco fijo de 6 a 10 pasos (todas tienen 9):

1. **Problema** en el box de CrossFit (código «antes» en un subpaquete `before`).
2. **Cómo lo resuelve Spring**, en uno o varios pasos.
3. **La petición completa** recorriendo el diagrama.
4. **Por dentro** (proxies, post-processors, filtros…).
5. **Trampas de examen** (callout `exam`).
6. **Resumen.**

Callouts: `problem`, `key-idea`, `spring`, `warning` y `exam`.

## 4. Modelo de contenido

```mermaid
classDiagram
  direction LR
  class Lesson { +slug +category: Category +scene: Scene +texts }
  class Scene { +entities: Entity[] +links: Link[] +steps: SceneStep[] }
  class SceneStep { +id +visible +highlight +packets +code?: SnippetRef }
  class LessonText { +title +summary +minutes +level +steps +recap: Recap +quiz: QuizQuestion[] }
  class Recap { +intent +pieces[] +remember[] +traps[] +related: slug[] }
  class QuizQuestion { +q +options[] +answer +explain }
  Lesson *-- Scene
  Lesson *-- "2" LessonText
  Scene *-- "6..10" SceneStep
  LessonText *-- Recap
  LessonText *-- "4..8" QuizQuestion
```

Ficheros por lección en `web/src/content/lessons/<slug>/`: `scene.ts`, `es.md`, `en.md` y `structure.mmd` (cualquier diagrama UML de Mermaid: clases, secuencia, flujo o estados).

### 4.1 Validación (rompe el build)

1. Mismos ids de paso, en el mismo orden, en `scene.ts`, `es.md` y `en.md`.
2. Toda referencia (entidades, enlaces, paquetes) existe.
3. Cada fragmento `// @step:<region>` … `// @end` existe una vez bajo `examples/`, y las líneas resaltadas están dentro.
4. Entre 6 y 10 pasos; entre **4 y 8** preguntas; `answer` válido.
5. Cada paso tiene `@describe:` en todos los idiomas (es, en, fr, de).
6. `recap.related` solo contiene slugs del catálogo distintos de la propia lección.

Guardas extra en tests: paridad de respuestas es/en, respuestas correctas repartidas entre posiciones, ningún solape en ningún paso de ningún diagrama (e2e), chuletas que dibujan su UML e imprimen en ≤ 2 A4, sin scroll horizontal a 320 px.

## 5. Arquitectura

```mermaid
flowchart LR
  subgraph build["«build» Astro"]
    MD["es.md / en.md"] --> LL["LessonLoader + Validator"]
    SC["scene.ts"] --> LL
    JAVA["examples/**/*.java"] --> SX["SnippetExtractor"] --> LL
    LL --> PG["páginas: lecciones, chuletas, simulacro"]
  end
  subgraph runtime["«navegador»"]
    PL["LessonPlayer"] --> RE["IsoRenderer (SVG)"]
    QZ["Quiz"] --> PR["progress (localStorage s2l:*)"]
    EX["Mock exam"] --> PR
  end
  PG --> runtime
```

- **Web:** Astro 7 + TypeScript estricto, sin framework de UI; motor isométrico propio; Shiki con tema de variables CSS; Mermaid en las chuletas. Maquetación de escenas con `web/src/lib/scene-kit.ts` (rejilla de pantalla).
- **Ejemplos:** Maven multimódulo, Java 25, Spring Boot 4.0.9; `examples/<sección>/<slug>`, paquete `com.spring2learn.box.<tema>`; cada módulo es una app ejecutable con tests (≈ 140 tests en total).
- **Temas, idiomas, accesibilidad, progreso:** idénticos a patterns2learn (papel / blueprint / oscuro, es/en, teclado, `prefers-reduced-motion`, AA).

## 6. Calidad

| Capa | Herramienta | Qué cubre |
|---|---|---|
| Ejemplos | JUnit 5, Spring Test, MockMvc (`./mvnw verify`) | el comportamiento que cada lección afirma |
| Web, unidad | Vitest | motor, validador, catálogo, simulacro, páginas |
| Web, e2e | Playwright (puerto 4331) | lecciones, chuletas, simulacro, diagramas, móvil |
| CI | GitHub Actions | lo anterior en cada push |
