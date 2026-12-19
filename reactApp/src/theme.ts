import { useLayoutEffect, useEffect, useState } from 'react';
import { createTheme, type Theme } from '@mui/material/styles';
import type { ThemePreference } from './types';

const LIGHT = {
  primary: '#252B35',
  onPrimary: '#FFFFFF',
  primaryContainer: '#E5E2DD',
  onPrimaryContainer: '#252B35',
  secondary: '#A99BDB',
  onSecondary: '#252B35',
  secondaryContainer: '#E8E2F5',
  onSecondaryContainer: '#252B35',
  tertiary: '#DFA58E',
  onTertiary: '#252B35',
  tertiaryContainer: '#F4E3DA',
  onTertiaryContainer: '#252B35',
  background: '#F3F0EA',
  onBackground: '#252B35',
  surface: '#FFFFFF',
  onSurface: '#252B35',
  surfaceVariant: '#EAE6DF',
  onSurfaceVariant: '#686B70',
  surfaceContainerLowest: '#FFFFFF',
  surfaceContainerLow: '#F7F5F0',
  surfaceContainer: '#F3F0EA',
  surfaceContainerHigh: '#EDE9E2',
  surfaceContainerHighest: '#E7E3DB',
  outline: '#D8D4CC',
  outlineVariant: '#E6E1D9',
  error: '#B3261E',
  onError: '#FFFFFF',
  errorContainer: '#F9DEDC',
  onErrorContainer: '#410E0B',
  kokoCharcoal: '#252B35',
  kokoLavender: '#A99BDB',
  kokoWarmIvory: '#F3F0EA',
};

export type ThemeToken = keyof typeof LIGHT;

const DARK: Record<ThemeToken, string> = {
  primary: '#C1B5EB',
  onPrimary: '#282333',
  primaryContainer: '#49415F',
  onPrimaryContainer: '#EAE2FF',
  secondary: '#D0C6F2',
  onSecondary: '#302A40',
  secondaryContainer: '#48415A',
  onSecondaryContainer: '#E9E1FF',
  tertiary: '#E8B69F',
  onTertiary: '#3E2720',
  tertiaryContainer: '#5B3D32',
  onTertiaryContainer: '#FFDCCB',
  background: '#191D24',
  onBackground: '#F3F0EA',
  surface: '#252B35',
  onSurface: '#F3F0EA',
  surfaceVariant: '#343B47',
  onSurfaceVariant: '#C2BEC7',
  surfaceContainerLowest: '#1E232B',
  surfaceContainerLow: '#2A303B',
  surfaceContainer: '#2F3641',
  surfaceContainerHigh: '#39404C',
  surfaceContainerHighest: '#444B58',
  outline: '#8A909B',
  outlineVariant: '#515865',
  error: '#FFB4AB',
  onError: '#690005',
  errorContainer: '#93000A',
  onErrorContainer: '#FFDAD6',
  kokoCharcoal: '#252B35',
  kokoLavender: '#A99BDB',
  kokoWarmIvory: '#F3F0EA',
};

const TOKEN_KEYS = Object.keys(LIGHT) as ThemeToken[];

function cssVarName(key: ThemeToken): string {
  return `--koko-${key.replace(/[A-Z]/g, (character) => `-${character.toLowerCase()}`)}`;
}

/** CSS variable references so screen/component styles follow the active theme. */
export const C = Object.fromEntries(
  TOKEN_KEYS.map((key) => [key, `var(${cssVarName(key)})`]),
) as Record<ThemeToken, string>;

export type ColorMode = 'light' | 'dark';

/** CSS custom property values for [mode], for forcing a theme on a subtree or export. */
export function themeCssVariables(mode: ColorMode): Record<string, string> {
  const palette = mode === 'dark' ? DARK : LIGHT;
  const variables: Record<string, string> = {};
  for (const key of TOKEN_KEYS) variables[cssVarName(key)] = palette[key];
  return variables;
}

