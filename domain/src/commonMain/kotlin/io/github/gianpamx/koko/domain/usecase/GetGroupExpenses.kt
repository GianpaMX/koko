package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The expenses of a group, oldest date first so the newest is last. Expenses on the same date keep
 * the repository's order.
 */
class GetGroupExpenses(private val expenseRepository: ExpenseRepository) {
  operator fun invoke(groupId: String): Flow<List<Expense>> =
    expenseRepository.observeExpenses(groupId).map { expenses ->
      expenses.sortedBy { it.date }
    }
}
