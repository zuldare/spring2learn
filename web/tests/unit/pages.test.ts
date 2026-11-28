import { execSync } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';
import { resolve } from 'node:path';

const webRoot = resolve(__dirname, '../..');

test('build emits both locales with hreflang, step sections and svg', async () => {
  execSync('pnpm astro build', { cwd: webRoot, env: { ...process.env, S2L_FIXTURES: '1' } });
  for (const lang of ['es', 'en']) {
    const html = readFileSync(`${webRoot}/dist/${lang}/lessons/demo/index.html`, 'utf8');
    expect(html).toContain(`<html lang="${lang}"`);
    expect(html).toContain('rel="alternate" hreflang="es"'); expect(html).toContain('rel="alternate" hreflang="en"');
    expect(html.match(/class="step-text"/g)?.length).toBe(6);
    expect(html).toContain('<svg'); expect(html).toContain('role="img"');
    expect(html).toContain('var(--shiki-');
  }
  expect(readFileSync(`${webRoot}/dist/index.html`, 'utf8')).toContain('<noscript>');
}, 120_000);

test('every page has a footer with the author LinkedIn and GitHub links', () => {
  for (const page of ['es/index.html', 'en/index.html', 'es/lessons/ioc-container/index.html', 'en/lessons/ioc-container/cheatsheet/index.html']) {
    const html = readFileSync(`${webRoot}/dist/${page}`, 'utf8');
    const footer = html.slice(html.indexOf('<footer class="site-footer"'), html.indexOf('</footer>'));
    expect(footer).toContain('href="https://www.linkedin.com/in/jaimehernandezortiz"');
    expect(footer).toContain('href="https://github.com/zuldare"');
    expect(footer).toContain('aria-label="LinkedIn"');
    expect(footer).toContain('aria-label="GitHub"');
  }
});

test('SEO and a11y basics on ioc-container pages', () => {
  const html = readFileSync(`${webRoot}/dist/es/lessons/ioc-container/index.html`, 'utf8');
  expect(html).toMatch(/<link rel="canonical" href="https:\/\/spring2learn\.vercel\.app\/es\/lessons\/ioc-container\/?"/);
  expect(html).toContain('hreflang="x-default" href="https://spring2learn.vercel.app/"');
  expect(html).toContain('property="og:image" content="https://spring2learn.vercel.app/og.png"');
  expect(html).toContain('name="twitter:card" content="summary_large_image"');
  expect(html).toContain('rel="icon"');
  expect(html).toMatch(/aria-describedby="describe-problem"/);
  expect(existsSync(`${webRoot}/dist/sitemap-index.xml`)).toBe(true);
  expect(existsSync(`${webRoot}/dist/og.png`)).toBe(true);
  expect(readFileSync(`${webRoot}/dist/robots.txt`, 'utf8')).toContain('Sitemap: https://spring2learn.vercel.app/sitemap-index.xml');
  const root = readFileSync(`${webRoot}/dist/index.html`, 'utf8');
  expect(root).not.toContain('rel="canonical"');
  expect(root).toContain('hreflang="x-default" href="https://spring2learn.vercel.app/"');
});

test('home lists the study plan: the six exam sections in order, plus the mock exam', () => {
  for (const lang of ['es', 'en'] as const) {
    const home = readFileSync(`${webRoot}/dist/${lang}/index.html`, 'utf8');
    expect(home).toContain(lang === 'es' ? 'Plan de estudio' : 'Study plan');
    const start = home.slice(home.indexOf('class="start-here"'), home.indexOf('id="course-tree"'));
    const names = lang === 'es'
      ? ['Spring Core', 'Gestión de datos', 'Spring MVC y REST', 'Testing', 'Seguridad', 'Spring Boot']
      : ['Spring Core', 'Data management', 'Spring MVC &amp; REST', 'Testing', 'Security', 'Spring Boot'];
    const idx = names.map((n) => start.indexOf(n));
    expect(idx.every((i) => i > 0), idx.join()).toBe(true);
    expect([...idx].sort((x, y) => x - y)).toEqual(idx);
    expect(start).toContain(`href="/${lang}/lessons/ioc-container/"`);
    expect(start).toContain(`href="/${lang}/exam/"`);
  }
});

test('course tree shows all 23 lessons, unfinished ones as coming soon', async () => {
  const { listLessons } = await import('../../src/lib/lessons');
  const { CATALOG } = await import('../../src/lib/catalog');
  process.env.S2L_FIXTURES = '1'; // dist was built with the fixtures (the demo lesson sits outside the catalog)
  const slugs = (await listLessons()).map((l) => l.slug);
  delete process.env.S2L_FIXTURES;
  const inCatalog = slugs.filter((s) => CATALOG.some((p) => p.slug === s)).length;
  const done = inCatalog;
  const extra = slugs.length - inCatalog;
  for (const lang of ['es', 'en']) {
    for (const page of [`${lang}/index.html`, `${lang}/lessons/ioc-container/index.html`]) {
      const html = readFileSync(`${webRoot}/dist/${page}`, 'utf8');
      const tree = html.slice(html.indexOf('tree-card--course'), html.indexOf('tree-card--sheets'));
      const sheets = html.slice(html.indexOf('tree-card--sheets'), html.indexOf('</aside>', html.indexOf('tree-card--sheets')));
      // The cheatsheets card mirrors the course: same order, every finished lesson linked to its cheatsheet.
      expect(sheets.match(/class="course-tree__item[ "]/g)?.length, page).toBe(23 + extra);
      for (const s of slugs) expect(sheets, s).toContain(`href="/${lang}/lessons/${s}/cheatsheet/"`);
      expect(tree.match(/class="course-tree__item[ "]/g)?.length, page).toBe(23 + extra);
      expect(tree.match(/course-tree__item--soon/g)?.length ?? 0, page).toBe(23 - done);
      expect(tree.match(lang === 'es' ? /Próximamente/g : /Coming soon/g)?.length ?? 0, page).toBe(23 - done);
      for (const p of CATALOG) {
        const linked = tree.includes(`href="/${lang}/lessons/${p.slug}/"`);
        expect(linked, p.slug).toBe(slugs.includes(p.slug));
      }
    }
  }
});

test('donate placeholder URL is never published', () => {
  for (const page of ['es/index.html', 'en/lessons/ioc-container/index.html', 'es/lessons/ioc-container/cheatsheet/index.html']) {
    const html = readFileSync(`${webRoot}/dist/${page}`, 'utf8');
    expect(html, page).not.toContain('REPLACE_ME');
  }
});

const { CATALOG: ALL } = await import('../../src/lib/catalog');
const READY = ALL.filter((c) => existsSync(resolve(webRoot, 'src/content/lessons', c.slug, 'scene.ts'))).map((c) => [c.slug, c.category]);

test.each(READY)('%s lesson and cheatsheet link to the runnable example', (slug, category) => {
  const href = `href="https://github.com/zuldare/spring2learn/tree/main/examples/${category}/${slug}"`;
  for (const lang of ['es', 'en']) {
    for (const page of [`${lang}/lessons/${slug}/index.html`, `${lang}/lessons/${slug}/cheatsheet/index.html`]) {
      const html = readFileSync(`${webRoot}/dist/${page}`, 'utf8');
      const link = html.match(new RegExp(`<a[^>]*${href}[^>]*>`))?.[0];
      expect(link, page).toBeDefined();
      expect(link).toContain('target="_blank"');
      expect(link).toContain('rel="noopener"');
      expect(html).toContain(lang === 'es' ? 'Ejecútalo' : 'Run it');
    }
  }
});
