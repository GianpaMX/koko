package io.github.gianpamx.koko.domain

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Keeps settlements in memory; tests change [settlements] to make it emit again. */
class FakeSettlementRepository(settlements: List<Settlement> = emptyList()) : SettlementRepository {
  val settlements = MutableStateFlow(settlements)

  /** What the writes went down as in the history, oldest first. */
  val events = mutableListOf<ActivityEvent>()

  override fun observeSettlements() = settlements

  override fun observeSettlements(groupId: String) =
    settlements.map { all -> all.filter { it.groupId == groupId } }

  override suspend fun createSettlement(settlement: Settlement, event: ActivityEvent) {
    events += event
    settlements.update { it + settlement }
  }

  override suspend fun deleteSettlement(groupId: String, id: String, event: ActivityEvent) {
    events += event
    settlements.update { all -> all.filterNot { it.groupId == groupId && it.id == id } }
  }
}
