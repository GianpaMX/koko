package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.FakeSettlementRepository
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.entity.sum
import io.github.gianpamx.koko.domain.oaxaca
import io.github.gianpamx.koko.domain.oaxacaExpenses
import io.github.gianpamx.koko.domain.testExpense
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GetBalanceDetailsTest {
  private val groups = FakeGroupRepository(listOf(oaxaca))
  private val expenses = FakeExpenseRepository(oaxacaExpenses + testExpense("elsewhere", "other", 5_000))
  private val settlements = FakeSettlementRepository()
  private val getBalanceDetails = GetBalanceDetails(groups, expenses, settlements)

  private fun mxn(minorUnits: Long) = Money(minorUnits, "MXN")

  private suspend fun detailsOf(participantId: String) = getBalanceDetails(oaxaca.id, participantId).first()!!

  private fun List<BalanceExpense>.amounts() = map { it.expense.id to it.amount.minorUnits }

  @Test
  fun listsWhatSomeonePutInAndWhatEachExpenseCostThem() = runTest {
    val sofia = detailsOf("sofia")

    assertEquals("Sofía Ruiz", sofia.participant.name)
    assertEquals(listOf("tickets" to 38_000L, "mezcal" to 100_000L), sofia.paid.amounts())
    assertEquals(
      listOf("tickets" to 9_500L, "mezcal" to 60_000L, "gas" to 30_000L, "tlayudas" to 32_000L, "airbnb" to 170_000L),
      sofia.shares.amounts(),
    )
    assertEquals(-163_500, sofia.balance.net.minorUnits)
  }

  @Test
  fun leavesOutTheSideSomeoneIsNotOn() = runTest {
    expenses.expenses.value = listOf(testExpense("gift", oaxaca.id, 500, "ana", listOf("luis")))

    assertEquals(listOf("gift" to 500L), detailsOf("ana").paid.amounts())
    assertEquals(emptyList(), detailsOf("ana").shares)
    assertEquals(emptyList(), detailsOf("luis").paid)
    assertEquals(listOf("gift" to 500L), detailsOf("luis").shares.amounts())
    assertEquals(emptyList(), detailsOf("diego").shares + detailsOf("diego").paid)
    assertEquals(mxn(0), detailsOf("diego").balance.net)
  }

  @Test
  fun ordersExpensesByDate() = runTest {
    expenses.expenses.value = listOf(
      testExpense("later", oaxaca.id, 100).copy(date = LocalDate(2024, 11, 10)),
      testExpense("earlier", oaxaca.id, 100).copy(date = LocalDate(2024, 11, 8)),
    )

    assertEquals(listOf("earlier", "later"), detailsOf("ana").paid.map { it.expense.id })
    assertEquals(listOf("earlier", "later"), detailsOf("ana").shares.map { it.expense.id })
  }

  @Test
  fun signsPaymentsByTheWayTheyMoveTheBalance() = runTest {
    settlements.settlements.value += Settlement("s1", oaxaca.id, "luis", "diego", mxn(85_500))
    settlements.settlements.value += Settlement("s2", oaxaca.id, "ana", "luis", mxn(1_000), SyncStatus.Pending)

    val luis = detailsOf("luis")
    assertEquals(
      listOf(BalancePayment("s1", "diego", mxn(85_500)), BalancePayment("s2", "ana", mxn(-1_000))),
      luis.payments,
    )
    assertEquals(mxn(84_500), luis.settled)
    assertEquals(SyncStatus.Pending, luis.syncStatus)
    assertEquals(SyncStatus.Synced, detailsOf("diego").syncStatus)
  }

  @Test
  fun addsUpToTheBalancesTabForEveryone() = runTest {
    // 10.00 in three leaves a cent over, which goes to the first share.
    expenses.expenses.value += testExpense("taxi", oaxaca.id, 1_000, "diego", listOf("ana", "luis", "diego"))
    settlements.settlements.value += Settlement("s1", oaxaca.id, "luis", "diego", mxn(85_500))

    val balances = GetGroupBalances(groups, expenses, settlements)(oaxaca.id).first()!!.balances
    assertEquals(4, balances.size)
    balances.forEach { balance ->
      val details = detailsOf(balance.participantId)
      assertEquals(balance, details.balance)
      assertEquals(balance.paid, details.paid.map { it.amount }.sum("MXN"))
      assertEquals(balance.spent, details.shares.map { it.amount }.sum("MXN"))
      assertEquals(balance.net, balance.paid - balance.spent + details.settled)
    }
    assertEquals(334, detailsOf("ana").shares.first { it.expense.id == "taxi" }.amount.minorUnits)
  }

  @Test
  fun emitsNullForAnUnknownPersonOrGroup() = runTest {
    assertNull(getBalanceDetails(oaxaca.id, "nobody").first())
    assertNull(getBalanceDetails("nowhere", "ana").first())
  }
}
