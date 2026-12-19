import { useEffect } from 'react';
import { IconButton } from '@mui/material';
import EditOutlinedIcon from '@mui/icons-material/EditOutlined';
import { ExpenseIconGlyph, IconTile, LoadingState } from '../components';
import { formatWeekdayMonthDay } from '../currencies';
import { useLive } from '../hooks';
import { useI18n } from '../i18n';
import { observeExpenseDetails, splitEqually } from '../kmp/bridge';
import {
  ReceiptDivider,
  ReceiptHeader,
  ReceiptLine,
  ReceiptScreen,
  ReceiptSection,
  ReceiptTotal,
  ReceiptTotalDivider,
} from '../receipt';
import { useFormatMoney } from '../settings';
import { C } from '../theme';
import type { ExpenseDetails } from '../types';

function ExpenseReceipt({ details }: { details: ExpenseDetails }) {
  const formatMoney = useFormatMoney();
  const { t, tn, ta } = useI18n();
  const { group, expense } = details;
  const { currency } = expense.total;
  const participantsById = new Map(group.participants.map((participant) => [participant.id, participant]));
  const shares = splitEqually(expense.total.minorUnits, expense.beneficiaryIds.length);
  // An expense can arrive before a participant who just joined, so one may be missing for a moment.
  const line = (participantId: string, minorUnits: number) => {
    const participant = participantsById.get(participantId);
    if (!participant) return null;
    return (
      <ReceiptLine
        key={participantId}
        label={participant.name}
        amount={formatMoney(minorUnits, currency)}
        participant={participant}
      />
    );
  };

  return (
    <>
      <ReceiptHeader
        picture={
          <IconTile containerColor={C.secondaryContainer} contentColor={C.onSecondaryContainer} size={52} iconSize={28}>
            <ExpenseIconGlyph icon={expense.icon} />
          </IconTile>
        }
        title={expense.name}
        subtitle={formatWeekdayMonthDay(expense.date, ta('weekdays_short'), ta('months_short'))}
      />
      <ReceiptDivider />
      <ReceiptSection title={t('expense_form_paid_by')}>
        {expense.payers.map((payer) => line(payer.participantId, payer.amount.minorUnits))}
      </ReceiptSection>
      <ReceiptDivider />
      <ReceiptSection
        title={t('expense_details_split_between')}
        note={tn('expense_form_split_between', shares.length, shares.length)}
      >
        {expense.beneficiaryIds.map((id, index) => line(id, shares[index]))}
      </ReceiptSection>
      <ReceiptTotalDivider />
      <ReceiptTotal label={t('expense_details_total')} amount={formatMoney(expense.total.minorUnits, currency)} />
    </>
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
  const { value: details, failed, retry } = useLive<ExpenseDetails | null>(
    (onValue, onError) => observeExpenseDetails(groupId, expenseId, onValue, onError),
    [groupId, expenseId],
  );

  useEffect(() => {
    if (details === null) onBack();
  }, [details, onBack]);

  if (details === undefined) return <LoadingState failed={failed} onRetry={retry} />;
  if (details === null) return null;

  return (
    <ReceiptScreen
      title={t('expense_details_title')}
      shareLabel={t('expense_details_share')}
      shareName={details.expense.name}
      isPending={details.expense.syncStatus === 'Pending'}
      onBack={onBack}
      actions={
        <IconButton aria-label={t('edit_expense_title')} onClick={onEdit}>
          <EditOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
        </IconButton>
      }
      receipt={() => <ExpenseReceipt details={details} />}
    />
  );
}
