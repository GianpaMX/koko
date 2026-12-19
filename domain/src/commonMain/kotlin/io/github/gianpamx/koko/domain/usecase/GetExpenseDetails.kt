package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** An expense with its group, as the Expense details screen needs it. */
data class ExpenseDetails(val group: Group, val expense: Expense)

/**
 * Emits an expense with its group, and again whenever either changes; null if the group or expense
 * doesn't exist, including once it has been deleted.
 */
class GetExpenseDetails(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
) {
  operator fun invoke(groupId: String, expenseId: String): Flow<ExpenseDetails?> {
    val group = groupRepository.observeGroup(groupId)
    return combine(group, expenseRepository.observeExpenses(groupId)) { found, expenses ->
      val expense = expenses.firstOrNull { it.id == expenseId } ?: return@combine null
      found?.let { ExpenseDetails(it, expense) }
    }.distinctUntilChanged()
  }
}
