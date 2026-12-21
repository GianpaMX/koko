package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.Balance
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.entity.balances
import io.github.gianpamx.koko.domain.entity.money
import io.github.gianpamx.koko.domain.entity.settleUp
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** A group's balances and how to settle them. */
data class GroupBalances(
  val group: Group,
  /** One per participant, in the group's order. */
  val balances: List<Balance>,
  /**
   * Recorded settlements and the payments still suggested to even out what's left, ordered by who
   * pays and then who's paid (both in the group's order), so a row keeps its place once settled.
   */
  val settleUp: List<SettleUpItem>,
  /** What the group has spent. */
  val total: Money,
  /** Pending while anything in the group is. */
  val syncStatus: SyncStatus,
)

/** A payment in the settle-up list. [settlementId] is null while it's only a suggestion. */
data class SettleUpItem(
  val fromId: String,
  val toId: String,
  val amount: Money,
  val settlementId: String?,
) {
  val isSettled: Boolean get() = settlementId != null
}

/**
 * A group's balances, emitted again whenever the group, its expenses or its settlements change.
 * Emits null if there's no group with that id.
 */
class GetGroupBalances(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
  private val settlementRepository: SettlementRepository,
) {
  operator fun invoke(groupId: String): Flow<GroupBalances?> {
    // Any group, not only the ones this device lists: one opened from a link has no "me" yet.
    val group = groupRepository.observeGroup(groupId)
    return combine(
      group,
      expenseRepository.observeExpenses(groupId),
      settlementRepository.observeSettlements(groupId),
    ) { found, expenses, settlements ->
      found ?: return@combine null
      val balances = found.balances(expenses, settlements)
      val recorded = settlements.map { SettleUpItem(it.fromId, it.toId, found.money(it.minorUnits), it.id) }
      val suggested = balances.settleUp().map { SettleUpItem(it.fromId, it.toId, it.amount, null) }
      val order = found.participants.withIndex().associate { (index, participant) -> participant.id to index }
      // A stable sort: two settlements between the same people stay in the order they were recorded.
      val settleUp = (recorded + suggested).sortedWith(
        compareBy({ order[it.fromId] ?: Int.MAX_VALUE }, { order[it.toId] ?: Int.MAX_VALUE }),
      )
      val summary = GroupSummary.of(found, expenses, settlements)
      GroupBalances(found, balances, settleUp, summary.totalSpent, summary.syncStatus)
    }.distinctUntilChanged()
  }
}
