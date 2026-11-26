package io.github.gianpamx.koko.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.data.firestore.FirestoreWrites
import io.github.gianpamx.koko.data.firestore.GroupDocument
import io.github.gianpamx.koko.data.firestore.ParticipantDocument
import io.github.gianpamx.koko.data.firestore.groupsFrom
import io.github.gianpamx.koko.data.firestore.observeByIds
import io.github.gianpamx.koko.data.firestore.toDocument
import io.github.gianpamx.koko.data.firestore.toGroup
import io.github.gianpamx.koko.data.firestore.toParticipant
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import kotlin.time.Clock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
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
      observeByIds(groups, meIds.keys).flatMapLatest { snapshots ->
        val documents = snapshots.map { it.id to it.data<GroupDocument>() }
        val participantIds = documents.flatMap { (_, document) -> document.participantIds }
        observeByIds(participants, participantIds).map { participantSnapshots ->
          groupsFrom(documents, participantSnapshots.toParticipants(), meIds)
        }
      }
    }

  override suspend fun getGroup(id: String): Group? {
    val snapshot = groups.document(id).snapshots.first()
    if (!snapshot.exists) return null
    val document = snapshot.data<GroupDocument>()
    val found = observeByIds(participants, document.participantIds).first().toParticipants()
    return document.toGroup(id, found, meParticipantRepository.getMeParticipantId(id))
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

  private fun List<DocumentSnapshot>.toParticipants(): Map<String, Participant> =
    associate { it.id to it.data<ParticipantDocument>().toParticipant(it.id) }
}
