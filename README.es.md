<div align="center">

# spring2learn

**Spring paso a paso, hasta la certificación.**<br>
Un curso interactivo para preparar el examen *Spring Certified Professional*, hermano de [patterns2learn](https://github.com/zuldare/patterns2learn).

[![CI](https://github.com/zuldare/spring2learn/actions/workflows/ci.yml/badge.svg)](https://github.com/zuldare/spring2learn/actions/workflows/ci.yml)
[![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-6db33f)](LICENSE)
![Java 25](https://img.shields.io/badge/Java-25-b4651d)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4-6db33f?logo=springboot&logoColor=white)
![Astro](https://img.shields.io/badge/Astro-7-1c1f1a?logo=astro&logoColor=white)

[English](README.md) · **Español**

</div>

---

## Qué es

23 lecciones cortas (unos 13–15 minutos), en **español, inglés, francés y alemán**, que cubren las seis secciones del examen *Spring Certified Professional*. Cada lección es un **diagrama isométrico animado** que se construye paso a paso junto al **código Java real** de una aplicación Spring Boot del box de CrossFit, con las líneas importantes resaltadas.

- 🧭 **Arco de cada lección**: el problema en el box → cómo lo resuelve Spring → la petición paso a paso → qué pasa por dentro → **trampas de examen** → resumen.
- ⚠️ **Callouts de examen** con las preguntas trampa típicas, y avisos donde Spring Boot 4 difiere de lo que pregunta el examen (`@MockBean` → `@MockitoBean`, `WebSecurityConfigurerAdapter`, etc.).
- ✅ **Cuestionario de 6 preguntas** al final de cada lección y **chuleta imprimible** con la idea clave, el diagrama UML, las piezas, lo que hay que recordar y las trampas.
- ⏱️ **Simulacro de examen**: 50 preguntas al azar de todos los cuestionarios, 100 minutos, nota global y nota por sección.
- ☕ **Código que compila y se prueba**: cada fragmento sale de un módulo Maven con tests en [`examples/`](examples).
- 🎨 Tres temas (papel, blueprint y oscuro), teclado, lectores de pantalla y movimiento reducido.

| Sección | Lecciones |
|---|---|
| **Spring Core** | Contenedor IoC · Configuración Java · Component scanning · Ámbitos · Propiedades, perfiles y SpEL · Ciclo de vida · AOP: conceptos · AOP: advice |
| **Gestión de datos** | JdbcTemplate · Transacciones · Propagación y rollback · Spring Data JPA |
| **Spring MVC y REST** | Spring MVC · APIs REST · Consumir APIs REST |
| **Testing** | Tests con Spring · Tests con Spring Boot |
| **Seguridad** | Arquitectura y autenticación · Autorización |
| **Spring Boot** | Starters y arranque · Autoconfiguración · Propiedades · Actuator |

## Para desarrolladores

Herramientas fijadas con [mise](https://mise.jdx.dev): Java 25, Node 26, pnpm 12.

```bash
mise install

# ejemplos (23 módulos Spring Boot 4 con tests)
cd examples
./mvnw verify                                        # compila y prueba todo
./mvnw -pl core/ioc-container spring-boot:run        # arranca un módulo

# web
cd web
pnpm install
pnpm dev                                             # http://localhost:4321
pnpm test                                            # unitarios (vitest)
pnpm check                                           # tipos
pnpm build                                           # build estático (valida cada lección)
pnpm test:e2e                                        # Playwright (puerto 4331)
bash scripts/check-lesson.sh <slug>                  # validación rápida de una lección con pnpm dev en 4331
```

Estructura, modelo de contenido y reglas de validación en la [spec](docs/spec.md). Las decisiones tomadas están en [DECISIONES.md](DECISIONES.md) y las preguntas abiertas en [DUDAS.md](DUDAS.md).

## Referencias

- Guía oficial del examen *Spring Certified Professional* (Broadcom).
- [Documentación de Spring Framework](https://docs.spring.io/spring-framework/reference/), [Spring Boot](https://docs.spring.io/spring-boot/) y [Spring Security](https://docs.spring.io/spring-security/reference/).

## Licencia

[MIT](LICENSE) © 2026 Jaime Hernández
