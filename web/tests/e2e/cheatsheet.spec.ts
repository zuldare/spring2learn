import { readdirSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { test, expect } from '@playwright/test';
import { locales } from '../../src/i18n';

const titles = Object.fromEntries(locales.map((l) => [l, readFileSync(fileURLToPath(new URL(`../../src/content/lessons/ioc-container/${l}.md`, import.meta.url)), 'utf8').match(/^title: (.+)$/m)![1].replace(/^"|"$/g, '')]));

for (const lang of locales) {
  const url = `/${lang}/lessons/ioc-container/cheatsheet/`;

  test(`${lang}: cheatsheet renders and has no horizontal overflow`, async ({ page }) => {
    await page.goto(url);
    await expect(page.locator('h1.sheet__title')).toContainText(titles[lang]);
    await expect(page.locator('.sheet__intent')).toBeVisible();
    await expect(page.locator('.sheet__intent p')).not.toBeEmpty();
    await expect(page.locator('.code-snippet')).toBeVisible();
    await expect(page.locator('[data-action="print"]')).toBeVisible();
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth - innerWidth);
    expect(overflow).toBeLessThanOrEqual(0);
  });

  test(`${lang}: lesson links to the cheatsheet`, async ({ page }) => {
    await page.goto(`/${lang}/lessons/ioc-container/`);
    const link = page.locator('.step-text__sheet a');
    await expect(link).toHaveCount(1);
    await expect(link).toHaveAttribute('href', url);
  });
}

const lessonSlugs = readdirSync(fileURLToPath(new URL('../../src/content/lessons', import.meta.url))).filter(s => !s.startsWith('_'));

for (const slug of lessonSlugs) {
  test(`${slug}: cheatsheet draws its UML structure`, async ({ page }) => {
    const errors: string[] = [];
    page.on('console', m => m.type() === 'error' && !m.text().includes('404') && errors.push(m.text()));
    await page.goto(`/es/lessons/${slug}/cheatsheet/`);
    const uml = page.locator('.sheet__uml [data-uml]');
    await expect(uml).toHaveAttribute('data-rendered', 'true', { timeout: 15_000 });
    await expect(uml.locator('svg')).toHaveCount(1);
    expect(errors).toEqual([]);
  });
}

test('the lesson header shows the key idea, then the story in the box', async ({ page }) => {
  await page.goto('/es/lessons/java-config/');
  const terms = page.locator('.lesson__lede dt');
  await expect(terms).toHaveText(['Idea clave', 'En el box']);
  await expect(page.locator('.lesson__application dd')).toContainText('lista de precios');
});

test('a cheatsheet keeps the course and cheatsheet cards, with itself marked', async ({ page }) => {
  await page.setViewportSize({ width: 1440, height: 900 });
  await page.goto('/es/lessons/bean-scopes/cheatsheet/');
  await expect(page.locator('#course-tree .tree-card--course')).toBeVisible();
  const current = page.locator('#course-tree .tree-card--sheets [aria-current="page"]');
  await expect(current).toHaveAttribute('href', '/es/lessons/bean-scopes/cheatsheet/');
  await expect(page.locator('#course-tree .tree-card--course [aria-current]')).toHaveCount(0);
});

for (const lang of locales) {
  test(`${lang}: every cheatsheet prints on at most two A4 pages`, async ({ page }) => {
    test.setTimeout(120_000);
    const over: string[] = [];
    for (const slug of lessonSlugs) {
      await page.goto(`/${lang}/lessons/${slug}/cheatsheet/`);
      await expect(page.locator('.sheet__uml [data-uml]')).toHaveAttribute('data-rendered', 'true', { timeout: 15_000 });
      await page.emulateMedia({ media: 'print' });
      const pdf = (await page.pdf({ format: 'A4' })).toString('latin1');
      const pages = pdf.match(/\/Type\s*\/Page[^s]/g)?.length ?? 0;
      if (pages < 1 || pages > 2) over.push(`${slug}: ${pages} pages`);
      await page.emulateMedia({ media: 'screen' });
    }
    expect(over).toEqual([]);
  });
}
