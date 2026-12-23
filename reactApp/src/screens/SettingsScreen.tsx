import { useState } from 'react';
import { Box, Button, IconButton, MenuItem, TextField, Typography } from '@mui/material';
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import { C } from '../theme';
import { CURRENCIES, currencyNameKey, formatMoney } from '../currencies';
import { useI18n, type MessageKey } from '../i18n';
import { errorMessage } from '../kmp/bridge';
import { useAppSettings } from '../settings';
import { useWindowLayout } from '../hooks';
import type { LanguageSetting, ThemePreference } from '../types';

const THEME_OPTIONS: { value: ThemePreference; labelKey: MessageKey }[] = [
  { value: 'System', labelKey: 'settings_theme_system' },
  { value: 'Light', labelKey: 'settings_theme_light' },
  { value: 'Dark', labelKey: 'settings_theme_dark' },
];

const LANGUAGE_OPTIONS: { value: LanguageSetting; labelKey: MessageKey }[] = [
  { value: 'system', labelKey: 'settings_language_system' },
  { value: 'en', labelKey: 'settings_language_english' },
  { value: 'es', labelKey: 'settings_language_spanish' },
];

export function SettingsScreen({ onClose }: { onClose: () => void }) {
  const { t } = useI18n();
  const {
    language,
    updateLanguage,
    theme,
    updateTheme,
    numberLocale,
    numberLocales,
    updateNumberLocale,
    defaultCurrency,
    updateDefaultCurrency,
  } = useAppSettings();
  // Enough digits to show both separators.
  const sample = (tag: string | null) => formatMoney(123450, defaultCurrency, tag ?? navigator.language);
  const layout = useWindowLayout();
  const compact = layout === 'landscape';
  const [busy, setBusy] = useState(false);

  const selectCurrency = async (code: string) => {
    if (code === defaultCurrency || busy) return;
    setBusy(true);
    try {
      await updateDefaultCurrency(code);
    } catch (error) {
      console.error('Could not set default currency', errorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Box sx={{ height: '100%', backgroundColor: C.surface, display: 'flex', flexDirection: 'column' }}>
      <Box
        sx={{
          display: "flex",
          alignItems: "center",
          height: compact ? 56 : 64,
          px: 0.5,
          flexShrink: 0
        }}>
        <IconButton aria-label={t('settings_back')} onClick={onClose}>
          <ArrowBackIcon />
        </IconButton>
        <Typography
          component="h1"
          sx={{ fontSize: compact ? 20 : 22, lineHeight: compact ? '26px' : '28px', fontWeight: 500, ml: 0.5 }}
        >
          {t('settings_title')}
        </Typography>
      </Box>
      <Box className="scroll" sx={{ flex: 1, overflowY: 'auto', display: 'flex', justifyContent: 'center' }}>
        <Box
          sx={{
            width: '100%',
            maxWidth: 632,
            px: 2,
            pt: compact ? 0.5 : 1,
            pb: compact ? 2 : 4,
            display: 'flex',
            flexDirection: 'column',
            gap: compact ? 1.5 : 3,
          }}
        >
          <Box>
            <Typography sx={{ px: 0.5, pb: 1, fontSize: 14, lineHeight: '20px', fontWeight: 500, color: C.primary }}>
              {t('settings_theme')}
            </Typography>
            <TextField
              select
              fullWidth
              label={t('settings_theme')}
              value={theme}
              onChange={(event) => void updateTheme(event.target.value as ThemePreference)}
            >
              {THEME_OPTIONS.map((option) => (
                <MenuItem key={option.value} value={option.value}>
                  {t(option.labelKey)}
                </MenuItem>
              ))}
            </TextField>
          </Box>

          <Box>
            <Typography sx={{ px: 0.5, pb: 1, fontSize: 14, lineHeight: '20px', fontWeight: 500, color: C.primary }}>
              {t('settings_language')}
            </Typography>
            <TextField
              select
              fullWidth
              label={t('settings_language')}
              value={language}
              onChange={(event) => updateLanguage(event.target.value as LanguageSetting)}
            >
              {LANGUAGE_OPTIONS.map((option) => (
                <MenuItem key={option.value} value={option.value}>
                  {t(option.labelKey)}
                </MenuItem>
              ))}
            </TextField>
          </Box>

          <Box>
            <Typography sx={{ px: 0.5, pb: 1, fontSize: 14, lineHeight: '20px', fontWeight: 500, color: C.primary }}>
              {t('settings_number_format')}
            </Typography>
            <TextField
              select
              fullWidth
              label={t('settings_number_format')}
              value={numberLocale.key}
              helperText={sample(numberLocale.tag)}
              onChange={(event) => void updateNumberLocale(event.target.value)}
              slotProps={{
                select: {
                  renderValue: () => numberLocale.name ?? t('settings_number_format_system'),
                },
              }}
            >
              {numberLocales.map((option) => (
                <MenuItem key={option.key} value={option.key} sx={{ justifyContent: 'space-between', gap: 2 }}>
                  <span>{option.name ?? t('settings_number_format_system')}</span>
                  <Typography component="span" sx={{ fontSize: 14, color: C.onSurfaceVariant }}>
                    {sample(option.tag)}
                  </Typography>
                </MenuItem>
              ))}
            </TextField>
          </Box>

          <Box>
            <Typography sx={{ px: 0.5, fontSize: 14, lineHeight: '20px', fontWeight: 500, color: C.primary }}>
              {t('settings_default_currency')}
            </Typography>
            <Typography sx={{ px: 0.5, pb: 1, fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
              {t('settings_default_currency_body')}
            </Typography>
            <TextField
              select
              fullWidth
              disabled={busy}
              label={t('settings_default_currency')}
              value={defaultCurrency}
              onChange={(event) => void selectCurrency(event.target.value)}
            >
              {CURRENCIES.map((currency) => {
                const nameKey = currencyNameKey(currency.code);
                const name = nameKey ? t(nameKey) : currency.code;
                return (
                  <MenuItem key={currency.code} value={currency.code}>
                    {t('group_form_currency_option', currency.symbol, currency.code, name)}
                  </MenuItem>
                );
              })}
            </TextField>
          </Box>
          <Box>
            {/* A page of the website (website/privacy/), in the language shown. */}
            <Button
              component="a"
              href={t('privacy_policy_url')}
              target="_blank"
              rel="noopener"
              sx={{ textTransform: 'none', borderRadius: '20px', px: 1.5 }}
            >
              {t('settings_privacy_policy')}
            </Button>
          </Box>
        </Box>
      </Box>
    </Box>
  );
}
