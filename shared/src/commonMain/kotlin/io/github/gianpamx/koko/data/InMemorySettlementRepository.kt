package io.github.gianpamx.koko.data

import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Mock storage until persistence exists. Starts empty: nothing in the sample groups is settled. */
class InMemorySettlementRepository : SettlementRepository {
  private val settlements = MutableStateFlow(emptyList<Settlement>())

  override fun observeSettlements(groupId: String): Flow<List<Settlement>> =
    settlements.map { all -> all.filter { it.groupId == groupId } }

  override suspend fun createSettlement(settlement: Settlement) {
    settlements.update { it + settlement }
  }

  override suspend fun deleteSettlement(id: String) {
    settlements.update { all -> all.filterNot { it.id == id } }
  }

  override suspend fun deleteSettlements(groupId: String) {
    settlements.update { all -> all.filterNot { it.groupId == groupId } }
  }
}
