package io.github.gianpamx.koko.balancesreceipt

import io.github.gianpamx.koko.FakeExpenseRepository
import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.FakeSettlementRepository
import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.usecase.GetGroupBalances
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.currency_symbol_mxn
import koko.shared.generated.resources.ic_landscape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BalancesReceiptViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val oaxaca = Group("oaxaca", "Oaxaca", "Long weekend", GroupIcon.Landscape, "MXN", listOf(ana, luis), ana.id)
  private val dinner = Expense(
    id = "dinner",
    groupId = oaxaca.id,
    name = "Dinner",
    icon = ExpenseIcon.Restaurant,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer(ana.id, Money(40_000, "MXN"))),
    beneficiaryIds = listOf(ana.id, luis.id),
  )
  private val groups = FakeGroupRepository(listOf(oaxaca))
  private val expenses = FakeExpenseRepository(listOf(dinner))
  private val settlements = FakeSettlementRepository()

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun viewModel(groupId: String = oaxaca.id) = BalancesReceiptViewModel(
    groupId,
    GetGroupBalances(groups, expenses, settlements),
    CurrencyRepository(),
    TestAppDispatchers(dispatcher),
  )

  private fun mxn(minorUnits: Long) = MoneyAmount(minorUnits, "MXN", Res.string.currency_symbol_mxn)

  private fun payment(minorUnits: Long, syncStatus: SyncStatus = SyncStatus.Synced) =
    Settlement("s1", oaxaca.id, luis.id, ana.id, Money(minorUnits, "MXN"), syncStatus)

  @Test
  fun mapsWhatTheReceiptShows() = runTest(dispatcher) {
    val viewModel = viewModel()
    assertEquals(BalancesReceiptViewModel.State(), viewModel.state.value)

    advanceUntilIdle()
    val details = viewModel.state.value.details!!
    assertEquals(Res.drawable.ic_landscape, details.icon)
    assertEquals("Oaxaca", details.name)
    assertEquals("Long weekend", details.description)
    assertEquals(2, details.participantCount)
    assertEquals(listOf("Ana López", "Luis Méndez"), details.balances.map { it.name })
    assertEquals(listOf(mxn(20_000), mxn(-20_000)), details.balances.map { it.net })
    assertEquals(listOf("Luis" to "Ana"), details.settleUp.map { it.from.firstName to it.to.firstName })
    assertEquals(0, details.settledCount)
    assertEquals(mxn(40_000), details.total)
    assertFalse(details.isPending)
  }

  @Test
  fun tellsPaymentsMadeFromThoseLeft() = runTest(dispatcher) {
    val viewModel = viewModel()
    settlements.settlements.value = listOf(payment(5_000, SyncStatus.Pending))
    advanceUntilIdle()

    val details = viewModel.state.value.details!!
    assertEquals(listOf(mxn(5_000) to true, mxn(15_000) to false), details.settleUp.map { it.amount to it.isSettled })
    assertEquals(1, details.settledCount)
    assertTrue(details.isPending)

    settlements.settlements.value = listOf(payment(20_000))
    advanceUntilIdle()
    assertEquals(listOf(true), viewModel.state.value.details!!.settleUp.map { it.isSettled })
    assertEquals(listOf(mxn(0), mxn(0)), viewModel.state.value.details!!.balances.map { it.net })
  }

  @Test
  fun isNotFoundOnceTheGroupIsGone() = runTest(dispatcher) {
    val viewModel = viewModel()
    advanceUntilIdle()
    assertFalse(viewModel.state.value.isNotFound)

    groups.groups.value = emptyList()
    advanceUntilIdle()
    assertTrue(viewModel.state.value.isNotFound)
    assertNull(viewModel.state.value.details)
  }
}
