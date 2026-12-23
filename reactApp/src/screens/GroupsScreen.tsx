import { useEffect, useState, type ReactNode } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import {
  Box,
  Button,
  ButtonBase,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Fab,
  IconButton,
  TextField,
  Typography,
} from '@mui/material';
import GroupAddOutlinedIcon from '@mui/icons-material/GroupAddOutlined';
import LinkOutlinedIcon from '@mui/icons-material/LinkOutlined';
import SettingsOutlinedIcon from '@mui/icons-material/SettingsOutlined';
import { AvatarStack, CurrencyBadge, GroupIconGlyph, IconTile, KokoLogo, LoadingState, SyncPendingIcon } from '../components';
import { useLive, useWindowLayout, type WindowLayout } from '../hooks';
import { inviteIn, joinGroup, observeGroupSummaries } from '../kmp/bridge';
import { useFormatMoney } from '../settings';
import { C } from '../theme';
import type { GroupSummary } from '../types';
import { useI18n } from '../i18n';
import type { RouteState } from '../navigation';
import { WelcomeContent, type GroupTemplate } from './WelcomeContent';

function tileColors(index: number): [string, string] {
  switch (index % 3) {
    case 0:
      return [C.primaryContainer, C.onPrimaryContainer];
    case 1:
      return [C.tertiaryContainer, C.onTertiaryContainer];
    default:
      return [C.secondaryContainer, C.onSecondaryContainer];
  }
}



function JoinIconButton({ onClick }: { onClick: () => void }) {
  const { t } = useI18n();
  return (
    <IconButton aria-label={t('groups_join')} onClick={onClick}>
      <LinkOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
    </IconButton>
  );
}

function SettingsIconButton({ onClick }: { onClick: () => void }) {
  const { t } = useI18n();
  return (
    <IconButton aria-label={t('settings_title')} onClick={onClick}>
      <SettingsOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
    </IconButton>
  );
}

function JoinDialog({
  open,
  onClose,
  onJoined,
}: {
  open: boolean;
  onClose: () => void;
  onJoined: (groupId: string) => void;
}) {
  const { t } = useI18n();
  const [link, setLink] = useState('');
  const [error, setError] = useState<'invalid' | 'expired' | 'offline' | null>(null);
  const [checking, setChecking] = useState(false);

  useEffect(() => {
    if (open) {
      setLink('');
      setError(null);
      setChecking(false);
    }
  }, [open]);

  const canJoin = link.trim().length > 0 && !checking;

  const confirm = async () => {
    if (!canJoin) return;
    const invite = inviteIn(link);
    if (!invite) {
      setError('invalid');
      return;
    }
    setChecking(true);
    setError(null);
    try {
      const result = await joinGroup(invite.groupId, invite.token);
      if (result === 'Joined') {
        onJoined(invite.groupId);
      } else {
        setChecking(false);
        setError(result === 'InvalidInvite' ? 'expired' : 'offline');
      }
    } catch {
      setChecking(false);
      setError('offline');
    }
  };

  const errorText =
    error === 'invalid'
      ? t('groups_join_invalid')
      : error === 'expired'
        ? t('join_expired')
        : error === 'offline'
          ? t('join_offline')
          : undefined;

  return (
    <Dialog open={open} onClose={onClose} maxWidth="xs" fullWidth>
      <DialogTitle sx={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 1.5, pt: 3 }}>
        <LinkOutlinedIcon sx={{ fontSize: 24, color: C.secondary }} />
        <Typography component="span" sx={{ fontSize: 24, lineHeight: '32px', fontWeight: 400 }}>
          {t('groups_join')}
        </Typography>
      </DialogTitle>
      <DialogContent>
        <Typography
          variant="body2"
          sx={{
            color: "text.secondary",
            mb: 2
          }}>
          {t('groups_join_body')}
        </Typography>
        <TextField
          autoFocus
          fullWidth
          label={t('groups_join_link')}
          value={link}
          onChange={(event) => {
            setLink(event.target.value);
            setError(null);
          }}
          error={error != null}
          helperText={errorText}
          onKeyDown={(event) => {
            if (event.key === 'Enter') confirm();
          }}
        />
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 2 }}>
        <Button onClick={onClose}>{t('groups_join_cancel')}</Button>
        <Button onClick={confirm} disabled={!canJoin}>
          {t('groups_join_confirm')}
        </Button>
      </DialogActions>
    </Dialog>
  );
}

