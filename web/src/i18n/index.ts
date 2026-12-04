import { de } from './de';
import { en } from './en';
import { es } from './es';
import { fr } from './fr';

/** Every site locale, in display order. */
export const locales = ['es', 'en', 'fr', 'de'] as const;
export type Locale = (typeof locales)[number];
export type UiKey = keyof typeof en;

const dict: Record<Locale, Record<UiKey, string>> = { es, en, fr, de };

/** Open Graph locale tags (`og:locale`). */
export const ogLocales: Record<Locale, string> = { es: 'es_ES', en: 'en_US', fr: 'fr_FR', de: 'de_DE' };

/** Each locale's own name, for the root language picker. */
export const localeNames: Record<Locale, string> = { es: 'Español', en: 'English', fr: 'Français', de: 'Deutsch' };

export function t(lang: Locale, key: UiKey): string {
  return dict[lang][key];
}
