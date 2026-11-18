package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupSummary
import kotlinx.coroutines.flow.Flow

/** Where groups come from. Implemented outside the domain (in-memory, database, network). */
interface GroupRepository {
  /** Emits every group with its total, and again whenever any of them changes. */
  fun observeGroupSummaries(): Flow<List<GroupSummary>>

  /** Stores a new group, which starts with nothing spent. */
  suspend fun createGroup(group: Group)
}
