import { useCallback, useEffect, useRef, useState, type CSSProperties } from 'react';
import { Box, CircularProgress, IconButton, Snackbar, Typography } from '@mui/material';
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import EditOutlinedIcon from '@mui/icons-material/EditOutlined';
import ShareOutlinedIcon from '@mui/icons-material/ShareOutlined';
import { toBlob } from 'html-to-image';
import { ExpenseIconGlyph, IconTile, KokoLogo, ParticipantAvatar, SyncPendingIcon } from '../components';
import { formatMoney, formatWeekdayMonthDay } from '../currencies';
import { useLive } from '../hooks';
import { useI18n } from '../i18n';
import { observeExpenseDetails } from '../kmp/bridge';
import { imageFileName, shareImage } from '../shareImage';
import { C, themeCssVariables } from '../theme';
import type { ExpenseDetails, Group, Participant } from '../types';

const LIGHT_THEME_STYLE = themeCssVariables('light') as CSSProperties;

async function renderTicket(node: HTMLElement): Promise<Blob> {
  const blob = await toBlob(node, { pixelRatio: 3 });
  if (!blob) throw new Error('Could not render ticket image');
  return blob;
}

function sharesOf(group: Group, beneficiaryIds: string[], total: number): Map<string, number> {
  const beneficiaries = group.participants.filter((participant) => beneficiaryIds.includes(participant.id));
  const shares = new Map<string, number>();
  if (beneficiaries.length === 0) return shares;
  const base = Math.floor(total / beneficiaries.length);
  const leftover = total % beneficiaries.length;
  beneficiaries.forEach((participant, index) => {
    shares.set(participant.id, base + (index < leftover ? 1 : 0));
  });
  return shares;
}

function PersonLine({
  participant,
  amount,
}: {
  participant: Participant;
  amount: string;
}) {
  return (
    <Box display="flex" alignItems="center" gap="12px">
      <ParticipantAvatar
        initials={participant.initials}
        color={participant.color}
        size={32}
        borderWidth={0}
      />
      <Typography sx={{ flex: 1, minWidth: 0, fontSize: 14, lineHeight: '20px', color: C.onSurface }} noWrap>
        {participant.name}
      </Typography>
      <Typography
        sx={{
          fontSize: 14,
          lineHeight: '20px',
          fontWeight: 500,
          color: C.onSurface,
          fontVariantNumeric: 'tabular-nums',
          whiteSpace: 'nowrap',
        }}
      >
        {amount}
      </Typography>
    </Box>
  );
}

function TicketPerforation() {
  return (
    <Box sx={{ position: 'relative', height: 20 }}>
      <Box
        sx={{
          position: 'absolute',
          left: 0,
          right: 0,
          top: '50%',
          borderTop: `1px dashed ${C.outlineVariant}`,
        }}
      />
      <Box
        sx={{
          position: 'absolute',
          left: -10,
          top: -1,
          width: 20,
          height: 20,
          borderRadius: '50%',
          backgroundColor: C.surface,
        }}
      />
      <Box
        sx={{
          position: 'absolute',
          right: -10,
          top: -1,
          width: 20,
          height: 20,
          borderRadius: '50%',
          backgroundColor: C.surface,
        }}
      />
    </Box>
  );
}

function TicketCard({ details }: { details: ExpenseDetails }) {
  const { t, tn, ta } = useI18n();
  const { group, expense } = details;
  const participantsById = new Map(group.participants.map((participant) => [participant.id, participant]));
  const payers = expense.payers.flatMap((payer) => {
    const participant = participantsById.get(payer.participantId);
    return participant ? [{ participant, amount: payer.amount }] : [];
  });
  const beneficiaries = group.participants.filter((participant) => expense.beneficiaryIds.includes(participant.id));
  const shares = sharesOf(group, expense.beneficiaryIds, expense.total.minorUnits);
  const currency = expense.total.currency;

  return (
    <Box
      sx={{
        width: '100%',
        maxWidth: 480,
        borderRadius: '24px',
        border: `1px solid ${C.outlineVariant}`,
        backgroundColor: C.surfaceContainerLow,
      }}
    >
      <Box sx={{ p: 2.5, display: 'flex', flexDirection: 'column', gap: 2 }}>
        <Box display="flex" alignItems="center" gap={2}>
          <IconTile
            containerColor={C.secondaryContainer}
            contentColor={C.onSecondaryContainer}
            size={52}
            iconSize={28}
          >
            <ExpenseIconGlyph icon={expense.icon} />
          </IconTile>
          <Box flex={1} minWidth={0}>
            <Typography
              component="h2"
              sx={{ fontSize: 20, lineHeight: '28px', fontWeight: 600, color: C.onSurface }}
            >
              {expense.name}
            </Typography>
            <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
              {formatWeekdayMonthDay(expense.date, ta('weekdays_short'), ta('months_short'))}
            </Typography>
          </Box>
        </Box>
        <Box display="flex" flexDirection="column" gap="2px">
          <Typography sx={{ fontSize: 12, lineHeight: '16px', fontWeight: 500, color: C.onSurfaceVariant }}>
            {t('expense_details_total')}
          </Typography>
          <Typography
            sx={{
              fontSize: 28,
              lineHeight: '36px',
              fontWeight: 600,
              color: C.primary,
              fontVariantNumeric: 'tabular-nums',
            }}
          >
            {formatMoney(expense.total.minorUnits, currency)}
          </Typography>
        </Box>
      </Box>

      <TicketPerforation />

      <Box sx={{ p: 2.5, display: 'flex', flexDirection: 'column', gap: 2.5 }}>
        <Box display="flex" flexDirection="column" gap="8px">
          <Typography sx={{ fontSize: 14, lineHeight: '20px', fontWeight: 500, color: C.primary }}>
            {t('expense_form_paid_by')}
          </Typography>
          {payers.map(({ participant, amount }) => (
            <PersonLine
              key={participant.id}
              participant={participant}
              amount={formatMoney(amount.minorUnits, currency)}
            />
          ))}
        </Box>
        <Box display="flex" flexDirection="column" gap="8px">
          <Box display="flex" alignItems="baseline" gap={1}>
            <Typography
              sx={{ flex: 1, fontSize: 14, lineHeight: '20px', fontWeight: 500, color: C.primary }}
            >
              {t('expense_details_split_between')}
            </Typography>
            <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
              {tn('expense_form_split_between', beneficiaries.length, beneficiaries.length)}
            </Typography>
          </Box>
          {beneficiaries.map((participant) => (
            <PersonLine
              key={participant.id}
              participant={participant}
              amount={formatMoney(shares.get(participant.id) ?? 0, currency)}
            />
          ))}
        </Box>
      </Box>
    </Box>
  );
}

