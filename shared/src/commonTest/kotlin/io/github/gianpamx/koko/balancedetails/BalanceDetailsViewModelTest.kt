package io.github.gianpamx.koko.balancedetails

import io.github.gianpamx.koko.FakeExpenseRepository
import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.FakeSettlementRepository
import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.balancedetails.BalanceDetailsViewModel.ExpenseLine
import io.github.gianpamx.koko.balancedetails.BalanceDetailsViewModel.PaymentLine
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
import io.github.gianpamx.koko.domain.usecase.GetBalanceDetails
import io.github.gianpamx.koko.mapper.toAvatar
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.currency_symbol_mxn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
class BalanceDetailsViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val oaxaca = Group("oaxaca", "Oaxaca", "", GroupIcon.Landscape, "MXN", listOf(ana, luis), ana.id)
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
  private val settlements =
    FakeSettlementRepository(listOf(Settlement("s1", oaxaca.id, luis.id, ana.id, Money(5_000, "MXN"))))

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun viewModel(participantId: String) = BalanceDetailsViewModel(
    oaxaca.id,
    participantId,
    GetBalanceDetails(groups, expenses, settlements),
    CurrencyRepository(),
    TestAppDispatchers(dispatcher),
  )

  private fun TestScope.loaded(participantId: String) = viewModel(participantId).also { advanceUntilIdle() }

  private fun mxn(minorUnits: Long) = MoneyAmount(minorUnits, "MXN", Res.string.currency_symbol_mxn)

  @Test
  fun startsEmptyUntilLoaded() = runTest(dispatcher) {
    assertEquals(BalanceDetailsViewModel.State(), viewModel(ana.id).state.value)
  }

  @Test
  fun mapsEverythingTheBalanceIsMadeOf() = runTest(dispatcher) {
    assertEquals(
      BalanceDetailsViewModel.Details(
        avatar = ana.toAvatar(),
        name = "Ana López",
        groupName = "Oaxaca",
        paid = listOf(ExpenseLine("dinner", "Dinner", LocalDate(2024, 11, 8), 2, mxn(40_000))),
        shares = listOf(ExpenseLine("dinner", "Dinner", LocalDate(2024, 11, 8), 2, mxn(20_000))),
        payments = listOf(PaymentLine("Luis Méndez", isSent = false, mxn(-5_000))),
        totalPaid = mxn(40_000),
        totalShare = mxn(20_000),
        settled = mxn(-5_000),
        net = mxn(15_000),
        isPending = false,
      ),
      loaded(ana.id).state.value.details,
    )
    assertEquals(listOf(PaymentLine("Ana López", isSent = true, mxn(5_000))), loaded(luis.id).state.value.details!!.payments)
  }

  @Test
  fun followsChanges() = runTest(dispatcher) {
    val viewModel = loaded(luis.id)
    expenses.expenses.value = listOf(
      dinner.copy(payers = listOf(Payer(ana.id, Money(60_000, "MXN"))), syncStatus = SyncStatus.Pending),
    )
    advanceUntilIdle()

    val details = viewModel.state.value.details!!
    assertEquals(mxn(-25_000), details.net)
    assertTrue(details.isPending)
  }

  @Test
  fun isNotFoundOnceThePersonOrGroupIsGone() = runTest(dispatcher) {
    assertTrue(loaded("nobody").state.value.isNotFound)

    val viewModel = loaded(luis.id)
    assertFalse(viewModel.state.value.isNotFound)
    groups.groups.value = emptyList()
    advanceUntilIdle()
    assertTrue(viewModel.state.value.isNotFound)
    assertNull(viewModel.state.value.details)
  }
}
