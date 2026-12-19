package io.github.gianpamx.koko.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.Query
import dev.gitlive.firebase.firestore.Timestamp
import dev.gitlive.firebase.firestore.WriteBatch
import dev.gitlive.firebase.firestore.firestore
import io.github.gianpamx.koko.data.firestore.ActivityDocument
import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.data.firestore.MemberDocument
import io.github.gianpamx.koko.data.firestore.groupCollection
import io.github.gianpamx.koko.data.firestore.snapshotsWithSyncStatus
import io.github.gianpamx.koko.data.firestore.toDocument
import io.github.gianpamx.koko.data.firestore.toEntry
import io.github.gianpamx.koko.data.firestore.whileDenied
import io.github.gianpamx.koko.domain.entity.ActivityEntry
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.ActivityLog
import io.github.gianpamx.koko.domain.repository.ActivityRepository
import io.github.gianpamx.koko.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/**
 * Reads each group's [FirestoreCollections.Activity] subcollection, in the order the server got the
 * entries; those it hasn't got yet come first. [FirestoreActivityLog] writes them.
 */
class FirestoreActivityRepository : ActivityRepository {
  private fun activityOf(groupId: String) = Firebase.firestore.groupCollection(groupId, FirestoreCollections.Activity)

  override fun observeActivity(groupId: String, limit: Int): Flow<ActivityLog> =
    activityOf(groupId).orderBy("recordedAt", Direction.DESCENDING).limit(limit).log()

  // Sorted here, so Firestore needs no index.
  override fun observeExpenseActivity(groupId: String, expenseId: String): Flow<List<ActivityEntry>> =
    activityOf(groupId).where { "expenseId" equalTo expenseId }.log().map { log ->
      log.entries.sortedWith(compareBy(nullsLast()) { entry: ActivityEntry -> entry.recordedAt }.thenBy { it.at }).reversed()
    }

  private fun Query.log(): Flow<ActivityLog> =
    snapshotsWithSyncStatus
      .map { snapshot -> ActivityLog(snapshot.documents.map { it.toEntry() }, !snapshot.metadata.isFromCache) }
      // Not a member (any more): no history to show.
      .whileDenied(ActivityLog(emptyList(), isUpToDate = false))
      .distinctUntilChanged()

  private fun DocumentSnapshot.toEntry() = data<ActivityDocument>().toEntry(id)
}

/**
 * Adds entries to a group's history in the batch that does what they record, so both are stored or
 * neither is. The rules only take an entry from the account it names, with the server's own time, and
 * reject the whole batch otherwise.
 */
class FirestoreActivityLog(private val authRepository: AuthRepository, private val clock: Clock) {
  /**
   * Records [event] as done now by the person using the app, who is [participantId] in group
   * [groupId]: what their membership says once the batch is done (or said, if it removes it).
   */
  suspend fun add(batch: WriteBatch, groupId: String, participantId: String?, event: ActivityEvent) {
    val document = event.toDocument(
      uid = authRepository.signIn(),
      participantId = participantId,
      at = clock.now().toEpochMilliseconds(),
      recordedAt = Timestamp.ServerTimestamp,
    )
    // Without the fields the event doesn't use.
    batch.set(Firebase.firestore.groupCollection(groupId, FirestoreCollections.Activity).document, document) {
      encodeDefaults = false
    }
  }

  /** [add] for a write that leaves the membership as it is. */
  suspend fun add(batch: WriteBatch, groupId: String, event: ActivityEvent) =
    add(batch, groupId, myParticipantId(groupId), event)

  /**
   * Who the person using the app's membership says they are, from the cache. Null if it says nothing
   * or takes long to find (offline, if this device never read it), so recording never holds up saving.
   */
  suspend fun myParticipantId(groupId: String): String? {
    val uid = authRepository.signIn()
    val members = Firebase.firestore.groupCollection(groupId, FirestoreCollections.Members)
    val member = withTimeoutOrNull(MembershipTimeout) {
      members.document(uid).snapshots.whileDenied<DocumentSnapshot?>(null).first()
    }
    return member?.takeIf { it.exists }?.data<MemberDocument>()?.participantId?.ifEmpty { null }
  }

  private companion object {
    val MembershipTimeout = 1.seconds
  }
}
