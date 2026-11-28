import { marked } from 'marked';

/**
 * Inline Markdown for short first-party strings (recap items): `code`, **bold**, *em*.
 * Same trust model as lesson-text.ts: lesson files only, never user input.
 */
export function inline(text: string): string {
  return marked.parseInline(text, { async: false });
}
