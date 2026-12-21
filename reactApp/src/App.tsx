import { useCallback, useEffect, useState, type ReactNode } from 'react';
import {
  BrowserRouter,
  Navigate,
  Outlet,
  Route,
  Routes,
  useLocation,
  useMatch,
  useNavigate,
  useParams,
} from 'react-router-dom';
import { Box, Button, CircularProgress, CssBaseline, Dialog, Typography } from '@mui/material';
import { ThemeProvider } from '@mui/material/styles';
import { C, themeFor, useResolvedColorMode } from './theme';
import { useWindowLayout } from './hooks';
import {
  errorMessage,
  getDefaultCurrency,
  getNumberLocale,
  getNumberLocales,
  getThemePreference,
  initializeBridge,
  isSignedIn,
  setDefaultCurrency,
  setNumberLocale,
  setThemePreference,
  signIn,
} from './kmp/bridge';
import { GroupsScreen } from './screens/GroupsScreen';
import { GroupDetailScreen } from './screens/GroupDetailScreen';
import { NewGroupScreen, EditGroupScreen } from './screens/GroupForms';
import { NewExpenseScreen, EditExpenseScreen } from './screens/ExpenseForms';
import { BalanceDetailsScreen } from './screens/BalanceDetailsScreen';
import { ExpenseDetailsScreen } from './screens/ExpenseDetailsScreen';
import { BalancesReceiptScreen } from './screens/BalancesReceiptScreen';
import { GroupReceiptScreen } from './screens/GroupReceiptScreen';
import { HistoryScreen } from './screens/HistoryScreen';
import { JoinGroupScreen } from './screens/JoinGroupScreen';
import { SettingsScreen } from './screens/SettingsScreen';
import { I18nProvider, useI18n } from './i18n';
import type { LanguageSetting, NumberLocale, ThemePreference } from './types';
import { ReopenLastGroup, useCloseForm, useRememberOpenGroup, type RouteState } from './navigation';
import {
  AppSettingsContext,
  readStoredLanguage,
  readStoredTheme,
  writeStoredLanguage,
} from './settings';

const BROWSER_NUMBER_LOCALE: NumberLocale = { key: 'System', tag: null, name: null };

function SignInGate({
  children,
  onSettingsLoaded,
}: {
  children: ReactNode;
  onSettingsLoaded: () => void;
}) {
  const { t } = useI18n();
  const [status, setStatus] = useState<'connecting' | 'failed' | 'ready'>('connecting');

  const start = useCallback(async () => {
    setStatus('connecting');
    try {
      initializeBridge();
      onSettingsLoaded();
      if (!isSignedIn()) await signIn();
      setStatus('ready');
    } catch (error) {
      console.error('Sign-in failed:', errorMessage(error));
      setStatus('failed');
    }
  }, [onSettingsLoaded]);

  useEffect(() => {
    void start();
  }, [start]);

  if (status === 'ready') return <>{children}</>;

  return (
    <Box
      sx={{
        height: '100dvh',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        gap: 2,
        p: 4,
        backgroundColor: C.surface,
      }}
    >
      {status === 'failed' ? (
        <>
          <Typography sx={{ fontSize: 16, lineHeight: '24px', textAlign: 'center' }}>
            {t('sign_in_failed')}
          </Typography>
          <Button variant="contained" onClick={() => void start()}>
            {t('sign_in_retry')}
          </Button>
        </>
      ) : (
        <>
          <CircularProgress />
          <Typography sx={{ fontSize: 16, lineHeight: '24px' }}>{t('sign_in_connecting')}</Typography>
        </>
      )}
    </Box>
  );
}

/**
 * A screen over the groups: full screen, or a dialog on wide windows. Escape closes it; a click
 * outside only does with [closeOnClickOutside], since it would throw away a filled-in form.
 */
