package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Expense
import kotlinx.coroutines.flow.Flow

/**
 * Where expenses come from. Implemented outside the domain. Every write
 * takes the [ActivityEvent] it goes down as in the group's history, stored along with it: both or
 * neither.
 */
interface ExpenseRepository {
  /** Emits the expenses of every group this device lists, and again whenever any of them changes. */
  fun observeExpenses(): Flow<List<Expense>>

  /** Emits the expenses of group [groupId], and again whenever they change. */
  fun observeExpenses(groupId: String): Flow<List<Expense>>

  /** The expense with [id] in group [groupId], or null if there's none. */
  suspend fun getExpense(groupId: String, id: String): Expense?

  /** Stores a new expense. */
  suspend fun createExpense(expense: Expense, event: ActivityEvent)

  /** Replaces the stored expense that has the same id. [event] is null if nothing changed. */
  suspend fun updateExpense(expense: Expense, event: ActivityEvent?)

  /** Removes the expense with [id] from group [groupId]. */
  suspend fun deleteExpense(groupId: String, id: String, event: ActivityEvent)
}