function TicketShareContent({ details }: { details: ExpenseDetails }) {
  return (
    <Box
      sx={{
        width: '100%',
        backgroundColor: C.surface,
        p: 2,
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        gap: 2,
      }}
    >
      <TicketCard details={details} />
      <KokoLogo />
    </Box>
  );
}

export function ExpenseDetailsScreen({
  groupId,
  expenseId,
  onBack,
  onEdit,
}: {
  groupId: string;
  expenseId: string;
  onBack: () => void;
  onEdit: () => void;
}) {
  const { t } = useI18n();
  const details = useLive<ExpenseDetails | null>(
    (cb) => observeExpenseDetails(groupId, expenseId, cb),
    [groupId, expenseId],
  );
  const exportRef = useRef<HTMLDivElement | null>(null);
  const [sharing, setSharing] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    if (details === null) onBack();
  }, [details, onBack]);

  const shareTicket = useCallback(async () => {
    const node = exportRef.current;
    if (!details || sharing || !node) return;
    setSharing(true);
    try {
      const { name } = details.expense;
      const result = await shareImage(() => renderTicket(node), imageFileName(name), name);
      if (result === 'copied') setMessage(t('expense_details_image_copied'));
      if (result === 'downloaded') setMessage(t('expense_details_image_downloaded'));
    } catch (error) {
      console.error('Could not share ticket image', error);
      setMessage(t('error_generic'));
    } finally {
      setSharing(false);
    }
  }, [details, sharing, t]);

  if (details === undefined) {
    return (
      <Box display="flex" alignItems="center" justifyContent="center" height="100%">
        <CircularProgress />
      </Box>
    );
  }
  if (details === null) return null;

  return (
    <Box
      sx={{
        height: '100%',
        backgroundColor: C.surface,
        display: 'flex',
        flexDirection: 'column',
      }}
    >
      <Box display="flex" alignItems="center" height={64} px={0.5} gap={0.5} flexShrink={0}>
        <IconButton aria-label={t('group_detail_back')} onClick={onBack}>
          <ArrowBackIcon />
        </IconButton>
        <Typography
          component="h1"
          noWrap
          sx={{ flex: 1, fontSize: 22, lineHeight: '28px', fontWeight: 500, ml: 0.5, color: C.onSurface }}
        >
          {t('expense_details_title')}
        </Typography>
        {details.expense.syncStatus === 'Pending' && <SyncPendingIcon />}
        <IconButton
          aria-label={t('expense_details_share')}
          onClick={() => void shareTicket()}
          disabled={sharing}
        >
          <ShareOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
        </IconButton>
        <IconButton aria-label={t('edit_expense_title')} onClick={onEdit}>
          <EditOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
        </IconButton>
      </Box>
      <Box
        className="scroll"
        sx={{ flex: 1, minHeight: 0, overflowY: 'auto', pb: 4, display: 'flex', justifyContent: 'center' }}
      >
        <Box sx={{ width: '100%', maxWidth: 512 }}>
          <TicketShareContent details={details} />
        </Box>
      </Box>
      {/* A light copy of the ticket, off-screen. Only the inner element is exported: the image
          keeps the exported element's own position, so it must not be the one moved away. */}
      <Box
        aria-hidden="true"
        style={LIGHT_THEME_STYLE}
        sx={{ position: 'fixed', left: -10000, top: 0, width: 512, pointerEvents: 'none' }}
      >
        <div ref={exportRef}>
          <TicketShareContent details={details} />
        </div>
      </Box>
      <Snackbar
        open={message !== null}
        autoHideDuration={2500}
        onClose={() => setMessage(null)}
        message={message}
      />
    </Box>
  );
}
