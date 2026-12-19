package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository

/**
 * Validates and stores the changes to an expense, keeping its id. It must exist and stay in its
 * group; otherwise the rules are the same as for a new one ([buildExpense]).
 */
class UpdateExpense(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
) {
  suspend operator fun invoke(groupId: String, expenseId: String, draft: ExpenseDraft): Expense {
    val stored = requireNotNull(expenseRepository.getExpense(groupId, expenseId)) { "No such expense" }
    require(draft.groupId == stored.groupId) { "An expense can't move to another group" }
    val group = requireNotNull(groupRepository.getGroup(stored.groupId)) { "No such group" }
    val expense = group.buildExpense(stored.id, draft)
    expenseRepository.updateExpense(expense, ActivityEvent.expenseChanged(group, stored, expense))
    return expense
  }
}