export function applyThemeColors(mode: ColorMode): void {
  if (typeof document === 'undefined') return;
  const root = document.documentElement;
  for (const [name, value] of Object.entries(themeCssVariables(mode))) {
    root.style.setProperty(name, value);
  }
  root.style.colorScheme = mode;
  root.dataset.theme = mode;
}

function buildTheme(mode: ColorMode): Theme {
  const palette = mode === 'dark' ? DARK : LIGHT;
  return createTheme({
    palette: {
      mode,
      primary: { main: palette.primary, contrastText: palette.onPrimary },
      secondary: { main: palette.secondary, contrastText: palette.onSecondary },
      error: { main: palette.error, contrastText: palette.onError },
      background: { default: palette.background, paper: palette.surface },
      text: { primary: palette.onSurface, secondary: palette.onSurfaceVariant },
      divider: palette.outlineVariant,
    },
    typography: {
      fontFamily: "'Roboto Flex', Roboto, system-ui, -apple-system, 'Segoe UI', sans-serif",
      h1: { fontSize: 32, lineHeight: '40px', fontWeight: 400 },
      h2: { fontSize: 24, lineHeight: '32px', fontWeight: 400 },
      h3: { fontSize: 20, lineHeight: '28px', fontWeight: 600 },
      h4: { fontSize: 28, lineHeight: '36px', fontWeight: 400 },
      h5: { fontSize: 24, lineHeight: '32px', fontWeight: 400 },
      h6: { fontSize: 20, lineHeight: '28px', fontWeight: 600 },
      subtitle1: { fontSize: 16, lineHeight: '24px', fontWeight: 500 },
      subtitle2: { fontSize: 14, lineHeight: '20px', fontWeight: 500 },
      body1: { fontSize: 16, lineHeight: '24px' },
      body2: { fontSize: 14, lineHeight: '20px' },
      caption: { fontSize: 12, lineHeight: '16px' },
      button: { fontSize: 14, lineHeight: '20px', fontWeight: 600, textTransform: 'none' },
      overline: { fontSize: 12, lineHeight: '16px', fontWeight: 500 },
    },
    shape: { borderRadius: 16 },
    components: {
      // ButtonBase removes the browser's focus outline; this shows keyboard focus instead.
      MuiButtonBase: { defaultProps: { focusRipple: true } },
      MuiButton: {
        styleOverrides: {
          root: { borderRadius: 20, textTransform: 'none', fontWeight: 600, boxShadow: 'none' },
          contained: { boxShadow: 'none' },
        },
      },
      MuiFab: {
        styleOverrides: {
          root: { borderRadius: 16, textTransform: 'none' },
        },
      },
      MuiAppBar: {
        defaultProps: { elevation: 0, color: 'transparent' },
        styleOverrides: {
          root: { backgroundImage: 'none', backgroundColor: palette.surface, color: palette.onSurface },
        },
      },
      MuiDialog: {
        styleOverrides: {
          paper: { borderRadius: 28 },
        },
      },
      MuiInputBase: {
        styleOverrides: {
          root: { fontFamily: 'inherit' },
        },
      },
    },
  });
}

export const lightTheme = buildTheme('light');
export const darkTheme = buildTheme('dark');

export function themeFor(mode: ColorMode): Theme {
  return mode === 'dark' ? darkTheme : lightTheme;
}

function systemPrefersDark(): boolean {
  return typeof window !== 'undefined' && typeof window.matchMedia === 'function'
    ? window.matchMedia('(prefers-color-scheme: dark)').matches
    : false;
}

export function useResolvedColorMode(preference: ThemePreference): ColorMode {
  const [systemDark, setSystemDark] = useState(systemPrefersDark);

  useEffect(() => {
    if (preference !== 'System' || typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return;
    }
    const query = window.matchMedia('(prefers-color-scheme: dark)');
    const update = () => setSystemDark(query.matches);
    update();
    query.addEventListener('change', update);
    return () => query.removeEventListener('change', update);
  }, [preference]);

  const mode: ColorMode = preference === 'Dark' ? 'dark' : preference === 'Light' ? 'light' : systemDark ? 'dark' : 'light';

  useLayoutEffect(() => {
    applyThemeColors(mode);
  }, [mode]);

  return mode;
}