function GroupCard({
  summary,
  index,
  onClick,
}: {
  summary: GroupSummary;
  index: number;
  onClick: () => void;
}) {
  const formatMoney = useFormatMoney();
  const { t } = useI18n();
  const group = summary.group;
  const [tileBg, tileFg] = tileColors(index);
  const cardBg = C.surfaceContainerLow;
  return (
    <ButtonBase
      component="div"
      onClick={onClick}
      sx={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'stretch',
        gap: 2,
        padding: 2,
        borderRadius: '16px',
        backgroundColor: cardBg,
        cursor: 'pointer',
      }}
    >
      <Box
        sx={{
          display: "flex",
          gap: 2,
          alignItems: "center"
        }}>
        <IconTile containerColor={tileBg} contentColor={tileFg}>
          <GroupIconGlyph icon={group.icon} />
        </IconTile>
        <Box
          sx={{
            flex: 1,
            minWidth: 0,
            display: "flex",
            flexDirection: "column",
            gap: "2px"
          }}>
          <Box
            sx={{
              display: "flex",
              alignItems: "center",
              gap: "6px"
            }}>
            <Typography noWrap sx={{ fontSize: 16, lineHeight: '24px', fontWeight: 500, color: C.onSurface }}>
              {group.name}
            </Typography>
            {summary.syncStatus === 'Pending' && <SyncPendingIcon />}
          </Box>
          <Typography noWrap sx={{ fontSize: 14, lineHeight: '20px', color: C.onSurfaceVariant }}>
            {group.description}
          </Typography>
        </Box>
      </Box>
      <Box
        sx={{
          display: "flex",
          alignItems: "center",
          gap: 1.5
        }}>
        <AvatarStack participants={group.participants} borderColor={cardBg} />
        <CurrencyBadge code={group.currency} />
        <Box sx={{
          flex: 1
        }} />
        <Box
          sx={{
            display: "flex",
            flexDirection: "column",
            alignItems: "flex-end"
          }}>
          <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
            {t('group_total_spent')}
          </Typography>
          <Typography
            sx={{ fontSize: 16, lineHeight: '24px', fontWeight: 600, color: C.onSurface, fontVariantNumeric: 'tabular-nums' }}
          >
            {formatMoney(summary.totalSpent.minorUnits, summary.totalSpent.currency)}
          </Typography>
        </Box>
      </Box>
    </ButtonBase>
  );
}

function GroupRow({
  summary,
  index,
  selected,
  onClick,
}: {
  summary: GroupSummary;
  index: number;
  selected: boolean;
  onClick: () => void;
}) {
  const formatMoney = useFormatMoney();
  const { tn } = useI18n();
  const group = summary.group;
  const [tileBg, tileFg] = tileColors(index);
  const bg = selected ? C.secondaryContainer : 'transparent';
  const fg = selected ? C.onSecondaryContainer : C.onSurface;
  return (
    <ButtonBase
      component="div"
      onClick={onClick}
      sx={{
        minHeight: 76,
        display: 'flex',
        alignItems: 'center',
        gap: '14px',
        borderRadius: '16px',
        backgroundColor: bg,
        color: fg,
        pl: 1.5,
        py: 1.5,
        pr: 2,
        cursor: 'pointer',
      }}
    >
      <IconTile containerColor={tileBg} contentColor={tileFg} size={48} iconSize={26} cornerRadius={14}>
        <GroupIconGlyph icon={group.icon} />
      </IconTile>
      <Box
        sx={{
          flex: 1,
          minWidth: 0,
          display: "flex",
          flexDirection: "column",
          gap: "2px"
        }}>
        <Box
          sx={{
            display: "flex",
            alignItems: "center",
            gap: "6px"
          }}>
          <Typography noWrap sx={{ fontSize: 16, lineHeight: '24px', fontWeight: 500, color: fg }}>
            {group.name}
          </Typography>
          {summary.syncStatus === 'Pending' && <SyncPendingIcon />}
        </Box>
        <Typography
          noWrap
          sx={{ fontSize: 13, lineHeight: '18px', color: selected ? C.onSecondaryContainer : C.onSurfaceVariant }}
        >
          {tn('participants_count', group.participants.length, group.participants.length)} · {group.currency}
        </Typography>
      </Box>
      <Typography
        sx={{ fontSize: 15, lineHeight: '22px', fontWeight: 600, color: fg, fontVariantNumeric: 'tabular-nums' }}
      >
        {formatMoney(summary.totalSpent.minorUnits, summary.totalSpent.currency)}
      </Typography>
    </ButtonBase>
  );
}

