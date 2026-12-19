package io.github.gianpamx.koko.domain

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Keeps expenses in memory; tests change [expenses] to make it emit again. */
class FakeExpenseRepository(expenses: List<Expense> = emptyList()) : ExpenseRepository {
  val expenses = MutableStateFlow(expenses)

  /** What the writes went down as in the history, oldest first. */
  val events = mutableListOf<ActivityEvent>()

  override fun observeExpenses() = expenses

  override fun observeExpenses(groupId: String) =
    expenses.map { all -> all.filter { it.groupId == groupId } }

  override suspend fun getExpense(groupId: String, id: String): Expense? =
    expenses.value.firstOrNull { it.groupId == groupId && it.id == id }

  override suspend fun createExpense(expense: Expense, event: ActivityEvent) {
    events += event
    expenses.update { it + expense }
  }

  override suspend fun updateExpense(expense: Expense, event: ActivityEvent?) {
    event?.let { events += it }
    expenses.update { all -> all.map { if (it.id == expense.id) expense else it } }
  }

  override suspend fun deleteExpense(groupId: String, id: String, event: ActivityEvent) {
    events += event
    expenses.update { all -> all.filterNot { it.groupId == groupId && it.id == id } }
  }
}
