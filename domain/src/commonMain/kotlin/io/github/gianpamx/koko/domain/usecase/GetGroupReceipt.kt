package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** Everything a group has spent. */
data class GroupReceipt(
  val group: Group,
  /** Oldest first. They add up to [total]. */
  val expenses: List<Expense>,
  val total: Money,
  /** Pending while the group or any of the expenses is. */
  val syncStatus: SyncStatus,
)

/**
 * A group's receipt, emitted again whenever the group or its expenses change.
 * Emits null if there's no group with that id.
 */
class GetGroupReceipt(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
) {
  operator fun invoke(groupId: String): Flow<GroupReceipt?> = combine(
    groupRepository.observeGroup(groupId),
    expenseRepository.observeExpenses(groupId),
  ) { group, expenses -> group?.receipt(expenses) }
    .distinctUntilChanged()
}

/** The receipt of this group; [expenses] must all be its own. */
fun Group.receipt(expenses: List<Expense>): GroupReceipt {
  val summary = GroupSummary.of(this, expenses)
  return GroupReceipt(
    group = this,
    expenses = expenses.sortedBy { it.date },
    total = summary.totalSpent,
    syncStatus = summary.syncStatus,
  )
}
