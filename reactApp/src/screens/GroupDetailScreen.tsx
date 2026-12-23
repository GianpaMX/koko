import { useEffect, useRef, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import {
  Box,
  Button,
  ButtonBase,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Fab,
  IconButton,
  ListItemIcon,
  Menu,
  MenuItem,
  Snackbar,
  Tab,
  Tabs,
  TextField,
  Typography,
} from '@mui/material';
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import EditOutlinedIcon from '@mui/icons-material/EditOutlined';
import HistoryOutlinedIcon from '@mui/icons-material/HistoryOutlined';
import ShareOutlinedIcon from '@mui/icons-material/ShareOutlined';
import MoreVertIcon from '@mui/icons-material/MoreVert';
import AddIcon from '@mui/icons-material/Add';
import PaymentsOutlinedIcon from '@mui/icons-material/PaymentsOutlined';
import ReceiptLongOutlinedIcon from '@mui/icons-material/ReceiptLongOutlined';
import AccountBalanceWalletOutlinedIcon from '@mui/icons-material/AccountBalanceWalletOutlined';
import ArrowForwardIcon from '@mui/icons-material/ArrowForward';
import CheckCircleOutlineIcon from '@mui/icons-material/CheckCircleOutlineOutlined';
import PersonPinOutlinedIcon from '@mui/icons-material/PersonPinOutlined';
import PersonAddOutlinedIcon from '@mui/icons-material/PersonAddOutlined';
import CheckIcon from '@mui/icons-material/Check';
import {
  AvatarStack,
  ExpenseIconGlyph,
  GroupIconGlyph,
  IconTile,
  LoadingState,
  ParticipantAvatar,
  SyncPendingIcon,
} from '../components';
import {
  currencyNameKey,
  firstNameOf,
} from '../currencies';
import {
  addMeParticipant,
  buildJoinLink,
  deleteSettlement,
  observeGroupBalances,
  observeGroupExpenses,
  observeGroupSummary,
  recordSettlement,
  setMeParticipant,
} from '../kmp/bridge';
import type { RouteState } from '../navigation';
import { useLive } from '../hooks';
import { useFormatMoney } from '../settings';
import { C } from '../theme';
import type { Expense, GroupBalances, GroupSummary, Participant } from '../types';
import { useI18n, type Translate } from '../i18n';
import { useFormatDate } from '../i18n/dates';

/** "Ana", "Ana and Luis", "Ana, Luis and Sofía". */
function joinNames(names: string[], t: Translate): string {
  if (names.length === 0) return '';
  if (names.length === 1) return names[0];
  return t('list_last_two', names.slice(0, -1).join(t('list_separator')), names[names.length - 1]);
}

function GroupHeader({ summary }: { summary: GroupSummary }) {
  const formatMoney = useFormatMoney();
  const { t } = useI18n();
  const group = summary.group;
  const nameKey = currencyNameKey(group.currency);
  const name = nameKey ? t(nameKey) : undefined;
  return (
    <Box sx={{ px: 2, pt: 0.5, pb: 2, display: 'flex', flexDirection: 'column', gap: 2 }}>
      <Box
        sx={{
          display: "flex",
          gap: 2,
          alignItems: "center"
        }}>
        <IconTile size={56} iconSize={30}>
          <GroupIconGlyph icon={group.icon} />
        </IconTile>
        <Box
          sx={{
            flex: 1,
            display: "flex",
            flexDirection: "column",
            gap: "4px"
          }}>
          {group.description.trim() && (
            <Typography sx={{ fontSize: 14, lineHeight: '20px', color: C.onSurfaceVariant }}>
              {group.description}
            </Typography>
          )}
          <Box
            sx={{
              display: "flex",
              alignItems: "center",
              gap: "6px"
            }}>
            <PaymentsOutlinedIcon sx={{ fontSize: 16, color: C.onSurfaceVariant }} />
            <Typography sx={{ fontSize: 12, lineHeight: '16px', fontWeight: 500, color: C.onSurfaceVariant }}>
              {name ? t('group_detail_currency', group.currency, name) : group.currency}
            </Typography>
          </Box>
        </Box>
      </Box>
      <Box
        sx={{
          display: "flex",
          alignItems: "center",
          gap: 1
        }}>
        <AvatarStack participants={group.participants} size={36} />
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
            sx={{
              fontSize: 20,
              lineHeight: '28px',
              fontWeight: 500,
              color: C.onSurface,
              fontVariantNumeric: 'tabular-nums',
            }}
          >
            {formatMoney(summary.totalSpent.minorUnits, summary.totalSpent.currency)}
          </Typography>
        </Box>
      </Box>
    </Box>
  );
}

function ExpenseLegend({
  expense,
  participants,
}: {
  expense: Expense;
  participants: Participant[];
}) {
  const { t } = useI18n();
  const byId = new Map(participants.map((p) => [p.id, p]));
  const payers = expense.payers.map((p) => byId.get(p.participantId)).filter(Boolean) as Participant[];
  const beneficiaries = expense.beneficiaryIds.map((id) => byId.get(id)).filter(Boolean) as Participant[];
  const everyone = participants.every((p) => expense.beneficiaryIds.includes(p.id));
  const forWhom = everyone
    ? t('expense_legend_everyone')
    : joinNames(beneficiaries.map((p) => firstNameOf(p.name)), t);
  const description = t(
    'expense_legend',
    joinNames(payers.map((p) => firstNameOf(p.name)), t),
    forWhom,
  );
  return (
    <Box
      role="img"
      aria-label={description}
      sx={{
        display: "flex",
        alignItems: "center",
        gap: "4px",
        minWidth: 0
      }}>
      <AvatarStack participants={payers} size={20} borderWidth={1.5} />
      <ArrowForwardIcon sx={{ fontSize: 14, color: C.onSurfaceVariant }} />
      <AvatarStack participants={beneficiaries} size={20} borderWidth={1.5} />
    </Box>
  );
}

/** The dot between an expense's date and its legend, with 8px on each side. */
const DOT_GUTTER = 19;

function ExpensesTab({
  expenses,
  participants,
  onExpenseClick,
  scrollRef,
}: {
  expenses: Expense[];
  participants: Participant[];
  onExpenseClick: (expenseId: string) => void;
  scrollRef: React.RefObject<HTMLDivElement | null>;
}) {
  const formatMoney = useFormatMoney();
  const { weekdayDate } = useFormatDate();
  const { t } = useI18n();
  const lastId = expenses.at(-1)?.id;
  const previousLast = useRef<string | undefined>(lastId);

  useEffect(() => {
    if (lastId !== previousLast.current) {
      previousLast.current = lastId;
      const el = scrollRef.current;
      if (el) el.scrollTo({ top: el.scrollHeight, behavior: 'smooth' });
    }
  }, [lastId, scrollRef]);

  if (expenses.length === 0) {
    return (
      <Box
        sx={{
          height: '100%',
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'center',
          gap: 1,
          px: 4,
        }}
      >
        <Typography sx={{ fontSize: 16, lineHeight: '24px', fontWeight: 500, color: C.onSurface }}>
          {t('group_detail_no_expenses')}
        </Typography>
        <Typography sx={{ fontSize: 14, lineHeight: '20px', color: C.onSurfaceVariant, textAlign: 'center' }}>
          {t('group_detail_no_expenses_body')}
        </Typography>
      </Box>
    );
  }

  return (
    <Box ref={scrollRef} className="scroll" sx={{ height: '100%', overflowY: 'auto', pt: 1, pb: 12 }}>
      {expenses.map((expense) => (
        <ButtonBase
          component="div"
          key={expense.id}
          onClick={() => onExpenseClick(expense.id)}
          sx={{
            minHeight: 76,
            display: 'flex',
            alignItems: 'center',
            gap: 2,
            pl: 2,
            pr: 3,
            py: 1.5,
            cursor: 'pointer',
          }}
        >
          <IconTile
            containerColor={C.secondaryContainer}
            contentColor={C.onSecondaryContainer}
            size={44}
            iconSize={24}
            cornerRadius={14}
          >
            <ExpenseIconGlyph icon={expense.icon} />
          </IconTile>
          <Box
            sx={{
              flex: 1,
              minWidth: 0,
              display: "flex",
              flexDirection: "column",
              gap: "4px"
            }}>
            <Box
              sx={{
                display: "flex",
                alignItems: "center",
                gap: "6px"
              }}>
              <Typography noWrap sx={{ fontSize: 16, lineHeight: '24px', color: C.onSurface }}>
                {expense.name}
              </Typography>
              {expense.syncStatus === 'Pending' && <SyncPendingIcon />}
            </Box>
            {/* If the legend doesn't fit beside the date it goes below. The dot is in a gutter before
                it, which is cut off at the start of a line. */}
            <Box sx={{
              overflow: "hidden"
            }}>
              <Box
                sx={{
                  display: "flex",
                  flexWrap: "wrap",
                  alignItems: "center",
                  rowGap: "4px",
                  ml: `-${DOT_GUTTER}px`
                }}>
                <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant, pl: `${DOT_GUTTER}px` }}>
                  {weekdayDate(expense.date)}
                </Typography>
                <Box
                  sx={{
                    display: "flex",
                    alignItems: "center"
                  }}>
                  <Box sx={{ width: 3, height: 3, mx: 1, borderRadius: '50%', backgroundColor: C.onSurfaceVariant }} />
                  <ExpenseLegend expense={expense} participants={participants} />
                </Box>
              </Box>
            </Box>
          </Box>
          <Typography
            sx={{
              fontSize: 16,
              lineHeight: '24px',
              fontWeight: 500,
              color: C.onSurface,
              fontVariantNumeric: 'tabular-nums',
              whiteSpace: 'nowrap',
            }}
          >
            {formatMoney(expense.total.minorUnits, expense.total.currency)}
          </Typography>
        </ButtonBase>
      ))}
    </Box>
  );
}

