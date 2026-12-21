package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository

/** Validates and stores a new expense, giving it an id. The rules are in [buildExpense]. */
class CreateExpense(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
  private val idGenerator: IdGenerator,
) {
  suspend operator fun invoke(draft: ExpenseDraft): Expense {
    val group = requireNotNull(groupRepository.getGroup(draft.groupId)) { "No such group" }
    val expense = group.buildExpense(idGenerator.newId(), draft)
    expenseRepository.createExpense(expense, ActivityEvent.expenseAdded(group, expense))
    return expense
  }
}
