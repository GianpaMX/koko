package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.Balance
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.entity.balances
import io.github.gianpamx.koko.domain.entity.combined
import io.github.gianpamx.koko.domain.entity.sum
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Where a participant's [balance] comes from: [paid] adds up to [Balance.paid], [shares] to
 * [Balance.spent], and paid − shares + [payments] to [Balance.net].
 */
data class BalanceDetails(
  val group: Group,
  val participant: Participant,
  val balance: Balance,
  /** What they put into each expense they paid for, oldest first. */
  val paid: List<BalanceExpense>,
  /** What their part of each expense costs them, oldest first. */
  val shares: List<BalanceExpense>,
  /** Recorded settlements they sent or received, in the order they were recorded. */
  val payments: List<BalancePayment>,
  /** Pending while any of the expenses or settlements here is. */
  val syncStatus: SyncStatus,
) {
  /** What the [payments] add to their net; negative if they received more than they sent. */
  val settled: Money get() = payments.map { it.amount }.sum(group.currency)
}

/** The [amount] of [expense] that counts towards someone's balance. */
data class BalanceExpense(val expense: Expense, val amount: Money)

/** A settlement with [otherId] as it moves someone's balance: positive if they sent it, negative if they got it. */
data class BalancePayment(val settlementId: String, val otherId: String, val amount: Money)

/**
 * A participant's balance with everything it's made of, emitted again whenever any of it changes.
 * Emits null if there's no such group, or nobody with that id in it.
 */
class GetBalanceDetails(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
  private val settlementRepository: SettlementRepository,
) {
  operator fun invoke(groupId: String, participantId: String): Flow<BalanceDetails?> = combine(
    groupRepository.observeGroup(groupId),
    expenseRepository.observeExpenses(groupId),
    settlementRepository.observeSettlements(groupId),
  ) { group, expenses, settlements -> group?.balanceDetails(participantId, expenses, settlements) }
    .distinctUntilChanged()
}

/** What [participantId]'s balance is made of, or null if they aren't in this group. */
fun Group.balanceDetails(
  participantId: String,
  expenses: List<Expense>,
  settlements: List<Settlement>,
): BalanceDetails? {
  val participant = participants.firstOrNull { it.id == participantId } ?: return null
  val involved = expenses.filter { participantId in it.participantIds }.sortedBy { it.date }
  val settled = settlements.filter { it.fromId == participantId || it.toId == participantId }
  return BalanceDetails(
    group = this,
    participant = participant,
    balance = balances(expenses, settlements).first { it.participantId == participantId },
    paid = involved.linesOf { expense ->
      expense.payers.filter { it.participantId == participantId }.map { it.amount }
    },
    shares = involved.linesOf { expense ->
      expense.shares.filter { it.participantId == participantId }.map { it.amount }
    },
    payments = settled.map {
      if (it.fromId == participantId) {
        BalancePayment(it.id, it.toId, it.amount)
      } else {
        BalancePayment(it.id, it.fromId, -it.amount)
      }
    },
    syncStatus = (involved.map { it.syncStatus } + settled.map { it.syncStatus }).combined(),
  )
}

/** One line per expense [amounts] finds something in. */
private fun List<Expense>.linesOf(amounts: (Expense) -> List<Money>): List<BalanceExpense> = mapNotNull { expense ->
  amounts(expense).takeIf { it.isNotEmpty() }?.let { BalanceExpense(expense, it.reduce(Money::plus)) }
}
