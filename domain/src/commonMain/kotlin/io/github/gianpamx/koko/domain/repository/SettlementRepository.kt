package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Settlement
import kotlinx.coroutines.flow.Flow

/**
 * Where recorded settlements come from. Implemented outside the domain. Every write
 * takes the [ActivityEvent] it goes down as in the group's history, stored along with it: both or
 * neither.
 */
interface SettlementRepository {
  /** Emits the settlements of every group this device lists, and again whenever any of them changes. */
  fun observeSettlements(): Flow<List<Settlement>>

  /** Emits the settlements of group [groupId] in the order they were recorded, and on every change. */
  fun observeSettlements(groupId: String): Flow<List<Settlement>>

  /** Stores a new settlement. */
  suspend fun createSettlement(settlement: Settlement, event: ActivityEvent)

  /** Removes the settlement with [id] from group [groupId]. */
  suspend fun deleteSettlement(groupId: String, id: String, event: ActivityEvent)
}
