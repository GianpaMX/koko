package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.Settlement
import kotlinx.coroutines.flow.Flow

/** Where recorded settlements come from. Implemented outside the domain. */
interface SettlementRepository {
  /** Emits the settlements of every group this device lists, and again whenever any of them changes. */
  fun observeSettlements(): Flow<List<Settlement>>

  /** Emits the settlements of group [groupId] in the order they were recorded, and on every change. */
  fun observeSettlements(groupId: String): Flow<List<Settlement>>

  /** Stores a new settlement. */
  suspend fun createSettlement(settlement: Settlement)

  /** Removes the settlement with [id] from group [groupId]. */
  suspend fun deleteSettlement(groupId: String, id: String)
}
