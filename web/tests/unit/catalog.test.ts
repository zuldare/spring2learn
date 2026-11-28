import { CATALOG, catalogGroups, courseOrder } from '../../src/lib/catalog';
import { CATEGORIES } from '../../src/engine/types';
import { listLessons } from '../../src/lib/lessons';

test('catalog holds the 23 lessons of the six exam sections', () => {
  expect(CATALOG).toHaveLength(23);
  const count = (c: string) => CATALOG.filter((p) => p.category === c).length;
  expect(CATEGORIES.map(count)).toEqual([8, 4, 3, 2, 2, 4]);
  expect(new Set(CATALOG.map((p) => p.slug)).size).toBe(23);
});

test('every real lesson is in the catalog under the same category', async () => {
  for (const lesson of await listLessons()) {
    const entry = CATALOG.find((p) => p.slug === lesson.slug);
    expect(entry, lesson.slug).toBeDefined();
    expect(entry?.category, lesson.slug).toBe(lesson.category);
  }
});

test('catalogGroups pairs entries with lessons, in exam order, and keeps unknown lessons', async () => {
  const lessons = await listLessons();
  const groups = catalogGroups(lessons);
  expect(groups.map((g) => g.cat)).toEqual([...CATEGORIES]);
  const items = groups.flatMap((g) => g.items);
  expect(items).toHaveLength(23);
  expect(items.filter((i) => i.lesson)).toHaveLength(lessons.length);
  const extra = { ...lessons[0], slug: 'extra', category: 'boot' as const };
  const withExtra = catalogGroups([...lessons, extra]);
  expect(withExtra.at(-1)!.items.at(-1)!.slug).toBe('extra');
});

test('courseOrder follows the catalog', async () => {
  const lessons = await listLessons();
  const order = courseOrder([...lessons].reverse()).map((l) => l.slug);
  expect(order).toEqual(CATALOG.map((c) => c.slug).filter((s) => order.includes(s)));
});