function Overlay({
  width,
  onClose,
  closeOnClickOutside = false,
  children,
}: {
  width: number;
  onClose: () => void;
  closeOnClickOutside?: boolean;
  children: ReactNode;
}) {
  const layout = useWindowLayout();
  const wide = layout === 'wide';
  return (
    <Dialog
      open
      fullScreen={!wide}
      maxWidth={false}
      onClose={(_, reason) => {
        if (reason !== 'backdropClick' || closeOnClickOutside) onClose();
      }}
      slotProps={{
        paper: {
          sx: wide
            ? {
                width,
                maxWidth: 'calc(100vw - 32px)',
                height: 'min(820px, calc(100vh - 80px))',
                maxHeight: 'none',
                m: 0,
                borderRadius: '28px',
                overflow: 'hidden',
                backgroundColor: C.surface,
              }
            : {
                width: '100vw',
                height: '100dvh',
                maxWidth: 'none',
                maxHeight: 'none',
                m: 0,
                borderRadius: 0,
                overflow: 'hidden',
                backgroundColor: C.surface,
              },
        },
      }}
    >
      <Box sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}>{children}</Box>
    </Dialog>
  );
}

/**
 * The group list, with the open group beside or over it, behind every other screen. It's one
 * layout route so that opening a form or Settings doesn't remount it, which would drop its
 * listeners, scroll position and selected tab.
 */
function GroupsLayout() {
  const layout = useWindowLayout();
  const location = useLocation();
  const match = useMatch('/groups/:groupId/*');
  // New group and Settings have their own path; they say which group was open behind them.
  const groupId = match?.params.groupId ?? (location.state as RouteState | null)?.groupId ?? null;
  useRememberOpenGroup(groupId);
  return (
    <>
      <GroupsScreen
        selectedGroupId={groupId}
        detail={groupId ? <GroupDetailScreen key={groupId} groupId={groupId} inPane={layout === 'wide'} /> : null}
        autoSelectFirst={location.pathname === '/'}
      />
      <Outlet />
    </>
  );
}

function NewGroupRoute() {
  const close = useCloseForm('/');
  return (
    <Overlay width={440} onClose={close}>
      <NewGroupScreen onClose={close} onCreated={close} />
    </Overlay>
  );
}

function EditGroupRoute() {
  const { groupId = '' } = useParams();
  const navigate = useNavigate();
  const close = useCloseForm(`/groups/${groupId}`);
  return (
    <Overlay width={440} onClose={close}>
      <EditGroupScreen
        groupId={groupId}
        onClose={close}
        onSaved={close}
        onDeleted={() => navigate('/', { replace: true })}
      />
    </Overlay>
  );
}

function NewExpenseRoute() {
  const { groupId = '' } = useParams();
  const close = useCloseForm(`/groups/${groupId}`);
  return (
    <Overlay width={480} onClose={close}>
      <NewExpenseScreen groupId={groupId} onClose={close} onSaved={close} />
    </Overlay>
  );
}

function BalanceDetailsRoute() {
  const { groupId = '', participantId = '' } = useParams();
  const navigate = useNavigate();
  const close = useCloseForm(`/groups/${groupId}`);
  const openExpense = useCallback(
    (expenseId: string) => {
      const here = `/groups/${groupId}/balances/${participantId}`;
      navigate(`${here}/expenses/${expenseId}`, { state: { from: here } });
    },
    [groupId, participantId, navigate],
  );
  return (
    <>
      <Overlay width={480} onClose={close} closeOnClickOutside>
        <BalanceDetailsScreen
          groupId={groupId}
          participantId={participantId}
          onBack={close}
          onExpenseClick={openExpense}
        />
      </Overlay>
      <Outlet />
    </>
  );
}

