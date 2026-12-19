package io.github.gianpamx.koko.groupdetail

import io.github.gianpamx.koko.FakeExpenseRepository
import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.FakeMeParticipantRepository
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
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.usecase.AddMeParticipant
import io.github.gianpamx.koko.domain.usecase.DeleteSettlement
import io.github.gianpamx.koko.domain.usecase.GetGroupBalances
import io.github.gianpamx.koko.domain.usecase.RecordSettlement
import io.github.gianpamx.koko.domain.usecase.GetGroupExpenses
import io.github.gianpamx.koko.domain.usecase.GetGroupSummary
import io.github.gianpamx.koko.domain.usecase.SetMeParticipant
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel.Tab
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.toAvatar
import io.github.gianpamx.koko.sharing.GroupLinks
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
  private val settlementRepository = FakeSettlementRepository()
  private val meParticipantRepository = FakeMeParticipantRepository()

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun TestScope.loaded(groupId: String = trip.id) = GroupDetailViewModel(
    groupId,
    GetGroupSummary(repository, expenseRepository, settlementRepository),
    GetGroupExpenses(expenseRepository),
    GetGroupBalances(repository, expenseRepository, settlementRepository),
    RecordSettlement(repository, settlementRepository, IdGenerator { "s${settlementRepository.settlements.value.size}" }),
    DeleteSettlement(repository, settlementRepository),
    SetMeParticipant(repository, meParticipantRepository),
    AddMeParticipant(repository, meParticipantRepository) { "new" },
    GroupLinks("koko.web.app"),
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
  fun marksTheGroupAndOnlyTheExpenseWaitingToSyncAsPending() = runTest(dispatcher) {
    expenseRepository.expenses.value = listOf(
      expense(id = "synced", day = 7),
      expense(id = "offline", day = 8).copy(syncStatus = SyncStatus.Pending),
    )

    val state = loaded().state.value

    assertEquals(true, state.header?.isPending)
    assertEquals(mapOf("synced" to false, "offline" to true), state.expenses.associate { it.id to it.isPending })
  }

  @Test
  fun aGroupIsNotPendingOnceEverythingHasSynced() = runTest(dispatcher) {
    expenseRepository.expenses.value = listOf(expense(id = "synced", day = 7))

    assertEquals(false, loaded().state.value.header?.isPending)
  }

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

    repository.updateGroup(trip.copy(participants = trip.participants + sofia), event = null)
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

    repository.updateGroup(trip.copy(name = "Oaxaca 2025"), event = null)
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

  private fun eur(minorUnits: Long) = MoneyAmount(minorUnits, "EUR", Res.string.currency_symbol_eur)

  /** Ana paid €100 for both, Luis €20 for himself and Sofía: Luis owes €40, Sofía €10; Ana gets €50 back. */
  private fun TestScope.withBalances(): GroupDetailViewModel {
    repository.groups.value = listOf(trip.copy(participants = listOf(ana, luis, sofia)))
    expenseRepository.expenses.value = listOf(
      expense(id = "a", day = 7),
      expense(id = "b", day = 8, payers = listOf(Payer(luis.id, Money(2_000, "EUR"))), beneficiaryIds = listOf(luis.id, sofia.id)),
    )
    return loaded()
  }

  @Test
  fun mapsBalancesWithBarsRelativeToTheLargestNet() = runTest(dispatcher) {
    val balances = withBalances().state.value.balances

    assertEquals(
      listOf(
        GroupDetailViewModel.BalanceItem(ana.id, ana.toAvatar(), "Ana López", eur(10_000), eur(5_000), eur(5_000), 1f),
        GroupDetailViewModel.BalanceItem(luis.id, luis.toAvatar(), "Luis Méndez", eur(2_000), eur(6_000), eur(-4_000), 0.8f),
        GroupDetailViewModel.BalanceItem(sofia.id, sofia.toAvatar(), "Sofía Ruiz", eur(0), eur(1_000), eur(-1_000), 0.2f),
      ),
      balances,
    )
  }

  @Test
  fun suggestsPaymentsAndCountsWhatIsSettled() = runTest(dispatcher) {
    val state = withBalances().state.value

    assertEquals(
      listOf(Triple("Luis", "Ana", eur(4_000)), Triple("Sofía", "Ana", eur(1_000))),
      state.settleUp.map { Triple(it.from.firstName, it.to.firstName, it.amount) },
    )
    assertEquals(listOf(false, false), state.settleUp.map { it.isSettled })
    assertEquals(0, state.settledCount)
  }

  @Test
  fun markingPaidRecordsASettlementThatKeepsItsPlace() = runTest(dispatcher) {
    val viewModel = withBalances()

    viewModel.onMarkPaid(0)
    advanceUntilIdle()

    assertEquals(listOf(Settlement("s0", trip.id, luis.id, ana.id, Money(4_000, "EUR"))), settlementRepository.settlements.value)
    val state = viewModel.state.value
    assertEquals(listOf(true, false), state.settleUp.map { it.isSettled })
    assertEquals(1, state.settledCount)
    assertEquals(eur(0), state.balances[1].net)
    assertEquals(eur(2_000) to eur(6_000), state.balances[1].paid to state.balances[1].spent) // Expenses only.
  }

  @Test
  fun undoingForgetsTheSettlement() = runTest(dispatcher) {
    val viewModel = withBalances()
    viewModel.onMarkPaid(0)
    advanceUntilIdle()

    viewModel.onUndoSettled(0)
    advanceUntilIdle()

    assertEquals(emptyList(), settlementRepository.settlements.value)
    assertEquals(0, viewModel.state.value.settledCount)
    assertEquals(eur(-4_000), viewModel.state.value.balances[1].net)
  }

  @Test
  fun markingPaidTwiceOrUndoingASuggestionDoesNothing() = runTest(dispatcher) {
    val viewModel = withBalances()
    viewModel.onMarkPaid(0)
    advanceUntilIdle()

    viewModel.onMarkPaid(0) // Already settled.
    viewModel.onUndoSettled(1) // Only a suggestion.
    viewModel.onMarkPaid(9) // No such row.
    advanceUntilIdle()

    assertEquals(1, settlementRepository.settlements.value.size)
  }

  @Test
  fun nothingToSettleWithoutExpenses() = runTest(dispatcher) {
    val state = loaded().state.value

    assertEquals(listOf(0f, 0f), state.balances.map { it.barFraction })
    assertEquals(emptyList(), state.settleUp)
  }

  @Test
  fun doesNotAskWhoYouAreWhenTheDeviceKnows() = runTest(dispatcher) {
    assertNull(loaded().state.value.whoAreYou)
  }

  @Test
  fun asksWhoYouAreWithEveryParticipantWhenTheDeviceDoesNotKnow() = runTest(dispatcher) {
    repository.groups.value = listOf(trip.copy(meParticipantId = null))

    val whoAreYou = loaded().state.value.whoAreYou

    assertEquals(
      GroupDetailViewModel.WhoAreYou(
        options = listOf(
          GroupDetailViewModel.MeOption(ana.id, ana.toAvatar(), "Ana"),
          GroupDetailViewModel.MeOption(luis.id, luis.toAvatar(), "Luis"),
        ),
      ),
      whoAreYou,
    )
    assertFalse(whoAreYou!!.canConfirm)
  }

  @Test
  fun alsoAsksWhenMeIsNoLongerAParticipant() = runTest(dispatcher) {
    repository.groups.value = listOf(trip.copy(meParticipantId = "gone"))

    assertTrue(loaded().state.value.whoAreYou != null)
  }

  @Test
  fun confirmingStoresTheChosenParticipantAsMe() = runTest(dispatcher) {
    repository.groups.value = listOf(trip.copy(meParticipantId = null))
    val viewModel = loaded()

    viewModel.onMeSelect(luis.id)
    assertTrue(viewModel.state.value.whoAreYou!!.canConfirm)
    viewModel.onMeConfirm()
    advanceUntilIdle()

    assertEquals(mapOf(trip.id to luis.id), meParticipantRepository.ids.value)
    assertNull(viewModel.state.value.whoAreYou)
  }

  @Test
  fun notNowClosesItWithoutStoringAnything() = runTest(dispatcher) {
    repository.groups.value = listOf(trip.copy(meParticipantId = null))
    val viewModel = loaded()

    viewModel.onMeSelect(luis.id)
    viewModel.onMeDismiss()
    repository.groups.value = listOf(trip.copy(meParticipantId = null, name = "Renamed")) // Doesn't bring it back.
    advanceUntilIdle()

    assertNull(viewModel.state.value.whoAreYou)
    assertTrue(meParticipantRepository.ids.value.isEmpty())
  }

  @Test
  fun confirmingNeedsAChoice() = runTest(dispatcher) {
    repository.groups.value = listOf(trip.copy(meParticipantId = null))
    val viewModel = loaded()

    viewModel.onMeConfirm()
    advanceUntilIdle()

    assertTrue(viewModel.state.value.whoAreYou != null)
    assertTrue(meParticipantRepository.ids.value.isEmpty())
  }

  @Test
  fun offersTheLinkThatSharesTheGroup() = runTest(dispatcher) {
    repository.groups.value = listOf(trip.copy(inviteToken = "t0k3n"))

    assertEquals("https://koko.web.app/join/trip/t0k3n", loaded().state.value.inviteLink)
  }

  @Test
  fun someoneNotOnTheListJoinsWithTheirName() = runTest(dispatcher) {
    repository.groups.value = listOf(trip.copy(meParticipantId = null))
    val viewModel = loaded()

    viewModel.onMeSelect(luis.id)
    viewModel.onMeNewSelect()
    assertEquals(null, viewModel.state.value.whoAreYou!!.selectedId)
    assertFalse(viewModel.state.value.whoAreYou!!.canConfirm) // Needs a name.
    viewModel.onMeNameChange(" Sofía Ruiz ")
    viewModel.onMeConfirm()
    advanceUntilIdle()

    assertEquals(listOf(trip.id to Participant("new", "Sofía Ruiz", AvatarColor.Green)), repository.addedParticipants)
    assertEquals(mapOf(trip.id to "new"), meParticipantRepository.ids.value)
    assertNull(viewModel.state.value.whoAreYou)
  }

  @Test
  fun pickingSomeoneOnTheListLeavesNotOnTheList() = runTest(dispatcher) {
    repository.groups.value = listOf(trip.copy(meParticipantId = null))
    val viewModel = loaded()

    viewModel.onMeNewSelect()
    viewModel.onMeSelect(luis.id)
    viewModel.onMeConfirm()
    advanceUntilIdle()

    assertTrue(repository.addedParticipants.isEmpty())
    assertEquals(mapOf(trip.id to luis.id), meParticipantRepository.ids.value)
  }
}
