import { createTheme } from '@mui/material/styles';

export const C = {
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

export const theme = createTheme({
  palette: {
    mode: 'light',
    primary: { main: C.primary, contrastText: C.onPrimary },
    secondary: { main: C.secondary, contrastText: C.onSecondary },
    error: { main: C.error, contrastText: C.onError },
    background: { default: C.background, paper: C.surface },
    text: { primary: C.onSurface, secondary: C.onSurfaceVariant },
    divider: C.outlineVariant,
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
        root: { backgroundImage: 'none', backgroundColor: C.surface, color: C.onSurface },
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
