<div align="center">

# spring2learn

**Spring, step by step, to certification.**<br>
An interactive course to prepare the *Spring Certified Professional* exam, sibling of [patterns2learn](https://github.com/zuldare/patterns2learn).

[![CI](https://github.com/zuldare/spring2learn/actions/workflows/ci.yml/badge.svg)](https://github.com/zuldare/spring2learn/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-6db33f)](LICENSE)
![Java 25](https://img.shields.io/badge/Java-25-b4651d)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4-6db33f?logo=springboot&logoColor=white)
![Astro](https://img.shields.io/badge/Astro-7-1c1f1a?logo=astro&logoColor=white)

**English** · [Español](README.es.md)

</div>

---

## What it is

23 short lessons (about 13–15 minutes each), in **English, Spanish, French and German**, covering the six sections of the *Spring Certified Professional* exam. Each lesson is an **animated isometric diagram** built step by step next to the **real Java code** of a CrossFit box Spring Boot application, with the key lines highlighted.

- 🧭 **Lesson arc**: the problem at the box → how Spring solves it → the request step by step → what happens inside → **exam traps** → recap.
- ⚠️ **Exam callouts** with the typical trick questions, and notes wherever Spring Boot 4 differs from what the exam asks (`@MockBean` → `@MockitoBean`, `WebSecurityConfigurerAdapter`, etc.).
- ✅ **A 6-question quiz** at the end of every lesson and a **printable cheatsheet** with the key idea, the UML diagram, the pieces, what to remember and the traps.
- ⏱️ **Mock exam**: 50 random questions from every quiz, 100 minutes, overall score and score by section.
- ☕ **Code that compiles and is tested**: every snippet comes from a Maven module with tests in [`examples/`](examples).
- 🎨 Three themes (paper, blueprint and dark), keyboard, screen readers and reduced motion.

| Section | Lessons |
|---|---|
| **Spring Core** | IoC container · Java configuration · Component scanning · Scopes · Properties, profiles and SpEL · Lifecycle · AOP: concepts · AOP: advice |
| **Data management** | JdbcTemplate · Transactions · Propagation and rollback · Spring Data JPA |
| **Spring MVC & REST** | Spring MVC · REST controllers · Calling REST APIs |
| **Testing** | Testing with Spring · Testing with Spring Boot |
| **Security** | Architecture and authentication · Authorization |
| **Spring Boot** | Starters and startup · Auto-configuration · Properties · Actuator |

## For developers

Tools pinned with [mise](https://mise.jdx.dev): Java 25, Node 26, pnpm 12.

```bash
mise install

# examples (23 Spring Boot 4 modules with tests)
cd examples
./mvnw verify                                        # compile and test everything
./mvnw -pl core/ioc-container spring-boot:run        # run one module

# web
cd web
pnpm install
pnpm dev                                             # http://localhost:4321
pnpm test                                            # unit tests (vitest)
pnpm check                                           # types
pnpm build                                           # static build (validates every lesson)
pnpm test:e2e                                        # Playwright (port 4331)
bash scripts/check-lesson.sh <slug>                  # quick check of one lesson with pnpm dev on 4331
```

Structure, content model and validation rules are in the [spec](docs/spec.md) (Spanish). Decisions are logged in [DECISIONES.md](DECISIONES.md) and open questions in [DUDAS.md](DUDAS.md).

## References

- Official *Spring Certified Professional* exam guide (Broadcom).
- [Spring Framework](https://docs.spring.io/spring-framework/reference/), [Spring Boot](https://docs.spring.io/spring-boot/) and [Spring Security](https://docs.spring.io/spring-security/reference/) reference documentation.

## License

[MIT](LICENSE) © 2026 Jaime Hernández
