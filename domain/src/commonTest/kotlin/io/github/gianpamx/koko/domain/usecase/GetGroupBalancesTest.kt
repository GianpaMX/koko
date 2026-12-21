package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.FakeSettlementRepository
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.oaxaca
import io.github.gianpamx.koko.domain.oaxacaExpenses
import io.github.gianpamx.koko.domain.testExpense
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GetGroupBalancesTest {
  private val groups = FakeGroupRepository(listOf(oaxaca))
  private val expenses = FakeExpenseRepository(oaxacaExpenses + testExpense("elsewhere", "other", 5_000))
  private val settlements = FakeSettlementRepository()
  private val getGroupBalances = GetGroupBalances(groups, expenses, settlements)

  private fun mxn(minorUnits: Long) = Money(minorUnits, "MXN")

  @Test
  fun suggestsTheDesignsTransfersBeforeAnythingIsSettled() = runTest {
    val balances = getGroupBalances(oaxaca.id).first()!!

    assertEquals(oaxaca, balances.group)
    assertEquals(listOf(-161_500L, -85_500L, -163_500L, 410_500L), balances.balances.map { it.net.minorUnits })
    assertEquals(
      listOf(
        SettleUpItem("ana", "diego", mxn(161_500), null),
        SettleUpItem("luis", "diego", mxn(85_500), null),
        SettleUpItem("sofia", "diego", mxn(163_500), null),
      ),
      balances.settleUp,
    )
  }

  @Test
  fun aRecordedSettlementKeepsItsPlaceInTheList() = runTest {
    settlements.settlements.value += Settlement("s1", oaxaca.id, "luis", "diego", 85_500)

    assertEquals(
      listOf(
        SettleUpItem("ana", "diego", mxn(161_500), null),
        SettleUpItem("luis", "diego", mxn(85_500), "s1"),
        SettleUpItem("sofia", "diego", mxn(163_500), null),
      ),
      getGroupBalances(oaxaca.id).first()!!.settleUp,
    )
  }

  @Test
  fun hasTheTotalAndIsPendingWhileAPaymentIs() = runTest {
    val before = getGroupBalances(oaxaca.id).first()!!
    assertEquals(mxn(1_174_000), before.total)
    assertEquals(SyncStatus.Synced, before.syncStatus)

    settlements.settlements.value += Settlement("s1", oaxaca.id, "luis", "diego", 85_500, SyncStatus.Pending)
    val after = getGroupBalances(oaxaca.id).first()!!
    assertEquals(mxn(1_174_000), after.total)
    assertEquals(SyncStatus.Pending, after.syncStatus)
  }

  @Test
  fun emitsAgainWhenExpensesOrSettlementsChange() = runTest {
    val emitted = mutableListOf<GroupBalances?>()
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      getGroupBalances(oaxaca.id).toList(emitted)
    }

    settlements.settlements.value += Settlement("other", "other", "ana", "diego", 100) // Another group.
    settlements.settlements.value += Settlement("s1", oaxaca.id, "ana", "diego", 161_500)
    expenses.expenses.value = expenses.expenses.value.filterNot { it.id == "airbnb" }
    groups.deleteGroup(oaxaca.id)

    assertEquals(4, emitted.size)
    assertEquals(listOf(true, false, false), emitted[1]!!.settleUp.map { it.isSettled })
    // Without the Airbnb, Diego now owes, Ana's settlement included.
    assertEquals(listOf(170_000L, 84_500L, 6_500L, -261_000L), emitted[2]!!.balances.map { it.net.minorUnits })
    assertNull(emitted[3])
  }

  @Test
  fun coversAGroupThisDeviceDoesNotListYet() = runTest {
    // Opened from a link: no "me" yet, so it isn't on the list, but its balances must still load.
    groups.groups.value = listOf(oaxaca.copy(meParticipantId = null))

    assertEquals(oaxaca.copy(meParticipantId = null), getGroupBalances(oaxaca.id).first()?.group)
  }

  @Test
  fun emitsNullForAnUnknownGroup() = runTest {
    assertNull(getGroupBalances("nope").first())
  }

  @Test
  fun aNewCurrencyRelabelsEveryAmount() = runTest {
    settlements.settlements.value += Settlement("s1", oaxaca.id, "luis", "diego", 85_500)
    groups.groups.value = listOf(oaxaca.copy(currency = "USD"))

    val balances = getGroupBalances(oaxaca.id).first()!!

    assertEquals(setOf("USD"), balances.balances.flatMap { listOf(it.paid, it.spent, it.net) }.map { it.currency }.toSet())
    assertEquals(setOf("USD"), balances.settleUp.map { it.amount.currency }.toSet())
    assertEquals("USD", balances.total.currency)
  }
}
