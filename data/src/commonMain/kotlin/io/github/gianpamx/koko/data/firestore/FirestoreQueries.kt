package io.github.gianpamx.koko.data.firestore

import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.Query
import io.github.gianpamx.koko.domain.entity.SyncStatus
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.retryWhen

/** Pending while this device has changes to the document that the server hasn't confirmed. */
val DocumentSnapshot.syncStatus: SyncStatus
  get() = if (metadata.hasPendingWrites) SyncStatus.Pending else SyncStatus.Synced

/**
 * [Query.snapshots], also emitting when only the metadata changes, so a write the server confirms
 * (pending → synced) is seen.
 */
val Query.snapshotsWithSyncStatus get() = snapshots(includeMetadataChanges = true)

/**
 * The latest value of every flow in [flows], in their order, whenever any of them emits. Unlike
 * [combine], it emits an empty list right away when there are none. Repositories use it to merge
 * one listener per group: rules only let a query read inside a group it names.
 */
inline fun <reified T> combineAll(flows: List<Flow<T>>): Flow<List<T>> =
  if (flows.isEmpty()) flowOf(emptyList()) else combine(flows) { it.toList() }

/** Whether the rules refused it: the person using the app isn't (or is no longer) a member of the group. */
val Throwable.isPermissionDenied: Boolean
  get() = this is FirebaseFirestoreException && code == FirestoreExceptionCode.PERMISSION_DENIED

/**
 * Whether the server says a document doesn't exist. The cache not having it proves nothing, and
 * neither does anything read while this device has changes to it the server hasn't seen.
 */
fun isGoneFromServer(exists: Boolean, isFromCache: Boolean, hasPendingWrites: Boolean): Boolean =
  !exists && !isFromCache && !hasPendingWrites

val DocumentSnapshot.isGoneFromServer: Boolean
  get() = isGoneFromServer(exists, metadata.isFromCache, metadata.hasPendingWrites)

/**
 * Keeps listening to a group's documents through refusals from the rules, which say this device
 * isn't a member. Right after creating a group, a listener can reach the server before the batch that
 * makes you its member does and be refused for a moment, so the first few refusals are just retried
 * (the cache has already shown what this device wrote). After that it emits [whenDenied] (the group's
 * gone, as for someone who was removed from it) and keeps checking, less and less often, in case
 * access comes back. Other errors go through.
 *
 * [isGone] is asked on every refusal; if it can tell the group's gone for sure, [whenDenied] is
 * emitted without waiting for the first retries.
 */
fun <T> Flow<T>.whileDenied(whenDenied: T, isGone: suspend () -> Boolean = { false }): Flow<T> = retryWhen { cause, attempt ->
  if (!cause.isPermissionDenied) return@retryWhen false
  if (isGone() || attempt >= QuietRetries) emit(whenDenied)
  delay(RetryDelay * (1 shl attempt.coerceAtMost(MaxBackoffShift.toLong()).toInt()))
  true
}

/** Refusals retried before [whileDenied] says the group's gone. */
private const val QuietRetries = 3
private val RetryDelay = 1.seconds

/** 1s << 6: retries stop slowing down at about a minute apart. */
private const val MaxBackoffShift = 6