function GroupHistoryRoute() {
  const { groupId = '' } = useParams();
  const navigate = useNavigate();
  const close = useCloseForm(`/groups/${groupId}`);
  const openExpense = useCallback(
    (expenseId: string) => {
      const here = `/groups/${groupId}/history`;
      navigate(`${here}/expenses/${expenseId}`, { state: { from: here } });
    },
    [groupId, navigate],
  );
  return (
    <>
      <Overlay width={480} onClose={close} closeOnClickOutside>
        <HistoryScreen groupId={groupId} onBack={close} onExpenseClick={openExpense} />
      </Overlay>
      <Outlet />
    </>
  );
}

function GroupReceiptRoute() {
  const { groupId = '' } = useParams();
  const navigate = useNavigate();
  const close = useCloseForm(`/groups/${groupId}`);
  const openExpense = useCallback(
    (expenseId: string) => {
      const here = `/groups/${groupId}/receipt`;
      navigate(`${here}/expenses/${expenseId}`, { state: { from: here } });
    },
    [groupId, navigate],
  );
  return (
    <>
      <Overlay width={480} onClose={close} closeOnClickOutside>
        <GroupReceiptScreen groupId={groupId} onBack={close} onExpenseClick={openExpense} />
      </Overlay>
      <Outlet />
    </>
  );
}

function BalancesReceiptRoute() {
  const { groupId = '' } = useParams();
  const close = useCloseForm(`/groups/${groupId}`);
  return (
    <Overlay width={480} onClose={close} closeOnClickOutside>
      <BalancesReceiptScreen groupId={groupId} onBack={close} />
    </Overlay>
  );
}

/** What an expense was opened from: someone's balance details, the group's history or receipt, or the group itself. */
function useExpenseParent(): string {
  const { groupId = '', participantId } = useParams();
  const inHistory = useMatch('/groups/:groupId/history/*') !== null;
  const inReceipt = useMatch('/groups/:groupId/receipt/*') !== null;
  if (inHistory) return `/groups/${groupId}/history`;
  if (inReceipt) return `/groups/${groupId}/receipt`;
  return participantId ? `/groups/${groupId}/balances/${participantId}` : `/groups/${groupId}`;
}

function ExpenseDetailsRoute() {
  const { groupId = '', expenseId = '' } = useParams();
  const navigate = useNavigate();
  const parent = useExpenseParent();
  const close = useCloseForm(parent);
  const edit = useCallback(() => {
    const here = `${parent}/expenses/${expenseId}`;
    navigate(`${here}/edit`, { state: { from: here } });
  }, [expenseId, parent, navigate]);
  return (
    <>
      <Overlay width={480} onClose={close} closeOnClickOutside>
        <ExpenseDetailsScreen groupId={groupId} expenseId={expenseId} onBack={close} onEdit={edit} />
      </Overlay>
      <Outlet />
    </>
  );
}

function EditExpenseRoute() {
  const { groupId = '', expenseId = '' } = useParams();
  const navigate = useNavigate();
  const parent = useExpenseParent();
  const close = useCloseForm(`${parent}/expenses/${expenseId}`);
  return (
    <Overlay width={480} onClose={close}>
      <EditExpenseScreen
        groupId={groupId}
        expenseId={expenseId}
        onClose={close}
        onSaved={close}
        onDeleted={() => navigate(parent, { replace: true })}
      />
    </Overlay>
  );
}

function JoinGroupRoute() {
  const { groupId = '', inviteToken = '' } = useParams();
  return <JoinGroupScreen groupId={groupId} inviteToken={inviteToken} />;
}

function SettingsRoute() {
  const close = useCloseForm('/');
  return (
    <Overlay width={440} onClose={close} closeOnClickOutside>
      <SettingsScreen onClose={close} />
    </Overlay>
  );
}

