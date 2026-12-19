package io.github.gianpamx.koko.history

import io.github.gianpamx.koko.FakeActivityRepository
import io.github.gianpamx.koko.FakeExpenseRepository
import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.ToLocal
import io.github.gianpamx.koko.Today
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.HistoryArg
import io.github.gianpamx.koko.designsystem.component.HistoryDay
import io.github.gianpamx.koko.designsystem.component.HistoryText
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.ActivityChange
import io.github.gianpamx.koko.domain.entity.ActivityChangeKind
import io.github.gianpamx.koko.domain.entity.ActivityEntry
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.ActivityType
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.usecase.GetGroupHistory
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.currency_symbol_mxn
import koko.shared.generated.resources.history_change_date
import koko.shared.generated.resources.history_expense_added
import koko.shared.generated.resources.history_joined
import koko.shared.generated.resources.history_someone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val oaxaca = Group("oaxaca", "Oaxaca", "", GroupIcon.Landscape, "MXN", listOf(ana), ana.id)
  private val taxi = Expense(
    "taxi", oaxaca.id, "Taxi", ExpenseIcon.Travel, LocalDate(2024, 11, 8),
    listOf(Payer(ana.id, Money(12_000, "MXN"))), listOf(ana.id),
  )
  private val activity = FakeActivityRepository()

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun TestScope.loaded(groupId: String = oaxaca.id) = HistoryViewModel(
    groupId,
    GetGroupHistory(FakeGroupRepository(listOf(oaxaca)), FakeExpenseRepository(listOf(taxi)), activity),
    CurrencyRepository(),
    Today { LocalDate(2024, 11, 9) },
    // Mexico City, so days there aren't the ones in UTC.
    ToLocal { it.toLocalDateTime(TimeZone.of("UTC-6")) },
    TestAppDispatchers(dispatcher),
  ).also { advanceUntilIdle() }

  private fun entry(
    id: String,
    at: String,
    recordedAt: String? = at,
    event: ActivityEvent = ActivityEvent.linkReset(),
    participantId: String? = ana.id,
  ) = ActivityEntry(id, "uid", participantId, event, Instant.parse(at), recordedAt?.let(Instant::parse))

  private fun HistoryViewModel.State.ids() = days!!.map { day -> day.entries.map { it.id } }

  @Test
  fun groupsByLocalDay() = runTest(dispatcher) {
    activity.entries.value = listOf(
      entry("a", "2024-11-10T03:00:00Z"),
      entry("b", "2024-11-09T12:00:00Z"),
      entry("c", "2024-11-09T03:00:00Z"),
      entry("d", "2024-11-01T12:00:00Z"),
    )

    val state = loaded().state.value
    assertEquals(listOf(listOf("a", "b"), listOf("c"), listOf("d")), state.ids())
    assertEquals(
      listOf(
        HistoryDay(LocalDate(2024, 11, 9), isToday = true),
        HistoryDay(LocalDate(2024, 11, 8), isYesterday = true),
        HistoryDay(LocalDate(2024, 11, 1)),
      ),
      state.days!!.map { it.day },
    )
  }

  @Test
  fun whatWasDoneOfflineIsListedWhenItSynced() = runTest(dispatcher) {
    activity.entries.value = listOf(
      entry("waiting", "2024-11-09T15:00:00Z", recordedAt = null),
      entry("late", "2024-11-02T15:00:00Z", recordedAt = "2024-11-09T14:00:00Z"),
      entry("slow", "2024-11-09T13:00:00Z", recordedAt = "2024-11-09T13:20:00Z"),
    )

    val state = loaded().state.value
    assertEquals(listOf(listOf("waiting", "late", "slow")), state.ids())
    val (waiting, late, slow) = state.days!!.single().entries
    assertTrue(waiting.isPending)
    assertNull(waiting.syncedAt)
    assertEquals(LocalDate(2024, 11, 2), late.doneAt.day.date)
    assertNotNull(late.syncedAt)
    assertNull(slow.syncedAt)
  }

  @Test
  fun writesWhatHappened() = runTest(dispatcher) {
    val changed = ActivityEvent(
      ActivityType.ExpenseChanged, "gone", "Dinner",
      changes = listOf(
        ActivityChange(ActivityChangeKind.Date, from = "2024-11-08", to = "2024-11-09"),
        ActivityChange(ActivityChangeKind.Date, from = "2023-11-09", to = "2024-11-09"),
        ActivityChange(ActivityChangeKind.Date, from = "someday", to = "2024-11-09"),
      ),
    )
    activity.entries.value = listOf(
      entry("a", "2024-11-09T12:00:00Z", event = ActivityEvent.expenseAdded(taxi)),
      entry("b", "2024-11-09T12:00:00Z", event = changed),
      entry("c", "2024-11-09T12:00:00Z", event = ActivityEvent.joined(), participantId = "gone"),
    )

    val (added, edited, joined) = loaded().state.value.days!!.single().entries
    assertEquals(
      HistoryText(
        Res.string.history_expense_added,
        listOf(
          HistoryArg.Text("Ana López"),
          HistoryArg.Text("Taxi"),
          HistoryArg.Amount(MoneyAmount(12_000, "MXN", Res.string.currency_symbol_mxn)),
        ),
      ),
      added.title,
    )
    assertEquals("taxi", added.expenseId)
    assertNull(edited.expenseId)
    assertEquals(
      listOf(
        HistoryText(
          Res.string.history_change_date,
          listOf(HistoryArg.Date(LocalDate(2024, 11, 8)), HistoryArg.Date(LocalDate(2024, 11, 9))),
        ),
        HistoryText(
          Res.string.history_change_date,
          listOf(HistoryArg.Date(LocalDate(2023, 11, 9)), HistoryArg.Date(LocalDate(2024, 11, 9))),
        ),
        HistoryText(
          Res.string.history_change_date,
          listOf(HistoryArg.Text("someday"), HistoryArg.Date(LocalDate(2024, 11, 9))),
        ),
      ),
      edited.details,
    )
    assertEquals(HistoryText(Res.string.history_joined, listOf(HistoryArg.Resource(Res.string.history_someone))), joined.title)
    assertNull(joined.avatar)
  }

  @Test
  fun showsMoreOnDemand() = runTest(dispatcher) {
    val created = entry("created", "2024-11-01T12:00:00Z", event = ActivityEvent.groupCreated(oaxaca))
    activity.entries.value = List(60) { entry("$it", "2024-11-09T12:00:00Z") } + created
    val viewModel = loaded()

    assertEquals(50, viewModel.state.value.ids().flatten().size)
    assertTrue(viewModel.state.value.hasMore)
    assertFalse(viewModel.state.value.isOlderThanHistory)

    viewModel.onShowMore()
    advanceUntilIdle()
    assertEquals(61, viewModel.state.value.ids().flatten().size)
    assertFalse(viewModel.state.value.hasMore)
    assertFalse(viewModel.state.value.isOlderThanHistory)
  }

  @Test
  fun aGroupFromBeforeHistoriesSaysSo() = runTest(dispatcher) {
    val state = loaded().state.value

    assertEquals(emptyList(), state.days)
    assertTrue(state.isOlderThanHistory)
  }

  @Test
  fun offlineItDoesNotSayOlderChangesWereNeverRecorded() = runTest(dispatcher) {
    activity.isUpToDate.value = false
    val viewModel = loaded()
    assertFalse(viewModel.state.value.isUpToDate)
    assertFalse(viewModel.state.value.isOlderThanHistory)

    activity.isUpToDate.value = true
    advanceUntilIdle()
    assertTrue(viewModel.state.value.isUpToDate)
    assertTrue(viewModel.state.value.isOlderThanHistory)
  }

  @Test
  fun aMissingGroupIsNotFound() = runTest(dispatcher) {
    assertTrue(loaded("nope").state.value.isNotFound)
  }
}
