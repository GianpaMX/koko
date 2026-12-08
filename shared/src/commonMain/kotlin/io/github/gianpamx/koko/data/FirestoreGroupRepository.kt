package io.github.gianpamx.koko.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.firestore
import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.data.firestore.FirestoreWrites
import io.github.gianpamx.koko.data.firestore.GroupDocument
import io.github.gianpamx.koko.data.firestore.ParticipantDocument
import io.github.gianpamx.koko.data.firestore.groupsFrom
import io.github.gianpamx.koko.data.firestore.observeByIds
import io.github.gianpamx.koko.data.firestore.syncStatus
import io.github.gianpamx.koko.data.firestore.toDocument
import io.github.gianpamx.koko.data.firestore.toGroup
import io.github.gianpamx.koko.data.firestore.toParticipant
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import kotlin.time.Clock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Groups in [FirestoreCollections.Groups], their participants in [FirestoreCollections.Participants].
 * The device lists the groups [meParticipantRepository] has a "me" for, and puts that "me" on them.
 * Firestore is looked up on each call, so building this needs no initialized Firebase. Reads come
 * from the cache when it has the documents and writes don't wait for the server, so it works offline.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreGroupRepository(
  private val meParticipantRepository: MeParticipantRepository,
  private val clock: Clock,
  private val writes: FirestoreWrites,
) : GroupRepository {
  private val groups get() = Firebase.firestore.collection(FirestoreCollections.Groups)
  private val participants get() = Firebase.firestore.collection(FirestoreCollections.Participants)

  override fun observeGroups(): Flow<List<Group>> =
    meParticipantRepository.observeMeParticipantIds().flatMapLatest { meIds ->
      observeByIds(groups, meIds.keys)
        .map { snapshots -> snapshots.map { it.id to it.data<GroupDocument>() } to snapshots.pendingIds() }
        // Metadata-only changes (e.g. leaving the cache) don't restart the participants' listener.
        .distinctUntilChanged()
        .flatMapLatest { (documents, pendingGroupIds) ->
          val participantIds = documents.flatMap { (_, document) -> document.participantIds }
          observeByIds(participants, participantIds).map { participantSnapshots ->
            groupsFrom(documents, participantSnapshots.toParticipants(), meIds, pendingGroupIds + participantSnapshots.pendingIds())
          }
        }
        .distinctUntilChanged()
    }

  override fun observeGroup(id: String): Flow<Group?> =
    groups.document(id).snapshots(includeMetadataChanges = true)
      .map { snapshot -> snapshot.takeIf { it.exists }?.let { it.data<GroupDocument>() to it.syncStatus } }
      // Metadata-only changes (e.g. leaving the cache) don't restart the participants' listener.
      .distinctUntilChanged()
      .flatMapLatest { found ->
        val (document, groupStatus) = found ?: return@flatMapLatest flowOf(null)
        combine(
          observeByIds(participants, document.participantIds),
          // The "me" too, so the group shows who you are as soon as you say.
          meParticipantRepository.observeMeParticipantIds().map { it[id] }.distinctUntilChanged(),
        ) { participantSnapshots, meId ->
          val pending = groupStatus == SyncStatus.Pending || participantSnapshots.pendingIds().isNotEmpty()
          document.toGroup(id, participantSnapshots.toParticipants(), meId, if (pending) SyncStatus.Pending else SyncStatus.Synced)
        }
      }
      .distinctUntilChanged()

  override suspend fun getGroup(id: String): Group? {
    val snapshot = groups.document(id).snapshots.first()
    if (!snapshot.exists) return null
    val document = snapshot.data<GroupDocument>()
    val participantSnapshots = observeByIds(participants, document.participantIds).first()
    val pending = snapshot.syncStatus == SyncStatus.Pending || participantSnapshots.pendingIds().isNotEmpty()
    return document.toGroup(
      id,
      participantSnapshots.toParticipants(),
      meParticipantRepository.getMeParticipantId(id),
      if (pending) SyncStatus.Pending else SyncStatus.Synced,
    )
  }

  override suspend fun createGroup(group: Group) {
    val batch = Firebase.firestore.batch()
    batch.set(groups.document(group.id), group.toDocument(createdAt = clock.now().toEpochMilliseconds()))
    group.participants.forEach { batch.set(participants.document(it.id), it.toDocument()) }
    writes.write { batch.commit() }
  }

  override suspend fun updateGroup(group: Group) {
    val old = groups.document(group.id).snapshots.first().takeIf { it.exists }?.data<GroupDocument>()
    val createdAt = old?.createdAt ?: clock.now().toEpochMilliseconds()
    val batch = Firebase.firestore.batch()
    batch.set(groups.document(group.id), group.toDocument(createdAt))
    group.participants.forEach { batch.set(participants.document(it.id), it.toDocument()) }
    // UpdateGroup only lets participants without expenses or settlements go.
    val removed = old?.participantIds.orEmpty() - group.participants.map { it.id }.toSet()
    removed.forEach { batch.delete(participants.document(it)) }
    writes.write { batch.commit() }
  }

  override suspend fun addParticipant(groupId: String, participant: Participant) {
    val batch = Firebase.firestore.batch()
    batch.set(participants.document(participant.id), participant.toDocument())
    // arrayUnion rather than rewriting the group, so it keeps what others changed meanwhile.
    batch.updateFields(groups.document(groupId)) { "participantIds" to FieldValue.arrayUnion(participant.id) }
    writes.write { batch.commit() }
  }

  private fun List<DocumentSnapshot>.pendingIds(): Set<String> =
    filter { it.syncStatus == SyncStatus.Pending }.mapTo(mutableSetOf()) { it.id }

  private fun List<DocumentSnapshot>.toParticipants(): Map<String, Participant> =
    associate { it.id to it.data<ParticipantDocument>().toParticipant(it.id) }
}