function DetailGroups({
  layout,
  summaries,
  selectedGroupId,
  detail,
  onGroupClick,
  onNewGroupClick,
  onJoinClick,
  onSettingsClick,
}: {
  layout: WindowLayout;
  summaries: GroupSummary[];
  selectedGroupId: string | null;
  detail: ReactNode;
  onGroupClick: (groupId: string) => void;
  onNewGroupClick: () => void;
  onJoinClick: () => void;
  onSettingsClick: () => void;
}) {
  const { t } = useI18n();
  const wide = layout === 'wide';
  // Keep the detail slot at the same position in the tree so resizing between list-detail and
  // full-screen does not unmount the group detail screen or lose its state.
  return (
    <Box sx={{ height: '100%', backgroundColor: C.surface, display: 'flex', flexDirection: 'column' }}>
      {wide ? (
        <Box
          sx={{
            display: "flex",
            alignItems: "center",
            height: 64,
            pl: 3,
            pr: 1.5,
            flexShrink: 0
          }}>
          <KokoLogo />
          <Box sx={{
            flex: 1
          }} />
          <SettingsIconButton onClick={onSettingsClick} />
        </Box>
      ) : null}
      <Box sx={{ display: 'flex', gap: wide ? 2 : 0, px: wide ? 2 : 0, pb: wide ? 2 : 0, flex: 1, minHeight: 0 }}>
        {wide ? (
          <Box sx={{ width: 340, flexShrink: 0, display: 'flex', flexDirection: 'column', minHeight: 0 }}>
            <Box
              sx={{
                display: "flex",
                alignItems: "center",
                pl: 1,
                pr: 0.5,
                pt: 1,
                pb: 1
              }}>
              <Typography
                component="h1"
                sx={{
                  flex: 1,
                  fontSize: 22,
                  lineHeight: '28px',
                  fontWeight: 600
                }}>
                {t('groups_title')}
              </Typography>
              <JoinIconButton onClick={onJoinClick} />
              <Button
                variant="contained"
                startIcon={<GroupAddOutlinedIcon sx={{ fontSize: 18 }} />}
                onClick={onNewGroupClick}
                sx={{
                  backgroundColor: C.primaryContainer,
                  color: C.onPrimaryContainer,
                  pl: 1.5,
                  pr: 2,
                  gap: 1,
                  '&:hover': { backgroundColor: C.primaryContainer },
                }}
              >
                {t('groups_new_group')}
              </Button>
            </Box>
            <Box className="scroll" sx={{ flex: 1, overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: 1 }}>
              {summaries.map((summary, index) => (
                <Box key={summary.group.id} sx={{ px: 0.5 }}>
                  <GroupRow
                    summary={summary}
                    index={index}
                    selected={summary.group.id === selectedGroupId}
                    onClick={() => onGroupClick(summary.group.id)}
                  />
                </Box>
              ))}
            </Box>
          </Box>
        ) : null}
        <Box
          sx={{
            flex: 1,
            minWidth: 0,
            minHeight: 0,
            border: wide ? `1px solid ${C.outlineVariant}` : 'none',
            borderRadius: wide ? '24px' : 0,
            overflow: 'hidden',
            backgroundColor: C.surface,
          }}
        >
          {detail ?? (
            <Box
              sx={{
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                height: "100%",
                p: 4
              }}>
              <Typography sx={{ fontSize: 16, lineHeight: '24px', color: C.onSurfaceVariant, textAlign: 'center' }}>
                {t('groups_pick_group')}
              </Typography>
            </Box>
          )}
        </Box>
      </Box>
    </Box>
  );
}

