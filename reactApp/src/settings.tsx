import { createContext, useContext } from 'react';
import type { LanguageSetting } from './types';

const LANGUAGE_KEY = 'koko.language';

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
  defaultCurrency: string;
  updateDefaultCurrency: (code: string) => Promise<void>;
}

export const AppSettingsContext = createContext<AppSettingsContextValue | null>(null);

export function useAppSettings(): AppSettingsContextValue {
  const value = useContext(AppSettingsContext);
  if (!value) throw new Error('useAppSettings must be used inside AppSettingsContext');
  return value;
}
