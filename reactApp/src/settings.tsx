import { createContext, useContext } from 'react';
import type { LanguageSetting, ThemePreference } from './types';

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
  defaultCurrency: string;
  updateDefaultCurrency: (code: string) => Promise<void>;
}

export const AppSettingsContext = createContext<AppSettingsContextValue | null>(null);

export function useAppSettings(): AppSettingsContextValue {
  const value = useContext(AppSettingsContext);
  if (!value) throw new Error('useAppSettings must be used inside AppSettingsContext');
  return value;
}
