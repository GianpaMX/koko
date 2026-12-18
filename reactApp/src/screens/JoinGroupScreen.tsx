import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Box, Button, CircularProgress, IconButton, Typography } from '@mui/material';
import CloseIcon from '@mui/icons-material/Close';
import { errorMessage, joinGroup } from '../kmp/bridge';
import { C } from '../theme';
import { useI18n } from '../i18n';

export function JoinGroupScreen({ groupId, inviteToken }: { groupId: string; inviteToken: string }) {
  const { t } = useI18n();
  const navigate = useNavigate();
  const [joining, setJoining] = useState(true);
  const [error, setError] = useState<'expired' | 'offline' | null>(null);

  const join = useCallback(async () => {
    setJoining(true);
    setError(null);
    try {
      const result = await joinGroup(groupId, inviteToken);
      if (result === 'Joined') {
        navigate(`/groups/${groupId}`, { replace: true });
      } else {
        setJoining(false);
        setError(result === 'InvalidInvite' ? 'expired' : 'offline');
      }
    } catch (e) {
      console.error('Join failed', errorMessage(e));
      setJoining(false);
      setError('offline');
    }
  }, [groupId, inviteToken, navigate]);

  useEffect(() => {
    void join();
  }, [join]);

  return (
    <Box sx={{ height: '100%', backgroundColor: C.surface, display: 'flex', flexDirection: 'column' }}>
      <Box display="flex" alignItems="center" height={64} pl={0.5} pr={1} flexShrink={0}>
        <IconButton aria-label={t('join_close')} onClick={() => navigate('/')}>
          <CloseIcon />
        </IconButton>
        <Typography component="h1" sx={{ fontSize: 22, lineHeight: '28px', fontWeight: 500, ml: 0.5 }}>
          {t('join_title')}
        </Typography>
      </Box>
      <Box
        sx={{
          flex: 1,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'center',
          gap: 2,
          p: 4,
        }}
      >
        {error == null ? (
          <>
            <CircularProgress />
            <Typography sx={{ fontSize: 16, lineHeight: '24px' }}>{t('join_joining')}</Typography>
          </>
        ) : error === 'expired' ? (
          <Typography sx={{ fontSize: 16, lineHeight: '24px', textAlign: 'center' }}>
            {t('join_expired')}
          </Typography>
        ) : (
          <>
            <Typography sx={{ fontSize: 16, lineHeight: '24px', textAlign: 'center' }}>
              {t('join_offline')}
            </Typography>
            <Button variant="contained" onClick={() => void join()}>
              {t('join_retry')}
            </Button>
          </>
        )}
      </Box>
    </Box>
  );
}
