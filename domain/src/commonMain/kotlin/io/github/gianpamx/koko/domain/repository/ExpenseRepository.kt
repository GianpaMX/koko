package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.Expense
import kotlinx.coroutines.flow.Flow

/** Where expenses come from. Implemented outside the domain. */
interface ExpenseRepository {
  /** Emits the expenses of every group this device lists, and again whenever any of them changes. */
  fun observeExpenses(): Flow<List<Expense>>

  /** Emits the expenses of group [groupId], and again whenever they change. */
  fun observeExpenses(groupId: String): Flow<List<Expense>>

  /** The expense with [id] in group [groupId], or null if there's none. */
  suspend fun getExpense(groupId: String, id: String): Expense?

  /** Stores a new expense. */
  suspend fun createExpense(expense: Expense)

  /** Replaces the stored expense that has the same id. */
  suspend fun updateExpense(expense: Expense)

  /** Removes the expense with [id] from group [groupId]. */
  suspend fun deleteExpense(groupId: String, id: String)
}