function BalancesTab({
  balances,
  onBalanceClick,
  onMarkPaid,
  onUndoSettled,
}: {
  balances: GroupBalances;
  onBalanceClick: (participantId: string) => void;
  onMarkPaid: (itemIndex: number) => void;
  onUndoSettled: (itemIndex: number) => void;
}) {
  const formatMoney = useFormatMoney();
  const { t } = useI18n();
  const participantsById = new Map(balances.group.participants.map((p) => [p.id, p]));
  const largest = Math.max(0, ...balances.balances.map((b) => Math.abs(b.net.minorUnits)));
  const settledCount = balances.settleUp.filter((item) => item.isSettled).length;
  const currency = balances.group.currency;

  return (
    <Box className="scroll" sx={{ height: '100%', overflowY: 'auto', px: 2, pt: 2, pb: 12, display: 'flex', flexDirection: 'column', gap: 3 }}>
      <Box
        sx={{
          display: "flex",
          flexDirection: "column",
          gap: 1
        }}>
        <Typography sx={{ px: 0.5, fontSize: 14, fontWeight: 500, color: C.primary }}>
          {t('balances_who_paid_what')}
        </Typography>
        <Box sx={{ borderRadius: '16px', overflow: 'hidden', display: 'flex', flexDirection: 'column', gap: '2px' }}>
          {balances.balances.map((balance) => {
            const participant = participantsById.get(balance.participantId);
            if (!participant) return null;
            const net = balance.net.minorUnits;
            const fraction = largest === 0 ? 0 : Math.abs(net) / largest;
            const formatted = formatMoney(net, currency);
            const netText = net > 0 ? t('balances_net_positive', formatted) : formatted;
            return (
              <ButtonBase
                component="div"
                key={balance.participantId}
                onClick={() => onBalanceClick(balance.participantId)}
                sx={{
                  alignItems: 'stretch',
                  backgroundColor: C.surfaceContainerLow,
                  px: 2,
                  py: '14px',
                  display: 'flex',
                  flexDirection: 'column',
                  gap: '10px',
                }}
              >
                <Box
                  sx={{
                    display: "flex",
                    alignItems: "center",
                    gap: "14px"
                  }}>
                  <ParticipantAvatar
                    initials={participant.initials}
                    color={participant.color}
                    size={40}
                    borderWidth={0}
                  />
                  <Box
                    sx={{
                      flex: 1,
                      minWidth: 0
                    }}>
                    <Typography sx={{ fontSize: 16, lineHeight: '24px', color: C.onSurface }}>
                      {participant.name}
                    </Typography>
                    <Typography
                      sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant, fontVariantNumeric: 'tabular-nums' }}
                    >
                      {t(
                        'balances_paid_spent',
                        formatMoney(balance.paid.minorUnits, currency),
                        formatMoney(balance.spent.minorUnits, currency),
                      )}
                    </Typography>
                  </Box>
                  <Box
                    sx={{
                      display: "flex",
                      flexDirection: "column",
                      alignItems: "flex-end"
                    }}>
                    <Typography
                      sx={{
                        fontSize: 16,
                        lineHeight: '24px',
                        fontWeight: 600,
                        color: net < 0 ? C.error : C.primary,
                        fontVariantNumeric: 'tabular-nums',
                      }}
                    >
                      {netText}
                    </Typography>
                    <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
                      {net > 0
                        ? t('balances_gets_back')
                        : net < 0
                          ? t('balances_owes')
                          : t('balances_settled')}
                    </Typography>
                  </Box>
                </Box>
                <Box
                  sx={{
                    display: "flex",
                    height: 6
                  }}>
                  <Box
                    sx={{
                      flex: 1,
                      display: "flex",
                      justifyContent: "flex-end",
                      borderRadius: '3px 0 0 3px',
                      backgroundColor: C.surfaceContainerHigh,
                      overflow: 'hidden'
                    }}>
                    {net < 0 && (
                      <Box sx={{ width: `${fraction * 100}%`, height: '100%', backgroundColor: C.error }} />
                    )}
                  </Box>
                  <Box sx={{ width: '1px', flexShrink: 0, backgroundColor: C.outline }} />
                  <Box
                    sx={{
                      flex: 1,
                      display: "flex",
                      justifyContent: "flex-start",
                      borderRadius: '0 3px 3px 0',
                      backgroundColor: C.surfaceContainerHigh,
                      overflow: 'hidden'
                    }}>
                    {net >= 0 && fraction > 0 && (
                      <Box sx={{ width: `${fraction * 100}%`, height: '100%', backgroundColor: C.primary }} />
                    )}
                  </Box>
                </Box>
              </ButtonBase>
            );
          })}
        </Box>
      </Box>

      <Box
        sx={{
          display: "flex",
          flexDirection: "column",
          gap: 1
        }}>
        <Box
          sx={{
            display: "flex",
            alignItems: "baseline",
            justifyContent: "space-between",
            px: 0.5,
            pb: 0.5
          }}>
          <Typography sx={{ fontSize: 14, fontWeight: 500, color: C.primary }}>
            {t('balances_how_to_settle_up')}
          </Typography>
          {balances.settleUp.length > 0 && (
            <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
              {t('balances_settled_count', settledCount, balances.settleUp.length)}
            </Typography>
          )}
        </Box>
        {balances.settleUp.length === 0 ? (
          <Typography sx={{ px: 0.5, fontSize: 14, lineHeight: '20px', color: C.onSurfaceVariant }}>
            {t('balances_all_settled')}
          </Typography>
        ) : (
          <>
            {balances.settleUp.map((item, index) => {
              const from = participantsById.get(item.fromId);
              const to = participantsById.get(item.toId);
              if (!from || !to) return null;
              return (
                <Box
                  key={`${item.fromId}-${item.toId}-${item.settlementId ?? index}`}
                  sx={{
                    display: 'flex',
                    alignItems: 'center',
                    gap: 1.5,
                    opacity: item.isSettled ? 0.6 : 1,
                    border: `1px solid ${C.outlineVariant}`,
                    borderRadius: '16px',
                    pl: 2,
                    pr: 1.5,
                    py: 1.5,
                  }}
                >
                  <Box
                    aria-hidden="true"
                    sx={{
                      display: "flex",
                      alignItems: "center"
                    }}>
                    <ParticipantAvatar initials={from.initials} color={from.color} size={32} borderWidth={0} />
                    <ArrowForwardIcon sx={{ fontSize: 18, color: C.onSurfaceVariant }} />
                    <ParticipantAvatar initials={to.initials} color={to.color} size={32} borderWidth={0} />
                  </Box>
                  <Box
                    sx={{
                      flex: 1,
                      minWidth: 0
                    }}>
                    <Typography sx={{ fontSize: 14, lineHeight: '20px', color: C.onSurfaceVariant }}>
                      {t('balances_pays', firstNameOf(from.name), firstNameOf(to.name))}
                    </Typography>
                    <Typography
                      sx={{ fontSize: 16, lineHeight: '24px', fontWeight: 600, color: C.onSurface, fontVariantNumeric: 'tabular-nums' }}
                    >
                      {formatMoney(item.amount.minorUnits, item.amount.currency)}
                    </Typography>
                  </Box>
                  {item.isSettled ? (
                    <Button
                      size="small"
                      startIcon={<CheckCircleOutlineIcon sx={{ fontSize: 18 }} />}
                      onClick={() => onUndoSettled(index)}
                      aria-label={t('balances_undo_settled', firstNameOf(from.name))}
                    >
                      {t('balances_settled_button')}
                    </Button>
                  ) : (
                    <Button
                      variant="contained"
                      size="small"
                      onClick={() => onMarkPaid(index)}
                      sx={{ backgroundColor: C.secondaryContainer, color: C.onSecondaryContainer, '&:hover': { backgroundColor: C.secondaryContainer } }}
                    >
                      {t('balances_mark_paid')}
                    </Button>
                  )}
                </Box>
              );
            })}
            <Typography sx={{ px: 0.5, pt: 0.5, fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
              {t('balances_fewest_payments')}
            </Typography>
          </>
        )}
      </Box>
    </Box>
  );
}

