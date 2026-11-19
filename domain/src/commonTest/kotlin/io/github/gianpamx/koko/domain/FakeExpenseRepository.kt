package io.github.gianpamx.koko.domain

import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Keeps expenses in memory; tests change [expenses] to make it emit again. */
class FakeExpenseRepository(expenses: List<Expense> = emptyList()) : ExpenseRepository {
  val expenses = MutableStateFlow(expenses)

  override fun observeExpenses() = expenses

  override fun observeExpenses(groupId: String) =
    expenses.map { all -> all.filter { it.groupId == groupId } }

  override suspend fun getExpense(id: String): Expense? = expenses.value.firstOrNull { it.id == id }

  override suspend fun createExpense(expense: Expense) {
    expenses.update { it + expense }
  }

  override suspend fun updateExpense(expense: Expense) {
    expenses.update { all -> all.map { if (it.id == expense.id) expense else it } }
  }

  override suspend fun deleteExpense(id: String) {
    expenses.update { all -> all.filterNot { it.id == id } }
  }

  override suspend fun deleteExpenses(groupId: String) {
    expenses.update { all -> all.filterNot { it.groupId == groupId } }
  }
}
