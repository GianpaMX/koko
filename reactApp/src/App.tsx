import { useCallback, useEffect, useState, type ReactNode } from 'react';
import { BrowserRouter, Navigate, Route, Routes, useNavigate, useParams } from 'react-router-dom';
import { Box, Button, CircularProgress, CssBaseline, Dialog, Paper, Typography } from '@mui/material';
import { ThemeProvider } from '@mui/material/styles';
import { C, theme } from './theme';
import { useWindowLayout } from './hooks';
import { errorMessage, initializeBridge, isSignedIn, signIn } from './kmp/bridge';
import { GroupsScreen } from './screens/GroupsScreen';
import { GroupDetailScreen } from './screens/GroupDetailScreen';
import { NewGroupScreen, EditGroupScreen } from './screens/GroupForms';
import { NewExpenseScreen, EditExpenseScreen } from './screens/ExpenseForms';
import { JoinGroupScreen } from './screens/JoinGroupScreen';
import { I18nProvider, useI18n } from './i18n';

function SignInGate({ children }: { children: ReactNode }) {
  const { t } = useI18n();
  const [status, setStatus] = useState<'connecting' | 'failed' | 'ready'>('connecting');

  const start = useCallback(async () => {
    setStatus('connecting');
    try {
      initializeBridge();
      if (!isSignedIn()) await signIn();
      setStatus('ready');
    } catch (error) {
      console.error('Sign-in failed:', errorMessage(error));
      setStatus('failed');
    }
  }, []);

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

function FormDialog({ width, children }: { width: number; children: ReactNode }) {
  const navigate = useNavigate();
  return (
    <Dialog
      open
      maxWidth={false}
      onClose={() => navigate(-1)}
      PaperComponent={(props) => (
        <Paper
          {...props}
          sx={{
            width,
            maxWidth: 'calc(100vw - 32px)',
            height: 'min(820px, calc(100vh - 80px))',
            maxHeight: 'none',
            m: 0,
            borderRadius: '28px',
            overflow: 'hidden',
            backgroundColor: C.surface,
          }}
        />
      )}
    >
      <Box sx={{ height: '100%' }}>{children}</Box>
    </Dialog>
  );
}

function GroupsPage() {
  return <GroupsScreen />;
}

function GroupRoute() {
  const { groupId = '' } = useParams();
  const layout = useWindowLayout();
  if (layout === 'wide') {
    return (
      <GroupsScreen
        selectedGroupId={groupId}
        detail={<GroupDetailScreen groupId={groupId} inPane />}
      />
    );
  }
  return <GroupDetailScreen groupId={groupId} />;
}

function NewGroupRoute() {
  const layout = useWindowLayout();
  if (layout === 'wide') {
    return (
      <>
        <GroupsScreen autoSelectFirst={false} />
        <FormDialog width={440}>
          <NewGroupScreen />
        </FormDialog>
      </>
    );
  }
  return <NewGroupScreen />;
}

function EditGroupRoute() {
  const { groupId = '' } = useParams();
  const layout = useWindowLayout();
  if (layout === 'wide') {
    return (
      <>
        <GroupsScreen
          selectedGroupId={groupId}
          detail={<GroupDetailScreen groupId={groupId} inPane />}
        />
        <FormDialog width={440}>
          <EditGroupScreen groupId={groupId} />
        </FormDialog>
      </>
    );
  }
  return <EditGroupScreen groupId={groupId} />;
}

function NewExpenseRoute() {
  const { groupId = '' } = useParams();
  const layout = useWindowLayout();
  if (layout === 'wide') {
    return (
      <>
        <GroupsScreen
          selectedGroupId={groupId}
          detail={<GroupDetailScreen groupId={groupId} inPane />}
        />
        <FormDialog width={480}>
          <NewExpenseScreen groupId={groupId} />
        </FormDialog>
      </>
    );
  }
  return <NewExpenseScreen groupId={groupId} />;
}

function EditExpenseRoute() {
  const { groupId = '', expenseId = '' } = useParams();
  const layout = useWindowLayout();
  if (layout === 'wide') {
    return (
      <>
        <GroupsScreen
          selectedGroupId={groupId}
          detail={<GroupDetailScreen groupId={groupId} inPane />}
        />
        <FormDialog width={480}>
          <EditExpenseScreen groupId={groupId} expenseId={expenseId} />
        </FormDialog>
      </>
    );
  }
  return <EditExpenseScreen groupId={groupId} expenseId={expenseId} />;
}

function JoinGroupRoute() {
  const { groupId = '', inviteToken = '' } = useParams();
  return <JoinGroupScreen groupId={groupId} inviteToken={inviteToken} />;
}

export default function App() {
  return (
    <I18nProvider>
      <ThemeProvider theme={theme}>
        <CssBaseline />
        <BrowserRouter>
        <Box sx={{ height: '100dvh', width: '100vw', overflow: 'hidden', backgroundColor: C.surface }}>
          <SignInGate>
            <Routes>
              <Route path="/" element={<GroupsPage />} />
              <Route path="/new-group" element={<NewGroupRoute />} />
              <Route path="/groups/:groupId" element={<GroupRoute />} />
              <Route path="/groups/:groupId/edit" element={<EditGroupRoute />} />
              <Route path="/groups/:groupId/expenses/new" element={<NewExpenseRoute />} />
              <Route path="/groups/:groupId/expenses/:expenseId" element={<EditExpenseRoute />} />
              <Route path="/join/:groupId/:inviteToken" element={<JoinGroupRoute />} />
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </SignInGate>
        </Box>
        </BrowserRouter>
      </ThemeProvider>
    </I18nProvider>
  );
}
