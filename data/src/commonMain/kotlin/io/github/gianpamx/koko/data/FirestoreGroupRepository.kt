package io.github.gianpamx.koko.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.Source
import dev.gitlive.firebase.firestore.firestore
import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.data.firestore.FirestoreWrites
import io.github.gianpamx.koko.data.firestore.GroupDocument
import io.github.gianpamx.koko.data.firestore.GroupParts
import io.github.gianpamx.koko.data.firestore.MemberDocument
import io.github.gianpamx.koko.data.firestore.ParticipantDocument
import io.github.gianpamx.koko.data.firestore.combineAll
import io.github.gianpamx.koko.data.firestore.groupCollection
import io.github.gianpamx.koko.data.firestore.groupsFrom
import io.github.gianpamx.koko.data.firestore.isGoneFromServer
import io.github.gianpamx.koko.data.firestore.isPermissionDenied
import io.github.gianpamx.koko.data.firestore.snapshotsWithSyncStatus
import io.github.gianpamx.koko.data.firestore.syncStatus
import io.github.gianpamx.koko.data.firestore.toDocument
import io.github.gianpamx.koko.data.firestore.toMember
import io.github.gianpamx.koko.data.firestore.toParticipant
import io.github.gianpamx.koko.data.firestore.whileDenied
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.JoinResult
import io.github.gianpamx.koko.domain.entity.Member
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.repository.AuthRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/**
 * Groups in [FirestoreCollections.Groups], each with its participants in its own
 * [FirestoreCollections.Participants] subcollection. The device lists the groups
 * [meParticipantRepository] has a "me" for, and puts that "me" on them. Groups can't be listed (see
 * firestore.rules), so each one is read by id, with a listener of its own. Only a group's members
 * (its [FirestoreCollections.Members], by [AuthRepository] uid) can read it; a group this device
 * isn't a member of reads as missing. Firestore is looked up on each call, so building this needs no
 * initialized Firebase. Reads come from the cache when it has the documents and writes don't wait
 * for the server, so it works offline; joining a group is the exception.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreGroupRepository(
  private val meParticipantRepository: MeParticipantRepository,
  private val authRepository: AuthRepository,
  private val clock: Clock,
  private val writes: FirestoreWrites,
  private val activityLog: FirestoreActivityLog,
) : GroupRepository {
  private val groups get() = Firebase.firestore.collection(FirestoreCollections.Groups)

  private fun participantsOf(groupId: String) =
    Firebase.firestore.groupCollection(groupId, FirestoreCollections.Participants)

  private fun membersOf(groupId: String) =
    Firebase.firestore.groupCollection(groupId, FirestoreCollections.Members)

  /** A new invite token: a Firestore auto-id, made on the device and unguessable. */
  private fun newInviteToken(): String = groups.document.id

  override fun observeGroups(): Flow<List<Group>> =
    meParticipantRepository.observeMeParticipantIds().flatMapLatest { meIds ->
      combineAll(meIds.keys.sorted().map(::observeGroupParts))
        // A group that's gone (or not reached yet) is left out.
        .map { parts -> groupsFrom(parts.filterNotNull(), meIds, authRepository.uid) }
    }.distinctUntilChanged()

  override fun observeGroup(id: String): Flow<Group?> =
    combine(
      observeGroupParts(id),
      // The "me" too, so the group shows who you are as soon as you say.
      meParticipantRepository.observeMeParticipantIds().map { it[id] }.distinctUntilChanged(),
    ) { parts, meId -> parts?.toGroup(meId, authRepository.uid) }
      .distinctUntilChanged()

  override suspend fun getGroup(id: String): Group? = try {
    val snapshot = groups.document(id).snapshots.first()
    if (!snapshot.exists) {
      null
    } else {
      val participants = participantsOf(id).snapshots.first().documents
      GroupParts(id, snapshot.data<GroupDocument>(), participants.toParticipants(), syncStatusOf(snapshot, participants))
        .toGroup(meParticipantRepository.getMeParticipantId(id), authRepository.uid)
    }
  } catch (e: FirebaseFirestoreException) {
    // Not a member: as far as this device is concerned, there's no such group.
    if (e.isPermissionDenied) null else throw e
  }

  override suspend fun createGroup(group: Group, event: ActivityEvent) {
    val uid = authRepository.signIn()
    val now = clock.now().toEpochMilliseconds()
    val inviteToken = newInviteToken()
    val batch = Firebase.firestore.batch()
    batch.set(groups.document(group.id), group.toDocument(createdAt = now, ownerUid = uid, inviteToken = inviteToken))
    group.participants.forEach { batch.set(participantsOf(group.id).document(it.id), it.toDocument()) }
    // The owner's own membership, in the same batch: the rules want both or neither.
    val me = MemberDocument(invite = inviteToken, participantId = group.meParticipantId.orEmpty(), joinedAt = now)
    batch.set(membersOf(group.id).document(uid), me)
    activityLog.add(batch, group.id, group.meParticipantId, event)
    writes.write { batch.commit() }
  }

  override suspend fun updateGroup(group: Group, event: ActivityEvent?) {
    val old = groups.document(group.id).snapshots.first().takeIf { it.exists }?.data<GroupDocument>()
    val participants = participantsOf(group.id)
    val batch = Firebase.firestore.batch()
    // Only what the form edits. The owner, the invite token (which may have been reset since this
    // device last saw it) and the creation time are left as the server has them.
    batch.set(
      groups.document(group.id),
      group.toDocument(createdAt = 0, ownerUid = "", inviteToken = ""),
      *EditableGroupFields,
    )
    group.participants.forEach { batch.set(participants.document(it.id), it.toDocument()) }
    // UpdateGroup only lets participants without expenses or settlements go.
    val removed = old?.participantIds.orEmpty() - group.participants.map { it.id }.toSet()
    removed.forEach { batch.delete(participants.document(it)) }
    if (event != null) activityLog.add(batch, group.id, event)
    writes.write { batch.commit() }
  }

  override suspend fun addParticipant(groupId: String, participant: Participant, event: ActivityEvent) {
    val batch = Firebase.firestore.batch()
    batch.set(participantsOf(groupId).document(participant.id), participant.toDocument())
    // arrayUnion rather than rewriting the group, so it keeps what others changed meanwhile.
    batch.updateFields(groups.document(groupId)) { "participantIds" to FieldValue.arrayUnion(participant.id) }
    activityLog.add(batch, groupId, event)
    writes.write { batch.commit() }
  }

  override suspend fun joinGroup(groupId: String, inviteToken: String, event: ActivityEvent): JoinResult = try {
    val uid = authRepository.signIn()
    if (isMember(groupId)) {
      JoinResult.Joined
    } else {
      // Awaited, unlike other writes: the server is the one that checks the token.
      val batch = Firebase.firestore.batch()
      batch.set(
        membersOf(groupId).document(uid),
        MemberDocument(invite = inviteToken, joinedAt = clock.now().toEpochMilliseconds()),
      )
      activityLog.add(batch, groupId, participantId = null, event)
      withTimeout(JoinTimeout) { batch.commit() }
      JoinResult.Joined
    }
  } catch (e: TimeoutCancellationException) {
    JoinResult.Offline
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    if (e.isPermissionDenied) JoinResult.InvalidInvite else JoinResult.Offline
  }

  /**
   * Whether the server lets this device read group [groupId], i.e. it's a member already (it may be
   * opening its own group's link). Throws if the server can't be reached.
   */
  private suspend fun isMember(groupId: String): Boolean = try {
    withTimeout(JoinTimeout) { groups.document(groupId).get(Source.SERVER) }.exists
  } catch (e: FirebaseFirestoreException) {
    if (e.isPermissionDenied) false else throw e
  }

  override suspend fun setMyParticipant(groupId: String, participantId: String, event: ActivityEvent?) {
    val uid = authRepository.signIn()
    val batch = Firebase.firestore.batch()
    batch.updateFields(membersOf(groupId).document(uid)) { "participantId" to participantId }
    if (event != null) activityLog.add(batch, groupId, participantId, event)
    writes.write { batch.commit() }
  }

  override fun observeMembers(groupId: String): Flow<List<Member>> =
    membersOf(groupId).snapshots
      .map { snapshot ->
        val myUid = authRepository.uid
        snapshot.documents.map { it.data<MemberDocument>().toMember(it.id, myUid) }
      }
      .whileDenied(emptyList())
      .distinctUntilChanged()

  override suspend fun removeMember(groupId: String, uid: String, event: ActivityEvent) {
    val batch = Firebase.firestore.batch()
    batch.delete(membersOf(groupId).document(uid))
    activityLog.add(batch, groupId, event)
    writes.write { batch.commit() }
  }

  override suspend fun resetInvite(groupId: String, event: ActivityEvent) {
    val inviteToken = newInviteToken()
    val batch = Firebase.firestore.batch()
    batch.updateFields(groups.document(groupId)) { "inviteToken" to inviteToken }
    activityLog.add(batch, groupId, event)
    writes.write { batch.commit() }
  }

  override suspend fun leaveGroup(groupId: String, event: ActivityEvent) {
    val uid = authRepository.signIn()
    val batch = Firebase.firestore.batch()
    batch.delete(membersOf(groupId).document(uid))
    activityLog.add(batch, groupId, event)
    writes.write { batch.commit() }
  }

  /**
   * Group [id] and its participants, again whenever any of them changes (pending → synced
   * included); null while the group doesn't exist. Once the server says it's gone for this device,
   * [forget]s it.
   */
  private fun observeGroupParts(id: String): Flow<GroupParts?> = flow {
    var wasRefused = false
    emitAll(
      groups.document(id).snapshots(includeMetadataChanges = true)
        // Each retry after a refusal starts with what's in the cache, which would bring back a group
        // that's gone. From then on only the server counts, and what this device just wrote.
        .filterNot { wasRefused && it.metadata.isFromCache && !it.metadata.hasPendingWrites }
        .onEach { if (it.isGoneFromServer) forget(id) }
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
        // A group this device isn't a member of (any more) is as good as gone.
        .whileDenied(null) {
          wasRefused = true
          hasLostMembership(id).also { if (it) forget(id) }
        },
    )
  }.distinctUntilChanged()

  /**
   * Whether the server says this device is no longer a member of group [groupId]. Being refused the
   * group isn't enough to tell (the rules could be at fault), and forgetting it can't be undone
   * without a new link. False if the server can't be asked, or won't say.
   */
  private suspend fun hasLostMembership(groupId: String): Boolean = try {
    val uid = authRepository.signIn()
    withTimeoutOrNull(MembershipTimeout) { membersOf(groupId).document(uid).get(Source.SERVER) }
      ?.isGoneFromServer == true
  } catch (e: FirebaseFirestoreException) {
    false
  }

  /** Takes a group that's gone off this device's list, so the cache doesn't bring it back next time. */
  private suspend fun forget(groupId: String) = meParticipantRepository.deleteMeParticipantId(groupId)

  private fun syncStatusOf(group: DocumentSnapshot, participants: List<DocumentSnapshot>): SyncStatus =
    if ((participants + group).any { it.syncStatus == SyncStatus.Pending }) SyncStatus.Pending else SyncStatus.Synced

  private fun List<DocumentSnapshot>.toParticipants(): Map<String, Participant> =
    associate { it.id to it.data<ParticipantDocument>().toParticipant(it.id) }

  private companion object {
    /** How long joining waits for the server before saying it's offline. */
    val JoinTimeout = 15.seconds

    /** How long a refused group waits to hear whether this device is still a member. */
    val MembershipTimeout = 5.seconds

    /** The [GroupDocument] fields [updateGroup] writes. */
    val EditableGroupFields = arrayOf("name", "description", "icon", "currency", "participantIds")
  }
}
