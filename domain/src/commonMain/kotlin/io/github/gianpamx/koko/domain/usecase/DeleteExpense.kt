package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository

/** Deletes an expense; the group's total and balances drop it with it. */
class DeleteExpense(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
) {
  suspend operator fun invoke(groupId: String, expenseId: String) {
    val group = requireNotNull(groupRepository.getGroup(groupId)) { "No group $groupId" }
    // Someone else may have deleted it already.
    val expense = expenseRepository.getExpense(groupId, expenseId) ?: return
    expenseRepository.deleteExpense(groupId, expenseId, ActivityEvent.expenseDeleted(group, expense))
  }
}
