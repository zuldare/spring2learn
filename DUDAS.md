# Dudas — spring2learn

Preguntas que me han surgido trabajando en modo noche. Para cada una he tomado una decisión provisional (entre paréntesis) para no bloquearme; dime cuáles cambiamos.

## Sobre el examen

- **Q1. ¿Qué versión del examen vas a hacer?** He seguido la guía del *Spring Certified Professional* 2V0-72.22 (secciones: Core, Data Management, MVC, Testing, Security, Boot). Si Broadcom ha publicado una versión más nueva o vas a por otra certificación (p. ej. una de Spring Boot o la de *Spring Integration*), habría que revisar el catálogo. *(Decisión provisional: 2V0-72.22.)*
- **Q2. Pesos por sección.** No tengo el reparto oficial de preguntas por sección a mano, así que el simulacro reparte las preguntas de forma proporcional al número de preguntas que hay en cada sección del curso. Si tienes la guía con los porcentajes, se ajusta en un minuto. *(Decisión provisional: proporcional.)*
- **Q3. Formato del examen real.** He puesto en el simulacro 50 preguntas y 100 minutos, y un aprobado *orientativo* del 75 %. El examen real puntúa en una escala de 100 a 500 (se aprueba con 300) y no equivale a un porcentaje fijo. Confírmame número de preguntas y duración de tu convocatoria. *(Decisión provisional: 50 preguntas, 100 min, 75 %.)*
- **Q4. Versiones de Spring.** Los ejemplos usan Spring Boot 4 / Spring Framework 7, pero el examen 2V0-72.22 se escribió para Spring 5–6 / Boot 2–3. Donde cambia algo que el examen pregunta (`@MockBean`, `WebSecurityConfigurerAdapter`, `RestTemplate`, nombres de starters…) lo aviso en la lección con un callout de examen. ¿Prefieres que los ejemplos bajen a Boot 3.x para que coincidan exactamente con el examen? *(Decisión provisional: Boot 4 + avisos.)*

## Sobre el proyecto

- **Q5. Git y GitHub (resuelta).** Repo `github.com/zuldare/spring2learn`, rama `main`, commits por bloques de lecciones. Lo hiciste **público** durante la noche.
- **Q5b. Permiso de Vercel (pendiente de ti).** No puedo hacerlo sin tu sesión del navegador (el CLI de Vercel no está instalado y conceder acceso a la app de GitHub exige iniciar sesión). Pasos, igual que en patterns2learn:
  1. En vercel.com → *Add New… → Project* → *Import Git Repository*. Si `spring2learn` no aparece, pulsa *Adjust GitHub App Permissions* y añade el repo (o *All repositories*).
  2. *Root Directory*: `web`. Framework: Astro (lo detecta `web/vercel.json`).
  3. Activa **Include files outside of the Root Directory in the Build Step** (las lecciones leen el código de `../examples`).
  4. Node 26 lo fija `engines.node`. No hacen falta variables de entorno.
  O desde la terminal: `npm i -g vercel`, luego `! vercel login` y `vercel link` dentro de `web/`, y te ayudo con el resto.
- **Q6. URL y nombre.** He usado `spring2learn.vercel.app` y `github.com/zuldare/spring2learn` como URLs provisionales (canonical, sitemap, enlaces «Ejecútalo»). ¿Son esas? *(Decisión provisional: sí.)*
- **Q7. Imagen Open Graph (resuelta).** Regenerada con `pnpm og` a partir de la escena del contenedor IoC. Si prefieres otra escena, cambia la ruta en `web/scripts/make-og.mjs`.
- **Q8. Donaciones y autor.** He dejado el mismo enlace de PayPal, LinkedIn y GitHub que en patterns2learn. *(Decisión provisional: los mismos.)*
- **Q9. Motor compartido.** El motor isométrico está copiado; los arreglos que hagas en uno no llegan al otro. ¿Te interesa extraerlo a un paquete común más adelante? *(Decisión provisional: copiado.)*

## Sobre el contenido

- **Q10. Revisión técnica.** Cada afirmación de las lecciones que tiene un comportamiento comprobable está respaldada por un test en `examples/` (≈ 140 tests), pero los textos no los ha revisado una segunda persona. Te recomiendo leer primero las lecciones de AOP, transacciones y seguridad, que son las más densas. *(Decisión provisional: publicadas tal cual.)*
- **Q11. Número de preguntas.** Hay 6 preguntas por lección (138 en total). Si quieres un simulacro más variado, se pueden añadir hasta 8 por lección sin tocar código. *(Decisión provisional: 6.)*
- **Q12. Cosas del examen que he dejado fuera o solo menciono.** Configuración XML de beans, `@Autowired` sobre campos con `@Qualifier` personalizados, Spring Data REST, WebFlux/`WebClient` (solo se menciona) y OAuth2/JWT. La guía 2V0-72.22 apenas los cubre; si tu convocatoria los incluye, son candidatos a lecciones nuevas. *(Decisión provisional: fuera.)*
