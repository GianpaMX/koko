package io.github.gianpamx.koko.groupreceipt

import io.github.gianpamx.koko.FakeExpenseRepository
import io.github.gianpamx.koko.FakeGroupRepository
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
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.usecase.GetGroupReceipt
import io.github.gianpamx.koko.groupreceipt.GroupReceiptViewModel.ExpenseLine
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
class GroupReceiptViewModelTest {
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

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun viewModel(groupId: String = oaxaca.id) = GroupReceiptViewModel(
    groupId,
    GetGroupReceipt(groups, expenses),
    CurrencyRepository(),
    TestAppDispatchers(dispatcher),
  )

  private fun mxn(minorUnits: Long) = MoneyAmount(minorUnits, "MXN", Res.string.currency_symbol_mxn)

  @Test
  fun mapsWhatTheReceiptShows() = runTest(dispatcher) {
    val viewModel = viewModel()
    assertEquals(GroupReceiptViewModel.State(), viewModel.state.value)

    advanceUntilIdle()
    assertEquals(
      GroupReceiptViewModel.Details(
        icon = Res.drawable.ic_landscape,
        name = "Oaxaca",
        description = "Long weekend",
        participantCount = 2,
        expenses = listOf(
          ExpenseLine(
            "dinner", "Dinner", LocalDate(2024, 11, 8),
            payers = listOf("AL"), beneficiaries = listOf("AL", "LM"), isForEveryone = true, mxn(40_000),
          ),
        ),
        total = mxn(40_000),
        isPending = false,
      ),
      viewModel.state.value.details,
    )
  }

  @Test
  fun followsChangesAndLeavesOutWhoIsMissing() = runTest(dispatcher) {
    val viewModel = viewModel()
    advanceUntilIdle()
    val payers = listOf(Payer("joining", Money(30_000, "MXN")), Payer(luis.id, Money(30_000, "MXN")))
    expenses.expenses.value = listOf(dinner.copy(payers = payers, beneficiaryIds = listOf("joining", luis.id), syncStatus = SyncStatus.Pending))
    advanceUntilIdle()

    val details = viewModel.state.value.details!!
    assertEquals(listOf("LM"), details.expenses.single().payers)
    assertEquals(listOf("LM"), details.expenses.single().beneficiaries)
    assertFalse(details.expenses.single().isForEveryone)
    assertEquals(mxn(60_000), details.total)
    assertTrue(details.isPending)

    groups.groups.value = listOf(oaxaca.copy(description = " "))
    advanceUntilIdle()
    assertNull(viewModel.state.value.details!!.description)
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
