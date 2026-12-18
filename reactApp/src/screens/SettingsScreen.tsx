import { useState } from 'react';
import { Box, IconButton, MenuItem, TextField, Typography } from '@mui/material';
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import { C } from '../theme';
import { CURRENCIES, currencyNameKey } from '../currencies';
import { useI18n } from '../i18n';
import { errorMessage } from '../kmp/bridge';
import { useAppSettings } from '../settings';
import { useWindowLayout } from '../hooks';

export function SettingsScreen({ onClose }: { onClose: () => void }) {
  const { t } = useI18n();
  const { defaultCurrency, updateDefaultCurrency } = useAppSettings();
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
      <Box display="flex" alignItems="center" height={compact ? 56 : 64} px={0.5} flexShrink={0}>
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
            gap: compact ? 0.5 : 1,
          }}
        >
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
      </Box>
    </Box>
  );
}
