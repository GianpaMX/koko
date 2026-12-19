package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.ActivityEntry
import io.github.gianpamx.koko.domain.entity.ActivityLog
import kotlinx.coroutines.flow.Flow

/**
 * Reads what has been done in a group, newest first. Entries are written by the other repositories
 * along with what they record, and never change. Implemented outside the domain.
 */
interface ActivityRepository {
  /** Emits the latest [limit] entries of group [groupId], and again whenever they change. */
  fun observeActivity(groupId: String, limit: Int): Flow<ActivityLog>

  /** Emits every entry about expense [expenseId] of group [groupId], and again whenever they change. */
  fun observeExpenseActivity(groupId: String, expenseId: String): Flow<List<ActivityEntry>>
}
