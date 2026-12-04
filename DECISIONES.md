# Decisiones técnicas — spring2learn

Registro de las decisiones tomadas en modo noche (2026-11-28), sin poder consultarte. Cada una dice qué elegí, qué descarté y por qué. Las que quieras revisar, márcalas y las cambiamos mañana. Las preguntas abiertas están en [DUDAS.md](DUDAS.md).

## Producto

| # | Decisión | Alternativas descartadas | Motivo |
|---|---|---|---|
| D1 | El curso sigue los objetivos del examen **Spring Certified Professional** (Broadcom, código 2V0-72.22): seis secciones, Spring Core, Data Management, Spring MVC, Testing, Security y Spring Boot | Un curso de Spring genérico; el examen de Spring Boot de Udemy/otros | Es la certificación oficial de Spring y tiene una guía de objetivos pública que da la estructura. Ver duda Q1 sobre la versión |
| D2 | **23 lecciones**, una por grupo de objetivos (8 Core, 4 Data, 3 MVC, 2 Testing, 2 Security, 4 Boot). Catálogo en `web/src/lib/catalog.ts` | Una lección por objetivo (≈ 60, demasiado finas); una por sección (6, demasiado gruesas) | Mismo tamaño que patterns2learn (23 lecciones de 10–12 min) y cada lección cabe en una sesión de estudio |
| D3 | Las **categorías del árbol** son las seis secciones del examen, en el orden de la guía oficial | Agrupar por «nivel» | Así el árbol del curso es también el índice del examen |
| D4 | AOP va dentro de **Spring Core**, partido en dos lecciones (conceptos/pointcuts y tipos de advice) | Sección propia | La guía oficial lo pone en la sección 1; es de lo más preguntado, por eso son dos lecciones |
| D5 | Se mantiene el **dominio del box de CrossFit** (`Athlete`, `Wod`, `Booking`, `Membership`, `Coach`…) | Dominio nuevo (tienda, banco) | Coherencia con patterns2learn y casos naturales para cada tema |
| D6 | **Español e inglés** desde el inicio, igual que patterns2learn | Solo español | Clonar decisiones; el contenido del examen está en inglés y tener la versión inglesa ayuda a reconocer la terminología |
| D7 | **Arco de una lección** adaptado: problema en el box → cómo lo resuelve Spring → la petición paso a paso → «por dentro» → trampas de examen → resumen | El arco de patterns2learn (problema → patrón → «Spring ya lo hace») | Aquí el tema *es* Spring; lo que aporta valor para certificarse son las trampas típicas de examen |
| D8 | Nuevo callout **`> [!exam]`** («Examen» / «Exam») para las trampas típicas, con borde ámbar y título | Reutilizar `warning` | Se distingue a simple vista lo que el examen pregunta |
| D9 | La **tarjeta de resumen** cambia de campos: `intent` (idea clave), `pieces` (piezas clave), `remember` (recuerda para el examen), `traps` (trampas de examen), `related` (lecciones relacionadas). `related` son *slugs* validados en el build | Mantener intención/participantes/pros/contras | Pros y contras de un patrón no encajan con un tema como «transacciones». Los slugs permiten enlazar las chuletas entre sí |
| D10 | Los items del resumen admiten **Markdown en línea** (`` `código` ``, **negrita**) en la chuleta | Texto plano | Las chuletas están llenas de anotaciones y clases; en monoespaciado se leen mejor |
| D11 | **Cuestionarios de 4 a 8 preguntas** (validado en el build), en lugar de 3–5 | 3–5 | Para certificarse hace falta práctica; con ~6 por lección salen ~140 preguntas para el simulacro |
| D12 | **Simulacro de examen** en `/{lang}/exam/`: preguntas al azar de todos los cuestionarios, con tiempo, nota global y nota por sección | Sin simulacro (fuera de alcance en patterns2learn) | Es lo que más se echa de menos al preparar un examen tipo test, y sale casi gratis porque los datos ya existen |
| D13 | El **umbral de aprobado** del simulacro es **orientativo, 75 %** | El 300/500 oficial | El examen real puntúa en una escala 100–500 que no es un porcentaje directo (ver duda Q3) |
| D14 | `structure.mmd` puede ser **cualquier diagrama UML de Mermaid** (clases, secuencia, flujo o estados), no solo de clases | Solo diagramas de clases | El ciclo de vida de un bean es una secuencia; la cadena de filtros, un flujo. Cada tema usa el diagrama que mejor lo explica |
| D15 | La portada sustituye «Empieza aquí» por un **plan de estudio**: las seis secciones en orden, con nº de lecciones y minutos, y un botón al simulacro | La lista de 8 patrones recomendados | En una certificación el orden es el de la guía |
| D17 | Las **chuletas** pueden ocupar **hasta dos A4** al imprimir (en patterns2learn, una) | Recortar contenido para que quepa en una | Para un examen, la chuleta lleva piezas, «recuerda» y trampas además del diagrama y el código; el test e2e lo vigila |
| D16 | URLs **`/{lang}/lessons/{slug}/`** y `/{lang}/lessons/{slug}/cheatsheet/` | `/patterns/…` | El contenido ya no son patrones |

