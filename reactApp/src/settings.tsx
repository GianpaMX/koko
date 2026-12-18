import { createContext, useContext } from 'react';

export interface AppSettingsContextValue {
  defaultCurrency: string;
  updateDefaultCurrency: (code: string) => Promise<void>;
}

export const AppSettingsContext = createContext<AppSettingsContextValue | null>(null);

export function useAppSettings(): AppSettingsContextValue {
  const value = useContext(AppSettingsContext);
  if (!value) throw new Error('useAppSettings must be used inside AppSettingsContext');
  return value;
}