function WhoAreYouDialog({
  participants,
  open,
  onConfirm,
  onDismiss,
}: {
  participants: Participant[];
  open: boolean;
  onConfirm: (selection: { isNew: boolean; participantId?: string; name?: string }) => void;
  onDismiss: () => void;
}) {
  const { t } = useI18n();
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [isNew, setIsNew] = useState(false);
  const [newName, setNewName] = useState('');

  useEffect(() => {
    if (open) {
      setSelectedId(null);
      setIsNew(false);
      setNewName('');
    }
  }, [open]);

  const canConfirm = isNew ? newName.trim().length > 0 : selectedId != null;

  return (
    <Dialog open={open} onClose={onDismiss} maxWidth="xs" fullWidth>
      <DialogTitle sx={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 1.5, pt: 3 }}>
        <PersonPinOutlinedIcon sx={{ fontSize: 28, color: C.onSurfaceVariant }} />
        <Typography component="span" sx={{ fontSize: 24, lineHeight: '32px', fontWeight: 400, textAlign: 'center' }}>
          {t('group_detail_who_are_you')}
        </Typography>
      </DialogTitle>
      <DialogContent>
        <Typography
          variant="body2"
          sx={{
            color: "text.secondary",
            mb: 2
          }}>
          {t('group_detail_who_are_you_body')}
        </Typography>
        <Box
          sx={{
            display: "flex",
            flexWrap: "wrap",
            gap: 1
          }}>
          {participants.map((participant) => {
            const selected = !isNew && selectedId === participant.id;
            return (
              <Chip
                key={participant.id}
                label={firstNameOf(participant.name)}
                onClick={() => {
                  setSelectedId(participant.id);
                  setIsNew(false);
                }}
                icon={
                  selected ? (
                    <CheckIcon sx={{ fontSize: 18 }} />
                  ) : (
                    <Box sx={{ ml: 0.5, display: 'flex' }}>
                      <ParticipantAvatar
                        initials={participant.initials}
                        color={participant.color}
                        size={24}
                        borderWidth={0}
                      />
                    </Box>
                  )
                }
                variant="outlined"
                sx={{
                  pl: 0.5,
                  backgroundColor: selected ? C.secondaryContainer : 'transparent',
                  borderColor: selected ? 'transparent' : C.outline,
                  color: selected ? C.onSecondaryContainer : C.onSurface,
                }}
              />
            );
          })}
          <Chip
            label={t('group_detail_who_are_you_new')}
            onClick={() => {
              setIsNew(true);
              setSelectedId(null);
            }}
            icon={
              isNew ? (
                <CheckIcon sx={{ fontSize: 18 }} />
              ) : (
                <PersonAddOutlinedIcon sx={{ fontSize: 18 }} />
              )
            }
            variant="outlined"
            sx={{
              backgroundColor: isNew ? C.secondaryContainer : 'transparent',
              borderColor: isNew ? 'transparent' : C.outline,
              color: isNew ? C.onSecondaryContainer : C.onSurface,
            }}
          />
        </Box>
        {isNew && (
          <TextField
            autoFocus
            fullWidth
            label={t('group_detail_who_are_you_name')}
            value={newName}
            onChange={(event) => setNewName(event.target.value)}
            sx={{ mt: 2 }}
            onKeyDown={(event) => {
              if (event.key === 'Enter' && canConfirm) onConfirm({ isNew: true, name: newName });
            }}
          />
        )}
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 2 }}>
        <Button onClick={onDismiss}>{t('group_detail_who_are_you_not_now')}</Button>
        <Button
          disabled={!canConfirm}
          onClick={() => {
            if (isNew) onConfirm({ isNew: true, name: newName });
            else if (selectedId) onConfirm({ isNew: false, participantId: selectedId });
          }}
        >
          {t('group_detail_who_are_you_confirm')}
        </Button>
      </DialogActions>
    </Dialog>
  );
}