## Técnicas

| # | Decisión | Alternativas descartadas | Motivo |
|---|---|---|---|
| T1 | **Misma pila que patterns2learn**: Astro 7 + TypeScript estricto, sin framework de UI; motor isométrico SVG propio; Shiki con tema de variables CSS; Mermaid para las chuletas; Vitest + Playwright | Reescribir con otra pila | Lo pediste («clona estilo, decisiones técnicas») y el motor ya está probado |
| T2 | El código de `web/` se **copió** de patterns2learn (motor, componentes, estilos, tests) y se adaptó; las lecciones se escribieron de cero | Monorepo compartido / paquete npm común | Dos proyectos independientes son más fáciles de desplegar por separado. Si mañana quieres compartir el motor, se puede extraer |
| T3 | Ejemplos en **Java 25 + Spring Boot 4.0.9** (Spring Framework 7, Spring Security 7), Maven multimódulo con wrapper, `groupId` `com.spring2learn`, paquete `com.spring2learn.box.<tema>` | Boot 3.x (lo que cubre el examen 2V0-72.22) | Clonar decisiones (D10 de patterns2learn) y aprender lo actual. Cuando Boot 4 difiere de lo que pregunta el examen, la lección lo avisa con un callout `exam` (p. ej. `@MockBean` → `@MockitoBean`, `WebSecurityConfigurerAdapter` eliminado) |
| T4 | Ruta de los módulos: `examples/<sección>/<slug>` (p. ej. `examples/core/ioc-container`) | Un módulo por sección | Un módulo por lección, como patterns2learn; el enlace «Ejecútalo» apunta a la carpeta |
| T5 | El `pom.xml` padre declara las dependencias comunes (webmvc, test, webmvc-test) y el `spring-boot-maven-plugin`; cada módulo solo añade lo suyo (jdbc, data-jpa, security, actuator, aspectj…) | Repetirlo en cada módulo | Menos ruido en 23 poms |
| T6 | Nuevo helper **`web/src/lib/scene-kit.ts`**: las escenas se maquetan en una **rejilla de pantalla** (columna = x − y, fila = x + y) en vez de coordenadas isométricas crudas | Coordenadas a mano como en patterns2learn | Seis columnas o seis filas entre vecinos dejan sitio a etiquetas y paquetes; las escenas salen limpias a la primera más a menudo |
| T7 | Claves de `localStorage` con prefijo **`s2l:`** (`s2l:progress`, `s2l:theme`, `s2l:tree`) y variable `S2L_FIXTURES` | Reutilizar `p2l:` | Si los dos sitios comparten origen en local (localhost) no se pisan el progreso |
| T8 | Playwright usa el **puerto 4331** (no 4321) | 4321 | En tu máquina el 4321 lo ocupa otro servidor (patterns2learn); con `reuseExistingServer` los e2e habrían probado la web equivocada |
| T9 | **Sin despliegue**: se conserva `web/vercel.json` y `@vercel/analytics` (inofensivo en local), pero no se ha creado proyecto en Vercel ni se ha tocado nada remoto | Quitar todo lo de Vercel | Lo pediste así; mañana se despliega igual que patterns2learn |
| T10 | `SITE_URL` provisional `https://spring2learn.vercel.app` y `REPO_URL` `https://github.com/zuldare/spring2learn` | — | Supuestos; ver duda Q4 |
| T11 | **Git**: repo `zuldare/spring2learn` creado a petición tuya durante la noche (privado al crearlo; lo hiciste público tú), rama `main`, commits por bloques de lecciones (trunk-based, como patterns2learn) | Público desde el principio | Cambiar a público es fácil; deshacer una publicación, no (ver DUDAS Q5) |
| T12 | Se mantienen las guardas de calidad de patterns2learn: validador de lecciones en el build, test e2e de solapes en todos los pasos de todos los diagramas, contraste AA, chuletas que imprimen | Relajarlas para ir más rápido | Son lo que permite fiarse del ritmo |

