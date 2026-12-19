import { createContext, useContext } from 'react';
import type { LanguageSetting, ThemePreference } from './types';

const LANGUAGE_KEY = 'koko.language';
const THEME_KEY = 'koko.theme';

export function readStoredTheme(): ThemePreference {
  try {
    const stored = localStorage.getItem(THEME_KEY);
    if (stored === 'System' || stored === 'Light' || stored === 'Dark') return stored;
    if (stored === 'system') return 'System';
    if (stored === 'light') return 'Light';
    if (stored === 'dark') return 'Dark';
  } catch {
    // Storage unavailable.
  }
  return 'System';
}

export function writeStoredTheme(theme: ThemePreference): void {
  try {
    localStorage.setItem(THEME_KEY, theme);
  } catch {
    // Storage unavailable.
  }
}

export function readStoredLanguage(): LanguageSetting {
  try {
    const stored = localStorage.getItem(LANGUAGE_KEY);
    if (stored === 'en' || stored === 'es' || stored === 'system') return stored;
    if (stored === 'English') return 'en';
    if (stored === 'Spanish') return 'es';
    if (stored === 'System') return 'system';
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
