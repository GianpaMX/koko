package io.github.gianpamx.koko.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.data.firestore.FirestoreWrites
import io.github.gianpamx.koko.data.firestore.SettlementDocument
import io.github.gianpamx.koko.data.firestore.combineAll
import io.github.gianpamx.koko.data.firestore.groupCollection
import io.github.gianpamx.koko.data.firestore.whileDenied
import io.github.gianpamx.koko.data.firestore.snapshotsWithSyncStatus
import io.github.gianpamx.koko.data.firestore.syncStatus
import io.github.gianpamx.koko.data.firestore.toDocument
import io.github.gianpamx.koko.data.firestore.toSettlement
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import kotlin.time.Clock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * Settlements, in each group's [FirestoreCollections.Settlements] subcollection. Each one stores when
 * it was recorded, so a group's settlements come back in that order. The sort happens here, so
 * Firestore needs no index. Writes don't wait for the server, so it works offline. Every settlement
 * means those of the groups this device lists, the ones [meParticipantRepository] has a "me" for,
 * with one listener per group.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreSettlementRepository(
  private val meParticipantRepository: MeParticipantRepository,
  private val clock: Clock,
  private val writes: FirestoreWrites,
  private val activityLog: FirestoreActivityLog,
) : SettlementRepository {
  private fun settlementsOf(groupId: String) =
    Firebase.firestore.groupCollection(groupId, FirestoreCollections.Settlements)

  override fun observeSettlements(): Flow<List<Settlement>> =
    meParticipantRepository.observeMeParticipantIds().flatMapLatest { meIds ->
      combineAll(meIds.keys.sorted().map(::observeSettlements)).map { it.flatten() }
    }.distinctUntilChanged()

  override fun observeSettlements(groupId: String): Flow<List<Settlement>> =
    settlementsOf(groupId).snapshotsWithSyncStatus
      .map { it.documents.toSettlements() }
      // Not a member (any more): no settlements to show.
      .whileDenied(emptyList())
      .distinctUntilChanged()

  override suspend fun createSettlement(settlement: Settlement, event: ActivityEvent) {
    val document = settlement.toDocument(createdAt = clock.now().toEpochMilliseconds())
    val batch = Firebase.firestore.batch()
    batch.set(settlementsOf(settlement.groupId).document(settlement.id), document)
    activityLog.add(batch, settlement.groupId, event)
    writes.write { batch.commit() }
  }

  override suspend fun deleteSettlement(groupId: String, id: String, event: ActivityEvent) {
    val batch = Firebase.firestore.batch()
    batch.delete(settlementsOf(groupId).document(id))
    activityLog.add(batch, groupId, event)
    writes.write { batch.commit() }
  }

  private fun List<DocumentSnapshot>.toSettlements(): List<Settlement> =
    map { Triple(it.id, it.data<SettlementDocument>(), it.syncStatus) }
      .sortedWith(compareBy({ it.second.createdAt }, { it.first }))
      .map { (id, document, syncStatus) -> document.toSettlement(id, syncStatus) }
}
