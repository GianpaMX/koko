package io.github.gianpamx.koko.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.firestore
import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.data.firestore.FirestoreWrites
import io.github.gianpamx.koko.data.firestore.GroupDocument
import io.github.gianpamx.koko.data.firestore.GroupParts
import io.github.gianpamx.koko.data.firestore.ParticipantDocument
import io.github.gianpamx.koko.data.firestore.combineAll
import io.github.gianpamx.koko.data.firestore.groupCollection
import io.github.gianpamx.koko.data.firestore.groupsFrom
import io.github.gianpamx.koko.data.firestore.snapshotsWithSyncStatus
import io.github.gianpamx.koko.data.firestore.syncStatus
import io.github.gianpamx.koko.data.firestore.toDocument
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
 * Groups in [FirestoreCollections.Groups], each with its participants in its own
 * [FirestoreCollections.Participants] subcollection. The device lists the groups
 * [meParticipantRepository] has a "me" for, and puts that "me" on them. Groups can't be listed (see
 * firestore.rules), so each one is read by id, with a listener of its own. Firestore is looked up on
 * each call, so building this needs no initialized Firebase. Reads come from the cache when it has
 * the documents and writes don't wait for the server, so it works offline.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreGroupRepository(
  private val meParticipantRepository: MeParticipantRepository,
  private val clock: Clock,
  private val writes: FirestoreWrites,
) : GroupRepository {
  private val groups get() = Firebase.firestore.collection(FirestoreCollections.Groups)

  private fun participantsOf(groupId: String) =
    Firebase.firestore.groupCollection(groupId, FirestoreCollections.Participants)

  override fun observeGroups(): Flow<List<Group>> =
    meParticipantRepository.observeMeParticipantIds().flatMapLatest { meIds ->
      combineAll(meIds.keys.sorted().map(::observeGroupParts))
        // A group that's gone (or not reached yet) is left out.
        .map { parts -> groupsFrom(parts.filterNotNull(), meIds) }
    }.distinctUntilChanged()

  override fun observeGroup(id: String): Flow<Group?> =
    combine(
      observeGroupParts(id),
      // The "me" too, so the group shows who you are as soon as you say.
      meParticipantRepository.observeMeParticipantIds().map { it[id] }.distinctUntilChanged(),
    ) { parts, meId -> parts?.toGroup(meId) }
      .distinctUntilChanged()

  override suspend fun getGroup(id: String): Group? {
    val snapshot = groups.document(id).snapshots.first()
    if (!snapshot.exists) return null
    val participants = participantsOf(id).snapshots.first().documents
    return GroupParts(id, snapshot.data<GroupDocument>(), participants.toParticipants(), syncStatusOf(snapshot, participants))
      .toGroup(meParticipantRepository.getMeParticipantId(id))
  }

  override suspend fun createGroup(group: Group) {
    val batch = Firebase.firestore.batch()
    batch.set(groups.document(group.id), group.toDocument(createdAt = clock.now().toEpochMilliseconds()))
    group.participants.forEach { batch.set(participantsOf(group.id).document(it.id), it.toDocument()) }
    writes.write { batch.commit() }
  }

  override suspend fun updateGroup(group: Group) {
    val old = groups.document(group.id).snapshots.first().takeIf { it.exists }?.data<GroupDocument>()
    val createdAt = old?.createdAt ?: clock.now().toEpochMilliseconds()
    val participants = participantsOf(group.id)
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
    batch.set(participantsOf(groupId).document(participant.id), participant.toDocument())
    // arrayUnion rather than rewriting the group, so it keeps what others changed meanwhile.
    batch.updateFields(groups.document(groupId)) { "participantIds" to FieldValue.arrayUnion(participant.id) }
    writes.write { batch.commit() }
  }

  /**
   * Group [id] and its participants, again whenever any of them changes (pending → synced
   * included); null while the group doesn't exist.
   */
  private fun observeGroupParts(id: String): Flow<GroupParts?> =
    groups.document(id).snapshots(includeMetadataChanges = true)
      .map { snapshot -> snapshot.takeIf { it.exists }?.let { it.data<GroupDocument>() to it.syncStatus } }
      // Metadata-only changes (e.g. leaving the cache) don't restart the participants' listener.
      .distinctUntilChanged()
      .flatMapLatest { found ->
        val (document, groupStatus) = found ?: return@flatMapLatest flowOf(null)
        participantsOf(id).snapshotsWithSyncStatus.map { snapshot ->
          val participants = snapshot.documents
          val pending = groupStatus == SyncStatus.Pending || participants.any { it.syncStatus == SyncStatus.Pending }
          GroupParts(id, document, participants.toParticipants(), if (pending) SyncStatus.Pending else SyncStatus.Synced)
        }
      }
      .distinctUntilChanged()

  private fun syncStatusOf(group: DocumentSnapshot, participants: List<DocumentSnapshot>): SyncStatus =
    if ((participants + group).any { it.syncStatus == SyncStatus.Pending }) SyncStatus.Pending else SyncStatus.Synced

  private fun List<DocumentSnapshot>.toParticipants(): Map<String, Participant> =
    associate { it.id to it.data<ParticipantDocument>().toParticipant(it.id) }
}
