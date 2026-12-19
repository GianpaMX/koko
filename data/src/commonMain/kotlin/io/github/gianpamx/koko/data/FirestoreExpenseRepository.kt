package io.github.gianpamx.koko.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.firestore
import io.github.gianpamx.koko.data.firestore.ExpenseDocument
import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.data.firestore.FirestoreWrites
import io.github.gianpamx.koko.data.firestore.combineAll
import io.github.gianpamx.koko.data.firestore.groupCollection
import io.github.gianpamx.koko.data.firestore.isPermissionDenied
import io.github.gianpamx.koko.data.firestore.whileDenied
import io.github.gianpamx.koko.data.firestore.snapshotsWithSyncStatus
import io.github.gianpamx.koko.data.firestore.syncStatus
import io.github.gianpamx.koko.data.firestore.toDocument
import io.github.gianpamx.koko.data.firestore.toExpense
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * Expenses, in each group's [FirestoreCollections.Expenses] subcollection. Every expense means those
 * of the groups this device lists, the ones [meParticipantRepository] has a "me" for, with one
 * listener per group. Reads come from the cache when it has the documents and writes don't wait for
 * the server, so it works offline.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreExpenseRepository(
  private val meParticipantRepository: MeParticipantRepository,
  private val writes: FirestoreWrites,
  private val activityLog: FirestoreActivityLog,
) : ExpenseRepository {
  private fun expensesOf(groupId: String) = Firebase.firestore.groupCollection(groupId, FirestoreCollections.Expenses)

  override fun observeExpenses(): Flow<List<Expense>> =
    meParticipantRepository.observeMeParticipantIds().flatMapLatest { meIds ->
      combineAll(meIds.keys.sorted().map(::observeExpenses)).map { it.flatten() }
    }.distinctUntilChanged()

  override fun observeExpenses(groupId: String): Flow<List<Expense>> =
    expensesOf(groupId).snapshotsWithSyncStatus.map { snapshot ->
      snapshot.documents.map { it.toExpense() }
    }
      // Not a member (any more): no expenses to show.
      .whileDenied(emptyList())
      .distinctUntilChanged()

  override suspend fun getExpense(groupId: String, id: String): Expense? = try {
    expensesOf(groupId).document(id).snapshots.first().takeIf { it.exists }?.toExpense()
  } catch (e: FirebaseFirestoreException) {
    if (e.isPermissionDenied) null else throw e
  }

  override suspend fun createExpense(expense: Expense, event: ActivityEvent) = store(expense, event)

  override suspend fun updateExpense(expense: Expense, event: ActivityEvent?) = store(expense, event)

  private suspend fun store(expense: Expense, event: ActivityEvent?) {
    val batch = Firebase.firestore.batch()
    batch.set(expensesOf(expense.groupId).document(expense.id), expense.toDocument())
    if (event != null) activityLog.add(batch, expense.groupId, event)
    writes.write { batch.commit() }
  }

  override suspend fun deleteExpense(groupId: String, id: String, event: ActivityEvent) {
    val batch = Firebase.firestore.batch()
    batch.delete(expensesOf(groupId).document(id))
    activityLog.add(batch, groupId, event)
    writes.write { batch.commit() }
  }

  private fun DocumentSnapshot.toExpense() = data<ExpenseDocument>().toExpense(id, syncStatus)
}
