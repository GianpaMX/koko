package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.oaxaca
import io.github.gianpamx.koko.domain.testExpense
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GetGroupReceiptTest {
  private val groups = FakeGroupRepository(listOf(oaxaca))
  private val expenses = FakeExpenseRepository(
    listOf(
      testExpense("later", oaxaca.id, 3_000, "ana", listOf("ana", "luis")).copy(date = LocalDate(2024, 11, 10)),
      testExpense("earlier", oaxaca.id, 1_000, "ana", listOf("luis")).copy(date = LocalDate(2023, 11, 11)),
      testExpense("elsewhere", "other", 5_000),
    ),
  )
  private val getGroupReceipt = GetGroupReceipt(groups, expenses)

  private fun mxn(minorUnits: Long) = Money(minorUnits, "MXN")

  private suspend fun receipt() = getGroupReceipt(oaxaca.id).first()!!

  @Test
  fun listsTheGroupsExpensesOldestFirstWithTheirTotal() = runTest {
    assertEquals(listOf("earlier", "later"), receipt().expenses.map { it.id })
    assertEquals(mxn(4_000), receipt().total)
    assertEquals(SyncStatus.Synced, receipt().syncStatus)
  }

  @Test
  fun isPendingWhileAnExpenseIs() = runTest {
    expenses.expenses.value = expenses.expenses.value.map { it.copy(syncStatus = SyncStatus.Pending) }

    assertEquals(SyncStatus.Pending, receipt().syncStatus)
  }

  @Test
  fun isEmptyWithoutExpenses() = runTest {
    expenses.expenses.value = emptyList()

    assertEquals(GroupReceipt(oaxaca, emptyList(), mxn(0), SyncStatus.Synced), receipt())
  }

  @Test
  fun emitsNullForAnUnknownGroup() = runTest {
    assertNull(getGroupReceipt("nowhere").first())
  }
}