export default function App() {
  const [defaultCurrency, setDefaultCurrencyState] = useState('MXN');
  const [language, setLanguage] = useState<LanguageSetting>(() => readStoredLanguage());
  const [themePreference, setThemePreferenceState] = useState<ThemePreference>(() => readStoredTheme());
  const [numberLocales, setNumberLocales] = useState<NumberLocale[]>([BROWSER_NUMBER_LOCALE]);
  const [numberLocaleKey, setNumberLocaleKey] = useState(BROWSER_NUMBER_LOCALE.key);
  const numberLocale = numberLocales.find((option) => option.key === numberLocaleKey) ?? BROWSER_NUMBER_LOCALE;
  const mode = useResolvedColorMode(themePreference);
  const activeTheme = themeFor(mode);
  const updateDefaultCurrency = useCallback(async (code: string) => {
    await setDefaultCurrency(code);
    setDefaultCurrencyState(code);
  }, []);
  const updateNumberLocale = useCallback(async (key: string) => {
    await setNumberLocale(key);
    setNumberLocaleKey(key);
  }, []);
  const updateLanguage = useCallback((next: LanguageSetting) => {
    writeStoredLanguage(next);
    setLanguage(next);
  }, []);
  const updateTheme = useCallback(async (next: ThemePreference) => {
    await setThemePreference(next);
    setThemePreferenceState(next);
  }, []);
  const onSettingsLoaded = useCallback(() => {
    setDefaultCurrencyState(getDefaultCurrency());
    setThemePreferenceState(getThemePreference());
    setNumberLocales(getNumberLocales());
    setNumberLocaleKey(getNumberLocale());
  }, []);
  return (
    <I18nProvider languageSetting={language}>
      <ThemeProvider theme={activeTheme}>
        <CssBaseline />
        <SignInGate onSettingsLoaded={onSettingsLoaded}>
          <AppSettingsContext.Provider
            value={{
              language,
              updateLanguage,
              theme: themePreference,
              updateTheme,
              numberLocale,
              numberLocales,
              updateNumberLocale,
              defaultCurrency,
              updateDefaultCurrency,
            }}
          >
            <BrowserRouter>
              <ReopenLastGroup />
              <Box sx={{ height: '100dvh', width: '100vw', overflow: 'hidden', backgroundColor: C.background }}>
                <Routes>
                  <Route element={<GroupsLayout />}>
                    <Route path="/" element={null} />
                    <Route path="/new-group" element={<NewGroupRoute />} />
                    <Route path="/settings" element={<SettingsRoute />} />
                    <Route path="/groups/:groupId">
                      <Route index element={null} />
                      <Route path="edit" element={<EditGroupRoute />} />
                      <Route path="expenses/new" element={<NewExpenseRoute />} />
                      <Route path="history" element={<GroupHistoryRoute />}>
                        <Route path="expenses/:expenseId" element={<ExpenseDetailsRoute />}>
                          <Route path="edit" element={<EditExpenseRoute />} />
                        </Route>
                      </Route>
                      <Route path="receipt" element={<GroupReceiptRoute />}>
                        <Route path="expenses/:expenseId" element={<ExpenseDetailsRoute />}>
                          <Route path="edit" element={<EditExpenseRoute />} />
                        </Route>
                      </Route>
                      <Route path="balances/receipt" element={<BalancesReceiptRoute />} />
                      <Route path="balances/:participantId" element={<BalanceDetailsRoute />}>
                        <Route path="expenses/:expenseId" element={<ExpenseDetailsRoute />}>
                          <Route path="edit" element={<EditExpenseRoute />} />
                        </Route>
                      </Route>
                      <Route path="expenses/:expenseId" element={<ExpenseDetailsRoute />}>
                        <Route path="edit" element={<EditExpenseRoute />} />
                      </Route>
                    </Route>
                  </Route>
                  <Route path="/join/:groupId/:inviteToken" element={<JoinGroupRoute />} />
                  <Route path="*" element={<Navigate to="/" replace />} />
                </Routes>
              </Box>
            </BrowserRouter>
          </AppSettingsContext.Provider>
        </SignInGate>
      </ThemeProvider>
    </I18nProvider>
  );
}
