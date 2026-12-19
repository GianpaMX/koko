import { useEffect } from 'react';
import { GroupIconGlyph, IconTile, LoadingState } from '../components';
import { firstNameOf } from '../currencies';
import { useLive } from '../hooks';
import { useI18n } from '../i18n';
import { observeGroupBalances } from '../kmp/bridge';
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
import type { GroupBalances, Money } from '../types';

function Receipt({ balances: { group, balances, settleUp, total } }: { balances: GroupBalances }) {
  const formatMoney = useFormatMoney();
  const { t, tn } = useI18n();
  const money = (amount: Money) => formatMoney(amount.minorUnits, amount.currency);
  const byId = new Map(group.participants.map((participant) => [participant.id, participant]));
  const settledCount = settleUp.filter((item) => item.isSettled).length;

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
      <ReceiptSection title={t('balances_who_paid_what')}>
        {balances.map(({ participantId, paid, spent, net }) => {
          const participant = byId.get(participantId);
          return (
            participant && (
              <ReceiptLine
                key={participantId}
                participant={participant}
                label={participant.name}
                detail={t('balances_paid_spent', money(paid), money(spent))}
                amount={net.minorUnits > 0 ? t('balances_net_positive', money(net)) : money(net)}
                amountColor={net.minorUnits < 0 ? C.error : undefined}
              />
            )
          );
        })}
      </ReceiptSection>
      <ReceiptDivider />
      <ReceiptSection
        title={t('balances_how_to_settle_up')}
        note={
          settleUp.length === 0 ? t('balances_all_settled') : t('balances_settled_count', settledCount, settleUp.length)
        }
      >
        {settleUp.map(({ fromId, toId, amount, settlementId, isSettled }) => {
          const from = byId.get(fromId);
          const to = byId.get(toId);
          return (
            from &&
            to && (
              <ReceiptLine
                key={settlementId ?? `${fromId} ${toId}`}
                label={t('balances_pays', firstNameOf(from.name), firstNameOf(to.name))}
                detail={isSettled ? t('balances_settled_button') : undefined}
                amount={money(amount)}
              />
            )
          );
        })}
      </ReceiptSection>
      <ReceiptTotalDivider />
      <ReceiptTotal label={t('group_total_spent')} amount={money(total)} />
    </>
  );
}

/** Where everyone in a group stands and the payments that even it out, as a receipt. */
export function BalancesReceiptScreen({ groupId, onBack }: { groupId: string; onBack: () => void }) {
  const { t } = useI18n();
  const { value: balances, failed, retry } = useLive<GroupBalances | null>(
    (onValue, onError) => observeGroupBalances(groupId, onValue, onError),
    [groupId],
  );

  useEffect(() => {
    if (balances === null) onBack();
  }, [balances, onBack]);

  if (balances === undefined) return <LoadingState failed={failed} onRetry={retry} />;
  if (balances === null) return null;

  return (
    <ReceiptScreen
      title={t('balances_receipt_title')}
      shareLabel={t('balances_receipt_share')}
      shareName={balances.group.name}
      isPending={balances.syncStatus === 'Pending'}
      onBack={onBack}
      receipt={() => <Receipt balances={balances} />}
    />
  );
}
