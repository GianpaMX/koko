package io.github.gianpamx.koko.domain.entity

/**
 * Where a participant stands in a group. [paid] and [spent] (their share) come from expenses only;
 * [net] also counts settlements: positive means they get money back, negative that they owe.
 */
data class Balance(val participantId: String, val paid: Money, val spent: Money, val net: Money)

/** A payment that would settle debts: [fromId] pays [toId] [amount]. */
data class Transfer(val fromId: String, val toId: String, val amount: Money)

/**
 * Every participant's balance, in the group's order. Shares split each expense with
 * [Money.splitEqually] over its beneficiaries, so the nets always add up to exactly zero.
 */
fun Group.balances(expenses: Iterable<Expense>, settlements: Iterable<Settlement>): List<Balance> {
  val paid = mutableMapOf<String, Long>()
  val spent = mutableMapOf<String, Long>()
  val settled = mutableMapOf<String, Long>()
  expenses.forEach { expense ->
    expense.payers.forEach { paid[it.participantId] = (paid[it.participantId] ?: 0) + it.amount.minorUnits }
    expense.beneficiaryIds.zip(expense.total.splitEqually(expense.beneficiaryIds.size)).forEach { (id, share) ->
      spent[id] = (spent[id] ?: 0) + share.minorUnits
    }
  }
  settlements.forEach {
    settled[it.fromId] = (settled[it.fromId] ?: 0) + it.amount.minorUnits
    settled[it.toId] = (settled[it.toId] ?: 0) - it.amount.minorUnits
  }
  return participants.map { participant ->
    val id = participant.id
    val paidUnits = paid[id] ?: 0
    val spentUnits = spent[id] ?: 0
    Balance(
      participantId = id,
      paid = Money(paidUnits, currency),
      spent = Money(spentUnits, currency),
      net = Money(paidUnits - spentUnits + (settled[id] ?: 0), currency),
    )
  }
}

/**
 * The payments that settle these balances: each debtor, in order, pays the creditors in order until
 * one of the two is even. This takes at most one payment fewer than there are people out of balance.
 */
fun List<Balance>.settleUp(): List<Transfer> {
  val currency = firstOrNull()?.net?.currency ?: return emptyList()
  val debtors = filter { it.net.minorUnits < 0 }.map { it.participantId to -it.net.minorUnits }.toMutableList()
  val creditors = filter { it.net.minorUnits > 0 }.map { it.participantId to it.net.minorUnits }.toMutableList()
  val transfers = mutableListOf<Transfer>()
  var d = 0
  var c = 0
  while (d < debtors.size && c < creditors.size) {
    val (debtor, owed) = debtors[d]
    val (creditor, due) = creditors[c]
    val amount = minOf(owed, due)
    transfers += Transfer(debtor, creditor, Money(amount, currency))
    debtors[d] = debtor to owed - amount
    creditors[c] = creditor to due - amount
    if (debtors[d].second == 0L) d++
    if (creditors[c].second == 0L) c++
  }
  return transfers
}
