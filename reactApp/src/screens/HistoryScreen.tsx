import { useEffect, useState } from 'react';
import { Box, Button, IconButton, Typography } from '@mui/material';
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import { LoadingState } from '../components';
import { dayOf, HistoryEntryRow, useFormatDay } from '../history';
import { useLive } from '../hooks';
import { useI18n } from '../i18n';
import { observeGroupHistory } from '../kmp/bridge';
import { C } from '../theme';
import type { GroupHistory, HistoryItem } from '../types';

const PAGE_SIZE = 50;

/** Keeps the order: entries waiting to sync come first, even if that puts an older day on top. */
function groupByDay(items: HistoryItem[]): { day: string; items: HistoryItem[] }[] {
  const days: { day: string; items: HistoryItem[] }[] = [];
  for (const item of items) {
    const day = dayOf(item);
    const last = days.at(-1);
    if (last?.day === day) last.items.push(item);
    else days.push({ day, items: [item] });
  }
  return days;
}

function HistoryList({
  history,
  onExpenseClick,
  onShowMore,
}: {
  history: GroupHistory;
  onExpenseClick: (expenseId: string) => void;
  onShowMore: () => void;
}) {
  const { t } = useI18n();
  const formatDay = useFormatDay();
  const { items, hasMore, isUpToDate, isLate, isOlderThanHistory } = history;
  return (
    <Box sx={{ width: '100%', maxWidth: 600, mx: 'auto', pb: 2 }}>
      {groupByDay(items).map(({ day, items: ofDay }) => (
        <Box component="section" key={ofDay[0].id}>
          <Typography
            component="h2"
            sx={{ px: 2, pt: 2, pb: 0.5, fontSize: 14, lineHeight: '20px', fontWeight: 500, color: C.primary }}
          >
            {formatDay(day)}
          </Typography>
          {ofDay.map((item) => {
            const { expenseId } = item;
            return (
              <HistoryEntryRow
                key={item.id}
                item={item}
                listedUnder={day}
                onClick={expenseId && item.hasExpense ? () => onExpenseClick(expenseId) : undefined}
              />
            );
          })}
        </Box>
      ))}
      {hasMore && (
        <Box
          sx={{
            display: "flex",
            justifyContent: "center",
            p: 1
          }}>
          <Button onClick={onShowMore}>{t('history_show_more')}</Button>
        </Box>
      )}
      {items.length === 0 && isUpToDate && (
        <Typography sx={{ px: 4, pt: 6, fontSize: 16, lineHeight: '24px', fontWeight: 500, textAlign: 'center' }}>
          {t('history_empty')}
        </Typography>
      )}
      {(isOlderThanHistory || isLate) && (
        <Typography
          sx={{ px: 4, pt: 2, fontSize: 14, lineHeight: '20px', textAlign: 'center', color: C.onSurfaceVariant }}
        >
          {t(isLate ? 'history_not_up_to_date' : 'history_incomplete')}
        </Typography>
      )}
    </Box>
  );
}

/** Who did what in a group, and when. */
export function HistoryScreen({
  groupId,
  onBack,
  onExpenseClick,
}: {
  groupId: string;
  onBack: () => void;
  onExpenseClick: (expenseId: string) => void;
}) {
  const { t } = useI18n();
  const [limit, setLimit] = useState(PAGE_SIZE);
  const { value, failed, retry } = useLive<GroupHistory | null>(
    (onValue, onError) => observeGroupHistory(groupId, limit, onValue, onError),
    [groupId, limit],
  );
  // Asking for more starts a new query; what was there stays until it answers.
  const [shown, setShown] = useState<GroupHistory>();
  useEffect(() => {
    if (value) setShown(value);
    if (value === null) onBack();
  }, [value, onBack]);

  return (
    <Box sx={{ height: '100%', display: 'flex', flexDirection: 'column', backgroundColor: C.surface }}>
      <Box
        sx={{
          display: "flex",
          alignItems: "center",
          height: 64,
          px: 0.5,
          gap: 0.5,
          flexShrink: 0
        }}>
        <IconButton aria-label={t('settings_back')} onClick={onBack}>
          <ArrowBackIcon />
        </IconButton>
        <Typography component="h1" noWrap sx={{ flex: 1, ml: 0.5, fontSize: 22, lineHeight: '28px', fontWeight: 500 }}>
          {t('history_title')}
        </Typography>
      </Box>
      <Box className="scroll" sx={{ flex: 1, minHeight: 0, overflowY: 'auto' }}>
        {shown && !failed ? (
          <HistoryList
            history={shown}
            onExpenseClick={onExpenseClick}
            onShowMore={() => setLimit((current) => current + PAGE_SIZE)}
          />
        ) : (
          <LoadingState failed={failed} onRetry={retry} />
        )}
      </Box>
    </Box>
  );
}
