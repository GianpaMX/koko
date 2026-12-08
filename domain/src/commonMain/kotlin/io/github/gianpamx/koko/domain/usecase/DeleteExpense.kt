package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.ExpenseRepository

/** Deletes an expense; the group's total and balances drop it with it. */
class DeleteExpense(private val expenseRepository: ExpenseRepository) {
  suspend operator fun invoke(groupId: String, expenseId: String) = expenseRepository.deleteExpense(groupId, expenseId)
}
