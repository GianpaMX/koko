package io.github.gianpamx.koko.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.data.firestore.SettlementDocument
import io.github.gianpamx.koko.data.firestore.toDocument
import io.github.gianpamx.koko.data.firestore.toSettlement
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Settlements in [FirestoreCollections.Settlements]. Each one stores when it was recorded, so a group's
 * settlements come back in that order. The sort happens here, so Firestore needs no composite index.
 */
class FirestoreSettlementRepository(private val clock: Clock) : SettlementRepository {
  private val settlements get() = Firebase.firestore.collection(FirestoreCollections.Settlements)

  override fun observeSettlements(groupId: String): Flow<List<Settlement>> =
    settlements.where { "groupId" equalTo groupId }.snapshots.map { snapshot ->
      snapshot.documents
        .map { it.id to it.data<SettlementDocument>() }
        .sortedWith(compareBy({ it.second.createdAt }, { it.first }))
        .map { (id, document) -> document.toSettlement(id) }
    }

  override suspend fun createSettlement(settlement: Settlement) {
    settlements.document(settlement.id).set(settlement.toDocument(createdAt = clock.now().toEpochMilliseconds()))
  }

  override suspend fun deleteSettlement(id: String) {
    settlements.document(id).delete()
  }
}
