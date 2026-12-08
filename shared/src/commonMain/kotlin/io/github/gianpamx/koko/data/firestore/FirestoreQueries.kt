package io.github.gianpamx.koko.data.firestore

import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.Query
import io.github.gianpamx.koko.domain.entity.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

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
