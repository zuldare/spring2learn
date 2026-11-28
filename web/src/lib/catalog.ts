import { CATEGORIES, type Category, type Lesson } from '../engine/types';

export interface CatalogEntry {
  slug: string;
  /** Short English name, used when the lesson does not exist yet. */
  name: string;
  category: Category;
}

/**
 * The course (spec §2.1): one lesson per objective group of the Spring Professional exam,
 * in recommended study order inside each section.
 */
export const CATALOG: readonly CatalogEntry[] = [
  ['ioc-container', 'The IoC container', 'core'],
  ['java-config', 'Java configuration', 'core'],
  ['component-scan', 'Component scanning', 'core'],
  ['bean-scopes', 'Bean scopes', 'core'],
  ['properties-profiles', 'Properties, profiles and SpEL', 'core'],
  ['bean-lifecycle', 'Bean lifecycle', 'core'],
  ['aop-concepts', 'AOP: concepts and pointcuts', 'core'],
  ['aop-advice', 'AOP: advice types', 'core'],
  ['jdbc-template', 'JdbcTemplate', 'data'],
  ['transactions', 'Transactions', 'data'],
  ['tx-propagation', 'Propagation and rollback', 'data'],
  ['spring-data-jpa', 'Spring Data JPA', 'data'],
  ['spring-mvc', 'Spring MVC', 'web'],
  ['rest-controllers', 'REST controllers', 'web'],
  ['rest-client', 'Calling REST APIs', 'web'],
  ['spring-test', 'Testing with Spring', 'testing'],
  ['boot-test', 'Testing with Spring Boot', 'testing'],
  ['security-architecture', 'Security architecture', 'security'],
  ['security-authorization', 'Authorization', 'security'],
  ['boot-intro', 'Spring Boot basics', 'boot'],
  ['auto-configuration', 'Auto-configuration', 'boot'],
  ['boot-properties', 'Boot properties', 'boot'],
  ['actuator', 'Actuator', 'boot'],
].map(([slug, name, category]) => ({ slug, name, category }) as CatalogEntry);

export interface CatalogItem {
  slug: string;
  name: string;
  /** Present once the lesson exists; absent means "coming soon". */
  lesson?: Lesson;
}

/** Course tree groups: every catalog lesson by exam section, plus lessons outside the catalog. */
export function catalogGroups(lessons: Lesson[]): { cat: Category; items: CatalogItem[] }[] {
  const bySlug = new Map(lessons.map((l) => [l.slug, l]));
  const known = new Set(CATALOG.map((p) => p.slug));
  return CATEGORIES.map((cat) => ({
    cat,
    items: [
      ...CATALOG.filter((p) => p.category === cat).map((p) => ({ slug: p.slug, name: p.name, lesson: bySlug.get(p.slug) })),
      ...lessons
        .filter((l) => l.category === cat && !known.has(l.slug))
        .map((l) => ({ slug: l.slug, name: l.slug, lesson: l })),
    ],
  })).filter((g) => g.items.length > 0);
}

/** Lessons in course order (catalog order), for previous/next navigation and the exam simulator. */
export function courseOrder(lessons: Lesson[]): Lesson[] {
  const index = new Map(CATALOG.map((c, i) => [c.slug, i]));
  return [...lessons].sort((a, b) => (index.get(a.slug) ?? 999) - (index.get(b.slug) ?? 999));
}