## Añadidas durante la noche

| # | Decisión | Alternativas descartadas | Motivo |
|---|---|---|---|
| T13 | Script **`web/scripts/check-lesson.sh <slug>`**: comillas YAML automáticas, validación unitaria y guarda de solapes contra `pnpm dev` en el puerto 4331, con código de salida | Lanzar la suite completa en cada lección | Bucle de unos segundos por lección; la suite completa se lanza al final |
| T14 | **`web/scripts/requiz.py`** reordena opciones de una pregunta para que las respuestas correctas no se concentren en una posición (lo exige un test heredado) | Escribir las preguntas ya equilibradas | Más rápido y sin errores de traducción entre es/en |
| T15 | El simulacro reutiliza los datos de los cuestionarios (`web/src/lib/exam.ts`): baraja preguntas **y opciones**, y guarda la última nota en `localStorage` (`s2l:exam`) | Banco de preguntas separado | Una sola fuente de verdad; cada pregunta enlaza con su lección |
| T16 | Los ejemplos de seguridad usan HTTP Basic y `InMemoryUserDetailsManager`/`UserDetailsService` propio, con CSRF activado en la lección de autorización para enseñar el 403 | OAuth2/JWT | Es lo que pregunta el examen; OAuth2 queda en DUDAS Q12 |
| T17 | En los módulos con varias configuraciones (lite/proxy, «antes»), la app escanea solo su paquete web o excluye el paquete `before`, para que el código de ejemplo «malo» no entre en el contexto | Módulos separados para el «antes» | Mantiene un módulo por lección |

## Añadidas el 2026-12-04

| # | Decisión | Alternativas descartadas | Motivo |
|---|---|---|---|
| D18 | **Francés y alemán** se añaden como tercer y cuarto idioma (`/fr/`, `/de/`), con las 23 lecciones, cuestionarios, chuletas y UI traducidos. Términos de Spring en inglés, tuteo («tu» / «du») como en el original | Solo traducir la UI; traducción automática en el navegador | Amplía el público europeo; el validador del build exige que los cuatro idiomas tengan los mismos pasos y preguntas |
| T18 | Los idiomas salen de un único sitio (`locales` en `src/i18n/index.ts`): rutas, hreflang, `og:locale`, selector, redirección de la raíz y tests recorren esa lista | Listas `['es','en']` repartidas | Añadir un quinto idioma es un diccionario más y un `.md` por lección |
| T19 | La raíz `/` elige el **primer idioma de las preferencias del navegador** que esté soportado (antes: `es` si aparecía en cualquier posición) y si no, inglés | Mantener la regla anterior | Con cuatro idiomas, respetar el orden de preferencia es lo correcto |
