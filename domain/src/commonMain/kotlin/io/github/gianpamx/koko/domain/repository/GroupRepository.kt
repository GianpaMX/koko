package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupSummary
import kotlinx.coroutines.flow.Flow

/** Where groups come from. Implemented outside the domain (in-memory, database, network). */
interface GroupRepository {
  /** Emits every group with its total, and again whenever any of them changes. */
  fun observeGroupSummaries(): Flow<List<GroupSummary>>

  /** The group with [id], or null if there's none. */
  suspend fun getGroup(id: String): Group?

  /** Stores a new group, which starts with nothing spent. */
  suspend fun createGroup(group: Group)

  /** Replaces the stored group that has the same id. What was spent in it is kept. */
  suspend fun updateGroup(group: Group)

  /** Removes the group with [id] together with everything spent in it. */
  suspend fun deleteGroup(id: String)

  /** Ids of the participants of group [groupId] who paid for or share in at least one expense. */
  suspend fun getParticipantIdsWithExpenses(groupId: String): Set<String>
}
