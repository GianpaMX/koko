import { createContext, useContext, useEffect, useMemo, type ReactNode } from 'react';
import type { LanguageSetting } from '../types';
import {
  catalogs,
  defaultLocale,
  en,
  type ArrayKey,
  type Locale,
  type MessageKey,
  type PluralKey,
} from './generated/catalog';

export type { ArrayKey, Locale, MessageKey, PluralKey };

export type Translate = (key: MessageKey, ...args: Array<string | number>) => string;
export type TranslatePlural = (key: PluralKey, count: number, ...args: Array<string | number>) => string;
export type TranslateArray = (key: ArrayKey) => readonly string[];

interface I18nValue {
  locale: Locale;
  t: Translate;
  tn: TranslatePlural;
  ta: TranslateArray;
}

const I18nContext = createContext<I18nValue | null>(null);

function detectLocale(setting: LanguageSetting): Locale {
  if (setting === 'en') return 'en';
  if (setting === 'es') return 'es';
  if (typeof navigator === 'undefined') return defaultLocale;
  const languages = navigator.languages?.length ? navigator.languages : [navigator.language];
  for (const raw of languages) {
    const language = (raw ?? '').toLowerCase().split('-')[0];
    if (language in catalogs) return language as Locale;
  }
  return defaultLocale;
}

function format(template: string, args: Array<string | number>): string {
  let next = 0;
  return template.replace(/%(\d+)\$([sd])|%([sd])/g, (_match, position: string | undefined, _kind: string, bare: string | undefined) => {
    const arg = position != null ? args[Number(position) - 1] : args[next++];
    return arg == null ? '' : String(arg);
  });
}

export function I18nProvider({ languageSetting = 'system', children }: { languageSetting?: LanguageSetting; children: ReactNode }) {
  const locale = useMemo(() => detectLocale(languageSetting), [languageSetting]);
  const enCatalog = en;

  const value = useMemo<I18nValue>(() => {
    const catalog = catalogs[locale] ?? enCatalog;
    const t: Translate = (key, ...args) => {
      const template = catalog.strings[key] ?? enCatalog.strings[key] ?? key;
      return format(template, args);
    };
    const tn: TranslatePlural = (key, count, ...args) => {
      const items = catalog.plurals[key] ?? enCatalog.plurals[key];
      if (!items) return key;
      const category = new Intl.PluralRules(locale).select(count);
      const template = items[category] ?? items.other ?? enCatalog.plurals[key]?.other ?? key;
      return format(template, args);
    };
    const ta: TranslateArray = (key) => catalog.arrays[key] ?? enCatalog.arrays[key] ?? [];
    return { locale, t, tn, ta };
  }, [locale, enCatalog]);

  useEffect(() => {
    document.documentElement.lang = locale;
  }, [locale]);

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}

export function useI18n(): I18nValue {
  const value = useContext(I18nContext);
  if (!value) throw new Error('useI18n must be used inside I18nProvider');
  return value;
}
