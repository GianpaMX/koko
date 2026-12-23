import { Box, ButtonBase, Typography } from '@mui/material';
import { ParticipantAvatar, SyncPendingIcon } from './components';
import { useI18n } from './i18n';
import { useFormatDate } from './i18n/dates';
import { useFormatMoney } from './settings';
import { C } from './theme';
import type { HistoryChange, HistoryItem, Money } from './types';

/** Apart by more than this, an entry says both when it was done and when it was synced. */
const SYNCED_LATER = 60 * 60 * 1000;

/** The local date, as YYYY-MM-DD. */
function isoDay(date: Date): string {
  const pad = (value: number) => String(value).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

/** When the others got it, if that was much later than when it was done: it was done offline. */
function syncedAt({ at, recordedAt }: HistoryItem): number | null {
  return recordedAt !== null && Math.abs(recordedAt - at) > SYNCED_LATER ? recordedAt : null;
}

/** The day it's listed under: the one the others got it, so nothing turns up unseen further down. */
export function dayOf(item: HistoryItem): string {
  return isoDay(new Date(syncedAt(item) ?? item.at));
}

/** Writes a YYYY-MM-DD day as "Today", "Yesterday" or "Fri, Nov 8, 2024". */
export function useFormatDay(): (day: string) => string {
  const { t } = useI18n();
  const { weekdayDate } = useFormatDate();
  const now = new Date();
  const today = isoDay(now);
  const yesterday = isoDay(new Date(now.getFullYear(), now.getMonth(), now.getDate() - 1));
  return (day) => {
    if (day === today) return t('history_today');
    if (day === yesterday) return t('history_yesterday');
    return weekdayDate(day);
  };
}

/** Who did what, and what changed, a line each. */
function useDescribe(): (item: HistoryItem, ofExpense: boolean) => { title: string; details: string[] } {
  const { t } = useI18n();
  const { weekdayDate } = useFormatDate();
  const formatMoney = useFormatMoney();
  const text = (value: string | null) => value || t('history_nothing');
  const person = (name: string | null | undefined) => name ?? t('history_someone');
  const money = (value: Money | null) => (value ? formatMoney(value.minorUnits, value.currency) : text(null));
  // As it's stored if it can't be read.
  const day = (value: string | null) => (value && /^\d{4}-\d{2}-\d{2}$/.test(value) ? weekdayDate(value) : text(value));

  const describeChange = (change: HistoryChange): string => {
    const { from, to } = change;
    switch (change.kind) {
      case 'Name':
        return t('history_change_name', text(from), text(to));
      case 'Description':
        return t('history_change_description', text(from), text(to));
      case 'Icon':
        return t('history_change_icon');
      case 'Currency':
        return t('history_change_currency', text(from), text(to));
      case 'Date':
        return t('history_change_date', day(from), day(to));
      case 'Total':
        return t('history_change_total', money(change.fromAmount), money(change.toAmount));
      case 'Payer':
        return t('history_change_payer', person(change.person), money(change.fromAmount), money(change.toAmount));
      case 'SplitAdded':
        return t('history_change_split_added', person(change.person));
      case 'SplitRemoved':
        return t('history_change_split_removed', person(change.person));
      case 'ParticipantAdded':
        return t('history_change_participant_added', person(change.person));
      case 'ParticipantRemoved':
        return t('history_change_participant_removed', person(change.person));
      case 'ParticipantRenamed':
        return t('history_change_participant_renamed', text(from), text(to));
      case 'Unknown':
        return t('history_change_unknown');
    }
  };

  const titleOf = (item: HistoryItem, who: string, ofExpense: boolean): string => {
    switch (item.type) {
      case 'ExpenseAdded':
        return ofExpense
          ? t('history_this_added', who)
          : t('history_expense_added', who, text(item.name), money(item.amount));
      case 'ExpenseChanged':
        return ofExpense ? t('history_this_changed', who) : t('history_expense_changed', who, text(item.name));
      case 'ExpenseDeleted':
        return ofExpense
          ? t('history_this_deleted', who)
          : t('history_expense_deleted', who, text(item.name), money(item.amount));
      case 'PaymentRecorded':
        return t('history_payment_recorded', who);
      case 'PaymentUndone':
        return t('history_payment_undone', who);
      case 'GroupCreated':
        return t('history_group_created', who);
      case 'GroupChanged':
        return t('history_group_changed', who);
      case 'Joined':
        return t('history_joined', who);
      case 'IdentityChanged':
        return t('history_identity_changed', who);
      case 'Left':
        return t('history_left', who);
      case 'MemberRemoved':
        return item.name === null
          ? t('history_member_removed_unknown', who)
          : t('history_member_removed', who, item.name);
      case 'LinkReset':
        return t('history_link_reset', who);
      case 'Unknown':
        return t('history_unknown', who);
    }
  };

  const detailsOf = (item: HistoryItem, who: string): string[] => {
    switch (item.type) {
      case 'PaymentRecorded':
      case 'PaymentUndone':
        return [t('history_payment', person(item.from), person(item.to), money(item.amount))];
      case 'IdentityChanged':
        return [t('history_change_who', person(item.from), who)];
      default:
        return item.changes.map(describeChange);
    }
  };

  return (item, ofExpense) => {
    const who = person(item.actor?.name);
    return { title: titleOf(item, who, ofExpense), details: detailsOf(item, who) };
  };
}

/**
 * One entry of a history. [listedUnder] is the day in the heading above it, which its times then
 * leave out; [ofExpense] is for the history of one expense, which it then doesn't name.
 */
export function HistoryEntryRow({
  item,
  listedUnder,
  ofExpense = false,
  onClick,
}: {
  item: HistoryItem;
  listedUnder?: string;
  ofExpense?: boolean;
  onClick?: () => void;
}) {
  const { t } = useI18n();
  const formatDay = useFormatDay();
  const { title, details } = useDescribe()(item, ofExpense);
  const formatTime = (millis: number) => {
    const date = new Date(millis);
    const time = new Intl.DateTimeFormat(undefined, { hour: 'numeric', minute: '2-digit' }).format(date);
    const day = isoDay(date);
    return day === listedUnder ? time : t('history_day_time', formatDay(day), time);
  };
  const synced = syncedAt(item);
  const done = formatTime(item.at);
  const when = (
    <Box
      sx={{
        display: "flex",
        alignItems: "center",
        gap: "6px",
        flexShrink: 0
      }}>
      {item.recordedAt === null && <SyncPendingIcon />}
      <Typography
        sx={{
          // Makes the text's baseline the box's, which the title lines up with, and not the icon's.
          alignSelf: 'baseline',
          fontSize: 12,
          lineHeight: '16px',
          color: C.onSurfaceVariant,
          fontVariantNumeric: 'tabular-nums',
        }}
      >
        {synced === null ? done : `${done} · ${t('history_synced', formatTime(synced))}`}
      </Typography>
    </Box>
  );
  const layout = {
    display: 'flex',
    alignItems: 'flex-start',
    gap: '12px',
    width: '100%',
    px: 2,
    py: '10px',
    textAlign: 'left',
  } as const;
  const content = (
    <>
      {item.actor ? (
        <ParticipantAvatar initials={item.actor.initials} color={item.actor.color} size={36} borderWidth={0} />
      ) : (
        <Box
          aria-hidden="true"
          sx={{
            width: 36,
            height: 36,
            flexShrink: 0,
            borderRadius: '50%',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontSize: 13,
            fontWeight: 600,
            backgroundColor: C.surfaceContainerHighest,
            color: C.onSurfaceVariant,
          }}
        >
          ?
        </Box>
      )}
      {/* 6px puts the middle of the first line of the title (24px) at the middle of the initials (36px). */}
      <Box
        sx={{
          flex: 1,
          minWidth: 0,
          pt: "6px",
          overflowWrap: 'anywhere'
        }}>
        <Box
          sx={{
            display: "flex",
            alignItems: "baseline",
            gap: "12px"
          }}>
          <Typography sx={{ flex: 1, minWidth: 0, fontSize: 16, lineHeight: '24px', color: C.onSurface }}>
            {title}
          </Typography>
          {/* With when it was synced it's too long to go beside the title. */}
          {synced === null && when}
        </Box>
        {details.map((detail, index) => (
          <Typography key={index} sx={{ fontSize: 14, lineHeight: '20px', color: C.onSurfaceVariant }}>
            {detail}
          </Typography>
        ))}
        {synced !== null && <Box sx={{
          mt: "2px"
        }}>{when}</Box>}
      </Box>
    </>
  );
  if (!onClick) return <Box sx={layout}>{content}</Box>;
  return (
    <ButtonBase component="div" onClick={onClick} sx={layout}>
      {content}
    </ButtonBase>
  );
}