/** The floating button of each tab. */
const FAB_SX = {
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
} as const;

export function GroupDetailScreen({ groupId, inPane = false }: { groupId: string; inPane?: boolean }) {
  const { t } = useI18n();
  const navigate = useNavigate();
  const location = useLocation();
  const isOwnRoute = location.pathname.startsWith(`/groups/${groupId}`);
  const summaryLive = useLive<GroupSummary | null>((...on) => observeGroupSummary(groupId, ...on), [groupId]);
  const expensesLive = useLive<Expense[]>((...on) => observeGroupExpenses(groupId, ...on), [groupId]);
  const balancesLive = useLive<GroupBalances | null>((...on) => observeGroupBalances(groupId, ...on), [groupId]);
  const queries = [summaryLive, expensesLive, balancesLive];
  const summary = summaryLive.value;
  const expenses = expensesLive.value;
  const balances = balancesLive.value;
  const [selectedTab, setSelectedTab] = useState(0);
  const [meAnswered, setMeAnswered] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [moreMenu, setMoreMenu] = useState<HTMLElement | null>(null);
  const scrollRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    // Behind New group or Settings it waits: leaving now would close what's open over it.
    if (summary === null && isOwnRoute) navigate('/', { replace: true });
  }, [summary, isOwnRoute, navigate]);

  if (summary === undefined || balances === undefined || expenses === undefined) {
    return (
      <LoadingState
        failed={queries.some((query) => query.failed)}
        onRetry={() => queries.filter((query) => query.failed).forEach((query) => query.retry())}
      />
    );
  }

  if (summary === null || balances === null) return null;

  const group = summary.group;
  const inviteLink = buildJoinLink(groupId, group.inviteToken);
  const shareText = t('group_detail_share_text', group.name, inviteLink);
  const showWhoAreYou =
    !meAnswered && !group.participants.some((participant) => participant.id === group.meParticipantId);

  const share = async () => {
    if (navigator.share) {
      try {
        await navigator.share({ text: shareText });
        return;
      } catch (error) {
        if (error instanceof DOMException && error.name === 'AbortError') return;
      }
    }
    try {
      await navigator.clipboard.writeText(shareText);
      setMessage(t('group_detail_link_copied'));
    } catch (error) {
      console.error('Could not share the link', error);
      setMessage(t('error_generic'));
    }
  };

  const recordPaid = async (index: number) => {
    const item = balances.settleUp[index];
    if (!item || item.isSettled) return;
    try {
      await recordSettlement(groupId, item.fromId, item.toId, item.amount.minorUnits);
    } catch (error) {
      console.error('Could not record settlement', error);
      setMessage(t('error_generic'));
    }
  };

  const undoSettled = async (index: number) => {
    const item = balances.settleUp[index];
    if (!item?.settlementId) return;
    try {
      await deleteSettlement(groupId, item.settlementId);
    } catch (error) {
      console.error('Could not delete settlement', error);
      setMessage(t('error_generic'));
    }
  };

  const confirmMe = async (selection: { isNew: boolean; participantId?: string; name?: string }) => {
    setMeAnswered(true);
    try {
      if (selection.isNew) {
        await addMeParticipant(groupId, selection.name ?? '');
      } else if (selection.participantId) {
        await setMeParticipant(groupId, selection.participantId);
      }
    } catch (error) {
      console.error('Could not save who you are', error);
      setMeAnswered(false);
      setMessage(t('error_generic'));
    }
  };

  const goBack = () => {
    const from = (location.state as RouteState | null)?.from;
    if (from === '/') navigate(-1);
    else navigate('/', { replace: true });
  };
  const openForm = (path: string) => navigate(path, { state: { from: `/groups/${groupId}` } });
  const openFromMenu = (form: 'history' | 'edit') => {
    setMoreMenu(null);
    openForm(`/groups/${groupId}/${form}`);
  };

  return (
    <Box sx={{ height: '100%', backgroundColor: C.surface, display: 'flex', flexDirection: 'column', position: 'relative' }}>
      <Box
        sx={{
          display: "flex",
          alignItems: "center",
          height: 64,
          px: 0.5,
          flexShrink: 0
        }}>
        {inPane ? (
          <Box sx={{ width: 12 }} />
        ) : (
          <IconButton aria-label={t('group_detail_back')} onClick={goBack}>
            <ArrowBackIcon />
          </IconButton>
        )}
        <Box
          sx={{
            display: "flex",
            alignItems: "center",
            gap: 1,
            flex: 1,
            minWidth: 0,
            pl: inPane ? 0 : 0.5
          }}>
          <Typography noWrap sx={{ fontSize: 20, lineHeight: '28px', fontWeight: 500, color: C.onSurface }}>
            {group.name}
          </Typography>
          {summary.syncStatus === 'Pending' && <SyncPendingIcon />}
        </Box>
        <IconButton aria-label={t('group_receipt_title')} onClick={() => openForm(`/groups/${groupId}/receipt`)}>
          <ReceiptLongOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
        </IconButton>
        <IconButton aria-label={t('group_detail_share')} onClick={share}>
          <ShareOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
        </IconButton>
        <IconButton
          aria-label={t('group_detail_more')}
          aria-haspopup="menu"
          onClick={(event) => setMoreMenu(event.currentTarget)}
        >
          <MoreVertIcon sx={{ color: C.onSurfaceVariant }} />
        </IconButton>
        <Menu anchorEl={moreMenu} open={moreMenu !== null} onClose={() => setMoreMenu(null)}>
          <MenuItem onClick={() => openFromMenu('history')}>
            <ListItemIcon>
              <HistoryOutlinedIcon />
            </ListItemIcon>
            {t('history_open')}
          </MenuItem>
          <MenuItem onClick={() => openFromMenu('edit')}>
            <ListItemIcon>
              <EditOutlinedIcon />
            </ListItemIcon>
            {t('group_detail_edit')}
          </MenuItem>
        </Menu>
      </Box>

      <GroupHeader summary={summary} />

      <Box sx={{ borderBottom: `1px solid ${C.outlineVariant}`, flexShrink: 0 }}>
        <Tabs
          value={selectedTab}
          onChange={(_, value: number) => setSelectedTab(value)}
          variant="fullWidth"
          slotProps={{ indicator: { style: { backgroundColor: C.primary } } }}
        >
          <Tab
            icon={<ReceiptLongOutlinedIcon sx={{ fontSize: 20 }} />}
            iconPosition="start"
            label={t('group_detail_tab_expenses')}
            sx={{ color: selectedTab === 0 ? C.primary : C.onSurfaceVariant }}
          />
          <Tab
            icon={<AccountBalanceWalletOutlinedIcon sx={{ fontSize: 20 }} />}
            iconPosition="start"
            label={t('group_detail_tab_balances')}
            sx={{ color: selectedTab === 1 ? C.primary : C.onSurfaceVariant }}
          />
        </Tabs>
      </Box>

      <Box
        sx={{
          flex: 1,
          minHeight: 0
        }}>
        {selectedTab === 0 ? (
          <ExpensesTab
            expenses={expenses}
            participants={group.participants}
            onExpenseClick={(expenseId) => openForm(`/groups/${groupId}/expenses/${expenseId}`)}
            scrollRef={scrollRef}
          />
        ) : (
          <BalancesTab
            balances={balances}
            onBalanceClick={(participantId) => openForm(`/groups/${groupId}/balances/${participantId}`)}
            onMarkPaid={recordPaid}
            onUndoSettled={undoSettled}
          />
        )}
      </Box>

      {selectedTab === 0 ? (
        <Fab variant="extended" onClick={() => openForm(`/groups/${groupId}/expenses/new`)} sx={FAB_SX}>
          <AddIcon />
          {t('group_detail_add_expense')}
        </Fab>
      ) : (
        <Fab variant="extended" onClick={() => openForm(`/groups/${groupId}/balances/receipt`)} sx={FAB_SX}>
          <ReceiptLongOutlinedIcon />
          {t('balances_receipt')}
        </Fab>
      )}

      <WhoAreYouDialog
        participants={group.participants}
        open={showWhoAreYou}
        onConfirm={confirmMe}
        onDismiss={() => setMeAnswered(true)}
      />
      <Snackbar
        open={message !== null}
        autoHideDuration={2500}
        onClose={() => setMessage(null)}
        message={message}
      />
    </Box>
  );
}
