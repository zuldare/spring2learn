import { drawExam, grade, type ExamQuestion } from '../lib/exam';

type ExamData = { pool: ExamQuestion[]; sections: Record<string, string>; total: number; minutes: number; pass: number };

/** The timed mock exam: draw questions, count down, grade by section and list the misses. */
function mountExam(root: HTMLElement): void {
  const data = JSON.parse(root.querySelector('[data-exam-data]')!.textContent!) as ExamData;
  const $ = <T extends HTMLElement>(sel: string) => root.querySelector<T>(sel)!;
  const form = $<HTMLFormElement>('[data-form]');
  const bar = $('[data-bar]');
  const result = $('[data-result]');
  const msg = root.dataset;
  let questions: ExamQuestion[] = [];
  let deadline = 0;
  let ticker: number | undefined;

  const el = <K extends keyof HTMLElementTagNameMap>(tag: K, cls?: string, text?: string) => {
    const node = document.createElement(tag);
    if (cls) node.className = cls;
    if (text !== undefined) node.textContent = text;
    return node;
  };

  const answers = (): (number | null)[] =>
    questions.map((_, i) => {
      const checked = form.querySelector<HTMLInputElement>(`input[name="q${i}"]:checked`);
      return checked ? Number(checked.value) : null;
    });

  const updateProgress = () => {
    const done = answers().filter((a) => a !== null).length;
    $('[data-progress]').textContent = `${done} / ${questions.length}`;
  };

  const tick = () => {
    const left = Math.max(0, deadline - Date.now());
    const m = Math.floor(left / 60000);
    const s = Math.floor((left % 60000) / 1000);
    $('[data-timer]').textContent = `${m}:${String(s).padStart(2, '0')}`;
    if (left === 0) finish();
  };

  const start = () => {
    questions = drawExam(data.pool, data.total);
    form.replaceChildren(
      ...questions.map((q, i) => {
        const fs = el('fieldset', 'quiz-q');
        const legend = el('legend', 'quiz-q__legend', `${i + 1}. ${q.q}`);
        legend.append(el('span', 'exam__meta', `${data.sections[q.category]} · ${q.lessonTitle}`));
        fs.append(legend);
        q.options.forEach((opt, j) => {
          const label = el('label', 'quiz-option');
          const input = el('input');
          input.type = 'radio';
          input.name = `q${i}`;
          input.value = String(j);
          label.append(input, el('span', undefined, opt));
          fs.append(label);
        });
        return fs;
      }),
    );
    form.hidden = false;
    bar.hidden = false;
    result.hidden = true;
    deadline = Date.now() + data.minutes * 60000;
    window.clearInterval(ticker);
    ticker = window.setInterval(tick, 1000);
    tick();
    updateProgress();
    form.scrollIntoView({ block: 'start' });
  };

  function finish(): void {
    window.clearInterval(ticker);
    const given = answers();
    const r = grade(questions, given);
    form.hidden = true;
    bar.hidden = true;
    result.hidden = false;
    result.classList.toggle('is-pass', r.passed);
    result.classList.toggle('is-fail', !r.passed);
    $('[data-verdict]').textContent = r.passed ? msg.msgPass! : msg.msgFail!;
    $('[data-score]').textContent = `${msg.msgScore}: ${r.correct} / ${r.total} (${Math.round(r.ratio * 100)} %)`;
    $('[data-sections]').replaceChildren(
      ...Object.keys(data.sections).filter((cat) => cat in r.bySection).map((cat) => {
        const s = r.bySection[cat as keyof typeof r.bySection]!;
        const row = el('tr');
        row.append(el('td', undefined, data.sections[cat]), el('td', undefined, `${s.correct} / ${s.total}`));
        return row;
      }),
    );
    $('[data-review]').replaceChildren(
      ...questions.flatMap((q, i) => {
        if (given[i] === q.answer) return [];
        const li = el('li');
        li.append(el('strong', undefined, q.q), el('span', 'exam__meta', `${data.sections[q.category]} · ${q.lessonTitle}`));
        const yours = given[i] === null ? msg.msgUnanswered! : q.options[given[i]!]!;
        li.append(el('p', 'exam__wrong', `✗ ${msg.msgYour}: ${yours}`));
        li.append(el('p', 'exam__right', `✓ ${msg.msgRight}: ${q.options[q.answer]}`));
        li.append(el('p', 'quiz-explain', q.explain));
        return [li];
      }),
    );
    try {
      window.localStorage.setItem('s2l:exam', JSON.stringify({ ratio: r.ratio, at: new Date().toISOString() }));
    } catch {
      // storage unavailable: nothing to keep
    }
    result.scrollIntoView({ block: 'start' });
  }

  form.addEventListener('change', updateProgress);
  root.querySelector('[data-action="start"]')!.addEventListener('click', start);
  root.querySelector('[data-action="finish"]')!.addEventListener('click', finish);
  root.querySelector('[data-action="restart"]')!.addEventListener('click', start);
}

for (const root of document.querySelectorAll<HTMLElement>('[data-exam]')) mountExam(root);
