import type { Category, Lesson, Locale } from '../engine/types';
import { courseOrder } from './catalog';

/** One mock-exam question, taken from a lesson quiz (spec §2.2, D12). */
export type ExamQuestion = {
  id: string;
  lesson: string;
  lessonTitle: string;
  category: Category;
  q: string;
  options: string[];
  answer: number;
  explain: string;
};

export type SectionScore = { correct: number; total: number };
export type ExamResult = { correct: number; total: number; ratio: number; passed: boolean; bySection: Partial<Record<Category, SectionScore>> };

/** Indicative pass mark (DUDAS Q3): the real exam is scored 100–500 with 300 to pass. */
export const PASS_RATIO = 0.75;
export const EXAM_QUESTIONS = 50;
export const EXAM_MINUTES = 100;

/** Every quiz question of every lesson, in course order. */
export function buildPool(lessons: Lesson[], lang: Locale): ExamQuestion[] {
  return courseOrder(lessons).flatMap((lesson) =>
    lesson.texts[lang].quiz.map((q, i) => ({
      id: `${lesson.slug}#${i + 1}`,
      lesson: lesson.slug,
      lessonTitle: lesson.texts[lang].title,
      category: lesson.category,
      q: q.q,
      options: q.options,
      answer: q.answer,
      explain: q.explain,
    })),
  );
}

/** Fisher–Yates on a copy; `random` returns [0, 1) like Math.random. */
export function shuffle<T>(items: readonly T[], random: () => number = Math.random): T[] {
  const out = [...items];
  for (let i = out.length - 1; i > 0; i--) {
    const j = Math.floor(random() * (i + 1));
    [out[i], out[j]] = [out[j]!, out[i]!];
  }
  return out;
}

/** The same question with its options shuffled and `answer` pointing at the correct one. */
export function shuffleOptions(question: ExamQuestion, random: () => number = Math.random): ExamQuestion {
  const order = shuffle(question.options.map((_, i) => i), random);
  return { ...question, options: order.map((i) => question.options[i]!), answer: order.indexOf(question.answer) };
}

/** `n` random questions (all of them if the pool is smaller), options shuffled. */
export function drawExam(pool: readonly ExamQuestion[], n: number, random: () => number = Math.random): ExamQuestion[] {
  return shuffle(pool, random).slice(0, Math.min(n, pool.length)).map((q) => shuffleOptions(q, random));
}

/** `answers[i]` is the chosen option index for question i, or null when unanswered. */
export function grade(questions: readonly ExamQuestion[], answers: readonly (number | null)[]): ExamResult {
  const bySection: Partial<Record<Category, SectionScore>> = {};
  let correct = 0;
  questions.forEach((q, i) => {
    const ok = answers[i] === q.answer;
    if (ok) correct++;
    const s = (bySection[q.category] ??= { correct: 0, total: 0 });
    s.total++;
    if (ok) s.correct++;
  });
  const total = questions.length;
  const ratio = total === 0 ? 0 : correct / total;
  return { correct, total, ratio, passed: ratio >= PASS_RATIO, bySection };
}
