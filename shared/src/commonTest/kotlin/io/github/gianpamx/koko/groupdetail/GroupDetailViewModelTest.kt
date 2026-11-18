package io.github.gianpamx.koko.groupdetail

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
import io.github.gianpamx.koko.domain.usecase.GetGroupExpenses
import io.github.gianpamx.koko.domain.usecase.GetGroupSummary
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel.Tab
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.toAvatar
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.currency_eur
import koko.shared.generated.resources.currency_symbol_eur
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
class GroupDetailViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val trip = Group(
    id = "trip",
    name = "Oaxaca road trip",
    description = "Long weekend",
    icon = GroupIcon.Landscape,
    currency = "EUR",
    participants = listOf(ana, luis),
    meParticipantId = ana.id,
  )
  private val sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
  private val repository = FakeGroupRepository(listOf(trip))
  private val expenseRepository = FakeExpenseRepository()

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun TestScope.loaded(groupId: String = trip.id) = GroupDetailViewModel(
    groupId,
    GetGroupSummary(repository, expenseRepository),
    GetGroupExpenses(expenseRepository),
    CurrencyRepository(),
    TestAppDispatchers(dispatcher),
  ).also { advanceUntilIdle() }

  private fun expense(
    id: String,
    day: Int,
    payers: List<Payer> = listOf(Payer(ana.id, Money(10_000, "EUR"))),
    beneficiaryIds: List<String> = listOf(ana.id, luis.id),
    groupId: String = trip.id,
  ) = Expense(id, groupId, "Expense $id", ExpenseIcon.Drinks, LocalDate(2024, 11, day), payers, beneficiaryIds)

  @Test
  fun mapsExpensesNewestLast() = runTest(dispatcher) {
    expenseRepository.expenses.value = listOf(
      expense(
        id = "old",
        day = 7,
        payers = listOf(Payer(ana.id, Money(140_000, "EUR")), Payer(luis.id, Money(100_000, "EUR"))),
      ),
      expense(id = "new", day = 9, beneficiaryIds = listOf(ana.id)),
      expense(id = "elsewhere", day = 8, groupId = "other"),
    )

    val expenses = loaded().state.value.expenses

    assertEquals(listOf("old", "new"), expenses.map { it.id })
    val old = expenses[0]
    assertEquals("Expense old", old.name)
    assertEquals(ExpenseIcon.Drinks.drawable, old.icon)
    assertEquals(LocalDate(2024, 11, 7), old.date)
    assertEquals(MoneyAmount(240_000, "EUR", Res.string.currency_symbol_eur), old.amount)
    assertEquals(
      listOf(GroupDetailViewModel.Person(ana.toAvatar(), "Ana"), GroupDetailViewModel.Person(luis.toAvatar(), "Luis")),
      old.payers,
    )
    assertEquals(listOf("Ana", "Luis"), old.beneficiaries.map { it.firstName })
  }

  @Test
  fun anExpenseSplitBetweenEveryoneIsForEveryone() = runTest(dispatcher) {
    expenseRepository.expenses.value = listOf(
      expense(id = "all", day = 9),
      expense(id = "some", day = 8, beneficiaryIds = listOf(luis.id)),
    )

    val expenses = loaded().state.value.expenses

    assertEquals(listOf("some" to false, "all" to true), expenses.map { it.id to it.isForEveryone })
  }

  @Test
  fun addingAParticipantMakesOldExpensesNoLongerForEveryone() = runTest(dispatcher) {
    expenseRepository.expenses.value = listOf(expense(id = "all", day = 9))
    val viewModel = loaded()

    repository.updateGroup(trip.copy(participants = trip.participants + sofia))
    advanceUntilIdle()

    assertFalse(viewModel.state.value.expenses.single().isForEveryone)
  }

  @Test
  fun followsChangesToTheExpenses() = runTest(dispatcher) {
    val viewModel = loaded()
    assertEquals(emptyList(), viewModel.state.value.expenses)

    expenseRepository.expenses.value = listOf(expense(id = "new", day = 9))
    advanceUntilIdle()

    assertEquals(listOf("new"), viewModel.state.value.expenses.map { it.id })
  }

  @Test
  fun mapsTheGroupToTheHeaderWithTheSumOfItsExpenses() = runTest(dispatcher) {
    expenseRepository.expenses.value = listOf(
      expense(id = "a", day = 7, payers = listOf(Payer(ana.id, Money(1_000_000, "EUR")))),
      expense(id = "b", day = 8, payers = listOf(Payer(luis.id, Money(174_000, "EUR")))),
      expense(id = "elsewhere", day = 8, groupId = "other"),
    )

    val header = loaded().state.value.header!!

    assertEquals("Oaxaca road trip", header.name)
    assertEquals("Long weekend", header.description)
    assertEquals(GroupIcon.Landscape.drawable, header.icon)
    assertEquals("EUR", header.currencyCode)
    assertEquals(Res.string.currency_eur, header.currencyName)
    assertEquals(listOf(ana.toAvatar(), luis.toAvatar()), header.participants)
    assertEquals(MoneyAmount(1_174_000, "EUR", Res.string.currency_symbol_eur), header.totalSpent)
  }

  @Test
  fun anUnknownCurrencyHasNoName() = runTest(dispatcher) {
    repository.groups.value = listOf(trip.copy(currency = "XYZ"))

    val header = loaded().state.value.header!!

    assertEquals("XYZ", header.currencyCode)
    assertNull(header.currencyName)
  }

  @Test
  fun followsChangesToTheGroup() = runTest(dispatcher) {
    val viewModel = loaded()

    repository.updateGroup(trip.copy(name = "Oaxaca 2025"))
    advanceUntilIdle()

    assertEquals("Oaxaca 2025", viewModel.state.value.header!!.name)
  }

  @Test
  fun aMissingGroupIsNotFound() = runTest(dispatcher) {
    val state = loaded("missing").state.value

    assertTrue(state.isNotFound)
    assertNull(state.header)
  }

  @Test
  fun aDeletedGroupBecomesNotFound() = runTest(dispatcher) {
    val viewModel = loaded()
    assertFalse(viewModel.state.value.isNotFound)

    repository.deleteGroup(trip.id)
    advanceUntilIdle()

    assertTrue(viewModel.state.value.isNotFound)
  }

  @Test
  fun startsOnExpensesAndSwitchesTabs() = runTest(dispatcher) {
    val viewModel = loaded()
    assertEquals(Tab.Expenses, viewModel.state.value.selectedTab)

    viewModel.onTabSelect(Tab.Balances)

    assertEquals(Tab.Balances, viewModel.state.value.selectedTab)
  }
}
