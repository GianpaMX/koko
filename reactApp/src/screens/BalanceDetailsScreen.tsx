import { useEffect } from 'react';
import { Box } from '@mui/material';
import { LoadingState, ParticipantAvatar } from '../components';
import { useLive } from '../hooks';
import { useI18n } from '../i18n';
import { useFormatDate } from '../i18n/dates';
import { observeBalanceDetails } from '../kmp/bridge';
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
import { C } from '../theme';
import type { BalanceDetails, BalanceExpense } from '../types';

function BalanceReceipt({
  details,
  onExpenseClick,
}: {
  details: BalanceDetails;
  /** Unset in the shared image, where nothing can be clicked. */
  onExpenseClick?: (expenseId: string) => void;
}) {
  const formatMoney = useFormatMoney();
  const { weekdayDate } = useFormatDate();
  const { t } = useI18n();
  const { group, participant, balance, paid, shares, settled } = details;
  const money = (minorUnits: number) => formatMoney(minorUnits, group.currency);
  const net = balance.net.minorUnits;
  // A payment can arrive before a participant who just joined, so one may be missing for a moment.
  const payments = details.payments.flatMap((payment) => {
    const other = group.participants.find(({ id }) => id === payment.otherId);
    return other ? [{ ...payment, other }] : [];
  });
  const expenseLine = ({ expense, amount }: BalanceExpense, detail: string) => (
    <ReceiptLine
      key={expense.id}
      label={expense.name}
      detail={detail}
      amount={money(amount.minorUnits)}
      onClick={onExpenseClick && (() => onExpenseClick(expense.id))}
    />
  );
  const dateOf = ({ expense }: BalanceExpense) => weekdayDate(expense.date);

  return (
    <>
      <ReceiptHeader
        picture={
          <ParticipantAvatar initials={participant.initials} color={participant.color} size={52} borderWidth={0} />
        }
        title={participant.name}
        subtitle={group.name}
      />
      {paid.length > 0 && (
        <>
          <ReceiptDivider />
          <ReceiptSection title={t('balance_details_paid')}>
            {paid.map((line) => expenseLine(line, dateOf(line)))}
            <ReceiptLine label={t('balance_details_total_paid')} amount={money(balance.paid.minorUnits)} isSubtotal />
          </ReceiptSection>
        </>
      )}
      {shares.length > 0 && (
        <>
          <ReceiptDivider />
          <ReceiptSection title={t('balance_details_their_share')}>
            {shares.map((line) =>
              expenseLine(line, t('balance_details_one_of', line.expense.beneficiaryIds.length, dateOf(line))),
            )}
            <ReceiptLine label={t('balance_details_total_share')} amount={money(balance.spent.minorUnits)} isSubtotal />
          </ReceiptSection>
        </>
      )}
      {payments.length > 0 && (
        <>
          <ReceiptDivider />
          <ReceiptSection title={t('balance_details_payments')}>
            {payments.map(({ settlementId, other, amount }) => (
              <ReceiptLine
                key={settlementId}
                label={t(
                  amount.minorUnits > 0 ? 'balance_details_paid_to' : 'balance_details_received_from',
                  other.name,
                )}
                amount={money(amount.minorUnits)}
              />
            ))}
          </ReceiptSection>
        </>
      )}
      {paid.length + shares.length + payments.length === 0 && (
        <>
          <ReceiptDivider />
          <ReceiptNote>{t('balance_details_empty')}</ReceiptNote>
        </>
      )}
      <ReceiptTotalDivider />
      <Box
        sx={{
          display: "flex",
          flexDirection: "column",
          gap: "8px"
        }}>
        <ReceiptLine label={t('balance_details_paid')} amount={money(balance.paid.minorUnits)} />
        {/* 0 - x rather than -x, which would be "-0" for nothing. */}
        <ReceiptLine label={t('balance_details_share')} amount={money(0 - balance.spent.minorUnits)} />
        {payments.length > 0 && (
          <ReceiptLine label={t('balance_details_payments')} amount={money(settled.minorUnits)} />
        )}
        <ReceiptTotal
          label={t(net > 0 ? 'balances_gets_back' : net < 0 ? 'balances_owes' : 'balances_settled')}
          amount={net > 0 ? t('balances_net_positive', money(net)) : money(net)}
          color={net < 0 ? C.error : C.onSurface}
        />
      </Box>
    </>
  );
}

/** Where someone's balance comes from, as a receipt. */
export function BalanceDetailsScreen({
  groupId,
  participantId,
  onBack,
  onExpenseClick,
}: {
  groupId: string;
  participantId: string;
  onBack: () => void;
  onExpenseClick: (expenseId: string) => void;
}) {
  const { t } = useI18n();
  const { value: details, failed, retry } = useLive<BalanceDetails | null>(
    (onValue, onError) => observeBalanceDetails(groupId, participantId, onValue, onError),
    [groupId, participantId],
  );

  useEffect(() => {
    if (details === null) onBack();
  }, [details, onBack]);

  if (details === undefined) return <LoadingState failed={failed} onRetry={retry} />;
  if (details === null) return null;

  return (
    <ReceiptScreen
      title={t('balance_details_title')}
      shareLabel={t('balance_details_share_receipt')}
      shareName={details.participant.name}
      isPending={details.syncStatus === 'Pending'}
      onBack={onBack}
      receipt={(interactive) => (
        <BalanceReceipt details={details} onExpenseClick={interactive ? onExpenseClick : undefined} />
      )}
    />
  );
}
