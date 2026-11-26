package io.github.gianpamx.koko.data.firestore

import dev.gitlive.firebase.firestore.CollectionReference
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldPath
import dev.gitlive.firebase.firestore.Query
import io.github.gianpamx.koko.domain.entity.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Pending while this device has changes to the document that the server hasn't confirmed. */
val DocumentSnapshot.syncStatus: SyncStatus
  get() = if (metadata.hasPendingWrites) SyncStatus.Pending else SyncStatus.Synced

/**
 * [Query.snapshots], also emitting when only the metadata changes, so a write the server confirms
 * (pending → synced) is seen.
 */
val Query.snapshotsWithSyncStatus get() = snapshots(includeMetadataChanges = true)

/** The most values a Firestore `in` filter takes. */
private const val InLimit = 30

/** Emits the documents of [collection] whose ids are in [ids], and again whenever any of them changes. */
fun observeByIds(collection: CollectionReference, ids: Collection<String>): Flow<List<DocumentSnapshot>> =
  observeChunks(ids) { chunk -> collection.where { FieldPath.documentId inArray chunk } }

/** Emits the documents of [collection] whose [field] is one of [values], and again on every change. */
fun observeWhereIn(collection: CollectionReference, field: String, values: Collection<String>): Flow<List<DocumentSnapshot>> =
  observeChunks(values) { chunk -> collection.where { field inArray chunk } }

private fun observeChunks(values: Collection<String>, query: (List<String>) -> Query): Flow<List<DocumentSnapshot>> {
  val chunks = values.distinct().sorted().chunked(InLimit)
  if (chunks.isEmpty()) return flowOf(emptyList())
  return combine(chunks.map { chunk -> query(chunk).snapshotsWithSyncStatus.map { it.documents } }) { it.toList().flatten() }
}
