package io.github.gianpamx.koko.groups

import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.usecase.GetGroupSummaries
import io.github.gianpamx.koko.mapper.containerColor
import io.github.gianpamx.koko.mapper.contentColor
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.currency_symbol_eur
import koko.shared.generated.resources.currency_symbol_mxn
import koko.shared.generated.resources.ic_flight
import koko.shared.generated.resources.ic_home
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class GroupsViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val repository = FakeGroupRepository()

  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val flat = GroupSummary(
    group = Group("flat", "Flat 4B", "Rent and utilities", GroupIcon.Home, "MXN", listOf(ana, luis), ana.id),
    totalSpent = Money(3_821_550, "MXN"),
  )
  private val berlin = GroupSummary(
    group = Group("berlin", "Berlin conference", "Flights", GroupIcon.Flight, "EUR", listOf(luis), luis.id),
    totalSpent = Money(128_440, "EUR"),
  )

  // viewModelScope is built on Dispatchers.Main, which a plain JVM test doesn't have.
  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun viewModel() =
    GroupsViewModel(GetGroupSummaries(repository), CurrencyRepository(), TestAppDispatchers(dispatcher))

  @Test
  fun startsEmptyBeforeTheRepositoryIsRead() = runTest(dispatcher) {
    repository.summaries.value = listOf(flat)

    val viewModel = viewModel()

    assertEquals(GroupsViewModel.State(groups = emptyList()), viewModel.state.value)
  }

  @Test
  fun mapsGroupSummariesToGroupItems() = runTest(dispatcher) {
    repository.summaries.value = listOf(flat, berlin)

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
    repository.summaries.value = listOf(flat)
    val viewModel = viewModel()
    advanceUntilIdle()
    assertEquals(listOf("flat"), viewModel.state.value.groups.map { it.id })

    repository.summaries.value = listOf(berlin, flat)
    advanceUntilIdle()

    assertEquals(listOf("berlin", "flat"), viewModel.state.value.groups.map { it.id })
  }

  @Test
  fun showsNoGroupsWhenThereAreNone() = runTest(dispatcher) {
    val viewModel = viewModel()
    advanceUntilIdle()

    assertEquals(emptyList(), viewModel.state.value.groups)
  }
}

private class FakeGroupRepository : GroupRepository {
  val summaries = MutableStateFlow(emptyList<GroupSummary>())

  override fun observeGroupSummaries() = summaries

  override suspend fun createGroup(group: Group) = Unit
}
