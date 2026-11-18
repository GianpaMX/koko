package io.github.gianpamx.koko.groupdetail

import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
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
  private val repository = FakeGroupRepository(listOf(trip))

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun TestScope.loaded(groupId: String = trip.id) = GroupDetailViewModel(
    groupId,
    GetGroupSummary(repository),
    CurrencyRepository(),
    TestAppDispatchers(dispatcher),
  ).also { advanceUntilIdle() }

  @Test
  fun mapsTheGroupToTheHeader() = runTest(dispatcher) {
    repository.summaries.value = listOf(GroupSummary(trip, Money(1_174_000, "EUR")))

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
    repository.summaries.value = listOf(GroupSummary(trip.copy(currency = "XYZ"), Money.zero("XYZ")))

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
