package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.Expense
import kotlinx.coroutines.flow.Flow

/** Where expenses come from. Implemented outside the domain (in-memory, database, network). */
interface ExpenseRepository {
  /** Emits the expenses of every group, and again whenever any of them changes. */
  fun observeExpenses(): Flow<List<Expense>>

  /** Emits the expenses of group [groupId], and again whenever they change. */
  fun observeExpenses(groupId: String): Flow<List<Expense>>

  /** The expense with [id], or null if there's none. */
  suspend fun getExpense(id: String): Expense?

  /** Stores a new expense. */
  suspend fun createExpense(expense: Expense)

  /** Replaces the stored expense that has the same id. */
  suspend fun updateExpense(expense: Expense)

  /** Removes the expense with [id]. */
  suspend fun deleteExpense(id: String)

  /** Removes every expense of group [groupId]. */
  suspend fun deleteExpenses(groupId: String)
}
