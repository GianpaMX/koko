package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.Group
import kotlinx.coroutines.flow.Flow

/**
 * Where groups come from. Implemented outside the domain. It knows
 * nothing about expenses: totals and who has expenses come from [ExpenseRepository]. Each group's
 * [Group.meParticipantId] comes from [MeParticipantRepository], which is kept on the device.
 */
interface GroupRepository {
  /**
   * Emits every group this device lists (those it has a "me" for in [MeParticipantRepository]), and
   * again whenever any of them changes.
   */
  fun observeGroups(): Flow<List<Group>>

  /** The group with [id], or null if there's none. */
  suspend fun getGroup(id: String): Group?

  /** Stores a new group. */
  suspend fun createGroup(group: Group)

  /** Replaces the stored group that has the same id. */
  suspend fun updateGroup(group: Group)
}
