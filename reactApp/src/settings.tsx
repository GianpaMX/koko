import { createContext, useCallback, useContext } from 'react';
import { decimalMark, formatMoney } from './currencies';
import type { DecimalMark, LanguageSetting, NumberLocale, ThemePreference } from './types';

const LANGUAGE_KEY = 'koko.language';
const THEME_KEY = 'koko.theme';

/**
 * The theme the bridge stored, read before it has loaded so the first paint has the right colors.
 * Only the bridge writes it (SettingsAppSettingsRepository).
 */
export function readStoredTheme(): ThemePreference {
  try {
    const stored = localStorage.getItem(THEME_KEY);
    if (stored === 'System' || stored === 'Light' || stored === 'Dark') return stored;
  } catch {
    // Storage unavailable.
  }
  return 'System';
}

export function readStoredLanguage(): LanguageSetting {
  try {
    const stored = localStorage.getItem(LANGUAGE_KEY);
    if (stored === 'en' || stored === 'es' || stored === 'system') return stored;
  } catch {
    // Storage unavailable.
  }
  return 'system';
}

export function writeStoredLanguage(language: LanguageSetting): void {
  try {
    localStorage.setItem(LANGUAGE_KEY, language);
  } catch {
    // Storage unavailable.
  }
}

export interface AppSettingsContextValue {
  language: LanguageSetting;
  updateLanguage: (language: LanguageSetting) => void;
  theme: ThemePreference;
  updateTheme: (theme: ThemePreference) => Promise<void>;
  numberLocale: NumberLocale;
  numberLocales: NumberLocale[];
  updateNumberLocale: (key: string) => Promise<void>;
  defaultCurrency: string;
  updateDefaultCurrency: (code: string) => Promise<void>;
}

export const AppSettingsContext = createContext<AppSettingsContextValue | null>(null);

export function useAppSettings(): AppSettingsContextValue {
  const value = useContext(AppSettingsContext);
  if (!value) throw new Error('useAppSettings must be used inside AppSettingsContext');
  return value;
}

/** The region whose number format amounts follow: the one chosen in Settings, or the browser's. */
function useNumberLocaleTag(): string {
  return useAppSettings().numberLocale.tag ?? navigator.language;
}

/** The decimal mark of the number format amounts follow. */
export function useDecimalMark(): DecimalMark {
  return decimalMark(useNumberLocaleTag());
}

/** Formats an amount for the number format chosen in Settings, or the browser's. */
export function useFormatMoney(): (minorUnits: number, currencyCode: string) => string {
  const locale = useNumberLocaleTag();
  return useCallback((minorUnits, currencyCode) => formatMoney(minorUnits, currencyCode, locale), [locale]);
}
