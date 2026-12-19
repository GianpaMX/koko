package io.github.gianpamx.koko.domain

import io.github.gianpamx.koko.domain.entity.ActivityEntry
import io.github.gianpamx.koko.domain.entity.ActivityLog
import io.github.gianpamx.koko.domain.repository.ActivityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Serves [entries] (newest first) whatever the group; tests change them to make it emit again. */
class FakeActivityRepository(entries: List<ActivityEntry> = emptyList()) : ActivityRepository {
  val entries = MutableStateFlow(entries)
  val isUpToDate = MutableStateFlow(true)

  override fun observeActivity(groupId: String, limit: Int) =
    combine(entries, isUpToDate) { entries, isUpToDate -> ActivityLog(entries.take(limit), isUpToDate) }

  override fun observeExpenseActivity(groupId: String, expenseId: String) =
    entries.map { all -> all.filter { it.event.expenseId == expenseId } }
}
