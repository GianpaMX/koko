package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.Settlement
import kotlinx.coroutines.flow.Flow

/** Where recorded settlements come from. Implemented outside the domain. */
interface SettlementRepository {
  /** Emits the settlements of group [groupId] in the order they were recorded, and on every change. */
  fun observeSettlements(groupId: String): Flow<List<Settlement>>

  /** Stores a new settlement. */
  suspend fun createSettlement(settlement: Settlement)

  /** Removes the settlement with [id]. */
  suspend fun deleteSettlement(id: String)

  /** Removes every settlement of group [groupId]. */
  suspend fun deleteSettlements(groupId: String)
}
