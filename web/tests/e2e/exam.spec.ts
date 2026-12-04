import { expect, test } from '@playwright/test';
import { locales } from '../../src/i18n';

for (const lang of locales) {
  test(`${lang}: the mock exam draws, times and grades by section`, async ({ page }) => {
    await page.goto(`/${lang}/exam/`);
    await page.click('[data-action="start"]');
    const questions = page.locator('[data-form] fieldset');
    await expect(questions).toHaveCount(50);
    await expect(page.locator('[data-timer]')).toHaveText(/^\d+:\d\d$/);
    // Answer the first five with their first option, leave the rest blank.
    for (let i = 0; i < 5; i++) await questions.nth(i).locator('input').first().check();
    await expect(page.locator('[data-progress]')).toHaveText('5 / 50');
    await page.click('[data-action="finish"]');
    await expect(page.locator('[data-result]')).toBeVisible();
    await expect(page.locator('[data-score]')).toContainText('/ 50');
    await expect(page.locator('[data-sections] tr').first()).toBeVisible();
    expect(await page.locator('[data-review] li').count()).toBeGreaterThanOrEqual(45); // 45 unanswered at least
    await page.click('[data-action="restart"]');
    await expect(questions).toHaveCount(50);
    await expect(page.locator('[data-progress]')).toHaveText('0 / 50');
  });
}
