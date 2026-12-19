import { useEffect } from 'react';
import { GroupIconGlyph, IconTile, LoadingState } from '../components';
import { useLive } from '../hooks';
import { useI18n } from '../i18n';
import { useFormatDate } from '../i18n/dates';
import { observeGroupReceipt } from '../kmp/bridge';
import {
  ReceiptDivider,
  ReceiptHeader,
  ReceiptLine,
  ReceiptNote,
  ReceiptScreen,
  ReceiptSection,
  ReceiptTotal,
  ReceiptTotalDivider,
} from '../receipt';
import { useFormatMoney } from '../settings';
import type { Expense, GroupReceipt, Money } from '../types';

function Receipt({
  receipt,
  onExpenseClick,
}: {
  receipt: GroupReceipt;
  /** Unset in the shared image, where nothing can be clicked. */
  onExpenseClick?: (expenseId: string) => void;
}) {
  const formatMoney = useFormatMoney();
  const { weekdayDate } = useFormatDate();
  const { t, tn } = useI18n();
  const { group, expenses, total } = receipt;
  const money = (amount: Money) => formatMoney(amount.minorUnits, amount.currency);
  // An expense can arrive before a participant who just joined, so one may be missing for a moment.
  const initials = new Map(group.participants.map((participant) => [participant.id, participant.initials]));
  const initialsOf = (ids: string[]) => ids.flatMap((id) => initials.get(id) ?? []).join(t('list_separator'));
  const isForEveryone = ({ beneficiaryIds }: Expense) => group.participants.every(({ id }) => beneficiaryIds.includes(id));

  return (
    <>
      <ReceiptHeader
        picture={
          <IconTile size={52} iconSize={28}>
            <GroupIconGlyph icon={group.icon} />
          </IconTile>
        }
        title={group.name}
        description={group.description.trim() || undefined}
        subtitle={tn('participants_count', group.participants.length, group.participants.length)}
      />
      <ReceiptDivider />
      {expenses.length === 0 ? (
        <ReceiptNote>{t('group_detail_no_expenses')}</ReceiptNote>
      ) : (
        <ReceiptSection title={t('group_detail_tab_expenses')}>
          {expenses.map((expense) => (
            <ReceiptLine
              key={expense.id}
              label={expense.name}
              detail={t(
                'group_receipt_expense',
                weekdayDate(expense.date),
                initialsOf(expense.payers.map(({ participantId }) => participantId)),
                isForEveryone(expense) ? t('group_receipt_for_all') : initialsOf(expense.beneficiaryIds),
              )}
              amount={money(expense.total)}
              onClick={onExpenseClick && (() => onExpenseClick(expense.id))}
            />
          ))}
        </ReceiptSection>
      )}
      <ReceiptTotalDivider />
      <ReceiptTotal label={t('expense_details_total')} amount={money(total)} />
    </>
  );
}

/** Everything a group has spent, as a receipt. */
export function GroupReceiptScreen({
  groupId,
  onBack,
  onExpenseClick,
}: {
  groupId: string;
  onBack: () => void;
  onExpenseClick: (expenseId: string) => void;
}) {
  const { t } = useI18n();
  const { value: receipt, failed, retry } = useLive<GroupReceipt | null>(
    (onValue, onError) => observeGroupReceipt(groupId, onValue, onError),
    [groupId],
  );

  useEffect(() => {
    if (receipt === null) onBack();
  }, [receipt, onBack]);

  if (receipt === undefined) return <LoadingState failed={failed} onRetry={retry} />;
  if (receipt === null) return null;

  return (
    <ReceiptScreen
      title={t('group_receipt_title')}
      shareLabel={t('group_receipt_share')}
      shareName={receipt.group.name}
      isPending={receipt.syncStatus === 'Pending'}
      onBack={onBack}
      receipt={(interactive) => <Receipt receipt={receipt} onExpenseClick={interactive ? onExpenseClick : undefined} />}
    />
  );
}
