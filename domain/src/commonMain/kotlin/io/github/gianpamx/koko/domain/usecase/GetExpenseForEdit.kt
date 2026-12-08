package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository

/** An expense as the Edit expense form needs it: with its group's participants and currency. */
data class EditableExpense(val group: Group, val expense: Expense)

/** Loads an expense for editing, or null if it (or its group) doesn't exist. */
class GetExpenseForEdit(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
) {
  suspend operator fun invoke(groupId: String, expenseId: String): EditableExpense? {
    val expense = expenseRepository.getExpense(groupId, expenseId) ?: return null
    val group = groupRepository.getGroup(groupId) ?: return null
    return EditableExpense(group, expense)
  }
}
