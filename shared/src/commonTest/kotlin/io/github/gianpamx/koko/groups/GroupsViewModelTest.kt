package io.github.gianpamx.koko.groups

import io.github.gianpamx.koko.FakeExpenseRepository
import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.FakeSettlementRepository
import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.testExpense
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.usecase.JoinGroup
import io.github.gianpamx.koko.domain.usecase.GetGroupSummaries
import io.github.gianpamx.koko.groups.GroupsViewModel.JoinError
import io.github.gianpamx.koko.domain.entity.JoinResult
import io.github.gianpamx.koko.sharing.GroupLinks
import io.github.gianpamx.koko.mapper.containerColor
import io.github.gianpamx.koko.mapper.contentColor
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.currency_symbol_eur
import koko.shared.generated.resources.currency_symbol_mxn
import koko.shared.generated.resources.ic_flight
import koko.shared.generated.resources.ic_home
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GroupsViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val repository = FakeGroupRepository()
  private val expenseRepository = FakeExpenseRepository()
  private val settlementRepository = FakeSettlementRepository()

  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val flat = Group("flat", "Flat 4B", "Rent and utilities", GroupIcon.Home, "MXN", listOf(ana, luis), ana.id)
  private val berlin = Group("berlin", "Berlin conference", "Flights", GroupIcon.Flight, "EUR", listOf(luis), luis.id)

  // viewModelScope is built on Dispatchers.Main, which a plain JVM test doesn't have.
  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun viewModel() =
    GroupsViewModel(
      GetGroupSummaries(repository, expenseRepository, settlementRepository),
      JoinGroup(repository),
      GroupLinks("koko.web.app"),
      CurrencyRepository(),
      TestAppDispatchers(dispatcher),
    )

  @Test
  fun aGroupWithAnExpenseWaitingToSyncIsPending() = runTest(dispatcher) {
    repository.groups.value = listOf(flat, berlin)
    expenseRepository.expenses.value = listOf(testExpense("rent", "flat", 1_000).copy(syncStatus = SyncStatus.Pending))

    val viewModel = viewModel()
    advanceUntilIdle()

    assertEquals(mapOf("flat" to true, "berlin" to false), viewModel.state.value.groups.associate { it.id to it.isPending })
  }

  @Test
  fun startsEmptyBeforeTheRepositoryIsRead() = runTest(dispatcher) {
    repository.groups.value = listOf(flat)

    val viewModel = viewModel()

    assertEquals(GroupsViewModel.State(groups = emptyList()), viewModel.state.value)
  }

  @Test
  fun mapsGroupsWithTheSumOfTheirExpensesToGroupItems() = runTest(dispatcher) {
    repository.groups.value = listOf(flat, berlin)
    expenseRepository.expenses.value = listOf(
      testExpense("rent", "flat", 3_000_000),
      testExpense("groceries", "flat", 821_550),
      testExpense("flights", "berlin", 128_440, payerId = luis.id, currency = "EUR"),
    )

    val viewModel = viewModel()
    advanceUntilIdle()

    assertEquals(
      listOf(
        GroupsViewModel.GroupItem(
          id = "flat",
          name = "Flat 4B",
          description = "Rent and utilities",
          icon = Res.drawable.ic_home,
          currency = "MXN",
          totalSpent = MoneyAmount(3_821_550, "MXN", Res.string.currency_symbol_mxn),
          participants = listOf(
            Avatar("AL", AvatarColor.Pink.containerColor, AvatarColor.Pink.contentColor),
            Avatar("LM", AvatarColor.Blue.containerColor, AvatarColor.Blue.contentColor),
          ),
        ),
        GroupsViewModel.GroupItem(
          id = "berlin",
          name = "Berlin conference",
          description = "Flights",
          icon = Res.drawable.ic_flight,
          currency = "EUR",
          totalSpent = MoneyAmount(128_440, "EUR", Res.string.currency_symbol_eur),
          participants = listOf(
            Avatar("LM", AvatarColor.Blue.containerColor, AvatarColor.Blue.contentColor),
          ),
        ),
      ),
      viewModel.state.value.groups,
    )
  }

  @Test
  fun updatesWhenTheRepositoryEmitsAgain() = runTest(dispatcher) {
    repository.groups.value = listOf(flat)
    val viewModel = viewModel()
    advanceUntilIdle()
    assertEquals(listOf("flat"), viewModel.state.value.groups.map { it.id })

    repository.groups.value = listOf(berlin, flat)
    advanceUntilIdle()

    assertEquals(listOf("berlin", "flat"), viewModel.state.value.groups.map { it.id })
  }

  @Test
  fun updatesTheTotalWhenAnExpenseChanges() = runTest(dispatcher) {
    repository.groups.value = listOf(flat)
    val viewModel = viewModel()
    advanceUntilIdle()
    assertEquals(0, viewModel.state.value.groups.single().totalSpent.minorUnits)

    expenseRepository.expenses.value = listOf(testExpense("rent", "flat", 500))
    advanceUntilIdle()

    assertEquals(500, viewModel.state.value.groups.single().totalSpent.minorUnits)
  }

  @Test
  fun showsNoGroupsWhenThereAreNone() = runTest(dispatcher) {
    val viewModel = viewModel()
    advanceUntilIdle()

    assertEquals(emptyList(), viewModel.state.value.groups)
  }

  @Test
  fun joiningOpensTheGroupInThePastedLink() = runTest(dispatcher) {
    // Shared from another device: this one doesn't know who it is in it.
    repository.groups.value = listOf(flat.copy(meParticipantId = null))
    val viewModel = viewModel()

    viewModel.onJoinClick()
    viewModel.onJoinLinkChange("Join “Flat 4B” on Koko: https://koko.web.app/join/flat/t0k3n")
    viewModel.onJoinConfirm()
    advanceUntilIdle()

    assertEquals(listOf("flat" to "t0k3n"), repository.joined)
    assertNull(viewModel.state.value.join)
    assertEquals("flat", viewModel.state.value.joinedGroupId)
    viewModel.onJoinedGroupOpened()
    assertNull(viewModel.state.value.joinedGroupId)
  }

  @Test
  fun joiningSaysWhenTheLinkIsWrongResetOrCantBeChecked() = runTest(dispatcher) {
    val viewModel = viewModel()
    viewModel.onJoinClick()

    // Links from before invites carry no token.
    viewModel.onJoinLinkChange("https://koko.web.app/join/flat")
    viewModel.onJoinConfirm()
    assertEquals(JoinError.InvalidLink, viewModel.state.value.join?.error)

    repository.joinResult = JoinResult.InvalidInvite
    viewModel.onJoinLinkChange("https://koko.web.app/join/flat/0ld")
    assertNull(viewModel.state.value.join?.error) // Typing clears it.
    viewModel.onJoinConfirm()
    advanceUntilIdle()
    assertEquals(GroupsViewModel.Join("https://koko.web.app/join/flat/0ld", JoinError.Expired), viewModel.state.value.join)

    repository.joinResult = JoinResult.Offline
    viewModel.onJoinConfirm()
    advanceUntilIdle()
    assertEquals(JoinError.Offline, viewModel.state.value.join?.error)
    assertNull(viewModel.state.value.joinedGroupId)
  }

  @Test
  fun showsWelcomeOnceItKnowsThereAreNoGroups() = runTest(dispatcher) {
    val viewModel = viewModel()
    // Not read yet: neither the list nor Welcome.
    assertFalse(viewModel.state.value.showsWelcome())

    advanceUntilIdle()
    assertTrue(viewModel.state.value.showsWelcome())

    repository.groups.value = listOf(flat)
    advanceUntilIdle()
    assertFalse(viewModel.state.value.showsWelcome())
  }

  @Test
  fun keepsAGroupJustJoinedOpenInPlaceOfWelcome() = runTest(dispatcher) {
    val viewModel = viewModel()
    advanceUntilIdle()
    // It isn't listed until it's said who you are, which the open group asks.
    assertFalse(viewModel.state.value.showsWelcome(openGroupId = "trip"))
    assertTrue(viewModel.state.value.showsWelcome(openGroupId = null))
  }
}
