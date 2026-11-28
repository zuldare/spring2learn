import { buildPool, drawExam, grade, PASS_RATIO, shuffle, shuffleOptions, type ExamQuestion } from '../../src/lib/exam';
import { listLessons } from '../../src/lib/lessons';

/** Deterministic pseudo-random sequence for repeatable shuffles. */
function seeded(seed = 42): () => number {
  let s = seed;
  return () => ((s = (s * 16807) % 2147483647) - 1) / 2147483646;
}

const q = (id: string, category: ExamQuestion['category'], answer = 1): ExamQuestion => ({
  id, lesson: id, lessonTitle: id, category, q: id, options: ['a', 'b', 'c', 'd'], answer, explain: '',
});

test('the pool holds every quiz question of every lesson, in course order', async () => {
  const lessons = await listLessons();
  const pool = buildPool(lessons, 'es');
  expect(pool).toHaveLength(lessons.reduce((n, l) => n + l.texts.es.quiz.length, 0));
  expect(pool[0]!.lesson).toBe('ioc-container');
  expect(new Set(pool.map((p) => p.id)).size).toBe(pool.length);
});

test('shuffle keeps every element', () => {
  expect(shuffle([1, 2, 3, 4, 5], seeded()).sort()).toEqual([1, 2, 3, 4, 5]);
});

test('shuffled options still point at the correct text', () => {
  const original = q('x', 'core', 2);
  for (let seed = 1; seed < 20; seed++) {
    const s = shuffleOptions(original, seeded(seed));
    expect(s.options[s.answer]).toBe('c');
    expect([...s.options].sort()).toEqual(['a', 'b', 'c', 'd']);
  }
});

test('drawExam takes n distinct questions, or the whole pool when smaller', () => {
  const pool = ['a', 'b', 'c', 'd', 'e'].map((id) => q(id, 'core'));
  expect(new Set(drawExam(pool, 3, seeded()).map((x) => x.id)).size).toBe(3);
  expect(drawExam(pool, 50, seeded())).toHaveLength(5);
});

test('grade counts by section and applies the pass mark', () => {
  const qs = [q('1', 'core'), q('2', 'core'), q('3', 'data'), q('4', 'web')];
  const r = grade(qs, [1, 0, 1, null]);
  expect(r).toMatchObject({ correct: 2, total: 4, ratio: 0.5, passed: false });
  expect(r.bySection).toEqual({ core: { correct: 1, total: 2 }, data: { correct: 1, total: 1 }, web: { correct: 0, total: 1 } });
  expect(grade(qs, [1, 1, 1, 0]).passed).toBe(0.75 >= PASS_RATIO);
});