export function GroupsScreen({
  selectedGroupId = null,
  detail = null,
  autoSelectFirst = true,
}: {
  selectedGroupId?: string | null;
  detail?: ReactNode;
  autoSelectFirst?: boolean;
}) {
  const { t } = useI18n();
  const navigate = useNavigate();
  const location = useLocation();
  const layout = useWindowLayout();
  const { value: summaries, failed, retry } = useLive<GroupSummary[]>(observeGroupSummaries, []);
  const [joinOpen, setJoinOpen] = useState(false);

  // List-detail always has a group selected in the design: the first one, the first time there's
  // none. On wider screens the phone route "/" opens the first group automatically.
  useEffect(() => {
    if (
      autoSelectFirst &&
      layout === 'wide' &&
      detail == null &&
      summaries &&
      summaries.length > 0 &&
      !selectedGroupId
    ) {
      navigate(`/groups/${summaries[0].group.id}`, { replace: true });
    }
  }, [autoSelectFirst, layout, detail, summaries, selectedGroupId, navigate]);

  // An open group fills a narrow window, so it doesn't wait for the list it hides.
  const hidesList = detail != null && layout !== 'wide';
  if (!summaries && !hidesList) return <LoadingState failed={failed} onRetry={retry} />;

  const showsWelcome = summaries?.length === 0 && detail == null;

  const joinDialog = (
    <JoinDialog
      open={joinOpen}
      onClose={() => setJoinOpen(false)}
      onJoined={(groupId) => {
        setJoinOpen(false);
        navigate(`/groups/${groupId}`);
      }}
    />
  );

  const overlayState: RouteState = { from: location.pathname, groupId: selectedGroupId };
  const openNewGroup = (template?: GroupTemplate) => {
    const path = template ? `/new-group?template=${template}` : '/new-group';
    navigate(path, { state: overlayState });
  };
  const onTemplate = (template: GroupTemplate) => openNewGroup(template);
  const onBlankGroup = () => openNewGroup();
  const openSettings = () => navigate('/settings', { state: overlayState });
  const onGroupClick = (groupId: string) => {
    if (layout === 'wide' || detail != null) {
      // Picking another group in list-detail swaps the pane instead of stacking history.
      navigate(`/groups/${groupId}`, { replace: true, state: location.state });
    } else {
      navigate(`/groups/${groupId}`, { state: { from: '/' } });
    }
  };

  if (showsWelcome) {
    return (
      <>
        <WelcomeContent
          onTemplateClick={onTemplate}
          onBlankGroupClick={onBlankGroup}
          onJoinClick={() => setJoinOpen(true)}
          onSettingsClick={openSettings}
        />
        {joinDialog}
      </>
    );
  }

  if (detail != null || layout === 'wide') {
    return (
      <>
        <DetailGroups
          layout={layout}
          summaries={summaries ?? []}
          selectedGroupId={selectedGroupId}
          detail={detail}
          onGroupClick={onGroupClick}
          onNewGroupClick={onBlankGroup}
          onJoinClick={() => setJoinOpen(true)}
          onSettingsClick={openSettings}
        />
        {joinDialog}
      </>
    );
  }

  const showTitle = layout !== 'landscape';
  const columns = layout === 'phone' ? 1 : 2;

  return (
    <Box sx={{ height: '100%', backgroundColor: C.surface, display: 'flex', flexDirection: 'column', position: 'relative' }}>
      <Box sx={{ flexShrink: 0, pl: 2, pr: 0.5, pt: 1 }}>
        <Box
          sx={{
            height: 56,
            display: "flex",
            alignItems: "center"
          }}>
          <KokoLogo />
          <Box sx={{
            flex: 1
          }} />
          <JoinIconButton onClick={() => setJoinOpen(true)} />
          <SettingsIconButton onClick={openSettings} />
        </Box>
        {showTitle && (
          <Typography
            component="h1"
            sx={{ pt: 0.5, pb: 2.5, fontSize: 32, lineHeight: '40px', fontWeight: 400, color: C.onSurface }}
          >
            {t('groups_title')}
          </Typography>
        )}
      </Box>
      <Box
        className="scroll"
        sx={{
          flex: 1,
          overflowY: 'auto',
          px: 2,
          pb: '104px',
          display: 'grid',
          gridTemplateColumns: `repeat(${columns}, minmax(0, 1fr))`,
          alignContent: 'start',
          gap: '12px',
        }}
      >
        {(summaries ?? []).map((summary, index) => (
          <GroupCard
            key={summary.group.id}
            summary={summary}
            index={index}
            onClick={() => onGroupClick(summary.group.id)}
          />
        ))}
      </Box>
      <Fab
        variant="extended"
        onClick={onBlankGroup}
        sx={{
          position: 'absolute',
          right: 16,
          bottom: 16,
          height: 56,
          pl: 2,
          pr: 2.5,
          gap: 1.5,
          backgroundColor: C.primaryContainer,
          color: C.onPrimaryContainer,
          boxShadow: '0 1px 3px rgba(0,0,0,0.3), 0 4px 8px 3px rgba(0,0,0,0.15)',
          '&:hover': { backgroundColor: C.primaryContainer },
        }}
      >
        <GroupAddOutlinedIcon />
        {t('groups_new_group')}
      </Fab>
      {joinDialog}
    </Box>
  );
}
